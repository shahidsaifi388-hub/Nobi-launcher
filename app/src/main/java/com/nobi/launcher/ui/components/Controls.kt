package com.nobi.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun Page(title: String, onBack: () -> Unit, scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onBack) { Text("← Back") }
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
            }
            val body = if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier
            Column(body.fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun Heading(text: String) =
    Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))

@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text("$label  ${"%.2f".format(value)}")
        Slider(value, onChange, valueRange = range, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
fun <T> Chips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { FilterChip(it == selected, { onSelect(it) }, { Text(label(it)) }) }
    }
}

private val COLORS = listOf(
    "White" to 0xFFFFFFFF, "Grey" to 0xFF9E9E9E, "Black" to 0xFF000000, "Ivory" to 0xFFF3E9D2,
    "Ice" to 0xFFBFE3FF, "Sage" to 0xFFB8D8BA, "Sand" to 0xFFE0B96A, "Rose" to 0xFFF2B5C4,
)

@Composable
fun ColorRow(label: String, selected: Long, onSelect: (Long) -> Unit) {
    Text(label, Modifier.padding(top = 8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        COLORS.forEach { (name, argb) ->
            Box(
                Modifier.size(48.dp).clickable { onSelect(argb) }.semantics { contentDescription = "$label $name" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(if (selected == argb) 36.dp else 26.dp)
                        .background(Color(argb), CircleShape)
                        .border(1.dp, Color.Gray, CircleShape),
                )
            }
        }
    }
}
