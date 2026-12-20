package org.plotback.lab.virtualstem

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import java.text.DateFormat
import java.util.Date
import org.json.JSONObject
import org.plotback.lab.*
import org.plotback.lab.R

/** Stable route IDs double as notebook keys. A named snapshot never aliases the active draft. */
internal class Studio(val context: Context, val audio: LabAudio, val exit: () -> Unit) {
    internal val prefs = context.getSharedPreferences("virtual_stem_v1", Context.MODE_PRIVATE)
    var route by mutableStateOf(prefs.getString("screen", "hub") ?: "hub")
        private set

    val page
        get() = route.substringBefore(':')

    val id
        get() = route.substringBefore('@').substringAfter(':', "0").toIntOrNull() ?: 0

    var message by mutableStateOf("")
    var confirm by mutableStateOf<Pair<String, () -> Unit>?>(null)
    var data by mutableStateOf(read(route))
        private set

    var revision by mutableIntStateOf(0)
    var haptic: () -> Unit = {}
    var mode by mutableIntStateOf(prefs.getInt("mode", 0))
        private set

    fun s(key: Int) = context.getString(key)

    private fun read(key: String) =
        runCatching { JSONObject(prefs.getString("draft/$key", "{}")!!) }.getOrDefault(JSONObject())

    fun get(key: String, default: String = "") = data.optString(key, default)

    fun int(key: String, default: Int = 0) = data.optInt(key, default)

    fun write(vararg changes: Pair<String, Any?>) {
        val copy = JSONObject(data.toString())
        for ((k, v) in changes) copy.put(k, v)
        replace(copy)
    }

    private fun replace(copy: JSONObject) {
        data = copy
        prefs.edit { putString("draft/$route", copy.toString()) }
    }

    fun clearEditor() {
        if (route == "editor") replace(JSONObject())
    }

    fun getDraftName() =
        read("editor").optString("name") +
            read("editor").optString("steps") +
            read("editor").optString("question") +
            read("editor").optString("goal")

    fun undoable(field: String, initial: String, next: String) {
        val current = get(field, initial)
        if (current == next) return
        write(field to next, "undo" to push("undo", current), "redo" to null)
    }

    private fun push(stack: String, entry: String) =
        (get(stack).split('\n').filter { it.isNotEmpty() } + ("~" + entry))
            .takeLast(24)
            .joinToString("\n")

    fun step(field: String, initial: String, from: String, to: String) {
        val history = get(from).split('\n')
        if (history.last().isEmpty()) return
        write(
            field to history.last().drop(1),
            from to history.dropLast(1).joinToString("\n"),
            to to push(to, get(field, initial)),
            "pin" to null,
            "selected" to null,
            "amount" to null,
            "node" to null,
        )
    }

    fun go(next: String) {
        audio.stop()
        message = ""
        if (next == "exit") {
            prefs.edit { putString("screen", "hub") }
            exit()
            return
        }
        route = next
        data = read(route)
        prefs.edit {
            putString("screen", next)
            if (':' in next) putString("last", next)
        }
    }

    fun back() =
        go(
            when {
                route == "hub" -> "exit"
                '@' in route || route == "editor" -> "teacher"
                ':' in route -> page
                else -> "hub"
            }
        )

    fun last() = prefs.getString("last", null)

    fun removeCopy(key: String) {
        prefs.edit { remove(key) }
        revision++
    }

    fun snapshots() = prefs.all.keys.filter { it.startsWith("work/") }.sortedDescending()

    fun save() {
        val key = "work/${System.currentTimeMillis()}/${java.util.UUID.randomUUID()}/$route"
        prefs.edit { putString(key, data.toString()) }
        message = s(R.string.vstem_copy_saved_on_this_phone)
    }

    fun reopen(key: String) {
        val saved = runCatching { JSONObject(prefs.getString(key, null)!!) }.getOrNull()
        if (saved == null) {
            message = s(R.string.vstem_cannot_read_this_copy_try_another)
            return
        }
        val destination = key.substringAfterLast('/')
        go(destination)
        if (data.length() > 0) save()
        replace(saved)
        message = s(R.string.vstem_opened_a_working_copy_original_kept)
    }

