package dev.eduarddragu.anotherreminderapp.ui

import dev.eduarddragu.anotherreminderapp.ui.components.ScreenTitle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import dev.eduarddragu.anotherreminderapp.theme.NumeralsSmall
import dev.eduarddragu.anotherreminderapp.ui.components.captionStyle
import dev.eduarddragu.anotherreminderapp.ui.components.DialogDismiss
import dev.eduarddragu.anotherreminderapp.ui.components.Field
import dev.eduarddragu.anotherreminderapp.ui.components.Tile
import dev.eduarddragu.anotherreminderapp.ui.components.Section
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import dev.eduarddragu.anotherreminderapp.R
import dev.eduarddragu.anotherreminderapp.domain.Countdown
import dev.eduarddragu.anotherreminderapp.theme.Motion
import androidx.compose.ui.unit.sp
import dev.eduarddragu.anotherreminderapp.theme.Numerals
import dev.eduarddragu.anotherreminderapp.theme.fadeThrough
import dev.eduarddragu.anotherreminderapp.ui.components.ConfirmDelete
import dev.eduarddragu.anotherreminderapp.ui.components.ConfirmDiscard
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.selectableGroup
import dev.eduarddragu.anotherreminderapp.ui.components.LineIcon
import dev.eduarddragu.anotherreminderapp.ui.components.SaveButton
import dev.eduarddragu.anotherreminderapp.ui.components.rememberArrival
import dev.eduarddragu.anotherreminderapp.ui.components.rise
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.eduarddragu.anotherreminderapp.data.Store
import dev.eduarddragu.anotherreminderapp.domain.Data
import dev.eduarddragu.anotherreminderapp.domain.Reminder
import dev.eduarddragu.anotherreminderapp.ui.components.PressCard
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.platform.LocalFocusManager
import dev.eduarddragu.anotherreminderapp.domain.Repeat
import dev.eduarddragu.anotherreminderapp.domain.RepeatUnit
import dev.eduarddragu.anotherreminderapp.domain.nextRepeat
import dev.eduarddragu.anotherreminderapp.domain.repeatsFrom
import dev.eduarddragu.anotherreminderapp.triggers.Notifications
import dev.eduarddragu.anotherreminderapp.ui.components.Screen
import dev.eduarddragu.anotherreminderapp.ui.components.TextAction
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditor(data: Data, id: Int?, incoming: NewReminder?, onIncomingConsumed: () -> Unit, pickedPlace: Int?, onPickedConsumed: () -> Unit, onNewPlace: () -> Unit, onClose: () -> Unit) {
  val context = LocalContext.current
  val zone = ZoneId.systemDefault()
  val existing = id?.let(data::reminder)
  // Done from its notification while it's open here: nothing left to edit.
  if (id != null && existing == null) LaunchedEffect(Unit) { onClose() }
  var text by rememberSaveable { mutableStateOf(existing?.text.orEmpty()) }
  // The place is the point of this app, so a new reminder starts there.
  var atPlace by rememberSaveable { mutableStateOf(existing?.at == null) }
  var placeId by rememberSaveable { mutableStateOf(if (existing != null) existing.placeId else data.places.singleOrNull()?.id) }
  var at by rememberSaveable { mutableStateOf(existing?.at ?: LocalDateTime.now().truncatedTo(ChronoUnit.HOURS).plusHours(2).atZone(zone).toInstant().toEpochMilli()) }
  val startAt = rememberSaveable { at }
  var repeats by rememberSaveable { mutableStateOf(existing?.repeat != null) }
  var count by rememberSaveable { mutableStateOf(existing?.repeat?.count?.toString() ?: "1") }
  var unit by rememberSaveable { mutableStateOf(existing?.repeat?.unit ?: RepeatUnit.MONTHS) }
  var pickingDate by rememberSaveable { mutableStateOf(false) }
  var confirmDelete by rememberSaveable { mutableStateOf(false) }
  var pickingTime by rememberSaveable { mutableStateOf(false) }
  var confirmDiscard by rememberSaveable { mutableStateOf(false) }
  var saved by remember { mutableStateOf(false) }
  // From a shortcut or a text shared to the app: added to what's already written here, never over it.
  LaunchedEffect(incoming) {
    if (incoming == null || id != null) return@LaunchedEffect
    incoming.atPlace?.let { atPlace = it }
    text = listOf(text, incoming.text).filter { it.isNotBlank() }.joinToString("\n")
    onIncomingConsumed()
  }
  LaunchedEffect(pickedPlace) {
    if (pickedPlace != null) {
      // Only the place: a page opened over a time reminder (a notification, a share) must not turn it into a place one.
      placeId = pickedPlace
      onPickedConsumed()
    }
  }
  val dateTime = Instant.ofEpochMilli(at).atZone(zone).toLocalDateTime()
  // A reminder that already fired keeps its time when only the text changes.
  val unchangedTime = !atPlace && at == existing?.at
  val repeat = count.toIntOrNull()?.takeIf { repeats && it in 1..Repeat.MAX }?.let { Repeat(it, unit) }
  // A repeating date already gone means its next one.
  val past = !atPlace && !unchangedTime && !repeats && at <= System.currentTimeMillis()
  // A note can stay one: its words can be put right without sorting it yet.
  val valid = text.isNotBlank() && if (atPlace) data.place(placeId) != null || (existing?.isNote == true && placeId == null) else !past && (!repeats || repeat != null)

  // What would be saved, compared with what's there: back asks before throwing a change away.
  val dirty =
    if (existing == null) text.isNotBlank()
    else text.trim() != existing.text || (!existing.isNote && atPlace != (existing.at == null)) || (atPlace && placeId != existing.placeId) || (!atPlace && (at != startAt || repeat != existing.repeat))
  BackHandler(dirty && !saved) { confirmDiscard = true }
  // A repeating date already gone this time round: when it really comes next.
  val first = repeat?.takeIf { !atPlace }?.let { repeatsFrom(existing, at, it, zone) }
  val effectiveAt = if (repeat != null && first != null && !unchangedTime) nextRepeat(first, repeat, maxOf(Instant.now(), Instant.ofEpochMilli(at - 1)), zone) else at
  val haptics = LocalHapticFeedback.current
  fun tick() = haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
  val snackbar = remember { SnackbarHostState() }
  val done = rememberDone(snackbar)
  val arrival = rememberArrival(4)
  val place = data.place(placeId)
  // A new reminder at a place joins that place's list: Enter adds it and leaves the field ready for the next one.
  val placeList = atPlace && existing == null
  val waiting = place?.let { p -> data.reminders.filter { it.placeId == p.id } }.orEmpty()
  val focus = LocalFocusManager.current

  Screen(
    snackbar = snackbar,
    bottomBar = {
      if (existing != null) {
        TextAction("Delete", { confirmDelete = true }, color = MaterialTheme.colorScheme.onSurfaceVariant, icon = R.drawable.ic_trash)
      }
      SaveButton(
        // At a place, with everything already added by Enter, there's only the form to close.
        enabled = valid || (placeList && text.isBlank() && waiting.isNotEmpty()),
        onClick = {
          // Once: the screen is still tappable while it slides away, and a second tap would save a twin.
          if (saved) return@SaveButton
          saved = true
          // A line being edited on the place's list closes first, which keeps what was typed.
          focus.clearFocus()
          // A notification already out has the old time and its own Done, which would end the moved reminder.
          if (existing != null && !unchangedTime) Notifications.cancel(context, existing.id)
          if (text.isNotBlank()) Store.update(context) { d -> d.upsert(Reminder(id ?: d.newId(), text.trim(), placeId.takeIf { atPlace }, effectiveAt.takeIf { !atPlace }, fired = unchangedTime && existing.fired, repeat = repeat.takeIf { !atPlace }, lastNudge = existing?.lastNudge.takeIf { unchangedTime }, first = first)) }
          onClose()
        },
        modifier = Modifier.weight(1f),
      )
    }
  ) {
    item(key = "title") {
      ScreenTitle(if (existing == null) "New reminder" else "Reminder", Modifier.padding(bottom = 24.dp).rise(arrival[0], 16.dp))
    }
    item(key = "kind") {
      Row(Modifier.animateItem(placementSpec = tween(Motion.ENTRANCE, easing = Motion.EaseEntrance)).rise(arrival[1]).height(IntrinsicSize.Min).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // Focus cleared first: an open line on the place's list closes and keeps what was typed.
        KindTile(atPlace, R.drawable.ic_pin, "At a place", Modifier.weight(1f).fillMaxHeight()) { tick(); focus.clearFocus(); atPlace = true }
        KindTile(!atPlace, R.drawable.ic_clock, "At a time", Modifier.weight(1f).fillMaxHeight()) { tick(); focus.clearFocus(); atPlace = false }
      }
    }
    item(key = "details") {
      AnimatedContent(
        atPlace,
        transitionSpec = { kindSwitch() using SizeTransform(clip = true) { _, _ -> tween(Motion.ENTRANCE, easing = Motion.EaseEntrance) } },
        modifier = Modifier.animateItem(placementSpec = tween(Motion.ENTRANCE, easing = Motion.EaseEntrance)).rise(arrival[2]),
        label = "kind",
      ) { isPlace ->
        Box(Modifier.padding(top = 24.dp)) {
          if (isPlace) {
            Section("Where", action = { TextAction("New place", onNewPlace, vertical = 0.dp, icon = R.drawable.ic_plus) }) {
              FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                data.places.forEach { p -> Tile({ tick(); placeId = p.id }, selected = p.id == placeId) { Text(p.name) } }
              }
              if (place == null) Hint(if (data.places.isEmpty()) "No places yet. Add the first one." else "Which one?")
            }
          } else {
            Section("When") {
              Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // The year only when it isn't this one: "1 Jun 2027".
                ValueTile("Date", dateTime.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)), dateTime.format(DateTimeFormatter.ofPattern(if (dateTime.year == LocalDate.now().year) "d MMM" else "d MMM yyyy", Locale.ENGLISH)), Modifier.weight(1.4f).fillMaxHeight()) { pickingDate = true }
                ValueTile("Time", null, dateTime.format(DateTimeFormatter.ofPattern("HH:mm")), Modifier.weight(1f).fillMaxHeight()) { pickingTime = true }
              }
              // One decision, one row: once, or every so many of these.
              FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // As wide as its word needs, filling the row; with large text they keep their own width and wrap instead (weighted ones never would).
                val fills = LocalDensity.current.fontScale <= 1.15f
                @Composable
                fun Choice(label: String, selected: Boolean, onClick: () -> Unit) =
                  Tile({ tick(); onClick() }, if (fills) Modifier.weight(label.length.toFloat()) else Modifier, selected, horizontal = 8.dp) { Text(label, maxLines = 1) }
                Choice("Once", !repeats) { repeats = false }
                RepeatUnit.entries.forEach { u -> Choice(u.name.lowercase().replaceFirstChar { it.uppercase() }, repeats && u == unit) { unit = u; repeats = true } }
              }
              AnimatedVisibility(
                repeats,
                enter = fadeIn(tween(Motion.LIST, easing = Motion.EaseUi)) + expandVertically(tween(Motion.LIST, easing = Motion.EaseUi)),
                exit = fadeOut(tween(Motion.FADE_OUT)) + shrinkVertically(tween(Motion.EXIT, easing = Motion.EaseUi)),
              ) {
                // "Every [2] months", read as it's said.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                  Text("Every", style = MaterialTheme.typography.bodyLarge)
                  Field(count, { count = it.filter(Char::isDigit).take(3) }, "Every how many", Modifier.width(72.dp), textAlign = TextAlign.Center, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                  Text(unit.name.lowercase().let { if (count == "1") it.removeSuffix("s") else it }, style = MaterialTheme.typography.bodyLarge)
                }
              }
              // Last: what the choices above come to.
              val next = Instant.ofEpochMilli(effectiveAt).atZone(zone).toLocalDateTime()
              val countdown = Countdown.of(LocalDateTime.now(), next)
              val wrongCount = repeats && repeat == null
              Hint(
                when {
                  wrongCount -> "Every 1 to ${Repeat.MAX}."
                  past -> "That's in the past."
                  countdown == null -> "Now."
                  // Set in the past but repeating: say when it really comes.
                  next != dateTime -> "Next: ${next.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))}, in ${countdown.value} ${countdown.unit}."
                  else -> "In ${countdown.value} ${countdown.unit}."
                },
                wrong = past || wrongCount,
              )
            }
          }
        }
      }
    }
    // The same field for both kinds, and the same one: switching between them keeps what's written.
    item(key = "what") {
      Section("What", Modifier.padding(top = 24.dp).animateItem(placementSpec = tween(Motion.ENTRANCE, easing = Motion.EaseEntrance)).rise(arrival[3])) {
        val adds = placeList && place != null
        Field(
          text,
          { text = it },
          "Remember to",
          Modifier.fillMaxWidth(),
          placeholder = "Remember to…",
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = if (adds) ImeAction.Done else ImeAction.Default),
          keyboardActions = KeyboardActions(onDone = {
            if (text.isBlank()) return@KeyboardActions focus.clearFocus()
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            Store.update(context) { d -> d.upsert(Reminder(d.newId(), text.trim(), placeId = placeId)) }
            text = ""
          }),
        )
        if (adds) {
          Hint("Enter adds it to the list, ready for the next one.")
          if (waiting.isNotEmpty()) PressCard(onClick = null, onClickLabel = null) {
            Column(Modifier.animateContentSize(tween(Motion.LIST, easing = Motion.EaseUi))) { PlaceChecklist(place.id, place.name, waiting, done, canAdd = false) }
          }
        }
      }
    }
  }

  if (confirmDelete && existing != null) {
    ConfirmDelete(
      title = "Delete this reminder?",
      text = "\u201c${existing.text}\u201d goes for good. No undo.",
      onYes = {
        confirmDelete = false
        Notifications.cancel(context, existing.id)
        Store.update(context) { it.removeReminder(existing.id) }
        onClose()
      },
      onNo = { confirmDelete = false },
    )
  }
  if (confirmDiscard) ConfirmDiscard(onDiscard = { confirmDiscard = false; onClose() }, onKeep = { confirmDiscard = false })
  if (pickingDate) {
    // The date picker speaks UTC midnight.
    val state = rememberDatePickerState(initialSelectedDateMillis = dateTime.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
      onDismissRequest = { pickingDate = false },
      confirmButton = {
        TextButton({
          state.selectedDateMillis?.let { at = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().atTime(dateTime.toLocalTime()).atZone(zone).toInstant().toEpochMilli() }
          pickingDate = false
        }) { Text("OK") }
      },
      dismissButton = { TextButton({ pickingDate = false }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) } },
      shape = MaterialTheme.shapes.extraLarge,
    ) { PickerType { DatePicker(state) } }
  }
  if (pickingTime) {
    val state = rememberTimePickerState(dateTime.hour, dateTime.minute, is24Hour = true)
    AlertDialog(
      onDismissRequest = { pickingTime = false },
      confirmButton = {
        TextAction("OK", {
          at = dateTime.toLocalDate().atTime(LocalTime.of(state.hour, state.minute)).atZone(zone).toInstant().toEpochMilli()
          pickingTime = false
        }, vertical = 0.dp)
      },
      dismissButton = { DialogDismiss("Cancel") { pickingTime = false } },
      text = { PickerType { TimePicker(state) } },
      shape = MaterialTheme.shapes.extraLarge,
    )
  }
}

