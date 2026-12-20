package org.plotback.lab

import androidx.compose.runtime.*
import org.plotback.lab.examcorner.*

internal data class SpokenAction(val label: String, val key: String, val choice: Boolean, val run: () -> Unit)
internal class VoiceActions(val session: VoiceSession = VoiceSession()) {
    var science = false
    var recognizer: Recognizer? = null
    var cancelTurn: (() -> Unit)? = null
    val controls = linkedMapOf<Any, SpokenAction>()
    // A dialog has its own window and its own controls. Only its registry may dispatch.
    var dialog by mutableStateOf<VoiceActions?>(null)
    fun snapshot(): List<SpokenAction> = dialog?.snapshot() ?: controls.values.toList()
}

internal val LocalActions = staticCompositionLocalOf<VoiceActions?> { null }

// A registration has exactly the lifetime of its enabled touch control.
@Composable
internal fun RegisterVoice(label: String, key: String = label, choice: Boolean = false, run: () -> Unit) {
    val registry = LocalActions.current ?: return
    val slot = remember { Any() }
    val latest by rememberUpdatedState(run)
    val execute = remember { { latest() } }
    DisposableEffect(registry) { onDispose { registry.controls.remove(slot) } }
    SideEffect { registry.controls[slot] = SpokenAction(label, key, choice, execute) }
}

internal fun words(text: String) = text.lowercase().map {
    if (it.isDigit()) it.digitToInt().digitToChar() else it
}.joinToString("").replace(Regex("[^\\p{L}\\p{M}0-9]+"), " ").trim()

private val numbers = listOf("one first एक पहला पहली पहले", "two second दो दूसरा दूसरी दूसरे",
    "three third तीन तीसरा तीसरी", "four fourth चार चौथा", "five fifth पाँच पांच", "six sixth छह छः",
    "seven seventh सात", "eight eighth आठ", "nine ninth नौ", "ten tenth दस",
    "eleven ग्यारह", "twelve बारह", "thirteen तेरह", "fourteen चौदह", "fifteen पंद्रह",
    "sixteen सोलह", "seventeen सत्रह", "eighteen अठारह", "nineteen उन्नीस", "twenty बीस")
private val numberPattern = Regex("(?:(?:select |choose )?(?:the )?(?:option |विकल्प |number |नंबर )?)([^ ]+)(?: option| विकल्प)?(?: चुनें| चुनो)?")
private val aliases = listOf(
    "open science|open science challenge|start the challenge|science challenge|science open|विज्ञान चुनौती खोलें|विज्ञान चुनौती",
    "open virtual|आभासी प्रयोगशाला खोलें|open virtual stem|virtual stem|वर्चुअल स्टेम खोलें|वर्चुअल स्टेम",
    "open circuit|build a circuit|परिपथ बनाएँ|परिपथ खोलें",
    "open diagrams|explore a diagram|आरेख खोजें|आरेख खोलें",
    "open math|mathematics workspace|गणित कार्यक्षेत्र|गणित खोलें",
    "open simulations|virtual practicals|आभासी प्रयोग|आभासी प्रयोग खोलें",
    "open lessons|teacher lessons|शिक्षक के पाठ|पाठ खोलें",
    "read section|भाग सुनें", "read comparison|तुलना सुनें",
    "resume investigation|science resume|जाँच जारी रखें",
    "read evidence|science evidence|प्रमाण सुनें",
    "read point|replay this point|यह बिंदु दोहराएँ",
    "read entire investigation|पूरी जाँच सुनें",
    "example sheet|try the example sheet|उदाहरण शीट आज़माएँ",
    "make checklist|i checked the text make my checklist|मैंने पाठ जाँच लिया मेरी चेकलिस्ट बनाएँ|चेकलिस्ट बनाएँ",
    "mark step done|चरण पूरा चिह्नित करें|चरण पूरा",
    "read step|read this step aloud|यह चरण पढ़कर सुनाएँ|चरण सुनाएँ",
    "save checklist|save checklist on this phone|चेकलिस्ट इस फ़ोन पर सहेजें|चेकलिस्ट सहेजें",
    "finish checklist|चेकलिस्ट समाप्त करें",
    "save investigation|save report and review|रिपोर्ट सहेजें और समीक्षा करें|जाँच सहेजें",
    "time left|remaining time|how much time is left|कितना समय बचा है|समय बताओ",
    "dictate answer|answer by voice|आवाज़ से उत्तर दें|उत्तर बोलें",
    "skip|skip question|प्रश्न छोड़ें|छोड़ें", "timed practice|समय वाला अभ्यास|समयबद्ध अभ्यास",
    "read results|read my results aloud|मेरे परिणाम पढ़कर सुनाएँ|परिणाम सुनाएँ",
    "ten minutes|10 minutes|10 मिनट", "twenty minutes|20 minutes|20 मिनट",
    "thirty minutes|30 minutes|30 मिनट", "forty five minutes|45 minutes|45 मिनट",
    "compare readings|compare points|रीडिंग की तुलना करें|बिंदुओं की तुलना करें",
    "open experiments|experiments|प्रयोग खोलें|सभी प्रयोग|all experiments",
    "open pendulum|pendulum|लोलक खोलें|पेंडुलम खोलें|pendulum lab",
    "open light|measure light|प्रकाश खोलें", "open angle|measure an angle|कोण खोलें",
    "open activities|activity sheets|गतिविधि खोलें", "open worksheet|lab sheet checklist|कार्यपत्रक खोलें",
    "open duo|two phone pendulum|डुओ खोलें", "open evidence|evidence challenge|साक्ष्य खोलें",
    "open study|pendulum study|लोलक अध्ययन खोलें", "open camera|motion tracker|कैमरा खोलें",
    "open data|explore a data table|तालिका खोलें", "next point|अगला बिंदु", "previous point|पिछला बिंदु",
    "open pitch|pitch|पिच खोलें|pitch lab", "open examination|open exam|परीक्षा खोलें|practise an exam",
    "start practice|science practice|begin practice|अभ्यास शुरू करें|अभ्यास शुरू करो|play a pair|start simulation|next pair",
    "review|समीक्षा|समीक्षा करें|review all answers|सभी उत्तरों की समीक्षा करें|read result",
    "next|science next|next region|next section|अगला भाग|next step|अगला चरण|आगे|अगला", "previous|previous region|previous section|पिछला भाग|पीछे|पिछला",
    "highest point|jump to highest|सबसे ऊँचा बिंदु|सबसे ऊँचे पर जाएँ",
    "lowest point|jump to lowest|सबसे नीचा बिंदु|सबसे नीचे पर जाएँ",
    "play graph|read graph|ग्राफ पढ़ें|ग्राफ़ बजाएँ|ग्राफ़ पढ़ें",
    "change answer|cancel this draft|उत्तर बदलें|यह मसौदा रद्द करें",
    "capture reading|save reading|माप सहेजें|रीडिंग सहेजें", "start measurement|repeat measurement|start measuring|माप दोहराएँ",
    "open tutor|ask about this experiment|सहायक खोलें|इस प्रयोग के बारे में पूछें", "the same|same|समान|वैसा ही",
    "higher|ऊँचा|ऊंचा", "lower|नीचा", "resume|जारी रखें|resume practice|अभ्यास फिर शुरू करें|start measuring",
    "pause|रोकें|pause simulation|pause measuring|माप रोकें", "confirm|confirm this answer|इस उत्तर की पुष्टि करें"
).map { it.split('|') }

