"""H6-6 + H7-2: revisão antecipada com IA sobre o plano já validado."""

import json

from fastapi.testclient import TestClient

from app import main
from app.plan_builder import apply_review_adjustments, review_plan


def _plan():
    return {
        "name": "Ciclo atual",
        "days": [
            {
                "name": "A",
                "dayOrder": 0,
                "exercises": [
                    {"exerciseId": "low", "sets": 3, "metricType": "reps_weight"},
                    {"exerciseId": "high", "sets": 3, "metricType": "reps_weight"},
                ],
            }
        ],
    }


def _endpoint_plan():
    """Plano completo para o endpoint (validação do WorkoutPlanDTO)."""
    return {
        "name": "Ciclo atual",
        "description": "",
        "goal": "hypertrophy",
        "daysPerWeek": 1,
        "days": [
            {
                "name": "Academia A",
                "dayOrder": 0,
                "weekday": 1,
                "modality": "strength",
                "isRestDay": False,
                "exercises": [
                    {
                        "exerciseId": "bench_press",
                        "exerciseName": "Supino",
                        "exerciseOrder": 0,
                        "sets": 3,
                        "targetReps": "8-12",
                        "targetRpe": 7.5,
                        "restSeconds": 90,
                        "metricType": "reps_weight",
                        "notes": "manter cadência",
                    },
                    {
                        "exerciseId": "squat",
                        "exerciseName": "Agachamento",
                        "exerciseOrder": 1,
                        "sets": 3,
                        "targetReps": "8-12",
                        "targetRpe": 7.5,
                        "restSeconds": 90,
                        "metricType": "reps_weight",
                        "notes": "",
                    },
                ],
            }
        ],
    }


def _history(weeks=2, sessions=None, adherence=1.0):
    return {
        "weeks": weeks,
        "adherence": adherence,
        "sessions": sessions or [],
    }


def _session(rpe=7.0, completed=True):
    return {
        "modality": "strength",
        "completed": completed,
        "durationSeconds": 3600,
        "distanceMeters": 0,
        "rpe": rpe,
        "startedAt": 1_700_000_000_000,
    }


def _ids(result):
    return [ex["exerciseId"] for ex in result["workout"]["days"][0]["exercises"]]


class _FakeResponse:
    def __init__(self, content, status_code=200, text=""):
        self.status_code = status_code
        self.text = text
        self.content = content

    def json(self):
        return {"choices": [{"message": {"content": self.content}}]}


class _FakeClient:
    """httpx.AsyncClient falso: devolve o JSON da IA sem rede."""

    content = "{}"
    calls = 0

    def __init__(self, *args, **kwargs):
        pass

    async def __aenter__(self):
        return self

    async def __aexit__(self, *args):
        return False

    async def post(self, *args, **kwargs):
        type(self).calls += 1
        return _FakeResponse(self.content)


def _post(monkeypatch, plan=None, history=None, weights=None, language="pt"):
    payload = {
        "deviceId": "d1",
        "plan": plan or _endpoint_plan(),
        "history": history if history is not None else _history(),
    }
    if weights is not None:
        payload["exerciseWeights"] = weights
    if language is not None:
        payload["language"] = language
    return TestClient(main.app).post("/v1/review-plan", json=payload)


# ---------------- regras determinísticas (base) ----------------


def test_exercise_weights_opcional_ordena_summary():
    """Com pesos, o exercício mais usado vem primeiro; sem pesos, nada muda."""
    request = main.GenerateReviewRequest.model_validate(
        {
            "deviceId": "d1",
            "plan": _plan(),
            "history": _history(),
            "exerciseWeights": {"high": 5, "low": 0},
        }
    )
    assert request.exerciseWeights == {"high": 5, "low": 0}
    result = review_plan(
        request.plan, request.history, exercise_weights=request.exerciseWeights
    )
    assert _ids(result) == ["high", "low"]
    assert result["changes"]
    assert set(_ids(result)) == {"high", "low"}


def test_request_sem_weights_ignora():
    """App antigo não envia o campo — sem sessões, nada muda."""
    request = main.GenerateReviewRequest.model_validate(
        {"deviceId": "d1", "plan": _plan(), "history": _history()}
    )
    assert request.exerciseWeights is None
    result = review_plan(
        request.plan, request.history, exercise_weights=request.exerciseWeights
    )
    assert _ids(result) == ["low", "high"]
    assert result["changes"] == []


def test_historico_curto_com_sessao_concluida_propoe_progressao():
    """H7-2: adesão alta + RPE confortável ⇒ +1 série (não 'sem mudanças')."""
    result = review_plan(_plan(), _history(weeks=1, sessions=[_session()]))
    assert result["changes"]
    assert "Volume +1 série" in result["changes"][0]
    assert result["workout"]["days"][0]["exercises"][0]["sets"] == 4


def test_adesao_baixa_continua_reduzindo_volume():
    result = review_plan(
        _plan(),
        _history(weeks=4, sessions=[_session(completed=False)], adherence=0.25),
    )
    assert any("Volume reduzido" in line for line in result["changes"])


# ---------------- aplicação dos ajustes da IA ----------------


