package org.plotback.lab.virtualstem

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.content.edit
import java.util.UUID
import kotlinx.coroutines.*
import org.plotback.lab.*
import org.plotback.lab.R

private fun Studio.template() =
    runCatching {
            Lesson(
                get("name").trim(),
                get("target", "lab:0"),
                get("goal").trim(),
                get("steps").trim(),
                get("question").trim(),
            )
        }
        .getOrNull()

private fun Studio.copyIntoEditor(pack: Lesson) {
    go("editor")
    write(
        "name" to pack.name,
        "target" to pack.target,
        "goal" to pack.goal,
        "steps" to pack.steps,
        "question" to pack.question,
        "preview" to 0,
        "group" to null,
    )
}

internal fun Studio.lessons() =
    prefs.all.keys.filter { it.startsWith("lesson/") }.sortedDescending()

internal fun Studio.lesson(key: String): Lesson? =
    prefs.getString("lesson/$key", null)?.let { runCatching { Lesson.parse(it) }.getOrNull() }

internal fun Studio.publishLocal(pack: Lesson) {
    val token = "${System.currentTimeMillis()}-${UUID.randomUUID()}"
    prefs.edit { putString("lesson/$token", pack.json()) }
    go("teacher")
    revision++
    message = s(R.string.vstem_lesson_saved_on_this_phone)
}

@Composable
private fun Studio.Preview(pack: Lesson) {
    Label(pack.name)
    SourceLabel(title(pack.target))
    Body(pack.goal)
    Body(pack.steps)
    Body(pack.question)
}

@Composable
internal fun Studio.TeacherShelf() {
    val scope = rememberCoroutineScope()
    var incoming by remember { mutableStateOf<Lesson?>(null) }
    var busy by remember { mutableStateOf(false) }
    val importer =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                scope.launch {
                    busy = true
                    try {
                        incoming =
                            withContext(Dispatchers.IO) {
                                requireNotNull(context.contentResolver.openInputStream(uri)).use {
                                    Lesson.read(it)
                                }
                            }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        message =
                            s(R.string.vstem_cannot_open_lesson_choose_a_plotback_lesson_json_up_to)
                    } finally {
                        busy = false
                    }
                }
        }
    Body(s(R.string.vstem_prepare_a_prompt_linked_to_one_activity_only_the_lesso))
    Action(s(R.string.vstem_create_or_resume_a_lesson)) { go("editor") }
    Action(s(R.string.vstem_import_lesson), false, !busy) {
        try {
            importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
        } catch (_: android.content.ActivityNotFoundException) {
            message = s(R.string.vstem_file_picker_unavailable_enter_the_lesson_manually)
        }
    }
    incoming?.let { pack ->
        Panel {
            Label(s(R.string.vstem_review_imported_instructions_before_saving_virtual_act))
            Preview(pack)
            PairActions(
                s(R.string.vstem_keep_lesson),
                s(R.string.vstem_discard_import),
                {
                    publishLocal(pack)
                    incoming = null
                },
                { incoming = null },
            )
        }
    }
    for (key in lessons()) {
        val token = key.substringAfter('/')
        val pack = lesson(token) ?: continue
        Panel {
            Preview(pack)
            Action(s(R.string.vstem_start_lesson) + " · " + pack.name) {
                go(pack.target + "@" + token)
            }
            LinkAction(s(R.string.vstem_edit_a_copy) + " · " + pack.name) {
                if (getDraftName().isNotBlank())
                    confirm =
                        s(R.string.vstem_replace_the_editor_draft_saved_lessons_stay_unchanged) to
                            {
                                copyIntoEditor(pack)
                            }
                else copyIntoEditor(pack)
            }
            ExportButton(
                s(R.string.vstem_export_lesson) + " · " + pack.name,
                "application/json",
                "PlotBack-lesson.json",
            ) {
                it.write(pack.json().toByteArray())
            }
        }
    }
}

@Composable
internal fun Studio.Editor() {
    val pack = template()
    if (int("preview") == 1 && pack != null) {
        Panel { Preview(pack) }
        Action(s(R.string.vstem_save_new_lesson)) {
            clearEditor()
            publishLocal(pack)
        }
        Action(s(R.string.vstem_continue_editing), false) {
            write("preview" to 0)
            revision++
        }
    } else {
        Field("name", s(R.string.vstem_lesson_title), limit = 80)
        Label(s(R.string.vstem_activity) + " · " + title(get("target", "lab:0")))
        for (group in listOf("circuit", "lab", "diagram", "math")) {
            Action(title(group), false) {
                write("group" to if (get("group") == group) "" else group)
            }
            if (get("group") == group) {
                for (dest in Lesson.targets.filter { it.startsWith("$group:") }) {
                    Option(title(dest), get("target", "lab:0") == dest) {
                        write("target" to dest, "group" to "")
                    }
                }
            }
        }
        Field("goal", s(R.string.vstem_learning_objective))
        Field("steps", s(R.string.vstem_instructions_for_the_virtual_activity))
        Field("question", s(R.string.vstem_reflection_question))
        Body(s(R.string.vstem_complete_all_four_fields_to_preview_use_only_the_virtu))
        Action(s(R.string.vstem_preview_lesson), enabled = pack != null) {
            write("preview" to 1)
            revision++
        }
    }
}

@Composable
internal fun Studio.LessonHeader(pack: Lesson) {
    Panel {
        Label(pack.name)
        Body(pack.goal)
        Body(pack.steps)
        Body(pack.question)
    }
}

@Composable
internal fun Studio.LessonResponse(pack: Lesson) {
    Panel {
        Label(pack.question)
        Field("response", s(R.string.vstem_my_response_for_the_teacher))
        Action(s(R.string.vstem_save_lesson_response), enabled = get("response").isNotBlank()) {
            write("submitted" to get("response"), "lessonDone" to 1)
            save()
        }
        if (int("lessonDone") == 1)
            Notice(s(R.string.vstem_saved_response) + " · " + get("submitted"))
    }
}
