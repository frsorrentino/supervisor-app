package it.pixelbox.cmwatch.mobile

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns

/**
 * app-note-supervisor-01-01: un file di 0 byte si dice quando lo si sceglie, prima di mandarlo. Vuoto solo se il sistema lo dice e leggendo
 * non c'è niente: chi dichiara 0 per un file che ha dei byte passa. Una dimensione sconosciuta si decide all'invio, coi byte in mano.
 */
internal fun ContentResolver.isEmptyFile(uri: Uri): Boolean = runCatching {
    val size = query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
    size == 0L && openInputStream(uri)?.use { it.read() } == -1
}.getOrDefault(false)

internal fun ContentResolver.displayName(uri: Uri): String = runCatching {
    query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
}.getOrNull() ?: uri.lastPathSegment ?: "file"
