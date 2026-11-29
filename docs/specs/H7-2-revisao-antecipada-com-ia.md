# H7-2 — Revisão antecipada com IA sobre o plano já validado

## Status

| Campo | Valor |
|---|---|
| Item do roadmap | `H7-2` |
| MoSCoW | `M` |
| Spec aprovada em | `2026-11-29` |
| Implementação | `concluída` |
| Depende de | H6-6 (gatilho e histórico), H3-42 (pesos de uso) |

## Objetivo

Quando você pede revisão antes do prazo, a proposta nasce do **seu plano atual
e do que você já concluiu**, com um ajuste concreto e verificável — não com
"sem mudanças" e não com um plano novo do zero.

## Diagnóstico que originou a spec

O endpoint `/v1/review-plan` chamava apenas `review_plan()`, um conjunto de
regras determinísticas. Com adesão ≥ 60%, RPE médio ≤ 8,5, sem dor e sem pesos
de uso, ele devolvia `changes: []` — o app mostrava "Sem mudanças propostas" e
a request terminava em milissegundos. A IA da H7-1 nunca era chamada na revisão,
ao contrário do que a H6-6 descrevia.

Além disso, o `docker-compose.yml` faz bind mount de `./back/app`, mas um
container em execução não recarrega código automaticamente: sem `docker compose
restart`, o container continua servindo o motor antigo.

## Fora de escopo

- Trocar `nextReviewAt` fora do aceite (H6-6 regra 3 continua).
- Gerar plano novo, adicionar/remover exercícios ou reordenar dias.
- Mudar `targetWeightKg`, `notes`, `exerciseId`, nome ou ordem do exercício.
- Enviar `deviceId`, token, prompt de geração ou qualquer dado local que não
  esteja no plano/histórico da própria revisão.
- Hospedagem remota: o backend segue local/LAN ou instância privada sob demanda.
- Background/job de revisão: a chamada é síncrona, com orçamento de 45 s e
  fallback determinístico; o `readTimeout` do app é 90 s.

## Arquivos e símbolos que devem mudar

| Arquivo | Mudança |
|---|---|
| `back/app/plan_builder.py` | `apply_review_adjustments`, `REVIEW_ADJUSTABLE_FIELDS`, `_review_apply_field`; regra de progressão em `review_plan` |
| `back/app/main.py` | `REVIEW_ENGINE_VERSION=2`, `REVIEW_AI_SYSTEM_PROMPT`, `build_review_ai_payload`, `_review_with_ai`, endpoint `/v1/review-plan` com IA + fallback, `language` no request, `reviewEngine` no `/health` |
| `back/tests/test_review_plan.py` | 12 testes: regras base, whitelist, endpoint com IA, fallback, payload sem `deviceId`, health |
| `app/src/main/java/com/treinos/app/data/remote/BackendDtos.kt` | `ReviewPlanRequest.language`, `HealthResponse.reviewEngine` |
| `app/src/main/java/com/treinos/app/ui/AppViewModel.kt` | envia `preferences.language`; mostra origem (`IA`/`local`) na proposta |
| `app/src/main/res/values/strings.xml`, `values-en/strings.xml` | `msg_review_proposed_source` com paridade PT/EN |
| `back/.env.example` | `REVIEW_AI_TIMEOUT_SECONDS` |
| `version.properties` | `versionName=1.18.0` |

## Modelo de dados / contrato

`POST /v1/review-plan` — campo **aditivo e opcional**:

```json
{
  "deviceId": "d1",
  "plan": { "...": "WorkoutPlanDTO existente" },
  "history": { "weeks": 1, "adherence": 1.0, "sessions": ["..."] },
  "exerciseWeights": { "bench_press": 5 },
  "language": "pt"
}
```

Resposta inalterada: `{ "workout": WorkoutPlanDTO, "changes": string[],
"source": "ai" | "local" }`. App antigo não envia `language`; backend antigo
ignora o campo.

Prompt da IA (somente quando há `SENSENOVA_API_KEY` **e** histórico com
sessões):

```json
{
  "adjustments": [
    { "exerciseId": "bench_press", "dayOrder": 0, "sets": 5 }
  ]
}
```

Whitelist aplicada no backend: `sets` (1–20), `targetReps` (≤40 chars),
`targetRpe` (5–10), `restSeconds` (0–300), `targetDurationSeconds` (60–7200,
só mobilidade), `targetDistanceMeters` (100–100000, só corrida). Qualquer
outro campo, ID desconhecido ou valor fora de range é **ignorado**.

