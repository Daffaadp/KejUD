package com.kejud.app.data.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Menyimpan foto/video kejadian di penyimpanan internal aplikasi (tidak keluar ponsel). */
class AttachmentStore(private val context: Context) {

    private val dir: File get() = File(context.filesDir, "attachments").also { it.mkdirs() }

    /** File tujuan untuk kamera + URI FileProvider-nya. */
    fun newCaptureTarget(extension: String): Pair<File, Uri> {
        val file = File(dir, "${System.currentTimeMillis()}.$extension")
        return file to uriFor(file)
    }

    fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun uriForPath(path: String): Uri = uriFor(File(path))

    /** Menyalin berkas pilihan galeri ke penyimpanan aplikasi. Mengembalikan path atau null bila gagal. */
    suspend fun importFrom(source: Uri, extension: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(dir, "${System.currentTimeMillis()}.$extension")
            context.contentResolver.openInputStream(source)?.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            } ?: return@runCatching null
            target.absolutePath
        }.getOrNull()
    }

    fun exists(path: String?): Boolean = path != null && File(path).exists()
}
