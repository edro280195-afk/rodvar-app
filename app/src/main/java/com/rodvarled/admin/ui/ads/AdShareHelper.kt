package com.rodvarled.admin.ui.ads

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.rodvarled.admin.data.remote.dto.AdMedia
import com.rodvarled.admin.di.PlainClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Lo que quedó listo para compartir: las direcciones locales de los archivos y cuántos no se pudieron bajar. */
data class PreparedMedia(val uris: List<Uri>, val extensions: List<String>, val failed: Int)

/**
 * Baja las fotos y videos de una pieza a la caché del teléfono para compartirlos junto con el texto.
 * Usa el cliente SIN sesión: las fotos son de internet (Cloudinary) y no se les manda el token del administrador.
 */
@Singleton
class AdShareHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    @PlainClient private val client: OkHttpClient
) {
    suspend fun prepare(media: List<AdMedia>): PreparedMedia = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "ads").apply { mkdirs() }
        // Lo de la vez anterior ya no sirve.
        folder.listFiles()?.forEach { it.delete() }

        val uris = mutableListOf<Uri>()
        val extensions = mutableListOf<String>()
        var failed = 0
        media.forEachIndexed { index, item ->
            val extension = extensionFor(item.url, item.kind)
            val file = File(folder, "rodvar_${index + 1}.$extension")
            val ok = runCatching {
                client.newCall(Request.Builder().url(item.url).build()).execute().use { response ->
                    if (!response.isSuccessful) return@use false
                    val body = response.body ?: return@use false
                    file.outputStream().use { out -> body.byteStream().copyTo(out) }
                    file.length() > 0
                }
            }.getOrDefault(false)
            if (ok) {
                uris += FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                extensions += extension
            } else {
                file.delete()
                failed++
            }
        }
        PreparedMedia(uris, extensions, failed)
    }
}
