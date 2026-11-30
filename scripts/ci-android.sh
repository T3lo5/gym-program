#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# PARIDADE COM O CI: executa exatamente os passos do job "Build APK" do
# GitHub Actions (.github/workflows/android.yml).
#
# Roda tanto no runner do GitHub quanto dentro da imagem Docker local
# (scripts/verify.sh). Se você mudar o CI, mude ESTE arquivo — o workflow
# chama este script para não existirem duas receitas diferentes.
#
# Uso:
#   ./scripts/ci-android.sh
#   SKIP_LINT=1 SKIP_TESTS=1 ./scripts/ci-android.sh   # só build rápido
#
# DIAGNÓSTICO (falha em ~38 min sem dizer o motivo):
#   O build completo do Gradle é gravado em `build/ci-logs/gradle.log` e, em
#   caso de falha, o script imprime na saída do job:
#     - qual TAREFA falhou / qual watchdog estourou (`Timeout has been exceeded`);
#     - qual TESTE estava rodando no momento do travamento (eventos `started`
#       do Gradle, ligados por `-PciTestLogging=true` — o CI liga sempre);
#     - os casos com `<failure`/`<error` dos JUnit XML de :app e :wear;
#     - os erros do Android Lint, se a falha foi no lint.
#   Sem isso, um teste pendurado vira um stack anônimo no fim de 35 minutos.
# ---------------------------------------------------------------------------
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

# versionCode/versionName vêm da FONTE ÚNICA (scripts/version.sh, opção B de
# 2026-11-15): o CI e o build local usam a MESMA numeração, então o updater
# in-app (H3-51) e o `adb install -r` nunca esbarram em downgrade. O env
# continua tendo precedência (build manual pontual).
VERSION_CODE="${VERSION_CODE:-$("$ROOT/scripts/version.sh" code)}"
VERSION_NAME="${VERSION_NAME:-$("$ROOT/scripts/version.sh" name)}"
APP_APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
WEAR_APK="$ROOT/wear/build/outputs/apk/debug/wear-debug.apk"
DIST="$ROOT/dist"
# Fora de `build/`: a tarefa `clean` do Gradle apaga `build/` no começo do
# build e o tee perderia o arquivo (fd aberto num diretório removido).
# Também não usa nome com ponto: o actions/upload-artifact ignora arquivos
# ocultos por padrão e o artefato de diagnóstico chegaria vazio.
LOG_DIR="$ROOT/ci-logs"
GRADLE_LOG="$LOG_DIR/gradle.log"

export GRADLE_OPTS="${GRADLE_OPTS:--Dorg.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8 -Dorg.gradle.daemon=false}"

# O local.properties do host (bind mount no container) aponta para um sdk.dir
# que não existe dentro do container. Sobrescreve para o ANDROID_HOME do
# container para que o -Dsdk.dir=$ANDROID_HOME do Gradle funcione.
if [[ -n "${ANDROID_HOME:-}" && -f "$ROOT/local.properties" ]]; then
  echo "sdk.dir=$ANDROID_HOME" > "$ROOT/local.properties"
fi

TASKS=(clean)
if [[ "${SKIP_TESTS:-0}" != "1" ]]; then
  TASKS+=(":protocol:test")
  TASKS+=(":app:testDebugUnitTest")
  TASKS+=(":wear:testDebugUnitTest")
fi
if [[ "${SKIP_LINT:-0}" != "1" ]]; then
  TASKS+=(":app:lintDebug")
  TASKS+=(":wear:lintDebug")
fi
TASKS+=(":app:assembleDebug")
TASKS+=(":wear:assembleDebug")
# Os testes instrumentados não RODAM aqui (o Docker não tem emulador), mas têm de
# compilar: sem este passo o source set `androidTest` apodrece sem ninguém ver —
# foi assim que arquivos quebrados entraram no repo.
TASKS+=(":app:assembleDebugAndroidTest")
if [[ "${COVERAGE:-0}" == "1" ]]; then
  TASKS+=(":app:createDebugUnitTestCoverageReport")
fi

mkdir -p "$LOG_DIR"

