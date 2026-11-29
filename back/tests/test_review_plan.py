"""H6-6: revisão antecipada — exerciseWeights aditivo e janela de histórico."""

from app import main
from app.plan_builder import review_plan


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


def _history(weeks=2, sessions=None):
    return {
        "weeks": weeks,
        "adherence": 1.0,
        "sessions": sessions or [],
    }


def _ids(result):
    return [ex["exerciseId"] for ex in result["workout"]["days"][0]["exercises"]]


def test_exercise_weights_opcional_ordena_summary():
    """Com pesos, o exercise mais usado vem primeiro; sem pesos, nada muda."""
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
    # Cobertura preservada: nenhum exercício sai do plano.
    assert set(_ids(result)) == {"high", "low"}


def test_request_sem_weights_ignora():
    """App antigo não envia o campo — ordem e changes seguem o comportamento atual."""
    request = main.GenerateReviewRequest.model_validate(
        {"deviceId": "d1", "plan": _plan(), "history": _history()}
    )
    assert request.exerciseWeights is None
    result = review_plan(
        request.plan, request.history, exercise_weights=request.exerciseWeights
    )
    assert _ids(result) == ["low", "high"]
    assert result["changes"] == []


def test_historico_da_janela_curta_nao_e_preenchido_com_quatro_semanas():
    """O app manda `weeks` e as sessões exatas do período; o backend as usa."""
    sessions = [
        {
            "modality": "strength",
            "completed": True,
            "durationSeconds": 3600,
            "distanceMeters": 0,
            "rpe": 7.0,
            "startedAt": 1_700_000_000_000,
        }
    ]
    result = review_plan(_plan(), _history(weeks=2, sessions=sessions))
    # Sem RPE alto/aderência baixa, o histórico de 2 semanas não inventa mudanças.
    assert result["changes"] == []
    assert result["workout"]["days"][0]["exercises"][0]["sets"] == 3
