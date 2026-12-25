package com.example.familysafetube.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familysafetube.CategoryRow
import com.example.familysafetube.Digits
import com.example.familysafetube.GateGuard
import com.example.familysafetube.GateMethod
import com.example.familysafetube.GateRules
import com.example.familysafetube.GateStart
import com.example.familysafetube.ImageCategoryStore
import com.example.familysafetube.PhoneLock
import com.example.familysafetube.PinStore
import com.example.familysafetube.R
import com.example.familysafetube.UsageTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun waitText(ctx: android.content.Context, seconds: Long): String =
    if (seconds < 60) ctx.getString(R.string.wait_seconds, seconds.toInt())
    else ctx.getString(R.string.wait_minutes, ((seconds + 59) / 60).toInt())

// ═════════════════════════════════════════════════════════════════════════════
// Parental gate
// ═════════════════════════════════════════════════════════════════════════════
private enum class GateStage { PHONE, CHOICE, PIN, MATH }

/**
 * Parent verification. First choice is the phone's own lock (face, fingerprint or the phone PIN) when the phone has one
 * and the parent has not switched it off; otherwise (or after "Other ways") the app PIN or a very easy maths question.
 * The maths fallback stays available even when a PIN is set (it is the PIN-recovery path). A wrong PIN / maths answer
 * is counted by [GateGuard]; after three, the PIN and maths lock with an escalating, persistent delay (the phone lock
 * stays usable: it has its own protection).
 */
