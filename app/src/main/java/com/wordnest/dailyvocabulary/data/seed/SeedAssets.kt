package com.wordnest.dailyvocabulary.data.seed

import android.content.Context
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

/**
 * Opens a bundled seed file. The files are stored gzipped in the repo (name ends in .gz), but the
 * Android build may package a .gz asset already decompressed and without the .gz ending. This
 * accepts both: it tries the name as given, then without .gz, and un-gzips only when the bytes
 * really are gzip.
 */
object SeedAssets {

    fun reader(context: Context, path: String): BufferedReader {
        val raw: InputStream = try {
            context.assets.open(path)
        } catch (e: FileNotFoundException) {
            if (!path.endsWith(".gz")) throw e
            context.assets.open(path.removeSuffix(".gz"))
        }
        val buffered = BufferedInputStream(raw)
        buffered.mark(2)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()
        val stream = if (b0 == 0x1f && b1 == 0x8b) GZIPInputStream(buffered) else buffered
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
    }
}
