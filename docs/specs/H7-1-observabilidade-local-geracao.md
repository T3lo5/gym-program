# H7-1 — Observabilidade local da geração

## Status

| Campo | Valor |
|---|---|
| Item do roadmap | `H7-1` |
| MoSCoW | `S` |
| Spec aprovada em | `2026-11-29` |
| Implementação | `concluída` |

## Objetivo

Você consegue ver, no próprio aparelho, se a geração de planos está caindo no
fallback local e quanto tempo leva — sem rede, sem conta e sem enviar nada.

## Fora de escopo

- Telemetria, analytics, crash report, qualquer endpoint novo no backend.
- `deviceId`, prompt, parâmetros do formulário, resposta da IA ou motivo textual
  do fallback no agregado (o motivo individual continua em `lastFallbackReason`,
  local, da H3-21).
- Alertas, notificações, meta de taxa ou decisão automática de trocar modelo.
- Backup/nuvem dos eventos: eles não entram no JSON de backup (H1-4/H3-6).

## Arquivos e símbolos que devem mudar

| Arquivo | Mudança |
|---|---|
| `app/src/main/java/com/treinos/app/data/GenerationStats.kt` | `GenerationOutcomeEvent`, `GenerationStatsSnapshot`, `GenerationStats.add/snapshot` (novo) |
| `app/src/main/java/com/treinos/app/data/prefs/AppPreferences.kt` | `generationStatsV1`, `generationStartedAtMillis` + chaves |
| `app/src/main/java/com/treinos/app/ui/AppViewModel.kt` | estado `generationStats`, marca do submit, `recordGenerationOutcome` no `done`, limpeza no cancelamento |
| `app/src/main/java/com/treinos/app/ui/TreinosApp.kt` | coleta do estado e passe para Ajustes |
| `app/src/main/java/com/treinos/app/ui/screens/SettingsScreen.kt` | parâmetro `generationStats` e card na seção de diagnóstico |
| `app/src/main/res/values/strings.xml`, `values-en/strings.xml` | 6 chaves com paridade PT/EN |
| `app/src/test/java/com/treinos/app/data/GenerationStatsTest.kt` | 10 testes de lógica pura |
| `version.properties` | `versionName=1.17.0` |

## Modelo de dados / contrato

Chave de prefs `generation_stats_v1` — JSON local, sem versão de schema explícita:
campos desconhecidos são ignorados (`ignoreUnknownKeys`) e JSON inválido volta a
lista vazia.

```json
[
  { "occurredAt": 1800000000000, "source": "ai", "durationSeconds": 42 },
  { "occurredAt": 1800000060000, "source": "local", "durationSeconds": 8 }
]
```

`source` é o valor do contrato de geração (`ai` ou `local`); qualquer outro
valor entra como fallback. `generation_started_at` guarda só o epoch millis do
submit para calcular a latência até o `done` (0 = sem job em curso).

## Regras e casos de borda

- Janela deslizante de 30 dias; evento mais antigo que a janela é podado ao
  acrescentar e ao agregar.
- Teto de 200 eventos; acima disso, os mais recentes sobrevivem.
- Evento com `occurredAt` no futuro ou `durationSeconds < 0` é ignorado.
- Duração é `floor((done - submit)/1000)`, limitada a 86 400 s (relógio
  ajustado não polui o p90). Submit sem marca válida registra 0 s.
- Fallback é `source != "ai"`; taxa é `(fallback * 100 + total/2) / total`
  (arredondamento inteiro), 0 quando não há eventos.
- p50 e p90 usam nearest-rank sobre durações ordenadas.
- Falha ao registrar o evento nunca impede o plano já salvo: o chamador usa
  `runCatching`.

## Critérios de aceite

1. **Dado** um submit e um `done` de IA, **quando** você abre Ajustes, **então**
   o card mostra 1 geração, 0% de fallback e a latência medida.
2. **Dado** um fallback local, **quando** o agregado é calculado, **então** a
   taxa sobe e nenhum motivo ou prompt aparece na tela.
3. **Dado** o app sem rede, **quando** você abre o card, **então** os números
   aparecem igualmente (nenhuma chamada HTTP é feita).
4. **Dado** JSON corrompido em prefs, **quando** você abre Ajustes, **então** o
   card mostra zeros e o próximo desfecho é registrado normalmente.
5. **Dado** mais de 200 eventos ou eventos com mais de 30 dias, **quando** o
   agregado é calculado, **então** só a janela válida e os 200 mais recentes
   entram.

## Testes a criar

| Arquivo | Testes |
|---|---|
| `app/src/test/java/com/treinos/app/data/GenerationStatsTest.kt` | `sem_eventos_devolve_agregado_zerado`, `um_evento_de_IA_conta_como_sucesso_e_latencia_exata`, `qualquer_origem_diferente_de_ai_conta_como_fallback`, `taxa_de_fallback_arredonda_para_o_inteiro_mais_proximo`, `percentis_usam_nearest_rank_sobre_duracoes_ordenadas`, `eventos_fora_da_janela_de_trinta_dias_sao_descartados`, `limite_de_duzentos_eventos_preserva_os_mais_recentes`, `evento_futuro_e_duracao_negativa_sao_ignorados`, `json_corrompido_nao_quebra_a_leitura_e_proximo_evento_e_aceito`, `campos_desconhecidos_de_versoes_futuras_sao_tolerados` |
| `app/src/test/java/com/treinos/app/ui/StringParityTest.kt` | existente — cobre as 6 chaves novas PT/EN |

## Verificação manual

1. Gerar um plano com backend ligado e outro com fallback (backend desligado).
2. Abrir Ajustes → "Diagnóstico" e conferir o card "Geração neste aparelho".
3. Desligar o celular do backend e repetir: os números continuam visíveis.
4. Mudar o idioma para English: o card e os números aparecem localizados.

## Comando de verificação

```bash
./scripts/verify.sh
```

## Riscos e rollback

O risco é apenas de apresentação: um JSON inesperado poderia deixar o card
em branco. O codec devolve lista vazia nesse caso; para reverter, basta remover
o card e as duas chaves de prefs — nenhuma migragem de Room, nenhum contrato de
rede e nenhum dado do usuário dependem desta spec.
