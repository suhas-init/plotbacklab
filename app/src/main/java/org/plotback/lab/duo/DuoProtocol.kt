package org.plotback.lab.duo

import org.json.JSONObject

/**
 * PlotBack Duo wire format. One JSON object per line, at most [MAX_LINE] bytes. No camera frames
 * or personal data ever cross the link: only ids, state, a cycle count and a duration measured on
 * the camera station's monotonic clock. `seq` restarts at 1 on every connection; run ids do not.
 */
internal data class Frame(
    val t: String, val sid: String, val seq: Long, val run: Int = 0, val n: Int = 0,
    val ms: Long = 0, val text: String = ""
) {
    fun encode(): String = JSONObject().put("v", VERSION).put("t", t).put("sid", sid).put("seq", seq)
        .put("run", run).put("n", n).put("ms", ms).put("text", text).toString()

    companion object {
        const val VERSION = 1
        const val MAX_LINE = 600
        val CYCLES = setOf(3, 10)
        private val TYPES = setOf("HELLO", "HELLO_ACK", "START", "START_ACK", "START_REJECT", "STATE",
            "GO", "GO_ACK", "CANCEL", "CANCEL_ACK", "INTERRUPTED", "RESULT", "RESULT_ACK")
        val PHASES = setOf("IDLE", "ARMED", "READY", "TIMING")
        private val sidSyntax = Regex("[0-9a-f]{8}")
        private val textSyntax = Regex("[A-Za-z0-9_ ]{0,40}")

        /** Null for anything malformed, oversize, from another version, unknown, or out of range. */
        fun parse(line: String): Frame? {
            if (line.length > MAX_LINE) return null
            val o = runCatching { JSONObject(line) }.getOrNull() ?: return null
            if (o.optInt("v", -1) != VERSION) return null
            val type = o.optString("t")
            if (type !in TYPES) return null
            val sid = o.optString("sid")
            if (!sidSyntax.matches(sid)) return null
            val seq = o.optLong("seq", -1)
            val run = o.optInt("run", -1)
            val n = o.optInt("n", -1)
            val ms = o.optLong("ms", -1)
            val text = o.optString("text", "")
            if (seq !in 1..(1L shl 40) || run !in 0..9999 || n !in 0..999 || ms !in 0..600_000L) return null
            if (!textSyntax.matches(text)) return null
            val frame = Frame(type, sid, seq, run, n, ms, text)
            return frame.takeIf { it.valid() }
        }
    }

    private fun valid(): Boolean = when (t) {
        "START" -> run >= 1 && n in CYCLES
        "START_ACK", "GO", "GO_ACK", "CANCEL", "CANCEL_ACK", "RESULT_ACK", "START_REJECT", "INTERRUPTED" -> run >= 1
        "STATE" -> text in PHASES && (text == "IDLE" || run >= 1)
        // A result needs a real run, a supported count and a believable time per cycle (0.3 to 10 s).
        "RESULT" -> run >= 1 && n in CYCLES && ms / n in 300..10_000
        else -> true
    }
}

internal data class DuoResult(val run: Int, val cycles: Int, val ms: Long) {
    val seconds get() = ms / 1000.0
}

/** One open link, as seen by the machines. The Bluetooth socket and test fixtures both implement it. */
internal interface DuoLink {
    var onLine: (String) -> Unit
    var onDown: () -> Unit
    val peerName: String get() = "paired phone"
    fun send(line: String): Boolean
    fun close()
}

internal const val MAX_LINE = Frame.MAX_LINE
