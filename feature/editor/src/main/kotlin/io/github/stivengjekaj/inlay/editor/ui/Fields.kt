package io.github.stivengjekaj.inlay.editor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.editor.LocalExtraReferences
import io.github.stivengjekaj.inlay.editor.References
import io.github.stivengjekaj.inlay.expr.Expr
import io.github.stivengjekaj.inlay.expr.ExprException
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.SpecException

/** The eight colors under each color field. */
val Palette = listOf(0xFF15171C, 0xFFEEEAE0, 0xFFF4B23E, 0xFF6FC3B2, 0xFFE5484D, 0xFF3A5BA0, 0xFF9A9CA3, 0x00000000).map { ArgbColor(it.toInt()) }

/** A text field for a number. It sends a value only when the text is a number. */
@Composable
fun NumberField(label: String, value: Float, onValue: (Float) -> Unit, modifier: Modifier = Modifier) {
    var text by remember(value) { mutableStateOf(formatNumber(value)) }
    OutlinedTextField(
        value = text,
        onValueChange = { t ->
            text = t
            t.toFloatOrNull()?.let(onValue)
        },
        label = { Text(label) },
        singleLine = true,
        isError = text.toFloatOrNull() == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

fun formatNumber(v: Float): String = if (v == Math.round(v).toFloat()) Math.round(v).toString() else "%.2f".format(v)

/** A text field for a color as #AARRGGBB, a swatch, and the palette. */
@Composable
fun ColorField(label: String, color: ArgbColor, onColor: (ArgbColor) -> Unit, modifier: Modifier = Modifier) {
    var text by remember(color) { mutableStateOf(color.toString()) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(36.dp).background(Color(color.argb), CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
            OutlinedTextField(
                value = text,
                onValueChange = { t ->
                    text = t
                    parseColor(t)?.let(onColor)
                },
                label = { Text(label) },
                singleLine = true,
                isError = parseColor(text) == null,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Palette.forEach { c ->
                Box(
                    Modifier.size(28.dp).background(Color(c.argb), CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { onColor(c) }
                )
            }
        }
    }
}

private fun parseColor(text: String): ArgbColor? = try {
    ArgbColor.parse(text.trim())
} catch (e: SpecException) {
    null
}

/** A row of chips: one choice from a few. */
@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (value, label) -> FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(label) }) }
    }
}

/**
 * A field that a person can turn into a binding. Without a binding it shows [constant]. With one it shows the
 * expression, a picker of source names, and the parse error, if there is one.
 */
@Composable
fun Bindable(label: String, expression: String?, onExpression: (String?) -> Unit, constant: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (expression == null) constant() else BindingField(label, expression, onExpression)
            }
            TextButton(onClick = { onExpression(if (expression == null) "" else null) }) {
                Text(if (expression == null) "Bind" else "Unbind")
            }
        }
    }
}

@Composable
private fun BindingField(label: String, expression: String, onExpression: (String?) -> Unit) {
    var text by remember(expression) { mutableStateOf(expression) }
    var picker by remember { mutableStateOf(false) }
    val error = remember(text) {
        if (text.isBlank()) {
            null
        } else {
            try {
                Expr.parse(text)
                null
            } catch (e: ExprException) {
                e.message
            }
        }
    }
    Column {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                onExpression(it)
            },
            label = { Text("$label (expression)") },
            isError = error != null,
            supportingText = { Text(error ?: "Uses the values of the phone. Tap Source to add a name.") },
            modifier = Modifier.fillMaxWidth()
        )
        Box {
            TextButton(onClick = { picker = true }) { Text("Source") }
            DropdownMenu(expanded = picker, onDismissRequest = { picker = false }) {
                (References.all + LocalExtraReferences.current).forEach { ref ->
                    DropdownMenuItem(
                        text = { Text("${ref.label}  (${ref.name})") },
                        onClick = {
                            picker = false
                            val next = if (text.isBlank()) ref.name else "$text ${ref.name}"
                            text = next
                            onExpression(next)
                        }
                    )
                }
            }
        }
    }
}
