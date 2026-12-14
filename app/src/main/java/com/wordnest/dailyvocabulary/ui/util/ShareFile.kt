package com.wordnest.dailyvocabulary.ui.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * Writes [content] to app/cacheDir/shared/[fileName] and launches the system
 * share sheet via a FileProvider URI (res/xml/file_provider_paths.xml already
 * declares the "shared_exports" cache path this writes into). Used by the My
 * Words notebook's CSV export (section 16) — everything stays on-device,
 * nothing is uploaded anywhere; "sharing" only happens if the user picks a
 * target app in the chooser.
 */
fun shareTextFile(context: Context, content: String, fileName: String, mimeType: String = "text/csv") {
    val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(sharedDir, fileName)
    file.writeText(content)

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    // The Compose LocalContext may be a locale-configured wrapper rather than
    // the Activity itself, so the chooser needs NEW_TASK to launch from it.
    context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
