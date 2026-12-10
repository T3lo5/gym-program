# H9-4 — Builder de plano de mobilidade no aparelho

> Contrato de implementação. Se algo não está aqui, não está no escopo.

## Status

| Campo | Valor |
|---|---|
| Item do roadmap | `H9-4` |
| MoSCoW | `S` |
| Spec aprovada em | `2026-05-13` |
| Implementação | `pendente` |

## Objetivo

Criar e editar planos de mobilidade localmente, com itens de tempo (ou repetições) por exercício, reaproveitando o catálogo/movimentos existentes.

## Fora de escopo

- Geração por IA.
- Vídeos/guias novos de exercício (usa o que já existe).
- Programação semanal automática.

## Arquivos e símbolos que devem mudar

| Arquivo | Mudança |
|---|---|
| `app/src/main/java/com/treinos/app/data/local/MobilityPlanEntity.kt` / `MobilityPlanItemEntity.kt` | confirmar suporte a itens manuais; migration só se faltar campo. |
| `app/src/main/java/com/treinos/app/data/WorkoutRepository.kt` | `createMobilityPlan`, `updateMobilityPlan`, `deleteMobilityPlan`. |
| `app/src/main/java/com/treinos/app/ui/AppViewModel.kt` | estado builder (nome, itens). |
| `app/src/main/java/com/treinos/app/ui/screens/MobilityScreen.kt` | novo/editar plano. |
| `app/src/main/java/com/treinos/app/ui/components/MobilityPlanBuilderSheet.kt` | builder UI. |
| `app/src/main/res/values/strings.xml` + `values-en/strings.xml` | strings. |
| `app/src/test/java/com/treinos/app/data/MobilityPlanBuilderTest.kt` | CRUD local. |

## Modelo de dados / contrato

```text
MobilityPlan
  id UUID
  name String
  active bool
  source = "local_builder"

MobilityPlanItem (ordenado)
  order Int
  name String (exercício/movimento, obrigatório)
  durationSeconds Int? (>=5 quando usado)
  reps Int? (>=1 quando usado)
  side = BOTH | LEFT | RIGHT (default BOTH)
  notes String?
```

Cada item precisa de duração OU reps.

## Regras e casos de borda

- Nome do plano obrigatório.
- >= 1 item.
- Item sem nome ou sem duração/reps => erro.
- Duração 5..3600s; reps 1..200.
- Reordenar/duplicar/remover item.
- Excluir plano não apaga sessões históricas.
- Offline, dirty para sync.

## Critérios de aceite

1. **Dado** tela de mobilidade, **quando** criar plano com 3 itens (60s cada), **então** plano salva e inicia.
2. **Dado** plano existente, **quando** editar itens, **então** persiste.
3. **Dado** item inválido, **quando** salvar, **então** erro inline.

## Testes a criar

| Arquivo | Testes |
|---|---|
| `app/src/test/java/com/treinos/app/data/MobilityPlanBuilderTest.kt` | `create_plan`, `update_plan`, `rejects_invalid_item`, `delete_keeps_sessions` |
| `app/src/test/java/com/treinos/app/ui/MobilityPlanBuilderViewModelTest.kt` | `form_state_and_validation` |

## Verificação manual

1. Mobilidade > Novo plano > adicionar itens > salvar.
2. Iniciar sessão pelo plano.
3. Editar e reabrir.

## Comando de verificação

```bash
./scripts/verify.sh
```

## Riscos e rollback

- Risco: modelo atual de mobilidade ter shape diferente. Adaptar ao schema real, migration só aditiva.
- Rollback: esconder builder.