    fun reset() {
        confirm =
            s(R.string.vstem_save_a_copy_and_restart_this_activity) to
                {
                    save()
                    replace(JSONObject())
                    revision++
                }
    }

    fun setFeedback(value: Int) {
        audio.stop()
        mode = value
        prefs.edit { putInt("mode", value) }
    }

    fun cue(vararg hz: Double) {
        if (mode == 2) haptic()
        if (mode == 1 && !audio.touchExploration && !audio.quiet && !audio.playing)
            audio.playTones(hz.take(2).map { it.coerceIn(220.0, 880.0) })
    }

    fun repeat(text: String) {
        if (!audio.quiet && mode != 3) audio.read(text)
    }
}

@Composable
internal fun VirtualStem(audio: LabAudio, touch: Boolean, host: LabModel? = null, exit: () -> Unit) {
    val ctx = LocalContext.current
    val studio = remember(ctx, audio) { Studio(ctx, audio, exit) }
    val feedback = LocalHapticFeedback.current
    SideEffect {
        studio.haptic = { if (touch) feedback.performHapticFeedback(HapticFeedbackType.LongPress) }
    }
    DisposableEffect(studio) { onDispose { audio.stop() } }
    BackHandler { studio.back() }
    with(studio) {
        val title = title(route)
        Column(Modifier.widthIn(max = 620.dp).fillMaxSize().semantics { paneTitle = title }) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.weight(1f)) {
                    LinkAction(
                        if (route == "hub") s(R.string.vstem_home) else s(R.string.vstem_back)
                    ) {
                        back()
                    }
                }
                if (route != "hub")
                    Box(Modifier.weight(1f)) { LinkAction(s(R.string.vstem_studio)) { go("hub") } }
                Box(Modifier.weight(1f)) {
                    LinkAction(s(R.string.vstem_stop_sound)) { audio.stop() }
                }
            }
            HorizontalDivider()
            key(route, revision) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Display(title)
                    val registry = LocalActions.current
                    if (host != null && registry != null) {
                        VoicePanel(host, audio, registry, title, { back() }, { go("exit") }, null)
                    }
                    if (message.isNotEmpty()) Notice(message)
                    audio.error?.let { Notice(it, true) }
                    val assigned = if ('@' in route) lesson(route.substringAfter('@')) else null
                    assigned?.let { LessonHeader(it) }
                    when (route) {
                        "teacher" -> TeacherShelf()
                        "editor" -> Editor()
                        "hub" -> Landing()
                        "cues" -> CueLab()
                        "lab" ->
                            labs().forEachIndexed { i, l ->
                                Action(l.title, false) { go("lab:$i") }
                            }
                        "math" ->
                            formulas().forEachIndexed { i, f ->
                                Action(f.title, false) { go("math:$i") }
                            }
                        "diagram" ->
                            atlas().forEachIndexed { i, fig ->
                                Action(fig.title, false) { go("diagram:$i") }
                            }
                        "saved" -> Saved()
                        "circuit" ->
                            circuits().forEachIndexed { i, label ->
                                Action(label, i == 0) { go("circuit:$i") }
                            }
                        else ->
                            when (page) {
                                "circuit" -> CircuitLab()
                                "lab" -> PracticalLab()
                                "math" -> MathLab()
                                "diagram" -> Diagram()
                            }
                    }
                    assigned?.let { LessonResponse(it) }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
        confirm?.let { (label, action) ->
            ConfirmDialog(label, s(R.string.vstem_confirm), { confirm = null }) {
                confirm = null
                action()
            }
        }
    }
}

internal fun Studio.title(r: String): String =
    if ('@' in r) lesson(r.substringAfter('@'))?.name ?: title(r.substringBefore('@'))
    else
        when (r.substringBefore(':')) {
            "circuit" ->
                if (':' in r) circuits()[r.substringAfter(':').toInt()]
                else s(R.string.vstem_build_a_circuit)
            "diagram" ->
                if (':' in r) atlas()[r.substringAfter(':').toInt()].title
                else s(R.string.vstem_explore_a_diagram)
            "math" ->
                if (':' in r) formulas()[r.substringAfter(':').toInt()].title
                else s(R.string.vstem_mathematics_workspace)
            "lab" ->
                if (':' in r) labs()[r.substringAfter(':').toInt()].title
                else s(R.string.vstem_virtual_practicals)
            "teacher" -> s(R.string.vstem_teacher_lessons)
            "editor" -> s(R.string.vstem_lesson_editor)
            "cues" -> s(R.string.vstem_sound_and_touch)
            "saved" -> s(R.string.vstem_saved_work)
            else -> s(R.string.vstem_virtual_stem)
        }

