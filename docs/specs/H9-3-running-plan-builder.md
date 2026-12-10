# H9-3 — Builder de plano de corrida no aparelho

> Contrato de implementação. Se algo não está aqui, não está no escopo.

## Status

| Campo | Valor |
|---|---|
| Item do roadmap | `H9-3` |
| MoSCoW | `S` |
| Spec aprovada em | `2026-05-13` |
| Implementação | `pendente` |

## Objetivo

Criar e editar planos de corrida localmente (sem backend), com blocos simples de rodagem/intervalo, para iniciar pelo fluxo de treino já existente.

## Fora de escopo

- Gerador por IA/periodização automática.
- Paces/zona por limiar/VO2 (só campo alvo manual).
- Integração com GPS ao vivo além do que já existe.
- Builder de natação (corte separado).

## Arquivos e símbolos que devem mudar

| Arquivo | Mudança |
|---|---|
| `app/src/main/java/com/treinos/app/data/local/RunningPlanEntity.kt` | confirmar campos; sem migration se suportar blocos serializados/relacionados atuais. |
| `app/src/main/java/com/treinos/app/data/local/RunningBlockEntity.kt` (ou equivalente) | uso/ajuste para blocos manuais. |
| `app/src/main/java/com/treinos/app/data/WorkoutRepository.kt` | `createRunningPlan`, `updateRunningPlan`, `deleteRunningPlan` (local, dirty/pending_sync). |
| `app/src/main/java/com/treinos/app/ui/AppViewModel.kt` | estado do builder (nome, dia, blocos), validação, salvar/editar. |
| `app/src/main/java/com/treinos/app/ui/screens/RunningScreen.kt` | botão “Novo plano” / editar plano existente. |
| `app/src/main/java/com/treinos/app/ui/components/RunningPlanBuilderSheet.kt` | novo sheet de builder. |
| `app/src/main/res/values/strings.xml` + `values-en/strings.xml` | strings. |
| `app/src/test/java/com/treinos/app/data/RunningPlanBuilderTest.kt` | CRUD local e validação. |
| `app/src/test/java/com/treinos/app/ui/RunningPlanBuilderViewModelTest.kt` | estado do formulário. |

## Modelo de dados / contrato

```text
RunningPlan
  id UUID
  name String (obrigatório)
  dayOfWeek Int? (0-6, opcional)
  active bool
  source = "local_builder"

RunningBlock (ordenado)
  order Int
  type = WARMUP | EASY | INTERVAL | RECOVERY | COOLDOWN
  durationSeconds Int? (>= 0)
  distanceMeters Int? (>= 0)
  targetPaceText String? (livre, ex "5:30/km", opcional)
  repeatCount Int (default 1, >=1; só INTERVAL/RECOVERY faz sentido mas permitido)
  notes String?
```

Pelo menos duração OU distância por bloco (ou repeat+filhos conforme modelo existente; implementar conforme schema real, sem quebrar).

## Regras e casos de borda

- Nome obrigatório (trim, não vazio).
- Plano precisa de >= 1 bloco.
- Bloco precisa de meta mensurável: duração > 0 ou distância > 0.
- `repeatCount` 1..50.
- Reordenação preserva ordem contígua 0..n-1.
- Editar plano não destrói histórico de sessões já realizadas (sessões referenciam planId mas guardam snapshot próprio quando aplicável).
- Deletar plano com sessões: soft-delete/arquiva plano, sessões ficam.
- Salvar offline, marca dirty para sync futura (comportamento padrão do repo).

## Critérios de aceite

1. **Dado** tela de corrida, **quando** criar plano com aquecimento 10 min + 4x(400m intervalo/2 min recuperação) + desaquecimento 5 min, **então** plano aparece na lista e pode ser iniciado.
2. **Dado** plano salvo, **quando** editar nome e blocos, **então** mudanças persistem.
3. **Dado** bloco sem duração e sem distância, **quando** salvar, **então** erro inline.
4. **Dado** plano com sessão histórica, **quando** excluir plano, **então** histórico permanece.

## Testes a criar

| Arquivo | Testes |
|---|---|
| `app/src/test/java/com/treinos/app/data/RunningPlanBuilderTest.kt` | `create_plan_with_blocks`, `update_plan_reorders_blocks`, `rejects_empty_plan_or_empty_block`, `delete_plan_keeps_sessions` |
| `app/src/test/java/com/treinos/app/ui/RunningPlanBuilderViewModelTest.kt` | `add_remove_reorder_blocks`, `validation_messages` |

## Verificação manual

1. Corrida > Novo plano > montar blocos > salvar.
2. Iniciar o plano salvo e confirmar blocos no treino.
3. Editar o plano e confirmar persistência.
4. Tentar salvar bloco vazio.

## Comando de verificação

```bash
./scripts/verify.sh
```

## Riscos e rollback

- Risco: schema de running blocks atual não suportar `repeatCount`/tipo. Mitigar adaptando ao schema existente (sem migration grande) ou migration aditiva.
- Rollback: esconder builder; planos criados continuam dados locais.
