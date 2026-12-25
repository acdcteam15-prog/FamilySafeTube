package com.example.familysafetube.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familysafetube.R
import com.example.familysafetube.SettingsSteps
import com.example.familysafetube.TimeRules

// The building blocks of the Settings pages: one look for every row, large touch areas, nothing to type.

/** Numbers and times always read left to right, also inside Arabic text. */
internal fun ltr(text: String): String = "\u2066$text\u2069"

/** A rounded card with an optional small title above it. */
@Composable
internal fun SettingsGroup(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        if (title != null) Text(
            title, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, bottom = 6.dp).semantics { heading() }
        )
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 6.dp), content = content)
        }
    }
}

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

@Composable
private fun RowScope.Labels(title: String, hint: String?) {
    Column(Modifier.weight(1f).padding(end = 12.dp)) {
        Text(title, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
        if (hint != null) Text(hint, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ToggleRow(title: String, checked: Boolean, hint: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Labels(title, hint)
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A row that opens something. [icon] sits on a small coloured tile. */
@Composable
internal fun LinkRow(title: String, icon: String? = null, hint: String? = null, selected: Boolean = false, onClick: () -> Unit) {
    val chevron = if (LocalLayoutDirection.current == LayoutDirection.Rtl) "‹" else "›"
    Row(
        Modifier.fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) { Text(icon, fontSize = 21.sp, modifier = Modifier.clearAndSetSemantics { }) }
            Spacer(Modifier.width(14.dp))
        }
        Labels(title, hint)
        Text(chevron, fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clearAndSetSemantics { })
    }
}

/** A value between a round minus and a round plus button. Tapping the value does [onValue] (when there is one). */
@Composable
internal fun StepRow(title: String, value: String, hint: String? = null, onValue: (() -> Unit)? = null, onStep: (up: Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Labels(title, hint)
        StepButton("−", stringResource(R.string.settings_less, title)) { onStep(false) }
        Text(
            value, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            color = if (onValue != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.widthIn(min = 76.dp).clip(RoundedCornerShape(10.dp))
                .then(if (onValue != null) Modifier.clickable(role = Role.Button, onClick = onValue) else Modifier)
                .padding(horizontal = 6.dp, vertical = 10.dp)
        )
        StepButton("+", stringResource(R.string.settings_more, title)) { onStep(true) }
    }
}

@Composable
private fun StepButton(sign: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(sign, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clearAndSetSemantics { })
    }
}

/** A time of day ("20:00"): minus / plus 15 minutes, or tap it for the phone's clock. */
@Composable
internal fun TimeRow(title: String, time: String, onChange: (String) -> Unit) {
    val ctx = LocalContext.current
    val minutes = TimeRules.parseMinutes(time) ?: 0
    StepRow(
        title, ltr(TimeRules.format(minutes)),
        onValue = {
            TimePickerDialog(ctx, { _, hour, minute -> onChange(TimeRules.format(hour * 60 + minute)) }, minutes / 60, minutes % 60, true).show()
        }
    ) { up -> onChange(TimeRules.format(SettingsSteps.time(minutes, up))) }
}

/** One of a few choices as a row of pills (scrolls sideways when they do not fit). */
@Composable
internal fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, title: String? = null, onPick: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        if (title != null) Text(title, fontSize = 16.sp, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) { for ((value, label) in options) Pill(label, value == selected) { onPick(value) } }
    }
}

@Composable
internal fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 44.dp).clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}