@Composable
private fun Studio.Landing() {
    Body(s(R.string.vstem_offline_practice_simulations_only_no_sensor_readings))
    last()?.let { Action(s(R.string.vstem_continue_learning) + " · " + title(it)) { go(it) } }
    Panel {
        Schematic(setup(6), -1, -1)
        Action(title("circuit")) { go("circuit") }
        Body(s(R.string.vstem_wire_a_loop_predict_the_current_and_test_your_reasonin))
    }
    Action(title("diagram"), false) { go("diagram") }
    Action(title("lab"), false) { go("lab") }
    Action(title("math"), false) { go("math") }
    Action(title("teacher"), false) { go("teacher") }
    Action(title("saved"), false) { go("saved") }
    Action(title("cues"), false) { go("cues") }
}

@Composable
private fun Studio.Saved() {
    Body(s(R.string.vstem_copies_stay_on_this_phone_opening_one_first_saves_your))
    val items = snapshots()
    if (items.isEmpty()) Body(s(R.string.vstem_save_a_copy_inside_an_activity_to_see_it_here))
    for (key in items) {
        val stamp = DateFormat.getDateTimeInstance().format(Date(key.split('/')[1].toLong()))
        val label = title(key.substringAfterLast('/')) + " · " + stamp
        Panel {
            Action(label, false) { reopen(key) }
            LinkAction(s(R.string.vstem_delete_copy) + " · " + stamp) {
                confirm = label + " · " + s(R.string.vstem_delete_copy_alt) to { removeCopy(key) }
            }
        }
    }
}

@Composable
internal fun Studio.Field(key: String, label: String, initial: String = "", limit: Int = 500) {
    OutlinedTextField(
        get(key, initial),
        { if (it.length <= limit) write(key to it) },
        Modifier.fillMaxWidth(),
        label = { Text(label) },
    )
}

@Composable
internal fun Studio.History(field: String, initial: String) {
    PairActions(
        s(R.string.vstem_undo),
        s(R.string.vstem_redo),
        { step(field, initial, "undo", "redo") },
        { step(field, initial, "redo", "undo") },
        get("undo").isNotEmpty(),
        get("redo").isNotEmpty(),
    )
}

@Composable
internal fun Studio.predictionStep(objective: String): Boolean {
    Body(objective)
    val locked = int("locked") == 1
    if (!locked) {
        Field("prediction", s(R.string.vstem_my_prediction_and_why))
        Action(
            s(R.string.vstem_lock_prediction_and_explore),
            enabled = get("prediction").isNotBlank(),
        ) {
            write("locked" to 1)
        }
    } else Body(s(R.string.vstem_my_prediction) + " · " + get("prediction"))
    return locked
}

@Composable
internal fun Studio.Review(observation: String, lesson: String, ready: Boolean = true) {
    Label(s(R.string.vstem_observation_and_review))
    Action(s(R.string.vstem_record_this_result), false, ready) {
        if (get("observed").isNotBlank()) save()
        write("observed" to observation, "done" to 0, "observedState" to get("board"))
    }
    if (get("observed").isNotBlank()) {
        Body(get("observed"))
        if (get("observed") != observation)
            Notice(s(R.string.vstem_the_setup_changed_this_observation_is_from_the_earlier))
        Field("why", s(R.string.vstem_how_does_the_evidence_support_or_change_your_predictio))
        Action(s(R.string.vstem_review_explanation), enabled = get("why").isNotBlank()) {
            write("done" to 1, "review" to get("why"))
            save()
        }
        if (int("done") == 1) {
            Notice(s(R.string.vstem_completed) + " · " + get("review"))
            Body(lesson)
        }
    }
    Footer()
}

@Composable
internal fun Studio.Footer() {
    PairActions(s(R.string.vstem_save_a_copy), s(R.string.vstem_restart), { save() }, { reset() })
}
