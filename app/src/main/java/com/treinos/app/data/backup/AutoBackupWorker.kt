package com.treinos.app.data.backup

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.treinos.app.TreinosApplication
import com.treinos.app.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * H3-9: backup automático local no destino SAF escolhido pelo usuário.
 *
 * Nunca envia nada pra rede. Escreve o JSON no documento escolhido.
 * Falha suave: registra erro nas prefs e retorna Retry (WorkManager
 * aplica backoff exponencial).
 */
class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = AppPreferences(applicationContext)
        val uriStr = prefs.autoBackupUri
        if (uriStr.isNullOrBlank()) {
            prefs.recordAutoBackupError("destino não configurado")
            return@withContext Result.success() // nada a fazer
        }
        val repo = (applicationContext as TreinosApplication).container.repository
        val json = runCatching {
            repo.exportBackup("auto", 0L)
        }.getOrElse {
            return@withContext fail(prefs, it.message ?: "export falhou")
        }

        val wrote = runCatching {
            applicationContext.contentResolver.openOutputStream(Uri.parse(uriStr), "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
                true
            } ?: false
        }.getOrElse {
            return@withContext fail(prefs, it.message ?: "falha ao gravar")
        }

        if (!wrote) return@withContext fail(prefs, "destino inacessível")

        prefs.recordAutoBackupSuccess()
        Log.i(TAG, "auto-backup ok (${json.length} bytes)")
        Result.success()
    }

    private fun fail(prefs: AppPreferences, msg: String): Result {
        prefs.recordAutoBackupError(msg)
        Log.w(TAG, "auto-backup falhou: $msg")
        return Result.retry()
    }

    companion object {
        const val TAG = "auto_backup"
    }
}
