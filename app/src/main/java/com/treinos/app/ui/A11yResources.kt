package com.treinos.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.treinos.app.R

/**
 * H6-3: resolve no composable os templates usados pelo TalkBack. A UI nunca
 * monta descrição com literais em português no código — os textos vêm dos
 * recursos e acompanham o seletor de idioma (per-app locale).
 */
@Composable
fun rememberA11yTemplates(): A11yTemplates = A11yTemplates(
    exercise = stringResource(R.string.a11y_exercise_format),
    unnamed = stringResource(R.string.a11y_unnamed),
    set = stringResource(R.string.a11y_set_format),
    reps = stringResource(R.string.a11y_reps_format),
    kg = stringResource(R.string.a11y_kg_format),
    rpe = stringResource(R.string.a11y_rpe_format),
    progress = stringResource(R.string.a11y_progress_format),
    restState = stringResource(R.string.a11y_rest_state_format),
    reviewDue = stringResource(R.string.a11y_review_due_format),
    reviewNext = stringResource(R.string.a11y_review_next_format),
    setCompleted = stringResource(R.string.a11y_set_completed_suffix),
)
