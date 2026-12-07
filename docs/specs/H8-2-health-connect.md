# H8-2 — Health Connect (leitura/escrita de treinos)

## Status

| Campo | Valor |
|---|---|
| Item do roadmap | `H8-2` (Horizon 8; pedido do dono em 2026-12-05) |
| MoSCoW | `S` |
| Versão alvo | `1.27.0` |
| Spec aprovada em | `pendente` |
| Implementação | `não iniciada` |
| Depende de | H3-5 (histórico/sessões), H5-2 (cardio/GPS opcional) |

## Objetivo

Integrar com Health Connect para: (1) exportar sessões de treino concluídas do
app para o Health Connect; (2) opcionalmente importar métricas relevantes (peso
corporal, frequência cardíaca de sessões externas) quando o usuário permitir.
Isso reduz duplicação manual e melhora histórico.

## Escopo (MVP seguro)

### Escrita (prioridade)
- Ao concluir uma sessão de força/cardio no app, oferecer sync para Health
  Connect (opt-in por toggle em Ajustes).
- Mapear sessão para `ExerciseSessionRecord`:
  - início/fim (`startedAt`/`endedAt`);
  - tipo: strength training / running / cycling / walking conforme tipo da
    sessão;
  - título/metadados em `metadata`;
  - calorias/distância quando disponíveis (cardio GPS).
- Idempotência: armazenar `healthConnectRecordId` por sessão local; re-sync
  atualiza (upsert) em vez de duplicar.

### Leitura (escopo mínimo)
- Ler `WeightRecord` recente para sugerir/preencher peso corporal no perfil
  (somente com permissão; ação explícita "Importar peso").
- Não importar treinos externos automaticamente no MVP (evita duplicatas/confusão).

### Permissões / UX
- Tela de Ajustes: seção "Health Connect" com:
  - status (disponível/indisponível/não instalado);
  - toggle "Sincronizar treinos concluídos";
  - botão "Conectar permissões" (Health Connect permission flow);
  - botão "Sincronizar agora" (sessões pendentes).
- Sem permissão = feature silenciosamente desativada, sem crash.
- Se Health Connect não instalado, mostrar CTA para instalar/abrir Play Store.

## Fora de escopo (nesta entrega)

- Import automático de treinos de terceiros para dentro do histórico local.
- Sincronização bidirecional completa/merge complexo.
- Sono, nutrição, passos, VO2max.
- Background sync agressivo; sync acontece no fechamento de sessão + manual.

## Contratos / implementação

- **Dependência**: `androidx.health.connect:connect-client` (versão estável
  compatível com compileSdk do projeto).
- **Permissões no manifest**: declarar `READ/WRITE_EXERCISE`, `READ_WEIGHT`
  conforme uso real; `rationale`/privacy policy conforme exigência da Play.
- **Camada**: `data/health/HealthConnectManager` isolado (sem espalhar SDK na UI).
- **Persistência**: coluna/field `healthConnectRecordId` na sessão (migration
  Room) + flag em `AppPreferences` (`healthConnectSyncEnabled`).
- **Mapeamento de tipos**: tabela explícita (força->STRENGTH_TRAINING,
  corrida->RUNNING, bike->CYCLING, caminhada->WALKING, outro->OTHER_WORKOUT).
- **Erros**: falha de sync não bloqueia conclusão do treino; registrar status e
  permitir retry manual.

## Critérios de aceite

1. Com toggle ligado e permissão concedida, concluir treino cria record no Health
   Connect.
2. Re-sincronizar a mesma sessão não duplica record.
3. Sem Health Connect instalado, app mostra estado indisponível sem crash.
4. Negar permissão mantém app funcional; toggle reflete estado real.
5. "Sincronizar agora" processa sessões concluídas sem `healthConnectRecordId`.
6. `./scripts/verify.sh` verde; testes de mapeamento/idempotência.

## Riscos e rollback

- **Risco de duplicata**: mitigado por `healthConnectRecordId` local.
- **Risco de política Play/privacidade**: exigir declaração de permissões e
  texto de privacidade antes de publicar.
- **Risco de device sem HC**: feature flag + checagem de disponibilidade.
- Rollback: desligar toggle/feature; migration aditiva pode permanecer inerte.