/**
 * Place and time swap a whole block, so they get a slower fade-through than [fadeThrough]: the old block
 * is nearly gone (the ease-out drops fast) when the new one starts its entrance, while the height follows.
 */
private fun kindSwitch(): ContentTransform =
  fadeIn(tween(Motion.ENTRANCE, delayMillis = SWITCH_GAP, easing = Motion.EaseEntrance)) togetherWith fadeOut(tween(Motion.SHORT, easing = Motion.EaseUi))

private const val SWITCH_GAP = 120

/** A line under a control: what it comes to, or in the accent what's wrong with it. */
@Composable
private fun Hint(text: String, wrong: Boolean = false) =
  Text(text, style = MaterialTheme.typography.bodyMedium, color = if (wrong) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))

/** The pickers' big numbers (the date headline, the time) in the app's numerals, not the system font. */
@Composable
private fun PickerType(content: @Composable () -> Unit) =
  MaterialTheme(typography = MaterialTheme.typography.copy(headlineLarge = Numerals.copy(fontSize = 28.sp, lineHeight = 32.sp), displayLarge = Numerals.copy(fontSize = 48.sp, lineHeight = 56.sp)), content = content)

/** One of the two kinds of reminder. */
@Composable
private fun KindTile(selected: Boolean, icon: Int, title: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
  Tile(onClick, modifier, selected) {
    LineIcon(icon, tint = LocalContentColor.current)
    Spacer(Modifier.width(10.dp))
    Text(title, style = MaterialTheme.typography.titleMedium)
  }

/** A value you tap to change (the date, the time): a mono caption over it, with [detail] (the weekday) beside. */
@Composable
private fun ValueTile(caption: String, detail: String?, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
  Tile(onClick, modifier, onClickLabel = "Change ${caption.lowercase()}") {
    Column(Modifier.weight(1f)) {
      Text(listOfNotNull(caption, detail).joinToString(" · ").uppercase(), style = captionStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.height(4.dp))
      Text(value, style = NumeralsSmall.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.primary)
    }
    LineIcon(R.drawable.ic_chevron, size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
  }
