# H9-2 — Import local de corrida/natação (GPX/TCX)

> Contrato de implementação. Se algo não está aqui, não está no escopo.

## Status

| Campo | Valor |
|---|---|
| Item do roadmap | `H9-2` |
| MoSCoW | `S` |
| Spec aprovada em | `2026-05-13` |
| Implementação | `pendente` |

## Objetivo

Importar atividades exportadas do Strava/outros apps (GPX ou TCX) para o histórico local, sem OAuth e sem backend, preservando distância, duração, tempo de início e pontos de rota quando existirem.

## Fora de escopo

- OAuth/login Strava, sync automático, webhooks.
- FIT binário (pode virar H9-2b; aqui só XML GPX/TCX).
- Natação em piscina com sets/voltas detalhados (além do resumo da atividade).
- Mapa interativo rico (só preview/contagem de pontos; mapa completo fica para corte futuro).
- Merge inteligente com sessão GPS já gravada no app (dedupe por assinatura simples).

## Arquivos e símbolos que devem mudar

| Arquivo | Mudança |
|---|---|
| `app/src/main/java/com/treinos/app/data/import/CardioFileParser.kt` | novo parser puro (sem Android) para GPX 1.1 e TCX (TrainingCenterDatabase); retorna `CardioImportPreview`. |
| `app/src/main/java/com/treinos/app/data/import/CardioImportDtos.kt` | DTOs: `CardioImportPreview`, `CardioImportActivity`, `CardioTrackPoint`, `CardioImportResult`. |
| `app/src/main/java/com/treinos/app/data/WorkoutRepository.kt` | `previewCardioImport(uri/bytes, name)`, `importCardioActivities(plan, deviceId)` com dedupe por assinatura. |
| `app/src/main/java/com/treinos/app/data/local/SessionEntity.kt` | reuso; opcional `externalImportRef` via `importRef`-like string em `notes` NÃO; preferir novo campo não cabe sem migration -> usar `source="import_gpx"/"import_tcx"` + `importSignature` armazenado em `notes` meta só se necessário. Melhor: adicionar coluna `importRef` já existe? (CSV usou). Reusar `importRef` se presente; senão migration pequena vNext. |
| `app/src/main/java/com/treinos/app/data/local/AppDatabase.kt` + migration | migration somente se `importRef` não existir em sessions; adicionar coluna TEXT nullable + índice único parcial. (confirmar no código antes de implementar; spec assume migration segura). |
| `app/src/main/java/com/treinos/app/ui/AppViewModel.kt` | estado de preview/import (arquivo selecionado, atividades detectadas, erros, resultado). |
| `app/src/main/java/com/treinos/app/ui/screens/HistoryScreen.kt` ou `SettingsScreen.kt` | entrada “Importar GPX/TCX” (SAF/OpenDocument). |
| `app/src/main/java/com/treinos/app/ui/components/CardioImportSheet.kt` | sheet de preview (lista atividades, modalidade detectada, distância, duração) + confirmar. |
| `app/src/main/res/values/strings.xml` + `values-en/strings.xml` | strings. |
| `app/src/test/java/com/treinos/app/data/import/CardioFileParserTest.kt` | fixtures GPX/TCX reais mínimos. |
| `app/src/test/java/com/treinos/app/data/import/CardioImportRepositoryTest.kt` | import cria sessões, dedupe por assinatura. |

## Modelo de dados / contrato

```text
CardioImportActivity
  modality: running|swimming|other (other => running por default, editável no preview)
  startedAt: Instant
  durationSeconds: Long
  distanceMeters: Int?
  points: List<CardioTrackPoint(lat, lon, time?, elevation?, hr?)> (pode ser vazia)
  sourceName: String (nome do arquivo)
  externalId: String? (id do TCX/GPX quando houver)
  signature: String = sha256(normalized startedAt|duration|distance|externalId|sourceName)

SessionEntity persistida
  modality = running/swimming
  source = "import_gpx" | "import_tcx"
  importRef = "cardio:<signature>" (dedupe)
  startedAt/endedAt/durationSeconds/distanceMeters preenchidos
  notes = "Importado de <arquivo>" (curto) + opcional "pontos=<n>"
```

Pontos de rota: armazenar como JSON compacto em `session_route_points` SOMENTE se a tabela já existir; se não existir, v1 guarda resumo (distância/duração/início) e conta pontos no preview, sem migration de rota nova nesta spec (registrar limitação). (Preferência: v1 sem rota persistida, só resumo.)

## Regras e casos de borda

- Aceitar extensões/conteúdo `.gpx` e `.tcx`; rejeitar binário/ilegível com erro claro.
- Parser puro, sem dependência Android; usa XML parser stdlib.
- Múltiplas atividades num arquivo (TCX pode ter várias) => listar todas no preview.
- Distância: GPX usa soma haversine dos trackpoints quando `<trkpt>` não traz distância; TCX usa `DistanceMeters`/Lap quando presente.
- Duração: TCX `TotalTimeSeconds`/Lap; GPX por delta de timestamps; se sem timestamps, exigir distância e marcar duração desconhecida? Não: v1 exige duração ou timestamps deriváveis; caso contrário item fica inválido no preview.
- Dedupe: mesma assinatura => pular e reportar “já importado”.
- Import atômico por lote: inserir sessões novas em transação; falha não duplica.
- Fuso/tempo: timestamps ISO-8601 com offset/Z preservados; sem offset, tratar como UTC e avisar no preview.
- Arquivo vazio/sem atividades => erro “nenhuma atividade encontrada”.
- Limite defensivo: 200 atividades / 50k pontos por arquivo (acima disso recusa com mensagem).

## Critérios de aceite

1. **Dado** um GPX de corrida com timestamps e pontos, **quando** importar, **então** cria sessão `running` com duração e distância corretas.
2. **Dado** um TCX de natação com `DistanceMeters` e `TotalTimeSeconds`, **quando** importar, **então** cria sessão `swimming` com valores corretos.
3. **Dado** arquivo já importado, **quando** importar de novo, **então** nenhum duplicado é criado e o resultado informa “0 novas, 1 já importada”.
4. **Dado** arquivo inválido, **quando** abrir, **então** erro claro e nada salvo.
5. **Dado** arquivo com 2 atividades, **quando** confirmar, **então** ambas aparecem no histórico.

## Testes a criar

| Arquivo | Testes |
|---|---|
| `app/src/test/java/com/treinos/app/data/import/CardioFileParserTest.kt` | `parse_gpx_running_distance_and_duration`, `parse_tcx_swim_laps`, `rejects_invalid_xml`, `handles_multiple_activities`, `handles_missing_timestamps_with_distance` (caso definido) |
| `app/src/test/java/com/treinos/app/data/import/CardioImportRepositoryTest.kt` | `imports_creates_sessions`, `dedupe_by_signature`, `atomic_on_failure` |

## Verificação manual

1. Exportar uma corrida do Strava em GPX.
2. Ajustes/Histórico > Importar GPX/TCX > selecionar arquivo.
3. Conferir preview (data, duração, distância).
4. Confirmar import e ver sessão no histórico.
5. Reimportar o mesmo arquivo: confirmar “já importada”.

## Comando de verificação

```bash
./scripts/verify.sh
```

## Riscos e rollback

- Risco: parsing XML de arquivos reais Strava variar (extensões GPX). Mitigar com parser tolerante a namespaces e campos faltantes.
- Risco: migration de `importRef` se coluna não existir. Fazer migration Room aditiva, default null.
- Rollback: desligar entry point; sessões importadas são sessões normais e podem ser excluídas.
