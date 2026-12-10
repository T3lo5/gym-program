# H9-1 — Log manual de corrida e natação

> Contrato de implementação. Se algo não está aqui, não está no escopo.

## Status

| Campo | Valor |
|---|---|
| Item do roadmap | `H9-1` |
| MoSCoW | `S` |
| Spec aprovada em | `2026-05-13` |
| Implementação | `pendente` |

## Objetivo

Permitir registrar uma corrida ou natação avulsa direto no aparelho, sem sessão planejada e sem backend, com os campos que importam para histórico e progresso.

## Fora de escopo

- GPS em tempo real / rastreamento de rota ao vivo (é H4-17/H4-21 já no roadmap de campo).
- Import de arquivo Strava/GPX/TCX (H9-2).
- Builder de plano de corrida (H9-3).
- Sincronização cloud/Strava OAuth.
- Métricas avançadas (cadência, potência, zonas automáticas por FC).

## Arquivos e símbolos que devem mudar

| Arquivo | Mudança |
|---|---|
| `app/src/main/java/com/treinos/app/data/local/SessionEntity.kt` | confirmar/usar campos existentes para cardio avulso (duration, distanceMeters, modality, notes, source); sem migration se já coberto pela v10. |
| `app/src/main/java/com/treinos/app/data/WorkoutRepository.kt` | novo método `logManualCardioSession(...)` que cria `SessionEntity` concluída (`endedAt != null`) com `modality` `running`/`swimming`, `source=manual_cardio`. Novo `updateManualCardioSession(...)` para edição retroativa. |
| `app/src/main/java/com/treinos/app/ui/AppViewModel.kt` | estado/form do log manual (modalidade, data/hora início, duração, distância, RPE, notas); actions `saveManualCardioLog`, `updateManualCardioLog`, `deleteManualCardioLog`. |
| `app/src/main/java/com/treinos/app/ui/screens/HistoryScreen.kt` | entrada “+ Registro” / “Registrar corrida/natação” abrindo sheet de log manual; item de histórico cardio abre edição. |
| `app/src/main/java/com/treinos/app/ui/components/ManualCardioLogSheet.kt` | novo sheet reutilizável (criar/editar) com validação inline. |
| `app/src/main/res/values/strings.xml` | strings PT-BR do fluxo. |
| `app/src/main/res/values-en/strings.xml` | strings EN. |
| `app/src/test/java/com/treinos/app/data/ManualCardioLogTest.kt` | testes de persistência/edição/validação no repositório (Room in-memory). |
| `app/src/test/java/com/treinos/app/ui/ManualCardioLogViewModelTest.kt` | testes de estado/validação do formulário. |

## Modelo de dados / contrato

Sem migration de schema. Reuso de `SessionEntity`:

```text
SessionEntity (cardio manual)
  id = UUID
  planId = null
  modality = "running" | "swimming"
  source = "manual_cardio"
  startedAt = epoch millis informado
  endedAt = startedAt + durationSeconds*1000
  durationSeconds = > 0
  distanceMeters = Int? (>= 0; null permitido)
  notes = String? (livre, opcional)
  rpe = Int? (1..10, opcional)
  deviceId = device atual
  syncState = pending_sync/local
```

Nenhum `ExerciseEntity`/set é criado. O histórico já renderiza sessão por modalidade; cardio sem exercícios continua válido.

## Regras e casos de borda

- Modalidade obrigatória: `running` ou `swimming`. Qualquer outro valor rejeitado.
- Duração obrigatória, > 0. Aceitar entrada `mm:ss` ou `hh:mm:ss` e minutos inteiros; normalizar para segundos.
- Distância opcional. Unidade de entrada km (corrida) ou m (natação) na UI; persistir sempre em metros inteiros. Zero é válido; negativo rejeitado.
- RPE opcional, inteiro 1..10; fora da faixa rejeitado.
- Data/hora obrigatória, não pode ser no futuro além de 5 min de tolerância de relógio.
- Edição retroativa altera apenas campos do log (data, duração, distância, RPE, notas, modalidade) e marca `updatedAt`/`dirty`.
- Deletar usa o fluxo existente de delete de sessão (marca deleted/soft-delete conforme padrão atual do repo).
- Salvar é atômico: ou grava sessão completa ou falha sem efeito.
- Campos vazios opcionais ficam `null` (nunca string vazia/"0" fake).

## Critérios de aceite

1. **Dado** histórico aberto, **quando** usuário toca “Registrar corrida”, preenche 30 min e 5 km e salva, **então** aparece uma sessão `running` concluída com 30:00 e 5,0 km.
2. **Dado** formulário de natação, **quando** usuário informa 1500 m e 00:40:00, **então** salva `distanceMeters=1500`, `durationSeconds=2400`.
3. **Dado** duração vazia ou zero, **quando** salvar, **então** mostra erro inline e não persiste.
4. **Dado** um log manual salvo, **quando** usuário edita distância e notas, **então** o histórico reflete os novos valores e `updatedAt` muda.
5. **Dado** um log manual salvo, **quando** usuário exclui, **então** o item some do histórico como qualquer sessão deletada.
6. **Dado** falha de validação, **quando** salvar, **então** nenhum registro parcial é criado.

## Testes a criar

| Arquivo | Testes |
|---|---|
| `app/src/test/java/com/treinos/app/data/ManualCardioLogTest.kt` | `saves_running_manual_session`, `saves_swimming_meters`, `rejects_invalid_duration_or_rpe`, `edits_manual_session`, `delete_marks_session_deleted` |
| `app/src/test/java/com/treinos/app/ui/ManualCardioLogViewModelTest.kt` | `form_defaults`, `duration_parse_accepts_mmss_and_hhmmss`, `future_date_rejected`, `save_calls_repository_with_normalized_meters` |

## Verificação manual

1. Abrir Histórico > Registrar corrida > preencher 5 km / 25:00 / RPE 6 > salvar. Confirmar card no histórico.
2. Abrir o item > editar para 6 km > salvar. Confirmar atualização.
3. Registrar natação 1500 m / 40:00. Confirmar unidade/metragem correta.
4. Tentar salvar sem duração. Confirmar bloqueio inline.
5. Excluir um log. Confirmar remoção.

## Comando de verificação

```bash
./scripts/verify.sh
```

## Riscos e rollback

- Risco: confundir `source=manual_cardio` com sessões de plano e quebrar métricas. Mitigar filtrando por `modality`/campos existentes como hoje.
- Rollback: feature isolada; remover sheet/entry point não afeta sessões existentes. Dados já salvos permanecem como sessões normais.
