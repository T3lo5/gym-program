package com.treinos.app.data.prefs

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID
import com.treinos.app.data.DeviceIdStore
import com.treinos.app.data.ProfileStore
import com.treinos.app.data.discovery.BackendUrlStore
import com.treinos.app.data.wear.CommandDedupe

/**
 * Preferências locais do app.
 *
 * O app funciona offline; o backend só é usado quando o usuário pede um treino
 * novo ou toca em "Sincronizar".
 */
class AppPreferences private constructor(
    private val prefs: SharedPreferences,
) : DeviceIdStore, BackendUrlStore, ProfileStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    override var backendUrl: String
        get() = prefs.getString(KEY_BACKEND_URL, null)?.takeIf { it.isNotBlank() }
            ?: DEFAULT_BACKEND_URL
        set(value) {
            prefs.edit().putString(KEY_BACKEND_URL, normalizeBackendUrl(value)).apply()
        }

    var useRemoteBackend: Boolean
        get() = prefs.getBoolean(KEY_USE_REMOTE_BACKEND, false)
        set(value) {
            prefs.edit().putBoolean(KEY_USE_REMOTE_BACKEND, value).apply()
        }

    var remoteBackendUrl: String
        get() = prefs.getString(KEY_REMOTE_BACKEND_URL, "").orEmpty()
        set(value) {
            prefs.edit().putString(KEY_REMOTE_BACKEND_URL, normalizeRemoteUrl(value)).apply()
        }

    var apiToken: String
        get() = prefs.getString(KEY_API_TOKEN, "").orEmpty()
        set(value) {
            prefs.edit().putString(KEY_API_TOKEN, value.trim()).apply()
        }

    var syncSpaceId: String?
        get() = prefs.getString(KEY_SYNC_SPACE_ID, null)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value == null) prefs.edit().remove(KEY_SYNC_SPACE_ID).apply()
            else prefs.edit().putString(KEY_SYNC_SPACE_ID, value).apply()
        }

    var syncSecret: String?
        get() = prefs.getString(KEY_SYNC_SECRET, null)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value == null) prefs.edit().remove(KEY_SYNC_SECRET).apply()
            else prefs.edit().putString(KEY_SYNC_SECRET, value.trim()).apply()
        }

    var syncJoined: Boolean
        get() = prefs.getBoolean(KEY_SYNC_JOINED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SYNC_JOINED, value).apply()
        }

    val effectiveBackendUrl: String
        get() = if (useRemoteBackend && remoteBackendUrl.isNotBlank()) {
            remoteBackendUrl
        } else {
            backendUrl
        }

    override var deviceId: String
        get() {
            prefs.getString(KEY_DEVICE_ID, null)?.let { return it }
            val created = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_DEVICE_ID, created).apply()
            return created
        }
        set(value) {
            prefs.edit().putString(KEY_DEVICE_ID, value).apply()
        }

    var lastSyncAt: String?
        get() = prefs.getString(KEY_LAST_SYNC_AT, null)
        set(value) {
            prefs.edit().putString(KEY_LAST_SYNC_AT, value).apply()
        }

    /** H5-1: cursor global do lote incremental recebido do backend. */
    var syncCursor: Int
        get() = prefs.getInt(KEY_SYNC_CURSOR, 0)
        set(value) {
            prefs.edit().putInt(KEY_SYNC_CURSOR, value).apply()
        }

    var lastSyncedPlanIds: Set<String>
        get() = prefs.getStringSet(KEY_LAST_SYNCED_PLAN_IDS, emptySet()).orEmpty()
        set(value) {
            prefs.edit().putStringSet(KEY_LAST_SYNCED_PLAN_IDS, value).apply()
        }

    var lastSyncedSessionIds: Set<String>
        get() = prefs.getStringSet(KEY_LAST_SYNCED_SESSION_IDS, emptySet()).orEmpty()
        set(value) {
            prefs.edit().putStringSet(KEY_LAST_SYNCED_SESSION_IDS, value).apply()
        }

    // -- Health Connect (H8-2) --

    /** Epoch millis da última sync de leitura (peso/passos) do Health Connect. */
    var lastHealthSyncAtMillis: Long
        get() = prefs.getLong(KEY_LAST_HEALTH_SYNC_AT, 0L)
        set(value) { prefs.edit().putLong(KEY_LAST_HEALTH_SYNC_AT, value).apply() }

    /** Resumo legível da última sync ("2 pesos, 1500 passos"). */
    var lastHealthSyncSummary: String?
        get() = prefs.getString(KEY_LAST_HEALTH_SYNC_SUMMARY, null)
        set(value) {
            if (value == null) prefs.edit().remove(KEY_LAST_HEALTH_SYNC_SUMMARY).apply()
            else prefs.edit().putString(KEY_LAST_HEALTH_SYNC_SUMMARY, value).apply()
        }

    override var bodyWeightKg: Double?
        get() = if (prefs.contains(KEY_BODY_WEIGHT_KG)) prefs.getFloat(KEY_BODY_WEIGHT_KG, 0f).toDouble() else null
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_BODY_WEIGHT_KG).apply()
            } else {
                prefs.edit().putFloat(KEY_BODY_WEIGHT_KG, value.toFloat()).apply()
            }
        }

    override var heightCm: Int?
        get() = if (prefs.contains(KEY_HEIGHT_CM)) prefs.getInt(KEY_HEIGHT_CM, 0) else null
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_HEIGHT_CM).apply()
            } else {
                prefs.edit().putInt(KEY_HEIGHT_CM, value).apply()
            }
        }

    override var sex: String?
        get() = prefs.getString(KEY_SEX, null)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_SEX).apply()
            } else {
                prefs.edit().putString(KEY_SEX, value).apply()
            }
        }

    /**
     * Deadline do descanso em epoch millis (H3-26); 0 = sem descanso ativo.
     * Wall-clock: sobrevive a processo morto e Doze não atrasa a contagem.
     */
    var restDeadlineAtMillis: Long
        get() = prefs.getLong(KEY_REST_DEADLINE_AT, 0L)
        set(value) {
            prefs.edit().putLong(KEY_REST_DEADLINE_AT, value).apply()
        }

    /** Duração total do descanso em curso, em segundos (0 = nenhuma). */
    var restTotalSeconds: Int
        get() = prefs.getInt(KEY_REST_TOTAL, 0)
        set(value) {
            prefs.edit().putInt(KEY_REST_TOTAL, value).apply()
        }

    /**
     * ID da rotina de mobilidade em andamento (H3-55). Null = nenhuma rotina ativa.
     * Sobrevive à morte do processo; limpo ao encerrar ou finalizar.
     */
    var mobilityRoutineId: String?
        get() = prefs.getString(KEY_MOBILITY_ROUTINE_ID, null)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_MOBILITY_ROUTINE_ID).apply()
            } else {
                prefs.edit().putString(KEY_MOBILITY_ROUTINE_ID, value).apply()
            }
        }

    /**
     * Índice do movimento atual na rotina de mobilidade (H3-55).
     * Apenas válido quando `mobilityRoutineId` não é null.
     */
    var mobilityMovementIndex: Int
        get() = prefs.getInt(KEY_MOBILITY_MOVEMENT_INDEX, 0)
        set(value) {
            prefs.edit().putInt(KEY_MOBILITY_MOVEMENT_INDEX, value).apply()
        }

    /**
     * Deadline do movimento atual em epoch millis (H3-55).
     * Wall-clock: sobrevive à morte do processo; 0 = sem deadline ativo.
     */
    var mobilityMovementDeadlineAtMillis: Long
        get() = prefs.getLong(KEY_MOBILITY_MOVEMENT_DEADLINE_AT, 0L)
        set(value) {
            prefs.edit().putLong(KEY_MOBILITY_MOVEMENT_DEADLINE_AT, value).apply()
        }

    /**
     * Momento de início da sessão de mobilidade em epoch millis (H3-55).
     * Usado para calcular `elapsedSeconds` ao restaurar.
     */
    var mobilityStartedAtMillis: Long
        get() = prefs.getLong(KEY_MOBILITY_STARTED_AT, 0L)
        set(value) {
            prefs.edit().putLong(KEY_MOBILITY_STARTED_AT, value).apply()
        }

    /**
     * Última configuração da tela "Gerar" (H3-30), como JSON
     * (`GenerateConfigCodec`). null = nenhuma config salva ainda.
     */
    var generateConfigJson: String?
        get() = prefs.getString(KEY_GENERATE_CONFIG_V1, null)
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_GENERATE_CONFIG_V1).apply()
            } else {
                prefs.edit().putString(KEY_GENERATE_CONFIG_V1, value).apply()
            }
        }

    /**
     * H6-5: rascunho em andamento do formulário "Gerar", serializado como JSON
     * (`GenerateConfigCodec`). Antecipa a persistência da H3-30: sobrevive à
     * rotação e à morte do processo, e é limpo no submit bem-sucedido. null =
     * nenhum rascunho (a tela cai na última config salva ou nos defaults).
     */
    var generateDraftJson: String?
        get() = prefs.getString(KEY_GENERATE_DRAFT_V1, null)
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_GENERATE_DRAFT_V1).apply()
            } else {
                prefs.edit().putString(KEY_GENERATE_DRAFT_V1, value).apply()
            }
        }

    /**
     * Motivo do último fallback local (H3-30), código fechado do contrato
     * (`fallbackReason`). Vazio = o último plano veio da IA.
     */
    var lastFallbackReason: String
        get() = prefs.getString(KEY_LAST_FALLBACK_REASON, "").orEmpty()
        set(value) {
            prefs.edit().putString(KEY_LAST_FALLBACK_REASON, value).apply()
        }

    /**
     * Envelope de geração em andamento (H3-40): jobId, kind, request e config
     * serializados como JSON. Sobrevive a processo morto; null quando não há
     * job em andamento.
     */
    var pendingGenerationV1: String?
        get() = prefs.getString(KEY_PENDING_GENERATION_V1, null)
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_PENDING_GENERATION_V1).apply()
            } else {
                prefs.edit().putString(KEY_PENDING_GENERATION_V1, value).apply()
            }
        }

    /**
     * Rascunho do registro avulso (H3-56): o último estado digitado em
     * `LogActivityScreen`, serializado como JSON (`ActivityLogDraftCodec`).
     * Sobrevive a morte do processo; null quando não há rascunho (formulário
     * limpo ao salvar/excluir ou nunca aberto com dados). `prefill`
     * (editar/copiar último) vence sobre este valor.
     */
    var activityDraftV1: String?
        get() = prefs.getString(KEY_ACTIVITY_DRAFT_V1, null)
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_ACTIVITY_DRAFT_V1).apply()
            } else {
                prefs.edit().putString(KEY_ACTIVITY_DRAFT_V1, value).apply()
            }
        }

    /**
     * Idioma do conteúdo de exercício (H3-36): "pt" ou "en". Default "pt" —
     * planos novos já nascem em português antes do seletor da H3-37. Valor
     * desconhecido cai para o default.
     */
    var language: String
        get() = prefs.getString(KEY_LANGUAGE, null)?.takeIf { it.isNotBlank() }
            ?: DEFAULT_LANGUAGE
        set(value) {
            prefs.edit().putString(
                KEY_LANGUAGE,
                if (value == LANGUAGE_EN) LANGUAGE_EN else LANGUAGE_PT,
            ).apply()
        }

    fun isRecentCommand(commandId: String): Boolean {
        val ids = prefs.getStringSet(KEY_WEAR_RECENT_COMMANDS, emptySet()) ?: emptySet()
        return CommandDedupe.isRecent(ids, commandId)
    }

    fun addRecentCommand(commandId: String) {
        val ids = (prefs.getStringSet(KEY_WEAR_RECENT_COMMANDS, emptySet()) ?: emptySet()).toMutableSet()
        CommandDedupe.addRecent(ids, commandId)
        prefs.edit().putStringSet(KEY_WEAR_RECENT_COMMANDS, ids).apply()
    }

    /** H6-7: usa cores do sistema (dynamic color) em vez da paleta da marca. Default desligado. */
    var useDynamicColor: Boolean
        get() = prefs.getBoolean(KEY_USE_DYNAMIC_COLOR, false)
        set(value) {
            prefs.edit().putBoolean(KEY_USE_DYNAMIC_COLOR, value).apply()
        }

    /**
     * H7-1: eventos agregados da geração (JSON de `GenerationStats`), com janela
     * de 30 dias e teto de 200 entradas. Só contagens, duração e timestamp —
     * nenhum dado do treino, prompt ou identidade sai do aparelho.
     */
    var generationStatsV1: String
        get() = prefs.getString(KEY_GENERATION_STATS_V1, "").orEmpty()
        set(value) {
            prefs.edit().putString(KEY_GENERATION_STATS_V1, value).apply()
        }

    /** H7-1: início do job submetido, para medir latência até o `done`. 0 = sem job. */
    var generationStartedAtMillis: Long
        get() = prefs.getLong(KEY_GENERATION_STARTED_AT, 0L)
        set(value) {
            prefs.edit().putLong(KEY_GENERATION_STARTED_AT, value).apply()
        }

    /** H4-16: `clientSetId` já aplicado de um lote do relógio (dedupe persistido). */
    fun isSyncedSet(clientSetId: String): Boolean {
        val ids = prefs.getStringSet(KEY_WEAR_SYNCED_SET_IDS, emptySet()) ?: emptySet()
        return clientSetId in ids
    }

    fun addSyncedSets(clientSetIds: List<String>) {
        if (clientSetIds.isEmpty()) return
        val ids = (prefs.getStringSet(KEY_WEAR_SYNCED_SET_IDS, emptySet()) ?: emptySet()).toMutableSet()
        ids.addAll(clientSetIds)
        // Cap: acima do teto, remove os mais antigos (conjunto sem ordem —
        // remove arbitrário; o dedupe só precisa cobrir a janela de reenvio).
        while (ids.size > MAX_SYNCED_SET_IDS) {
            ids.remove(ids.first())
        }
        prefs.edit().putStringSet(KEY_WEAR_SYNCED_SET_IDS, ids).apply()
    }

    /** H5-6: revisão compacta por série: "<loggedAt>|<revisionId>|<origin>". */
    fun getWearSetRevision(clientSetId: String): String? =
        prefs.getStringSet(KEY_WEAR_SET_REVISIONS, emptySet())
            ?.firstOrNull { it.startsWith("$clientSetId|") }
            ?.substringAfter("$clientSetId|")

    fun putWearSetRevision(clientSetId: String, loggedAt: Long, revisionId: String, origin: String) {
        val revisions = (prefs.getStringSet(KEY_WEAR_SET_REVISIONS, emptySet()) ?: emptySet())
            .toMutableSet()
        revisions.removeAll { it.startsWith("$clientSetId|") }
        revisions.add("$clientSetId|$loggedAt|$revisionId|$origin")
        while (revisions.size > MAX_SYNCED_SET_IDS) {
            revisions.remove(revisions.first())
        }
        prefs.edit().putStringSet(KEY_WEAR_SET_REVISIONS, revisions).apply()
    }

    // ---------------- Backup automático local (H3-9) ----------------
    // Nunca importa automaticamente. Só copia o JSON para o URI SAF escolhido.

    var autoBackupEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false)
        set(value) { prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, value).apply() }

    /** URI SAF (persistida via takePersistableUriPermission) ou null. */
    var autoBackupUri: String?
        get() = prefs.getString(KEY_AUTO_BACKUP_URI, null)
        set(value) {
            if (value == null) prefs.edit().remove(KEY_AUTO_BACKUP_URI).apply()
            else prefs.edit().putString(KEY_AUTO_BACKUP_URI, value).apply()
        }

    var autoBackupLastSuccessAt: Long
        get() = prefs.getLong(KEY_AUTO_BACKUP_LAST_SUCCESS_AT, 0L)
        set(value) { prefs.edit().putLong(KEY_AUTO_BACKUP_LAST_SUCCESS_AT, value).apply() }

    /** Alias usado pela UI; mesmo instante do último sucesso. */
    var autoBackupLastRunAt: Long
        get() = autoBackupLastSuccessAt
        set(value) { autoBackupLastSuccessAt = value }

    /** Último erro (curto) ou null; limpo em sucesso. */
    var autoBackupLastError: String?
        get() = prefs.getString(KEY_AUTO_BACKUP_LAST_ERROR, null)
        set(value) {
            if (value == null) prefs.edit().remove(KEY_AUTO_BACKUP_LAST_ERROR).apply()
            else prefs.edit().putString(KEY_AUTO_BACKUP_LAST_ERROR, value).apply()
        }


    var autoBackupLastErrorAt: Long
        get() = prefs.getLong(KEY_AUTO_BACKUP_LAST_ERROR_AT, 0L)
        set(value) { prefs.edit().putLong(KEY_AUTO_BACKUP_LAST_ERROR_AT, value).apply() }

    fun recordAutoBackupSuccess(at: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_AUTO_BACKUP_LAST_SUCCESS_AT, at)
            .remove(KEY_AUTO_BACKUP_LAST_ERROR)
            .remove(KEY_AUTO_BACKUP_LAST_ERROR_AT)
            .apply()
    }

    fun recordAutoBackupError(message: String, at: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putString(KEY_AUTO_BACKUP_LAST_ERROR, message.take(200))
            .putLong(KEY_AUTO_BACKUP_LAST_ERROR_AT, at)
            .apply()
    }

    fun clearAutoBackupError() {
        prefs.edit()
            .remove(KEY_AUTO_BACKUP_LAST_ERROR)
            .remove(KEY_AUTO_BACKUP_LAST_ERROR_AT)
            .apply()
    }

    // --- Lembrete de treino (notificação local) ---

    var reminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMINDER_ENABLED, false)
        set(value) { prefs.edit().putBoolean(KEY_REMINDER_ENABLED, value).apply() }

    /** Hora local (0-23) do lembrete. */
    var reminderHour: Int
        get() = prefs.getInt(KEY_REMINDER_HOUR, 18).coerceIn(0, 23)
        set(value) { prefs.edit().putInt(KEY_REMINDER_HOUR, value.coerceIn(0, 23)).apply() }

    /** Minuto (0-59) do lembrete. */
    var reminderMinute: Int
        get() = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59)
        set(value) { prefs.edit().putInt(KEY_REMINDER_MINUTE, value.coerceIn(0, 59)).apply() }

    /** Dia (yyyy-MM-dd) em que o lembrete já foi disparado, para não repetir. */
    var reminderLastNotifiedDate: String?
        get() = prefs.getString(KEY_REMINDER_LAST_NOTIFIED_DATE, null)
        set(value) {
            if (value == null) prefs.edit().remove(KEY_REMINDER_LAST_NOTIFIED_DATE).apply()
            else prefs.edit().putString(KEY_REMINDER_LAST_NOTIFIED_DATE, value).apply()
        }

    // Aliases usados pela UI/VM da agenda (mantém compat com chaves existentes).
    var workoutReminderEnabled: Boolean
        get() = reminderEnabled
        set(value) { reminderEnabled = value }

    var workoutReminderHour: Int
        get() = reminderHour
        set(value) { reminderHour = value }

    var workoutReminderMinute: Int
        get() = reminderMinute
        set(value) { reminderMinute = value }

    companion object {
        /** Nome do arquivo de prefs (vira treinos_prefs.xml no disco; rules de backup o citam). */
        const val PREFS_NAME = "treinos_prefs"

        /** Emulador Android acessa o host em 10.0.2.2. */
        const val DEFAULT_BACKEND_URL = "http://10.0.2.2:3000"

        /** Idiomas do conteúdo de exercício (H3-36); default português. */
        const val LANGUAGE_PT = "pt"
        const val LANGUAGE_EN = "en"
        const val DEFAULT_LANGUAGE = LANGUAGE_PT

        /**
         * Aceita o endereço com ou sem esquema ("192.168.1.16:3000" é o formato
         * sugerido na tela de Ajustes). Sem esquema o OkHttp recusa a URL antes
         * de tentar a conexão, então assume HTTP — o backend da LAN não tem TLS.
         */
        internal fun normalizeBackendUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            val hasScheme = trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            val withScheme = if (hasScheme) trimmed else "http://$trimmed"
            return withScheme.trimEnd('/')
        }

        internal fun normalizeRemoteUrl(raw: String): String =
            raw.trim().trimEnd('/')

        const val KEY_DEVICE_ID = "device_id"
        private const val KEY_BACKEND_URL = "backend_url"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val KEY_USE_REMOTE_BACKEND = "use_remote_backend"
        private const val KEY_REMOTE_BACKEND_URL = "remote_backend_url"
        private const val KEY_API_TOKEN = "api_token"
        private const val KEY_SYNC_SPACE_ID = "sync_space_id"
        private const val KEY_SYNC_SECRET = "sync_secret"
        private const val KEY_SYNC_JOINED = "sync_joined"
        private const val KEY_SYNC_CURSOR = "sync_cursor"
        private const val KEY_LAST_SYNCED_PLAN_IDS = "last_synced_plan_ids"
        private const val KEY_LAST_SYNCED_SESSION_IDS = "last_synced_session_ids"
        private const val KEY_LAST_HEALTH_SYNC_AT = "last_health_sync_at"
        private const val KEY_LAST_HEALTH_SYNC_SUMMARY = "last_health_sync_summary"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_REST_DEADLINE_AT = "rest_deadline_at"
        private const val KEY_REST_TOTAL = "rest_total"
        private const val KEY_MOBILITY_ROUTINE_ID = "mobility_routine_id"
        private const val KEY_MOBILITY_MOVEMENT_INDEX = "mobility_movement_index"
        private const val KEY_MOBILITY_MOVEMENT_DEADLINE_AT = "mobility_movement_deadline_at"
        private const val KEY_MOBILITY_STARTED_AT = "mobility_started_at"
        private const val KEY_BODY_WEIGHT_KG = "body_weight_kg"
        private const val KEY_HEIGHT_CM = "height_cm"
        private const val KEY_SEX = "sex"
        private const val KEY_WEAR_RECENT_COMMANDS = "wear_recent_commands"

        /** H4-16: dedupe das séries do lote de sync do relógio. */
        private const val KEY_WEAR_SYNCED_SET_IDS = "wear_synced_set_ids"
        private const val KEY_WEAR_SET_REVISIONS = "wear_set_revisions"
        private const val MAX_SYNCED_SET_IDS = 500
        private const val KEY_GENERATE_CONFIG_V1 = "generate_config_v1"
        private const val KEY_GENERATE_DRAFT_V1 = "generate_draft_v1"
        private const val KEY_LAST_FALLBACK_REASON = "last_fallback_reason"
        private const val KEY_PENDING_GENERATION_V1 = "pending_generation_v1"
        private const val KEY_ACTIVITY_DRAFT_V1 = "activity_draft_v1"
        private const val KEY_USE_DYNAMIC_COLOR = "use_dynamic_color"
        private const val KEY_GENERATION_STATS_V1 = "generation_stats_v1"
        private const val KEY_GENERATION_STARTED_AT = "generation_started_at"
        // H3-9: backup automático local (SAF). Nunca importa automaticamente.
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_AUTO_BACKUP_URI = "auto_backup_uri"
        private const val KEY_AUTO_BACKUP_LAST_SUCCESS_AT = "auto_backup_last_success_at"
        private const val KEY_AUTO_BACKUP_LAST_ERROR = "auto_backup_last_error"
        private const val KEY_AUTO_BACKUP_LAST_ERROR_AT = "auto_backup_last_error_at"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_REMINDER_LAST_NOTIFIED_DATE = "reminder_last_notified_date"
    }
}