# ---------------------------------------------------------------------------
# Diagnóstico de falha: transforma "BUILD FAILED" em causa nomeada.
# ---------------------------------------------------------------------------
report_failure() {
  local status="$1"
  echo "" >&2
  echo "============================================================" >&2
  echo " FALHA NO BUILD ANDROID (exit $status) — diagnóstico" >&2
  echo "============================================================" >&2

  if [[ -f "$GRADLE_LOG" ]]; then
    echo "" >&2
    echo "--> Tarefa / causa registrada pelo Gradle:" >&2
    grep -aE '^> Task .* (FAILED|NO-SOURCE)|Execution failed for task|Timeout has been exceeded|Timeout waiting|OutOfMemoryError|Could not resolve|Could not download|error:|e: ' \
      "$GRADLE_LOG" | tail -n 40 >&2 || true

    echo "" >&2
    echo "--> Último teste que COMEÇOU a rodar (candidato ao travamento):" >&2
    # Formato do Gradle em --console=plain com testLogging.events("started"):
    #   com.treinos.app.ui.StringParityTest > chaves_pt_tem_equivalente_en STARTED
    grep -aE '> .* (STARTED|PASSED|FAILED|SKIPPED)$|^> Task .*[Tt]est.*DebugUnitTest' \
      "$GRADLE_LOG" | tail -n 25 >&2 || true

    echo "" >&2
    echo "--> Últimas 80 linhas do log do Gradle ($GRADLE_LOG):" >&2
    tail -n 80 "$GRADLE_LOG" >&2 || true
  else
    echo "AVISO: $GRADLE_LOG não existe (falha antes do Gradle?)." >&2
  fi

  local module results failing count
  for module in app wear; do
    results="$ROOT/$module/build/test-results"
    [[ -d "$results" ]] || continue
    echo "" >&2
    echo "--> Testes com falha em :$module (JUnit XML):" >&2
    count=0
    failing="$(grep -alE '<(failure|error) ' "$results"/*/*.xml 2>/dev/null || true)"
    if [[ -n "$failing" ]]; then
      while IFS= read -r f; do
        echo "    ${f#"$ROOT/"}" >&2
        grep -aE '<(failure|error) ' "$f" 2>/dev/null | head -n 2 >&2 || true
        count=$((count + 1))
      done <<< "$failing"
    fi
    if [[ "$count" -eq 0 ]]; then
      echo "    (nenhum XML com <failure>/<error> — travamento ou falha fora dos testes)" >&2
    fi
    echo "    Relatórios: $module/build/reports/tests/" >&2
  done

  local lint_txt
  for lint_txt in "$ROOT/app/build/reports/lint-results-debug.txt" \
                  "$ROOT/wear/build/reports/lint-results-debug.txt"; do
    [[ -f "$lint_txt" ]] || continue
    if grep -aqE '^[^ ].*: Error:' "$lint_txt"; then
      echo "" >&2
      echo "--> Erros de lint em ${lint_txt#$ROOT/}:" >&2
      grep -aE '^[^ ].*: Error:' "$lint_txt" | head -n 30 >&2 || true
    fi
  done

  echo "" >&2
  echo "Log completo: ${GRADLE_LOG#$ROOT/}" >&2
  echo "Reexecução local: ./scripts/verify.sh" >&2
  echo "============================================================" >&2
}

echo "==> [1/5] Gradle: ${TASKS[*]}"
echo "    versionCode=$VERSION_CODE versionName=$VERSION_NAME"
echo "    log: ${GRADLE_LOG#$ROOT/}"

# `-PciTestLogging=true` liga os eventos `started/failed/skipped` dos testes
# (ver app/build.gradle.kts e wear/build.gradle.kts). É o que permite saber
# QUAL teste estava rodando quando o watchdog de tempo estourou. Fora do CI
# continua desligado para não poluir a saída local.
GRADLE_ARGS=(
  "${TASKS[@]}"
  --no-daemon
  --stacktrace
  --console=plain
  "-Dorg.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8 -Dorg.gradle.daemon=false"
  "-PversionCode=$VERSION_CODE"
  "-PversionName=$VERSION_NAME"
)
if [[ -n "${ANDROID_HOME:-}" ]]; then
  GRADLE_ARGS+=("-Dsdk.dir=$ANDROID_HOME")
fi
if [[ "${CI:-}" == "true" ]]; then
  GRADLE_ARGS+=("-PciTestLogging=true")
fi

set +e
./gradlew "${GRADLE_ARGS[@]}" 2>&1 | tee "$GRADLE_LOG"
GRADLE_STATUS="${PIPESTATUS[0]}"
set -e

