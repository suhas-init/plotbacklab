package org.plotback.lab.curriculum

import android.content.Context

/** Reads the packaged assets. Shipped content first, then the labelled built-in fallback. Never throws. */
fun CurriculumReader.fromAssets(context: Context): Bank = load { path ->
    runCatching { context.assets.open(path).use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
}
