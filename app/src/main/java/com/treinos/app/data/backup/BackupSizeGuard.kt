package com.treinos.app.data.backup

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Leitura do backup com limite de tamanho.
 *
 * Um `OpenDocument` pode apontar para um provedor de nuvem que não informa o
 * tamanho do arquivo, então o limite é aplicado durante a leitura e não só na
 * consulta de metadados.
 */
object BackupSizeGuard {

    private const val CHUNK_BYTES = 8192

    const val MAX_BYTES: Long = BackupValidator.MAX_FILE_BYTES

    val tooLargeMessage: String =
        "Backup muito grande (limite de ${MAX_BYTES / (1024 * 1024)} MB). Selecione outro arquivo."

    fun tooLargeMessage(sizeBytes: Long?): String {
        val limitMb = MAX_BYTES / (1024 * 1024)
        return if (sizeBytes != null && sizeBytes > 0) {
            val sizeMb = sizeBytes / (1024.0 * 1024.0)
            "Arquivo muito grande (${String.format("%.1f", sizeMb)} MB). Limite: ${limitMb} MB."
        } else {
            tooLargeMessage
        }
    }

    fun isTooLarge(sizeBytes: Long?): Boolean = sizeBytes != null && sizeBytes > MAX_BYTES

    /**
     * Lê o stream para string UTF-8. Retorna `null` se exceder [maxBytes] bytes.
     */
    fun readLimited(
        input: InputStream,
        maxBytes: Long = MAX_BYTES,
    ): String? = readUtf8OrNull(input, maxBytes)

    /**
     * Lê o stream inteiro como string UTF-8. Retorna `null` se exceder [maxBytes] bytes.
     */
    fun readUtf8OrNull(
        input: InputStream,
        maxBytes: Long = MAX_BYTES,
    ): String? {
        val out = ByteArrayOutputStream()
        val chunk = ByteArray(CHUNK_BYTES)
        var total = 0L

        while (true) {
            val read = input.read(chunk)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(chunk, 0, read)
        }

        return out.toString(Charsets.UTF_8.name())
    }
}