`/health` passa a incluir `"reviewEngine": 2`. Backend antigo não tem o campo;
o app usa default `0`.

## Regras e casos de borda

- Ordem: regras determinísticas no `base` → IA ajusta sobre o `base` → texto
  final é gerado no backend a partir do diff real. Texto escrito pela IA nunca
  aparece na lista `changes`.
- Sem chave da IA, sem sessões ou com falha de rede/JSON/HTTP: `source=local`,
  plano e `changes` vêm das regras determinísticas.
- Progressão determinística: com ≥1 sessão concluída, adesão ≥ 60%, sem dor e
  RPE ausente ou < 8,0 ⇒ +1 série por exercício de força (teto 6).
- Deload (RPE > 8,5) e redução por adesão baixa (< 60%) continuam.
- Se a IA mexeu em séries, a linha determinística de volume é removida para não
  descrever um número que não é mais o final.
- Nenhum ajuste válido ⇒ `source=local`; nunca se devolve `changes` vazio
  quando há ao menos uma sessão concluída.
- Tempo: `REVIEW_AI_TIMEOUT_SECONDS` (default 45, mínimo 3) é o `read` do
  httpx; `connect=5`, `write=10`. App tem `readTimeout=90`.
- Privacidade: payload contém só plano e histórico da revisão. Sem `deviceId`,
  sem token, sem endereço, sem prompt de geração.

## Critérios de aceite

1. **Dado** um plano com 1 semana e sessões concluídas com RPE 7, **quando**
   você toca "Revisar agora", **então** a proposta traz +1 série por exercício
   com `source=local` se não houver chave de IA.
2. **Dado** `SENSENOVA_API_KEY` configurada, **quando** a IA devolve ajuste
   válido, **então** o plano proposto contém só aquele ajuste, os textos vêm
   do diff real e o diálogo mostra "Revisão com IA proposta: …".
3. **Dado** ajuste inválido (ID inexistente, campo fora da whitelist, valor
   fora de range), **quando** a resposta chega, **então** nada é aplicado e o
   fallback determinístico aparece com `source=local`.
4. **Dado** um texto malicioso no campo `changes` da IA, **quando** a proposta
   é montada, **então** ele não aparece no app — os textos são gerados no
   backend.
5. **Dado** um container Docker antigo, **quando** você consulta `/health`,
   **então** `reviewEngine` ausente (ou 0 no app) identifica a versão; após
   `docker compose restart treinos-backend`, o campo vira 2.

## Testes a criar

`back/tests/test_review_plan.py`: `test_exercise_weights_opcional_ordena_summary`,
`test_request_sem_weights_ignora`,
`test_historico_curto_com_sessao_concluida_propoe_progressao`,
`test_adesao_baixa_continua_reduzindo_volume`,
`test_apply_review_adjustments_sobre_plano_existente`,
`test_apply_review_adjustments_ignora_id_desconhecido_e_fora_de_range`,
`test_sem_chave_de_ia_responde_local_com_progressao`,
`test_ia_ajusta_serie_e_marca_source_ai`,
`test_ia_invalida_cai_no_fallback_deterministico`,
`test_payload_da_ia_nao_inclui_device_id`,
`test_idioma_opcional_e_retrocompativel`,
`test_health_expoe_versao_do_motor_de_revisao`.

## Verificação manual no Docker

```bash
docker compose restart treinos-backend
curl -s http://<host>:3000/health
# reviewEngine deve ser 2
```

Depois: Home → "Revisar agora" → conferir que o diálogo diz "Revisão com IA
proposta" (ou "local" quando não houver chave) e lista pelo menos uma mudança
real. Aceitar só se fizer sentido; descartar mantém o plano original.

## Comando de verificação

```bash
./scripts/verify.sh
```

## Riscos e rollback

- **IA propõe ajuste ruim**: todo ajuste passa pela whitelist e pelo aceite
  explícito. Descartar não altera o plano nem o prazo.
- **Container velho**: marcador `reviewEngine` no `/health` e restart
  documentado. Nenhuma migration de banco; o contrato só ganhou campos
  opcionais.
- Rollback: manter `SENSENOVA_API_KEY` vazia no `.env` já desliga a IA da
  revisão; as regras determinísticas continuam propondo progressão/deload.
