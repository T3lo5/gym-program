# H8-1 — Widget "Próximo treino"

## Status

| Campo | Valor |
|---|---|
| Item do roadmap | `H8-1` (Horizon 8; pedido do dono em 2026-12-05) |
| MoSCoW | `S` |
| Versão alvo | `1.26.0` |
| Spec aprovada em | `2026-12-06` |
| Implementação | `done` (gate verde, widget 2x1 + refresh + deep links) |
| Depende de | H2-2 (plano ativo / próximo treino), H1-1 (treino rápido) |

## Objetivo

Um widget na home do Android mostra o próximo treino do plano ativo e permite
abrir o app direto na tela de treino (ou iniciar treino rápido quando não há
plano). Reduz atrito de "abrir app → achar treino → começar".

## Escopo

- Widget de app (AppWidgetProvider / Glance) em 2 tamanhos:
  - **Pequeno (2x1)**: nome do próximo treino + botão "Iniciar".
  - **Médio (4x2)**: nome do treino, dia da semana/meta, resumo (nº exercícios /
    duração estimada) e botão "Iniciar".
- Dados exibidos:
  - plano ativo + próximo dia sugerido (mesma regra de `nextSuggestedDay` do
    app);
  - fallback sem plano ativo: "Treino rápido" + ação de iniciar treino rápido.
- Toque no widget abre deep link interno:
  - `treinos://workout/start?dayId=<id>` quando há dia sugerido;
  - `treinos://workout/quick` quando fallback.
- Atualização do widget:
  - ao iniciar/concluir/editar sessão;
  - ao ativar/trocar plano;
  - atualização periódica conservadora (WorkManager, ~30-60 min) só para manter
    consistência; sem wakeup agressivo.
- Estado vazio: "Nenhum plano ativo" + CTA abre app.
- Texto/labels em i18n (pt/en/es).

## Fora de escopo (nesta entrega)

- Ações interativas complexas no widget (marcar série, timer). Toque só abre app.
- Widget de histórico/progressão/PR.
- Customização de tema do widget além de seguir Material/dynamic color quando
  disponível.
- iOS/widget de terceiros.

## Contratos / implementação

- **UI**: Jetpack Glance (preferido) ou AppWidgetProvider XML; escolher um e
  manter consistência com minSdk/stack do projeto.
- **Dados**: leitura via repository/Room em background (`goAsync`/WorkManager
  helper do Glance). Não bloquear UI thread.
- **Deep link**: intent filter em `MainActivity`/`TreinosApp` roteando para o
  fluxo existente de iniciar treino; reutiliza lógica atual (não duplica regra
  de "próximo treino").
- **Refresh**: helper `WorkoutWidgetUpdater.update(context)` chamado por
  `AppViewModel`/repository nos pontos de mutação relevantes.
- **Permissões**: nenhuma nova permissão.

## Critérios de aceite

1. Com plano ativo, widget pequeno mostra nome do próximo treino e "Iniciar".
2. Com plano ativo, widget médio mostra nome + resumo (exercícios/duração).
3. Toque abre o app no fluxo correto do dia sugerido.
4. Sem plano ativo, widget mostra fallback "Treino rápido" e abre treino rápido.
5. Após concluir treino/trocar plano, widget atualiza sem reinstalar.
6. Sem crash quando banco vazio / app recém-instalado.
7. Strings pt/en/es; TalkBack lê conteúdo do widget.
8. `./scripts/verify.sh` verde.

## Riscos e rollback

- **Risco de stale widget**: mitigado por update em pontos de mutação + refresh
  periódico conservador.
- **Risco de deep link quebrar navegação**: cobrir com teste de roteamento.
- Rollback: remover provider/receiver e chamadas de update; nenhum schema/migration.
