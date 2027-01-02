package dev.eduarddragu.anotherreminderapp.ui

import dev.eduarddragu.anotherreminderapp.domain.tomorrow
import android.content.Context
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import dev.eduarddragu.anotherreminderapp.domain.Copy
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.eduarddragu.anotherreminderapp.R
import dev.eduarddragu.anotherreminderapp.data.Store
import dev.eduarddragu.anotherreminderapp.domain.Checklist
import java.time.ZoneId
import java.time.Instant
import dev.eduarddragu.anotherreminderapp.domain.Reminder
import dev.eduarddragu.anotherreminderapp.triggers.Notifications
import dev.eduarddragu.anotherreminderapp.ui.components.TextAction
import dev.eduarddragu.anotherreminderapp.ui.components.touchTarget

/**
 * What to do at one place, written and edited where it's shown (Home's card, the place's page), never in
 * a separate editor: each thing with a round check; a tap on its text makes it editable in place (Enter
 * saves, emptied it goes); "Add" opens a line that adds one thing per Enter. A field closes when it loses
 * focus (a tap elsewhere) or the keyboard goes down, keeping what was typed.
 */
@Composable
fun PlaceChecklist(placeId: Int, placeName: String, reminders: List<Reminder>, onDone: (List<Reminder>) -> Unit, onFieldOpen: (Boolean) -> Unit = {}, canAdd: Boolean = true) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val colors = MaterialTheme.colorScheme
  // Not [canAdd] in a new reminder, where the form's own field adds to the list.
  var adding by rememberSaveable { mutableStateOf(false) }
  var editing by rememberSaveable { mutableStateOf<Int?>(null) }
  var draft by rememberSaveable { mutableStateOf("") }
  // Told to the card, so a tap on it while a field is open only closes the field.
  LaunchedEffect(adding, editing) { onFieldOpen(adding || editing != null) }
  // The thing being edited went (its check, a notification's Done): its field may never report closing.
  LaunchedEffect(reminders) {
    if (editing != null && reminders.none { it.id == editing }) {
      editing = null
      draft = ""
    }
  }

  fun add() {
    val text = draft.trim()
    if (text.isEmpty()) {
      adding = false
      return
    }
    Store.update(context) { d -> d.upsert(Reminder(d.newId(), text, placeId = placeId)) }
    draft = ""
  }
  fun save(reminder: Reminder) {
    val edit = Checklist.close(open = editing == reminder.id, old = reminder.text, typed = draft)
    val text = draft.trim()
    if (editing == reminder.id) {
      editing = null
      draft = ""
    }
    when (edit) {
      Checklist.Edit.KEEP -> Unit
      // Emptied: it goes, as a check would.
      Checklist.Edit.REMOVE -> onDone(listOf(reminder))
      Checklist.Edit.RENAME -> {
        // Its notification would show the old text.
        Notifications.cancel(context, placeId)
        Store.update(context) { it.upsert(reminder.copy(text = text)) }
      }
    }
  }

  Column {
    reminders.forEach { reminder ->
      // Circle and text share the header's columns (the 22dp pin, then 10dp), centred on the first line.
      // The whole line edits the thing (only the circle checks it): no aiming at the words.
      Row(
        Modifier.fillMaxWidth()
          .clip(MaterialTheme.shapes.small)
          .clickable(enabled = editing != reminder.id, onClickLabel = "Edit ${reminder.text}", role = Role.Button) {
            // Whatever was being typed elsewhere in the list is kept, not dropped.
            editing?.let { open -> reminders.firstOrNull { it.id == open }?.let(::save) }
            if (adding) {
              add()
              adding = false
            }
            editing = reminder.id
            draft = reminder.text
          }
          .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
      ) {
        CheckCircle(reminder.text) { onDone(listOf(reminder)) }
        Spacer(Modifier.width(10.dp))
        if (editing == reminder.id) {
          InlineField(draft, { draft = it }, "Emptied, it goes", onSubmit = { save(reminder) }, onClose = { save(reminder) }, Modifier.weight(1f))
        } else {
          Text(
            reminder.text,
            style = itemStyle(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
    if (adding) {
      Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        // Where the next check will be.
        Box(Modifier.width(22.dp).height(itemLine()), contentAlignment = Alignment.Center) { Box(Modifier.size(18.dp).border(1.25.dp, colors.outline, CircleShape)) }
        Spacer(Modifier.width(10.dp))
        InlineField(draft, { draft = it }, "Another thing", onSubmit = ::add, onClose = { if (adding) add(); adding = false }, Modifier.weight(1f))
      }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth()) {
      if (canAdd && !adding) {
        TextAction("Add", {
          editing?.let { open -> reminders.firstOrNull { it.id == open }?.let(::save) }
          draft = ""
          adding = true
        }, Modifier.alignByBaseline(), vertical = 0.dp, icon = R.drawable.ic_plus, iconColumn = 22.dp, iconGap = 10.dp, onClickLabel = "Add something at $placeName")
      }
      Spacer(Modifier.weight(1f))
      if (reminders.size > 1 && !adding && editing == null) {
        TextAction("All done", {
          haptics.performHapticFeedback(HapticFeedbackType.Confirm)
          onDone(reminders)
        }, Modifier.alignByBaseline(), vertical = 0.dp, icon = R.drawable.ic_check)
      }
    }
  }
}

/**
 * Done for some reminders, the same from every list: they go (a repeating one moves on), so do their notifications,
 * a place's too since it lists them, and [snackbar] says so with an Undo.
 */
@Composable
fun rememberDone(snackbar: SnackbarHostState): (List<Reminder>) -> Unit {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  return { reminders ->
    val zone = ZoneId.systemDefault()
    reminders.flatMap { listOfNotNull(it.id, it.placeId) }.distinct().forEach { Notifications.cancel(context, it) }
    Store.update(context) { d -> reminders.fold(d) { acc, r -> acc.complete(r.id, Instant.now(), zone) } }
    val one = reminders.singleOrNull()
    val back = one?.let { Store.data.value.reminder(it.id)?.at }
    val message =
      when {
        back != null -> Copy.backOn(Instant.ofEpochMilli(back).atZone(zone).toLocalDateTime())
        one != null -> "Done: ${one.text.trimEnd('.')}."
        else -> "All done: ${Copy.placeItems(reminders.map { it.text })}"
      }
    scope.launch { offerUndo(context, snackbar, message, reminders) }
  }
}

/** "Tomorrow" for what's due, from a card: the same hour a day on, with an Undo as for Done. */
@Composable
fun rememberTomorrow(snackbar: SnackbarHostState): (List<Reminder>) -> Unit {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  return { reminders ->
    reminders.forEach { Notifications.cancel(context, it.id) }
    Store.update(context) { d -> reminders.fold(d) { acc, r -> acc.reminder(r.id)?.let { acc.upsert(it.tomorrow(Instant.now(), ZoneId.systemDefault())) } ?: acc } }
    scope.launch { offerUndo(context, snackbar, "${Copy.TOMORROW} ${Copy.placeItems(reminders.map { it.text })}", reminders) }
  }
}

/** Says [message]; Undo puts [before] back as they were. */
private suspend fun offerUndo(context: Context, snackbar: SnackbarHostState, message: String, before: List<Reminder>) {
  snackbar.currentSnackbarData?.dismiss()
  if (snackbar.showSnackbar(message, actionLabel = "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) Store.update(context) { it.restore(before) }
}

/** An item's text, read or typed: a full line height, with the text centred in it, or it would sit above its circle's centre. */
@Composable
internal fun itemStyle() = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None))

/** As tall as an item's first line, which grows with the system's text size: what stands beside it stays centred on it. */
@Composable
internal fun itemLine() = with(LocalDensity.current) { itemStyle().lineHeight.toDp() }

/** The round check of an item called [text], in the header's 22dp icon column: a tap is Done. */
@Composable
internal fun CheckCircle(text: String, onDone: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  Box(Modifier.width(22.dp).height(itemLine()), contentAlignment = Alignment.Center) {
    Box(
      Modifier.size(18.dp)
        .touchTarget(
          Modifier.clickable(onClickLabel = "Done", role = Role.Checkbox) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onDone()
          }.semantics { contentDescription = text }
        )
        // Muted at rest (still 3:1 on the card, it's a control); the accent stays on "Add" and "All done".
        .border(1.25.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
    )
  }
}

/**
 * Text typed straight into the list: the list's own text style, an accent cursor and a hairline under it,
 * focused as soon as it appears. [onClose] runs once it loses focus or the keyboard is put away.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineField(value: String, onValueChange: (String) -> Unit, placeholder: String, onSubmit: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val focus = remember { FocusRequester() }
  var focused by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { focus.requestFocus() }
  // Back with the keyboard up only hides the keyboard; the field shouldn't linger after it.
  val ime = WindowInsets.isImeVisible
  var imeSeen by remember { mutableStateOf(false) }
  // Into view with the card's footer under it, not flush against the keyboard.
  val view = remember { BringIntoViewRequester() }
  var height by remember { mutableStateOf(0) }
  val room = with(LocalDensity.current) { 72.dp.toPx() }
  LaunchedEffect(ime, focused) {
    if (!focused) return@LaunchedEffect
    if (ime) {
      imeSeen = true
      delay(120)
      view.bringIntoView(Rect(0f, 0f, 1f, height + room))
    } else if (imeSeen) onClose()
  }
  val style = itemStyle().copy(color = colors.onSurface)
  BasicTextField(
    value,
    onValueChange,
    modifier
      .bringIntoViewRequester(view)
      .onSizeChanged { height = it.height }
      .focusRequester(focus)
      .onFocusChanged {
        if (it.isFocused) focused = true else if (focused) {
          focused = false
          onClose()
        }
      }
      // No padding of its own, so a row doesn't jump when it turns into a field; the hairline sits just below.
      .drawBehind { drawLine(colors.primary, Offset(0f, size.height + 2.dp.toPx()), Offset(size.width, size.height + 2.dp.toPx()), 1.dp.toPx()) },
    textStyle = style,
    singleLine = true,
    cursorBrush = SolidColor(colors.primary),
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
    decorationBox = { inner ->
      Box {
        if (value.isEmpty()) Text(placeholder, style = style.copy(color = colors.onSurfaceVariant))
        inner()
      }
    },
  )
}