def test_apply_review_adjustments_sobre_plano_existente():
    plan = _endpoint_plan()
    changes = apply_review_adjustments(
        plan,
        [
            {
                "exerciseId": "bench_press",
                "dayOrder": 0,
                "sets": 5,
                "targetReps": "8-10",
                "restSeconds": 120,
            }
        ],
    )
    assert len(changes) == 3
    assert plan["days"][0]["exercises"][0]["sets"] == 5
    assert plan["days"][0]["exercises"][0]["targetReps"] == "8-10"
    assert plan["days"][0]["exercises"][0]["restSeconds"] == 120
    # Intocados: ordem, ID, notas do usuário e o outro exercício.
    assert [ex["exerciseId"] for ex in plan["days"][0]["exercises"]] == [
        "bench_press",
        "squat",
    ]
    assert plan["days"][0]["exercises"][0]["notes"] == "manter cadência"
    assert plan["days"][0]["exercises"][1]["sets"] == 3


def test_apply_review_adjustments_ignora_id_desconhecido_e_fora_de_range():
    plan = _endpoint_plan()
    changes = apply_review_adjustments(
        plan,
        [
            {"exerciseId": "exercicio_inexistente", "sets": 8},
            {"exerciseId": "bench_press", "sets": 99},
            {"exerciseId": "bench_press", "targetRpe": 2.0},
            {"exerciseId": "bench_press", "notes": "IA escreveu aqui"},
        ],
    )
    assert changes == []
    assert plan["days"][0]["exercises"][0]["sets"] == 3
    assert plan["days"][0]["exercises"][0]["notes"] == "manter cadência"


# ---------------- endpoint ----------------


def test_sem_chave_de_ia_responde_local_com_progressao(monkeypatch):
    monkeypatch.setattr(main, "SENSENOVA_API_KEY", None)
    response = _post(monkeypatch, history=_history(weeks=1, sessions=[_session()]))
    assert response.status_code == 200
    body = response.json()
    assert body["source"] == "local"
    assert body["changes"]
    assert body["workout"]["days"][0]["exercises"][0]["sets"] == 4


def test_ia_ajusta_serie_e_marca_source_ai(monkeypatch):
    monkeypatch.setattr(main, "SENSENOVA_API_KEY", "chave-de-teste")
    _FakeClient.calls = 0
    _FakeClient.content = json.dumps(
        {
            "adjustments": [
                {"exerciseId": "bench_press", "dayOrder": 0, "sets": 5}
            ],
            "changes": ["texto que NÃO deve aparecer"],
        }
    )
    monkeypatch.setattr(main.httpx, "AsyncClient", _FakeClient)

    response = _post(monkeypatch, history=_history(weeks=1, sessions=[_session()]))
    assert response.status_code == 200
    body = response.json()
    assert _FakeClient.calls == 1
    assert body["source"] == "ai"
    assert body["workout"]["days"][0]["exercises"][0]["sets"] == 5
    # Texto vem do diff real, nunca da IA; regra de volume antiga é removida.
    assert any("4 → 5 séries" in line for line in body["changes"])
    assert not any("texto que NÃO" in line for line in body["changes"])
    assert not any(line.startswith("Volume +1") for line in body["changes"])


def test_ia_invalida_cai_no_fallback_deterministico(monkeypatch):
    monkeypatch.setattr(main, "SENSENOVA_API_KEY", "chave-de-teste")
    _FakeClient.calls = 0
    _FakeClient.content = json.dumps(
        {
            "adjustments": [
                {"exerciseId": "nao_existe", "sets": 8},
                {"exerciseId": "bench_press", "sets": 99},
            ],
            "changes": [],
        }
    )
    monkeypatch.setattr(main.httpx, "AsyncClient", _FakeClient)

    response = _post(monkeypatch, history=_history(weeks=1, sessions=[_session()]))
    assert response.status_code == 200
    body = response.json()
    assert body["source"] == "local"
    assert any("Volume +1 série" in line for line in body["changes"])
    assert body["workout"]["days"][0]["exercises"][0]["sets"] == 4


def test_payload_da_ia_nao_inclui_device_id(monkeypatch):
    monkeypatch.setattr(main, "SENSENOVA_API_KEY", "chave-de-teste")
    _FakeClient.calls = 0
    _FakeClient.content = '{"adjustments": []}'
    monkeypatch.setattr(main.httpx, "AsyncClient", _FakeClient)

    assert _post(monkeypatch, history=_history(weeks=1, sessions=[_session()])).status_code == 200
    sent = json.dumps(
        main.build_review_ai_payload(
            _endpoint_plan(), _history(weeks=1, sessions=[_session()]), {}, "en"
        )
    )
    assert "deviceId" not in sent
    assert "chave-de-teste" not in sent
    assert '"language": "en"' in sent


def test_idioma_opcional_e_retrocompativel():
    sem = main.GenerateReviewRequest.model_validate(
        {"deviceId": "d1", "plan": _endpoint_plan(), "history": _history()}
    )
    com = main.GenerateReviewRequest.model_validate(
        {
            "deviceId": "d1",
            "plan": _endpoint_plan(),
            "history": _history(),
            "language": "en",
        }
    )
    assert sem.language is None
    assert com.language == "en"
    payload_pt = main.build_review_ai_payload(
        _endpoint_plan(), _history(), {}, sem.language
    )
    assert payload_pt["language"] == "pt"


def test_health_expoe_versao_do_motor_de_revisao():
    response = TestClient(main.app).get("/health")
    assert response.status_code == 200
    assert response.json()["reviewEngine"] == main.REVIEW_ENGINE_VERSION