internal fun SpokenAction.needsConfirmation(science: Boolean) =
    key in setOf("science.commit","science.save") || (science && choice)

internal fun resolveVoice(raw: String, actions: List<SpokenAction>): SpokenAction? {
    val q = words(raw).removePrefix("please ")
    if (q.isEmpty()) return null
    if (q == "submit" || q.startsWith("submit ") || q.startsWith("जमा कर")) return null
    val n = numberPattern.matchEntire(q)?.groupValues?.get(1)
    if (n != null) {
        val index = n.toIntOrNull()?.minus(1) ?: numbers.indexOfFirst { n in it.split(' ') }
        if (index >= 0) return actions.filter { it.choice }.ifEmpty { actions }.getOrNull(index)
    }
    if (q == "open saved work" || q == "open saved" || q == "सहेजा काम खोलें") return actions.filter { it.key == "saved" || it.label in listOf("Saved work", "सहेजा हुआ काम") }.singleOrNull()
    if (q == "graph tools") return actions.singleOrNull { it.label.startsWith("Graph tools:") }
    val terms = aliases.firstOrNull { q in it } ?: listOf(q, q.removePrefix("open ").removeSuffix(" खोलें"))
    if (q in listOf("compare readings","रीडिंग की तुलना करें","मापों की तुलना करें")) {
        actions.singleOrNull { it.label == "Read comparison" || it.label == "तुलना सुनें" }?.let { return it }
    }
    if (q in listOf("next","अगला","आगे","save investigation","जाँच सहेजें")) {
        val saving = q == "save investigation" || q == "जाँच सहेजें"
        actions.singleOrNull { it.key == "science.save" || (!saving && it.key == "science.commit") }?.let { return it }
    }
    val exact = actions.filter { words(it.label) == q || words(it.key) == q }
    return exact.ifEmpty { actions.filter { words(it.label) in terms || words(it.key) in terms } }.singleOrNull()
}

// A late result must never apply to a different screen or a subsequent turn.
internal class CommandTurns(private val engine: Recognizer, private val now: () -> Long) {
    private var serial = 0L
    fun cancel() { serial++; engine.cancel() }
    fun begin(accept: (String?) -> Unit) {
        cancel()
        val id = serial
        val started = now()
        fun finish(text: String?) {
            if (id != serial) return
            serial++
            accept(text?.takeIf { now() - started in 0..10000 })
        }
        engine.listen({ s, confidence -> finish(s.takeIf { confidence == null || confidence >= .55f }) }, { finish(null) })
    }
}
