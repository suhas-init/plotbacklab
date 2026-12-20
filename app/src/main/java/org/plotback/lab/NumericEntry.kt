package org.plotback.lab

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal

private val decimalSyntax = Regex("""[+-]?(?:\d+(?:[.,]\d*)?|[.,]\d+)""")
private val integerSyntax = Regex("""[0-9]{1,4}""")

internal fun coordinate(value: String): Double? {
    val input = value.trim()
    if (input.length > 16 || !decimalSyntax.matches(input)) return null
    val exact = input.replace(',', '.').toBigDecimalOrNull() ?: return null
    val number = exact.toDouble()
    return number.takeIf { it.isFinite() && BigDecimal.valueOf(it).compareTo(exact) == 0 }
}

internal fun millimetres(value: String): Int? = value.trim().takeIf(integerSyntax::matches)?.toInt()

@Composable
fun NumericEntry(draft: Draft, label: String, integer: Boolean, unit: String) {
    val focus = LocalFocusManager.current
    val text = draft.text
    val valid = if (integer) millimetres(text) != null else coordinate(text) != null
    val invalid = text.isNotEmpty() && !valid
    val reason = if (integer) "Use one to four digits, 0 to 9999." else
        tr("Use a decimal number with a dot or comma, up to 16 characters.", "बिंदु या अल्पविराम सहित अधिकतम 16 अक्षरों की दशमलव संख्या लिखें।")
    Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold)
    OutlinedTextField(text, { draft.text = it }, modifier = Modifier.fillMaxWidth().anchor("coordinate-" + label.first()).semantics {
        contentDescription = label
        if (invalid) error(reason)
    }, singleLine = true, isError = invalid, shape = controlShape,
        textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp,
            lineHeight = 32.sp, fontFeatureSettings = "tnum"),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            errorContainerColor = MaterialTheme.colorScheme.errorContainer
        ),
        keyboardOptions = KeyboardOptions(keyboardType = if (integer) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        supportingText = if (invalid) ({ Text(reason) }) else null)
    LinkAction(if (draft.buttons) tr("Hide value controls", "मान के बटन छिपाएँ") else tr("Adjust without keyboard", "बिना कीबोर्ड के बदलें")) {
        focus.clearFocus()
        draft.buttons = !draft.buttons
    }
    if (!draft.buttons) return
    val input = if (text.isEmpty()) BigDecimal.ZERO else if (valid)
        text.trim().replace(',', '.').toBigDecimal() else null
    fun update(value: BigDecimal): String? {
        val result = value.stripTrailingZeros().toPlainString()
        return result.takeIf { if (integer) millimetres(it) != null else coordinate(it) != null }
    }
    val steps = if (integer) listOf("1", "10", "100", "1000") else listOf("1", "0.1", "0.01", "10")
    val amount = draft.step.toBigDecimal()
    val up = input?.let { update(it + amount) }
    val down = input?.let { update(it - amount) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (input != null) Notice(tr("Draft ", "मसौदा ") + "${input.toPlainString()} $unit")
        val next = steps[(steps.indexOf(draft.step) + 1) % steps.size]
        Action(tr("Step ${draft.step} · change to $next", "कदम ${draft.step} · $next करें"), false) { draft.step = next }
        PairActions(tr("Add ${draft.step}", "${draft.step} जोड़ें"), tr("Subtract ${draft.step}", "${draft.step} घटाएँ"),
            { draft.text = requireNotNull(up) }, { draft.text = requireNotNull(down) }, up != null, down != null)
        PairActions(tr("Set zero", "शून्य रखें"), tr("Reset draft", "मसौदा मिटाएँ"), { draft.text = "0" }, { draft.text = "" })
    }
}
