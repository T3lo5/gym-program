# Treinos App — App Pessoal de Treinos (Local-first + IA)

App Android + Wear OS para musculação, corrida, natação e mobilidade, **local-first/offline-first**: o core funciona sem conta, sem internet e sem backend. A geração via IA e o sync são **opcionais e sob demanda** — o backend roda no seu PC/LAN ou numa instância privada ligada só quando você pede.

**Stack:** Kotlin + Jetpack Compose + Room + OkHttp + kotlinx.serialization + Compose for Wear OS + FastAPI (Python) + SenseNova API

> Imagens dos exercícios: [yuhonas/free-exercise-db](https://github.com/yuhonas/free-exercise-db) (Unlicense).
>
> 🗺️ **Roadmap e specs:** [ROADMAP.md](ROADMAP.md) (o que fazer) e
> [docs/specs/](docs/specs/) (como cada item deve ser feito). O plano antigo em
> [docs/SPRINT-PLAN.md](docs/SPRINT-PLAN.md) é histórico.
>
> ✅ **Estado atual (2026-11-29):** as filas H1..H6 estão concluídas e a H7-1 (observabilidade local da geração) entrou. O app cria o plano (IA **ou** fallback/programas prontos 100% locais), salva tudo no SQLite do aparelho, executa o treino registrando cada série, mostra histórico, gráficos, medidas, Health Connect, gamificação e funciona no relógio — tudo sem conta, sem internet e sem backend. O backend é **opcional e sob demanda**: só entra quando você pede geração com IA, sync ou restauração. Os dados só vão para o banco do backend quando você toca em **Sincronizar agora**; **Restaurar do backend** traz o snapshot de volta. Backup JSON (exportar/importar) e SAF na nuvem do usuário estão ligados e testados (H1-4/H1-7/H3-8); o backup automático do Android fica deliberadamente **fora** do banco e das preferências (H3-10).

---

## 🎯 Características

| Feature | Status |
|---|---|
| 📱 App Android (celular) | ✅ Telas de plano, execução, histórico e ajustes |
| ⌚ App Wear OS (Galaxy Watch FE) | ✅ Core fechado: estado, descanso, edição, standalone e GPS/FC; APK separado `dist/wear.apk` |
| 💾 Banco local (Room/SQLite) | ✅ Planos, sessões, séries, medidas e eventos de uso gravados no aparelho |
| 🏋️ Treino offline | ✅ Execução com registro de séries, descanso wall-clock e notificação; 100% sem rede |
| 🤖 Geração de treino sob demanda | ✅ IA + fallback local + 4 programas prontos offline + data de revisão |
| 🔄 Sync incremental app → backend | ✅ Opcional: outbox persistente, mutações, cursor e tombstones (H5-1) |
| ♻️ Restauração por `deviceId` | ✅ Confirmação, validação antes de escrever e `deviceId` só após sucesso (H1-7) |
| 💾 Backup JSON manual | ✅ Exportar/importar com pré-visualização (H1-4/H1-7); Drive/OneDrive/Dropbox pelo seletor do sistema (H3-8) |
| 🔒 Backup automático do Android | ✅ Excluído por regras (H3-10): banco, prefs e fotos não sobem para a nuvem |
| 🔗 Descoberta LAN (mDNS) | ✅ Ajustes → "Buscar backends" conecta com 1 toque; IP manual segue como fallback (H2-1) |
| ⏱ Timer de descanso no relógio | ✅ Contando no pulso, com pular/+15 s/pausa e notificação em background (H3-18/H3-26/H3-58) |
| 🏃 Corrida, natação e mobilidade | ✅ Plano híbrido com sessões por modalidade, GPS/FC opt-in, registro avulso e rotinas (H2-5..H2-7, H3-11, H4-17) |
| 📈 Progressão, gráficos e PR | ✅ Cálculo local, evolução por exercício, volume por músculo, 1RM e drill-down (H3-5, H4-1..H4-3) |
| 💪 Gamificação | ✅ Nível, XP e badges derivados dos dados locais, sem conta e sem rede (H6-8) |
| 📊 Observabilidade da geração | ✅ Em Ajustes: taxa de fallback e latência p50/p90 dos últimos 30 dias, calculadas no aparelho — sem rede, ID ou prompt (H7-1) |
| ☁️ Backend | ⚪ Opcional e sob demanda: local/LAN ou instância privada; **não é requisito do app** (`docs/DEPLOY-ON-DEMAND.md`) |

---

## 📁 Estrutura do Projeto

```
TreinosApp/
├── settings.gradle.kts          # Build: :app, :protocol e :wear
├── build.gradle.kts             # Versões centralizadas
├── gradle.properties
├── docker-compose.yml           # Backend + rede
├── ROADMAP.md                   # Fonte de verdade do produto
├── docs/specs/                  # Specs por item (template + H1..H3)
├── scripts/                     # Gate de CI (verify.sh, ci-android.sh, ci-backend.sh)
├── app/                         # App Android do celular (módulo :app)
│   └── src/main/java/com/treinos/app/
│       ├── data/local/          # Room: entities, DAO, database
│       ├── data/remote/         # BackendClient + DTOs
│       ├── data/prefs/          # AppPreferences
│       ├── data/WorkoutRepository.kt
│       └── ui/                  # ViewModel + screens Compose
│           └── progression/     # Sugestão de carga e revisão (H3-5)
├── protocol/                    # Contrato Kotlin/JVM celular ↔ relógio
├── wear/                        # App Wear OS (módulo :wear, ativo)
├── shared/                      # ⚠️ legado, fora do build (ver LEGACY.md)
└── back/                        # Backend FastAPI (Python)
    ├── app/main.py              # /health, /v1/generate-workout, /v1/catalog, /v1/sync
    ├── app/exercise_catalog.json
    └── tests/                   # Pytest
```

---

## 🚀 Como Rodar

### Pré-requisitos
- **Para usar o app:** celular Android 8+ (ou Wear OS); nada mais.
- **Para compilar:** Android Studio Koala+ (JDK 17, Android SDK 34).
- **Para IA/sync:** Docker + Docker Compose e chave da SenseNova (opcional).

### 1. App Android (o core funciona offline)
```bash
# No Android Studio:
# 1. Open project → selecione a pasta raiz
# 2. Wait for Gradle sync
# 3. Run 'app' no emulador (API 34) ou device físico
```
Sem backend você já pode escolher um programa pronto, executar treinos, registrar
séries, ver histórico, medidas, gráficos e gamificação.

### 2. Backend opcional (no seu PC, só para IA/sync)
```bash
# Na raiz do projeto (onde está o docker-compose.yml)
cp back/.env.example back/.env
# Edite back/.env e coloque sua SENSENOVA_API_KEY

docker compose up -d --build
# Teste:
curl http://localhost:3000/health
# {"status":"healthy","catalogSize":876,"model":"sensenova-6.8-flash-lite"}
```

> Passo a passo completo, incluindo modo sem Docker e solução de problemas:
> [docs/MANUAL.md](docs/MANUAL.md).

### 3. Conexão Celular ↔ PC (LAN, apenas se usar backend)
- Celular e PC na **mesma Wi-Fi**
- No emulador: usa `10.0.2.2:3000` automaticamente
- No device físico: app detecta via mDNS ou você digita `192.168.x.x:3000`
- Android 14+: concede permissão "Acesso à rede local" quando solicitado

### 4. Wear OS (Galaxy Watch FE, opcional)
```bash
# No relógio: Settings → Developer options → ADB debugging ON
# No PC:
adb pair <watch-ip>:<port>
adb connect <watch-ip>:5555
# No Android Studio: Run 'wear' module
# O gate também gera dist/wear.apk junto com dist/treinos.apk
```

---

## 📦 CI/CD — APK automático

Toda vez que houver um push na `main`, o GitHub Actions:

1. Compila o APK com `clean` (`assembleDebug`).
2. Roda os testes unitários (`testDebugUnitTest`).
3. Roda o Android Lint (`lintDebug`).
4. Verifica a assinatura do APK.
5. Publica o arquivo na release **`latest`** do repositório.
6. Também guarda o APK como artifact do workflow (14 dias).

O job `Backend checks` roda Ruff, import do FastAPI e Pytest em paralelo; a
release só é publicada se os dois jobs passarem.

> 🤖 **Agentes de código:** leia [AGENTS.md](AGENTS.md). A regra é única:
> `./scripts/verify.sh` verde antes de qualquer commit/PR.

### Verificar localmente (mesmo gate do CI)

```bash
./scripts/verify.sh
```

O comando constrói a imagem Docker (`Dockerfile`), roda dentro dela o mesmo
script que o CI usa (`scripts/ci-android.sh`) e depois valida o backend
(`scripts/ci-backend.sh`). Ele usa `clean`, então build/cache antigo do host
não esconde erro de compilação. Saídas: `dist/treinos.apk`,
`dist/wear.apk`, `dist/dist.sha256`, relatórios de teste e lint em
`app/build/reports/` e `wear/build/reports/`.

Atalhos:

```bash
SKIP_BACKEND=1 ./scripts/verify.sh   # só Android
./scripts/ci-backend.sh              # só backend
```

**Download direto (sempre a última versão):**

```
https://github.com/T3lo5/gym-program/releases/latest/download/treinos.apk
https://github.com/T3lo5/gym-program/releases/latest/download/wear.apk
```

Os checksums ficam em `treinos.apk.sha256` e `wear.apk.sha256`, na mesma release.

### Disparar manualmente

Na aba **Actions** do GitHub, abra o workflow **Android APK** e clique em
**Run workflow**. O APK será publicado na release `latest` ao final.

### Pull requests

PRs compilam o APK para validar o código, mas **não** publicam release.
O APK fica disponível como artifact da execução.

### Assinatura e atualização

A assinatura vem da keystore versionada `app/debug.keystore` (a mesma no celular
e no relógio, no CI e no build local), então uma versão nova instala por cima da
anterior sem desinstalar e sem perder os dados. O gate reprova o build se o
certificado dos APKs não for o esperado.

A numeração é única para o CI e o build local (`scripts/version.sh`): o
`versionCode` é o tempo (minutos desde 2020-01-01) e o `versionName` vem de
`version.properties`. Assim o updater in-app e o Obtainium enxergam a versão
nova e o `adb install -r` nunca é recusado por downgrade.

Para builds assinados com chave própria, configure os secrets
`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`
e `RELEASE_KEY_PASSWORD` e troque o workflow para usar `assembleRelease`.

---

## 🏗️ Arquitetura

> O código ativo está em `app/src/main/java/com/treinos/app/`, `wear/` e
> `protocol/`. Os diretórios `shared/` e `app/src/main/java/com/treinos/shared/`
> são **legados** e não entram no build (ver `LEGACY.md` em cada um).

### App Android (`app`)
- **Room:** `WorkoutPlanEntity`, `WorkoutDayEntity`, `WorkoutPlanExerciseEntity`,
  `WorkoutSessionEntity`, `SessionExerciseEntity`, `SetLogEntity` em
  `data/local/Entities.kt`
- **DAO:** `WorkoutDao` com Flows reativos + `suspend functions`
- **Repositório:** `WorkoutRepository` (fonte única de dados)
- **Rede:** OkHttp + kotlinx.serialization (`BackendClient`, `BackendDtos`)
- **Preferências:** `AppPreferences` (deviceId, URL do backend, último sync)
- **Estado/UI:** `AppViewModel` + Compose; navegação por `enum Screen`
- **Telas:** `HomeScreen`, `GenerateScreen`, `WorkoutScreen`, `HistoryScreen`,
  `SettingsScreen`

### Backend (`back`)
- **FastAPI** + Uvicorn em Docker
- **Endpoints principais:**
  - `GET /health` — health check + tamanho do catálogo
  - `GET /v1/catalog` — catálogo completo
  - `POST /v1/generate-workout` — gera treino validado (IA + fallback local)
  - `GET /v1/sync/download` — restaura snapshot por `deviceId`
  - `POST /v1/sync` — recebe o snapshot do app
  - `GET /v1/sync/status` e `GET /v1/sync/plans` — inspecionam o snapshot
- **Prompt Engineering:** catálogo resumido injetado no system prompt
- **Validação:** IDs de exercício conferidos contra o catálogo local
- **Testes:** `back/tests/` (Ruff + Pytest no gate)

---

## 📊 Banco de Exercícios (free-exercise-db)

- **Fonte:** https://github.com/yuhonas/free-exercise-db (Unlicense)
- **876 exercícios** com: id, nome, força, nível, mecânica, equipamento, músculos primários/secundários, instruções, categoria, imagens
- **Onde vive:** `back/app/exercise_catalog.json`; o backend usa o catálogo para gerar e validar planos
- **No app:** o catálogo é baixado de `GET /v1/catalog` sob demanda e cacheado localmente (H1-3); não é mais embutido no APK
- **Imagens:** servidas via `https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/<id>/0.jpg` e cacheadas por 7 dias

---

## 🤖 Geração de Treino via IA

**Fluxo:**
1. Usuário clica "Gerar com IA" no editor
2. App envia contexto: objetivo, dias/semana, equipamentos, músculos-alvo, nível, limitações
3. Backend monta prompt com catálogo resumido → chama SenseNova (`sensenova-6.8-flash-lite`)
4. IA retorna `WorkoutPlanDTO` (JSON schema estrito)
5. Backend valida IDs contra catálogo → retorna pro app
6. App abre editor pré-preenchido para revisão → salva no Room

**Configuração SenseNova:**
```env
SENSENOVA_API_KEY=sk-xxx
SENSENOVA_BASE_URL=https://token.sensenova.ai/v1
MODEL_ID=sensenova-6.8-flash-lite
```
> Dica: Use `"reasoning": {"effort": "none"}` no request para JSON mode (doc oficial recomenda desligar reasoning para JSON estruturado).

---

## 🔌 Backend sob demanda (opcional)

O app **não precisa** de backend para treinar, registrar, consultar histórico,
medidas, gráficos ou gamificação. O backend entra só para IA/sync e pode ficar
desligado. Se você quiser exposição fora de casa, use uma instância privada
ligada só durante o uso:

| Opção | Custo | Ideal para |
|---|---|---|
| **PC local (Docker)** | R$ 0 | Uso normal na LAN; caminho recomendado |
| **Instância privada + túnel HTTPS** | Variável | Quem opta por ligar o backend só quando precisa |
| **GitHub Codespaces / Oracle Free** | Grátis/tier livre | Apenas se você já tiver o ambiente e quiser usá-lo sob demanda |

> H3-4 (backend na nuvem) está **fora do roadmap**: hospedagem não é o eixo do
> produto. Detalhes, token e wake/sleep em
> [docs/DEPLOY-ON-DEMAND.md](docs/DEPLOY-ON-DEMAND.md). Nenhum dado local é
> enviado para a nuvem sem uma ação explícita.

---

## 🗺️ Roadmap

O [ROADMAP.md](ROADMAP.md) é a fonte de verdade do produto; cada item tem uma
spec em [docs/specs/](docs/specs/) definindo como ele deve ser feito.

| Horizonte | Foco |
|---|---|
| Concluído | H1-1..H1-7, H2-1..H2-7, H3-1..H3-59, H4-1..H4-18, H5-1..H5-6, H6-1..H6-8 — detalhes e evidência em `ROADMAP.md` §4.1 |
| Fora do roadmap | H3-4 (backend na nuvem) — decisão do dono em 2026-11-29: o app não depende de hospedagem |
| Won't now | H3-9 (backup automático) e complicações/watchface no relógio — só com spec aprovada |

O backend é opcional: para preparar uma instância privada sob demanda, consulte
[docs/DEPLOY-ON-DEMAND.md](docs/DEPLOY-ON-DEMAND.md).

> `docs/SPRINT-PLAN.md` é histórico e **não** deve ser usado para decidir o
> próximo passo.

---

## 🛠️ Desenvolvimento

```bash
# Backend local
docker compose up -d --build
docker logs -f treinos-backend

# Build dos módulos ativos
./gradlew :app:assembleDebug
./gradlew :wear:assembleDebug

# Gate completo (build + testes + lint + assinatura + backend)
./scripts/verify.sh

# ADB reverse (dev no emulador)
adb reverse tcp:3000 tcp:3000
```

> O catálogo fica versionado em `back/app/exercise_catalog.json`; o app baixa
> via `GET /v1/catalog` e mantém cache local. Não há mais catálogo Kotlin
> embutido no APK.

---

## 📄 Licença

- **Código do app e backend:** Apache License 2.0 — veja `LICENSE`. Código aberto e permanece aberto; contribuições e derivados também sob Apache 2.0.
- **Catálogo de exercícios:** Unlicense (domínio público) — https://github.com/yuhonas/free-exercise-db
- **SenseNova API:** Termos da plataforma (https://platform.sensenova.ai)

---

## 🤝 Contribuição

Projeto pessoal — PRs bem-vindos para melhorias de UX, correções de bugs, ou novos exercícios PT-BR no catálogo.

---

**Desenvolvido para uso pessoal — custo R$ 0/mês 💪**