if [[ "$GRADLE_STATUS" -ne 0 ]]; then
  report_failure "$GRADLE_STATUS"
  exit "$GRADLE_STATUS"
fi

echo "==> [2/5] Verificando assinatura do APK do app"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" ]]; then
  echo "ERRO: ANDROID_HOME/ANDROID_SDK_ROOT não definido." >&2
  exit 1
fi
BUILD_TOOLS="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1 || true)"
if [[ -z "$BUILD_TOOLS" || ! -x "$BUILD_TOOLS/apksigner" ]]; then
  echo "ERRO: apksigner não encontrado em $SDK/build-tools." >&2
  exit 1
fi
"$BUILD_TOOLS/apksigner" verify --verbose "$APP_APK"
echo "    app APK assinado OK"

echo "==> [3/5] Verificando assinatura do APK do wear"
"$BUILD_TOOLS/apksigner" verify --verbose "$WEAR_APK"
echo "    wear APK assinado OK"

# Assinatura estável (H3-48): a keystore versionada (app/debug.keystore,
# alias treinos-debug) tem este certificado. Se o build cair na keystore
# efêmera do ambiente (checkout parcial, caminho errado), o fingerprint muda
# e o gate reprova aqui — em vez de só aparecer quando o update falhar no
# aparelho com "signature mismatch".
EXPECTED_CERT_SHA256="71a5a2acb0d142b6e24582ea8c2458f69d69e84586b9ac0c4938c1f109ea746f"

check_cert_fingerprint() {
  local apk="$1" actual
  actual="$("$BUILD_TOOLS/apksigner" verify --print-certs "$apk" 2>/dev/null \
    | awk '/certificate SHA-256 digest:/ {print $NF; exit}')"
  if [[ "$actual" != "$EXPECTED_CERT_SHA256" ]]; then
    echo "ERRO: certificado inesperado em $(basename "$apk")." >&2
    echo "  Esperado: $EXPECTED_CERT_SHA256" >&2
    echo "  Obtido:   ${actual:-<nenhum>}" >&2
    echo "  A keystore versionada (app/debug.keystore) não foi aplicada —" >&2
    echo "  o build assinou com a keystore efêmera do ambiente." >&2
    exit 1
  fi
  echo "    $(basename "$apk"): certificado esperado OK"
}

check_cert_fingerprint "$APP_APK"
check_cert_fingerprint "$WEAR_APK"

echo "==> [4/5] Preparando artefatos (dist/)"
rm -rf "$DIST"
mkdir -p "$DIST"
cp "$APP_APK" "$DIST/treinos.apk"
cp "$WEAR_APK" "$DIST/wear.apk"
# Checksums individuais (compatível com o workflow de release)
(cd "$DIST" && sha256sum treinos.apk > treinos.apk.sha256)
(cd "$DIST" && sha256sum wear.apk > wear.apk.sha256)
# Checksum combinado de todos os artefatos
(cd "$DIST" && sha256sum treinos.apk wear.apk > dist.sha256)

echo "==> [5/5] Resumo"
APP_SIZE="$(du -h "$DIST/treinos.apk" | cut -f1)"
WEAR_SIZE="$(du -h "$DIST/wear.apk" | cut -f1)"
echo "    App APK:   dist/treinos.apk ($APP_SIZE)"
echo "    Wear APK:  dist/wear.apk ($WEAR_SIZE)"
echo "    SHA-256:   dist/dist.sha256"
echo "    Testes:    app/build/reports/tests/testDebugUnitTest/index.html"
if [[ "${COVERAGE:-0}" == "1" ]]; then
  echo "    Cobertura: app/build/reports/coverage/test/debug/index.html"
fi
echo "    Lint:      app/build/reports/lint-results-debug.html / wear/build/reports/lint-results-debug.html"
echo "    Log:       ${GRADLE_LOG#$ROOT/}"

if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  {
    echo "### Android verificado"
    echo ""
    echo "- Versão: \`$VERSION_NAME\` (versionCode $VERSION_CODE)"
    echo "- App APK: \`dist/treinos.apk\` ($APP_SIZE)"
    echo "- Wear APK: \`dist/wear.apk\` ($WEAR_SIZE)"
    echo "- SHA-256: \`dist/dist.sha256\`"
    echo "- Testes unitários: executados (:protocol, :app, :wear)"
    echo "- Android Lint: executado (:app, :wear)"
  } >> "$GITHUB_STEP_SUMMARY"
fi
