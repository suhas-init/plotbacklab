package org.plotback.lab.virtualstem

import android.util.JsonReader
import android.util.JsonToken
import java.io.InputStream
import java.io.StringReader
import org.json.JSONObject

/** No executable content, arbitrary routes, solutions or student records in lesson packs. */
internal data class Lesson(
    val name: String,
    val target: String,
    val goal: String,
    val steps: String,
    val question: String,
) {
    init {
        require(name.length in 1..80 && target in targets)
        require(
            listOf(name, goal, steps, question).all { value ->
                value.isNotBlank() &&
                    value.length <= 500 &&
                    value.none { it.isISOControl() && it != '\n' } &&
                    value.none { it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069' }
            }
        )
    }

    fun json(): String =
        JSONObject()
            .put("format", "plotback-lesson-1")
            .put("name", name)
            .put("target", target)
            .put("goal", goal)
            .put("steps", steps)
            .put("question", question)
            .toString()

    companion object {
        val targets =
            listOf("circuit" to 9, "diagram" to 17, "lab" to 6, "math" to 9).flatMap { (group, n) ->
                (0 until n).map { "$group:$it" }
            }

        fun read(input: InputStream): Lesson {
            val bytes = ByteArray(16385)
            var size = 0
            while (size < bytes.size) {
                val n = input.read(bytes, size, bytes.size - size)
                if (n < 0) break
                require(n > 0)
                size += n
            }
            require(size < bytes.size)
            return parse(bytes.decodeToString(0, size, throwOnInvalidSequence = true))
        }

        fun parse(source: String): Lesson {
            val fields = mutableMapOf<String, String>()
            JsonReader(StringReader(source)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    val key = reader.nextName()
                    require(key !in fields && reader.peek() == JsonToken.STRING && fields.size < 6)
                    fields[key] = reader.nextString()
                }
                reader.endObject()
                require(reader.peek() == JsonToken.END_DOCUMENT)
            }
            require(fields["format"] == "plotback-lesson-1")
            return Lesson(
                fields.getValue("name"),
                fields.getValue("target"),
                fields.getValue("goal"),
                fields.getValue("steps"),
                fields.getValue("question"),
            )
        }
    }
}