@Composable
fun ParentGate(onSuccess: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current

    val phoneOn = remember { PhoneLock.isOn(ctx) }
    val hasPin = remember { PinStore.hasPin(ctx) }
    val lockMs = remember { GateGuard.remainingLockMs(ctx) }
    val gateOpen = GateRules.gateOpenForAttempts(lockMs, phoneOn)

    // Locked out (and no phone lock to fall back on)? Tell the parent and close straight away.
    LaunchedEffect(Unit) {
        if (!gateOpen) {
            Toast.makeText(ctx, ctx.getString(R.string.gate_still_locked, waitText(ctx, lockMs / 1000)), Toast.LENGTH_LONG).show()
            UsageTracker.recordLockAttempt(ctx)
            onDismiss()
        }
    }
    if (!gateOpen) return

    var stage by remember {
        mutableStateOf(
            when (GateRules.start(phoneOn, hasPin)) {
                GateStart.PHONE -> GateStage.PHONE
                GateStart.CHOICE -> GateStage.CHOICE
                GateStart.MATH -> GateStage.MATH
            }
        )
    }

    fun failed() {
        UsageTracker.recordLockAttempt(ctx)
        val lockSecs = GateGuard.recordFailure(ctx)
        val msg = if (lockSecs > 0) ctx.getString(R.string.gate_locked, waitText(ctx, lockSecs.toLong()))
                  else ctx.getString(R.string.gate_wrong, GateGuard.attemptsLeft(ctx))
        Toast.makeText(ctx, msg, if (lockSecs > 0) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
        onDismiss()
    }
    fun passed() {
        GateGuard.recordSuccess(ctx)
        onSuccess()
    }

    when (stage) {
        GateStage.PHONE -> {
            // The phone shows its own prompt; this screen draws nothing while it is up.
            LaunchedEffect(Unit) {
                val activity = PhoneLock.activityOf(ctx)
                if (activity == null) {
                    if (lockMs > 0) {
                        Toast.makeText(ctx, ctx.getString(R.string.gate_still_locked, waitText(ctx, lockMs / 1000)), Toast.LENGTH_LONG).show()
                        onDismiss()
                    } else {
                        stage = GateStage.CHOICE
                    }
                    return@LaunchedEffect
                }
                PhoneLock.prompt(activity) { ok, error ->
                    when {
                        ok -> passed()
                        // PIN / maths are locked out for now: only the phone lock was possible, so close.
                        lockMs > 0 -> {
                            Toast.makeText(ctx, error ?: ctx.getString(R.string.gate_still_locked, waitText(ctx, lockMs / 1000)), Toast.LENGTH_LONG).show()
                            onDismiss()
                        }
                        else -> {
                            if (error != null) Toast.makeText(ctx, error, Toast.LENGTH_LONG).show()
                            stage = GateStage.CHOICE
                        }
                    }
                }
            }
        }

        GateStage.CHOICE -> AlertDialog(
            onDismissRequest = onDismiss,
            icon = { AppLogo(Modifier.size(56.dp)) },
            title = { Text(stringResource(R.string.gate_title)) },
            text = {
                Column {
                    for (method in GateRules.methods(phoneOn, hasPin)) {
                        when (method) {
                            GateMethod.PHONE -> TextButton(onClick = { stage = GateStage.PHONE }) { Text(stringResource(R.string.gate_choose_phone)) }
                            GateMethod.PIN -> TextButton(onClick = { stage = GateStage.PIN }) { Text(stringResource(R.string.gate_choose_pin)) }
                            GateMethod.MATH -> TextButton(onClick = { stage = GateStage.MATH }) { Text(stringResource(R.string.gate_choose_math)) }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
        )

        GateStage.PIN -> {
            var pin by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.gate_pin_title)) },
                text = {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            if (it.length <= 4 && it.all(Char::isDigit)) {
                                pin = Digits.latin(it)
                                if (pin.length == 4) { if (PinStore.verify(ctx, pin)) passed() else failed() }
                            }
                        },
                        label = { Text(stringResource(R.string.gate_pin_hint)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                },
                dismissButton = {
                    TextButton(onClick = { stage = GateStage.MATH }) { Text(stringResource(R.string.gate_use_math)) }
                }
            )
        }

        GateStage.MATH -> {
            var challenge by remember { mutableStateOf(GateRules.mathChallenge()) }
            var answer by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.gate_math_title)) },
                text = {
                    Column {
                        // The sum is always written left-to-right (also in Arabic), so "14 − 6" is never shown back to front.
                        Text(
                            stringResource(R.string.gate_math_question, "\u2066" + challenge.first + "\u2069"),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = answer,
                            onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) answer = Digits.latin(it) },
                            label = { Text(stringResource(R.string.gate_answer_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        TextButton(onClick = { challenge = GateRules.mathChallenge(); answer = "" }) {
                            Text(stringResource(R.string.gate_new_question))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { if (answer.trim() == challenge.second.toString()) passed() else failed() }) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// PIN management
// ═════════════════════════════════════════════════════════════════════════════
@Composable
fun PinMenuDialog(onDismiss: () -> Unit, onCreate: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pin_menu_title)) },
        text = {
            Column {
                TextButton(onClick = onCreate) { Text(stringResource(R.string.pin_set_new)) }
                if (PinStore.hasPin(ctx)) {
                    TextButton(onClick = {
                        PinStore.removePin(ctx)
                        Toast.makeText(ctx, ctx.getString(R.string.pin_removed), Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }) { Text(stringResource(R.string.pin_remove)) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
fun PinCreateDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pin_create_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = pin1, onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin1 = Digits.latin(it) },
                    label = { Text(stringResource(R.string.pin_new_hint)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin2, onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin2 = Digits.latin(it) },
                    label = { Text(stringResource(R.string.pin_confirm_hint)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pin1.length != 4 || !pin1.all(Char::isDigit) ->
                        Toast.makeText(ctx, ctx.getString(R.string.pin_err_digits), Toast.LENGTH_SHORT).show()
                    pin1 != pin2 ->
                        Toast.makeText(ctx, ctx.getString(R.string.pin_err_match), Toast.LENGTH_SHORT).show()
                    else -> {
                        PinStore.setPin(ctx, pin1)
                        Toast.makeText(ctx, ctx.getString(R.string.pin_saved), Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                }
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
fun ClearStorageDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.clear_title)) },
        text = { Text(stringResource(R.string.clear_message)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_clear)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

// ═════════════════════════════════════════════════════════════════════════════
// Images: category picker
// ═════════════════════════════════════════════════════════════════════════════
/** The picture folders as big tiles, each with one of its own pictures on it. Folders without pictures are left out. */
@Composable
fun CategoryPickerDialog(onPick: (displayName: String, syncCategory: String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    // the four built-in categories and every folder the parent added in Drive, alphabetical with Other last, with picture counts
    val rows by produceState<List<Pair<CategoryRow, String>>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            ImageCategoryStore.rows(ctx).filter { it.count > 0 }.map { it to ImageCategoryStore.cover(ctx, it.id) }
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(0.94f).heightIn(max = 760.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.picker_title), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_back)) }
                }
                Spacer(Modifier.height(8.dp))
                val shown = rows
                if (shown != null && shown.isEmpty()) Text(stringResource(R.string.picker_empty), modifier = Modifier.padding(vertical = 24.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(shown.orEmpty(), key = { it.first.id }) { (row, cover) ->
                        Column(
                            Modifier.clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable(role = Role.Button) { onPick(row.name, row.id) }
                        ) {
                            PathImage(cover, Modifier.fillMaxWidth().aspectRatio(1.15f), 384)
                            Text(row.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp))
                            Text(
                                stringResource(R.string.images_count, row.count), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
