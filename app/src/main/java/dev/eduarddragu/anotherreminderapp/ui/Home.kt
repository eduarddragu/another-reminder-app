package dev.eduarddragu.anotherreminderapp.ui

import androidx.compose.foundation.layout.Arrangement
import dev.eduarddragu.anotherreminderapp.ui.components.labelStyle
import dev.eduarddragu.anotherreminderapp.ui.components.captionStyle
import dev.eduarddragu.anotherreminderapp.ui.components.cardTitleStyle
import dev.eduarddragu.anotherreminderapp.ui.components.cardTitleLine
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.size
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.eduarddragu.anotherreminderapp.R
import dev.eduarddragu.anotherreminderapp.domain.Copy
import dev.eduarddragu.anotherreminderapp.domain.Countdown
import dev.eduarddragu.anotherreminderapp.domain.Data
import dev.eduarddragu.anotherreminderapp.domain.Reminder
import dev.eduarddragu.anotherreminderapp.theme.Motion
import dev.eduarddragu.anotherreminderapp.theme.Numerals
import dev.eduarddragu.anotherreminderapp.theme.fadeThrough
import dev.eduarddragu.anotherreminderapp.ui.components.Beacon
import dev.eduarddragu.anotherreminderapp.ui.components.accentFill
import dev.eduarddragu.anotherreminderapp.ui.components.ButtonLabel
import dev.eduarddragu.anotherreminderapp.ui.components.CardLabel
import dev.eduarddragu.anotherreminderapp.ui.components.LineIcon
import dev.eduarddragu.anotherreminderapp.ui.components.NumberedSteps
import dev.eduarddragu.anotherreminderapp.ui.components.PressCard
import dev.eduarddragu.anotherreminderapp.ui.components.RollingNumber
import dev.eduarddragu.anotherreminderapp.ui.components.Screen
import dev.eduarddragu.anotherreminderapp.ui.components.SectionLabel
import dev.eduarddragu.anotherreminderapp.ui.components.TextAction
import dev.eduarddragu.anotherreminderapp.ui.components.lineStyle
import dev.eduarddragu.anotherreminderapp.ui.components.rememberArrival
import dev.eduarddragu.anotherreminderapp.ui.components.rememberReducedMotion
import dev.eduarddragu.anotherreminderapp.ui.components.rise
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What stops reminders from reaching the phone, and the one tap that fixes it. */
data class Problem(val text: String, val action: String, val fix: () -> Unit)

/** "Due soon" on Home: a time reminder within this many hours. */
private const val SOON_HOURS = 72

/** Cards that get their own entrance step; any after them arrive with the last one. */
private const val STAGGERED_CARDS = 6

/** Home's arrival steps before the cards: the greeting, the line, the beacon, the name's reveal. */
private const val HERO_STEPS = 4

@Composable
fun HomeScreen(data: Data, problems: List<Problem>, onOpen: (Int?) -> Unit, onPlaces: () -> Unit, onOpenPlace: (Int) -> Unit) {
  val snackbar = remember { SnackbarHostState() }
  val done = rememberDone(snackbar)
  val tomorrow = rememberTomorrow(snackbar)
  val now = rememberMinute()
  val zone = ZoneId.systemDefault()

  // Due by the clock too, not only once its notification went out: an alarm set late takes a few seconds to arrive.
  val (due, upcoming) = data.reminders.filter { it.at != null }.sortedBy { it.at }.partition { it.fired || !local(it.at!!, zone).isAfter(now) }
  // In the order the places list has, which can be dragged.
  val atPlace = data.reminders.filter { it.placeId != null }.sortedBy { r -> data.places.indexOfFirst { it.id == r.placeId } }
  val next = upcoming.firstOrNull()
  val nextCountdown = next?.let { Countdown.of(now, local(it.at!!, zone)) }
  val dueDays = due.groupBy { local(it.at!!, zone).toLocalDate() }.toList()
  val upcomingDays = upcoming.groupBy { local(it.at!!, zone).toLocalDate() }.toList()
  val notes = data.reminders.filter { it.isNote }
  val cards = dueDays.size + upcomingDays.size + atPlace.size + if (notes.isEmpty()) 0 else 1
  val arrival =
    rememberArrival(
      HERO_STEPS + minOf(cards, STAGGERED_CARDS),
      // The greeting and the line first, then the beacon, the name sharpening over a second, and the cards.
      delayOf = { if (it < HERO_STEPS) longArrayOf(0, 70, 200, 260)[it] else 420L + Motion.STAGGER * (it - HERO_STEPS) },
      durationOf = { if (it == 3) 1000 else Motion.ENTRANCE },
    )
  fun cardStep(index: Int): Animatable<Float, AnimationVector1D>? = arrival.getOrNull(HERO_STEPS + minOf(index, STAGGERED_CARDS - 1))

  Screen(
    snackbar = snackbar,
    barWithKeyboard = false,
    bottomBar = {
      val (accent, onAccent) = accentFill()
      Button(
        onClick = { onOpen(null) },
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(accent, onAccent),
        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
      ) { ButtonLabel(R.drawable.ic_plus, "New reminder") }
      Button(onClick = onPlaces, shape = MaterialTheme.shapes.medium, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentColor = MaterialTheme.colorScheme.onSurface), modifier = Modifier.heightIn(min = 48.dp)) { ButtonLabel(R.drawable.ic_pin, "Places") }
    }
  ) {
    item {
      Hero(
        now = now,
        // Only deadlines count up here: what's due, and what will be within three days. Places have none.
        tally = listOfNotNull(
          "${due.size} due".takeIf { due.isNotEmpty() },
          upcoming.count { ChronoUnit.HOURS.between(now, local(it.at!!, zone)) < SOON_HOURS }.takeIf { it > 0 }?.let { "$it soon" },
        ).joinToString(" · ").ifEmpty { null },
        // Only while the compass is idle: with a number in it, the compass and the first card already say what the line would.
        line = if (due.isEmpty() && next == null && notes.isEmpty()) Copy.homeLine(atPlace.firstNotNullOfOrNull { data.place(it.placeId)?.name }) else null,
        arrival = arrival,
      )
    }
    item {
      val fraction = nextCountdown?.let { fractionLeft(now, local(next.at!!, zone)) }
      val description =
        when {
          due.isNotEmpty() -> "${due.size} due"
          next != null && nextCountdown != null -> "Next: ${next.text}, in ${nextCountdown.value} ${nextCountdown.unit}"
          atPlace.isNotEmpty() -> "Listening for places"
          notes.isNotEmpty() -> "${notes.size} to sort"
          else -> "Nothing waiting"
        }
      Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Beacon(
          fraction = fraction,
          due = due.isNotEmpty(),
          busyCentre = due.isNotEmpty() || nextCountdown != null,
          urgent = due.isNotEmpty() || (nextCountdown != null && nextCountdown.unit !in setOf("day", "days")),
          description = description,
          appear = { arrival[2].value },
          modifier = (due.firstOrNull() ?: next)?.let { target -> Modifier.clickable(role = Role.Button, onClickLabel = "Open") { onOpen(target.id) } } ?: Modifier,
        ) {
          BeaconCenter(due.size, nextCountdown)
        }
      }
    }
    items(problems) { problem ->
      Card(Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(20.dp)) {
          Text(problem.text, style = MaterialTheme.typography.bodyMedium)
          Spacer(Modifier.height(8.dp))
          TextAction(problem.action, problem.fix, vertical = 0.dp)
        }
      }
    }
    if (data.reminders.isEmpty()) {
      item {
        PressCard(onClick = { onOpen(null) }, onClickLabel = "New reminder", modifier = Modifier.padding(top = 8.dp), appear = { arrival[1].value }) {
          SectionLabel("How it works", Modifier.padding(bottom = 12.dp))
          NumberedSteps(listOf("Tell it what to remember.", "Pick a place or a time.", "Forget about it."), startDelay = 520)
        }
      }
    }
    var index = 0
    section("Now", dueDays, index) { reminders, i ->
      val reminder = reminders.first()
      val since = local(reminder.at!!, zone)
      if (reminders.size > 1) {
        DayCard(Copy.day(since.toLocalDate(), now.toLocalDate()), reminders, zone, countdown = null, onTomorrow = { tomorrow(reminders) }, appear = cardStep(i), onOpen = onOpen, onDone = done)
        return@section
      }
      ReminderCard(
        reminder,
        icon = R.drawable.ic_clock,
        label = listOfNotNull(Copy.whenLabel(since, now.toLocalDate(), time = false), reminder.repeat?.let(Copy::repeatLabel)),
        onTomorrow = { tomorrow(listOf(reminder)) },
        trailing = { modifier -> Text("SINCE ${since.format(DateTimeFormatter.ofPattern(if (since.toLocalDate() == now.toLocalDate()) "HH:mm" else "d MMM", Locale.ENGLISH)).uppercase()}", style = captionStyle(), color = MaterialTheme.colorScheme.primary, modifier = modifier) },
        appear = cardStep(i),
        onOpen = { onOpen(reminder.id) },
        onDone = { done(listOf(reminder)) },
      )
    }
    index += dueDays.size
    if (notes.isNotEmpty()) {
      val i = index
      item(key = "label-To sort") { SectionLabel("To sort", Modifier.padding(top = if (i == 0) 16.dp else 12.dp, bottom = 8.dp).animateItem()) }
      item(key = "notes") { Box(Modifier.padding(bottom = 8.dp).animateItem()) { NotesCard(notes, cardStep(i), onOpen, done) } }
      index++
    }
    section("At a time", upcomingDays, index) { reminders, i ->
      val reminder = reminders.first()
      val at = local(reminder.at!!, zone)
      if (reminders.size > 1) {
        DayCard(Copy.day(at.toLocalDate(), now.toLocalDate()), reminders, zone, Countdown.of(now, at), onTomorrow = null, appear = cardStep(i), onOpen = onOpen, onDone = done)
        return@section
      }
      ReminderCard(
        reminder,
        icon = R.drawable.ic_clock,
        label = listOfNotNull(Copy.whenLabel(at, now.toLocalDate()), reminder.repeat?.let(Copy::repeatLabel)),
        onTomorrow = null,
        trailing = { modifier -> Countdown.of(now, at)?.let { CountdownValue(it, urgent = it.unit == "min", modifier) } },
        appear = cardStep(i),
        onOpen = { onOpen(reminder.id) },
        onDone = { done(listOf(reminder)) },
      )
    }
    index += upcomingDays.size
    // One card per place, with everything to do there: the zucca and the sweetener are one trip.
    val groups = atPlace.groupBy { it.placeId!! }.toList()
    if (groups.isNotEmpty()) {
      item(key = "label-At a place") { SectionLabel("At a place", Modifier.padding(top = if (index == 0) 16.dp else 12.dp, bottom = 8.dp).animateItem()) }
      itemsIndexed(groups, key = { _, (placeId, _) -> "place-$placeId" }) { i, (placeId, reminders) ->
        Box(Modifier.padding(bottom = 8.dp).animateItem(fadeInSpec = tween(Motion.SHORT, easing = Motion.EaseUi), placementSpec = tween(Motion.LIST, easing = Motion.EaseUi), fadeOutSpec = tween(Motion.FADE_OUT))) {
          PlaceCard(placeId, data.place(placeId)?.name.orEmpty(), reminders, cardStep(index + i), onDone = done, onOpenPlace = { onOpenPlace(placeId) })
        }
      }
    }
  }
}

private fun local(millis: Long, zone: ZoneId) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()


/** How much of the countdown's own window is left: an hour, a day, or 30 days, matching its unit. */
private fun fractionLeft(now: LocalDateTime, at: LocalDateTime): Float {
  val minutes = ChronoUnit.MINUTES.between(now, at).toFloat()
  val window = when {
    minutes < 60 -> 60f
    minutes < 24 * 60 -> 24 * 60f
    else -> 30 * 24 * 60f
  }
  return (minutes / window).coerceIn(0.02f, 1f)
}

/** Time reminders under [title], one card per day. */
private fun LazyListScope.section(title: String, days: List<Pair<LocalDate, List<Reminder>>>, firstIndex: Int, card: @Composable (List<Reminder>, Int) -> Unit) {
  if (days.isEmpty()) return
  // The first section sits closer to the compass above it.
  item(key = "label-$title") { SectionLabel(title, Modifier.padding(top = if (firstIndex == 0) 16.dp else 12.dp, bottom = 8.dp).animateItem()) }
  // A reminder alone on its day is keyed by itself: a repeating one keeps its card when Done moves it to another day.
  itemsIndexed(days, key = { _, (date, reminders) -> reminders.singleOrNull()?.id ?: "$title-$date" }) { i, (_, reminders) ->
    Box(
      Modifier.padding(bottom = 8.dp)
        .animateItem(fadeInSpec = tween(Motion.SHORT, easing = Motion.EaseUi), placementSpec = tween(Motion.LIST, easing = Motion.EaseUi), fadeOutSpec = tween(Motion.FADE_OUT))
    ) {
      card(reminders, firstIndex + i)
    }
  }
}

@Composable
private fun Hero(now: LocalDateTime, tally: String?, line: String?, arrival: List<Animatable<Float, AnimationVector1D>>) {
  val name = stringResource(R.string.owner_name)
  Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    // Muted, so the name is the one warm thing at the top; only deadlines take the accent.
    CardLabel(lead = listOf(now.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)).uppercase()), state = tally?.uppercase(), modifier = Modifier.rise(arrival[0]))
    Spacer(Modifier.height(18.dp))
    val display = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-0.8).sp)
    Text("Don't forget,", style = display, textAlign = TextAlign.Center, modifier = Modifier.rise(arrival[0], 16.dp))
    RevealText(
      "$name.",
      style = display.copy(fontSize = 44.sp, lineHeight = 48.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium),
      color = MaterialTheme.colorScheme.primary,
      progress = { arrival[3].value },
    )
    Spacer(Modifier.height(16.dp))
    AnimatedContent(targetState = line, transitionSpec = { fadeThrough() }, modifier = Modifier.rise(arrival[1]), label = "line") { text ->
      if (text != null) Text(text, style = lineStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 320.dp))
    }
  }
}

@Composable
private fun BeaconCenter(due: Int, countdown: Countdown?) {
  val colors = MaterialTheme.colorScheme
  // Drawn from its own target, so the leaving state never shows the new values ("0 DUE").
  AnimatedContent(targetState = due to countdown, contentKey = { (d, c) -> Triple(d > 0, c != null, c?.unit) }, transitionSpec = { fadeThrough() }, label = "beacon centre") { (due, countdown) ->
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      when {
        due > 0 -> {
          Text(due.toString(), style = Numerals, color = colors.primary)
          Text("DUE", style = captionStyle(), color = colors.primary)
        }
        countdown != null -> {
          RollingNumber(countdown.value, Numerals, colors.onSurface)
          Text(countdown.unit.uppercase(), style = captionStyle(), color = colors.onSurfaceVariant)
        }
        // Idle: nothing over the rose, the compass is the picture.
        else -> Unit
      }
    }
  }
}

/** Quiet hairline separating a list card's header from its items. */
@Composable
private fun CardHairline() = HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))

/**
 * Everything to do at one place: the place's title row, a hairline, then its checklist, written and edited right here.
 * A tap anywhere else on the card (the title, the margins) opens the place's page; the chevron says so.
 */
@Composable
private fun PlaceCard(placeId: Int, place: String, reminders: List<Reminder>, appear: Animatable<Float, AnimationVector1D>?, onDone: (List<Reminder>) -> Unit, onOpenPlace: () -> Unit) {
  val focus = LocalFocusManager.current
  var fieldOpen by remember { mutableStateOf(false) }
  val titleLine = cardTitleLine()
  // While a line is being typed, a tap on the card only closes it (and keeps what was typed).
  PressCard(onClick = { if (fieldOpen) focus.clearFocus() else onOpenPlace() }, onClickLabel = "Open $place", appear = { appear?.value ?: 1f }) {
    Column(Modifier.animateContentSize(tween(Motion.LIST, easing = Motion.EaseUi))) {
      Row(verticalAlignment = Alignment.Top) {
        // Muted: the accent is for what's due and for actions, so a due card stands out.
        Box(Modifier.width(22.dp).height(titleLine), contentAlignment = Alignment.Center) {
          LineIcon(R.drawable.ic_pin, size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Text(place, style = cardTitleStyle(), color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.height(titleLine), contentAlignment = Alignment.Center) {
          LineIcon(R.drawable.ic_chevron, size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Spacer(Modifier.height(12.dp))
      CardHairline()
      Spacer(Modifier.height(6.dp))
      PlaceChecklist(placeId, place, reminders, onDone, onFieldOpen = { fieldOpen = it })
    }
  }
}

/** Quick reminders from a home screen, with no time or place yet: a tap on one opens it to pick either. */
@Composable
private fun NotesCard(notes: List<Reminder>, appear: Animatable<Float, AnimationVector1D>?, onOpen: (Int) -> Unit, onDone: (List<Reminder>) -> Unit) {
  PressCard(onClick = null, onClickLabel = null, appear = { appear?.value ?: 1f }) {
    Column(Modifier.animateContentSize(tween(Motion.LIST, easing = Motion.EaseUi))) {
      notes.forEach { note ->
        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClickLabel = "Pick a place or a time", role = Role.Button) { onOpen(note.id) }.padding(vertical = 5.dp)) {
          CheckCircle(note.text) { onDone(listOf(note)) }
          Spacer(Modifier.width(10.dp))
          Text(note.text, Modifier.weight(1f), style = itemStyle(), maxLines = 3, overflow = TextOverflow.Ellipsis)
          LineIcon(R.drawable.ic_chevron, Modifier.height(itemLine()), size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

/**
 * Several time reminders on one day: the day once, with the countdown to the first (or DUE), then a line each with its
 * hour, in order. As on a place's list the circle is Done; a tap on the rest of the line opens the reminder. Due when there's
 * an [onTomorrow], which puts all of them off.
 */
@Composable
private fun DayCard(day: String, reminders: List<Reminder>, zone: ZoneId, countdown: Countdown?, onTomorrow: (() -> Unit)?, appear: Animatable<Float, AnimationVector1D>?, onOpen: (Int) -> Unit, onDone: (List<Reminder>) -> Unit) {
  val colors = MaterialTheme.colorScheme
  val due = onTomorrow != null
  val titleLine = cardTitleLine()
  PressCard(onClick = null, onClickLabel = null, warmth = { if (due) 1f else 0f }, appear = { appear?.value ?: 1f }) {
    Column(Modifier.animateContentSize(tween(Motion.LIST, easing = Motion.EaseUi))) {
      Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.width(22.dp).height(titleLine), contentAlignment = Alignment.Center) {
          LineIcon(R.drawable.ic_clock, size = 20.dp, tint = if (due) colors.primary else colors.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Text(day, style = cardTitleStyle(), color = colors.primary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).alignByBaseline())
        Spacer(Modifier.width(12.dp))
        if (due) Text("DUE", style = captionStyle(), color = colors.primary, modifier = Modifier.alignByBaseline())
        else countdown?.let { CountdownValue(it, urgent = it.unit == "min", Modifier.alignByBaseline()) }
      }
      Spacer(Modifier.height(12.dp))
      CardHairline()
      Spacer(Modifier.height(6.dp))
      reminders.forEach { reminder ->
        Row(
          Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClickLabel = "Edit", role = Role.Button) { onOpen(reminder.id) }.padding(vertical = 5.dp)
        ) {
          CheckCircle(reminder.text) { onDone(listOf(reminder)) }
          Spacer(Modifier.width(10.dp))
          Text(local(reminder.at!!, zone).format(DateTimeFormatter.ofPattern("HH:mm")), style = labelStyle(), color = colors.primary, modifier = Modifier.alignByBaseline())
          Spacer(Modifier.width(10.dp))
          Column(Modifier.weight(1f).alignByBaseline()) {
            Text(reminder.text, style = itemStyle(), maxLines = 3, overflow = TextOverflow.Ellipsis)
            reminder.repeat?.let { Text(Copy.repeatLabel(it).uppercase(), style = captionStyle(), color = colors.onSurfaceVariant) }
          }
        }
      }
      if (onTomorrow != null) {
        Spacer(Modifier.height(8.dp))
        TextAction("All to tomorrow", onTomorrow, Modifier.align(Alignment.End), vertical = 0.dp, color = colors.onSurfaceVariant)
      }
    }
  }
}

/** The countdown on a card: the number rolls as it changes, the unit under the baseline in mono. */
@Composable
private fun CountdownValue(countdown: Countdown, urgent: Boolean, modifier: Modifier = Modifier) {
  val color = if (urgent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
  Row(modifier.clearAndSetSemantics { contentDescription = "In ${countdown.value} ${countdown.unit}" }) {
    RollingNumber(countdown.value, if (urgent) cardTitleStyle().copy(fontWeight = FontWeight.SemiBold) else cardTitleStyle(), color, Modifier.alignByBaseline())
    Spacer(Modifier.width(4.dp))
    Text(countdown.unit.uppercase(), style = captionStyle(), color = if (urgent) color else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline())
  }
}

/**
 * A reminder: icon and label, the text, then Done. Due (there's an [onTomorrow]), the card is warm.
 * Done plays first (the card warms with the Confirm haptic), then the change is saved: a one-off card
 * leaves, a repeating one cools back down while its countdown rolls to the next date.
 */
@Composable
private fun ReminderCard(reminder: Reminder, icon: Int, label: List<String>, onTomorrow: (() -> Unit)?, trailing: @Composable (Modifier) -> Unit, appear: Animatable<Float, AnimationVector1D>?, onOpen: () -> Unit, onDone: () -> Unit) {
  val due = onTomorrow != null
  val haptics = LocalHapticFeedback.current
  val reduced = rememberReducedMotion()
  val scope = rememberCoroutineScope()
  val warmth = remember { Animatable(if (due) 1f else 0f) }
  // One Done per tap: a second tap during the animation would skip a repeating reminder's next date.
  var busy by remember { mutableStateOf(false) }
  LaunchedEffect(due) { warmth.animateTo(if (due) 1f else 0f, tween(480, easing = Motion.EaseUi)) }
  PressCard(onClick = onOpen, onClickLabel = "Edit", warmth = { warmth.value }, appear = { appear?.value ?: 1f }) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      // The accent only when due, as the card's warmth.
      LineIcon(icon, tint = if (due) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.width(10.dp))
      // DUE first when it's there: at a large font size the end of the line is what gets cut.
      if (due) CardLabel(state = "DUE", trail = label.map { it.uppercase() }, maxLines = 2, modifier = Modifier.weight(1f))
      // The date in the accent, as on a day's card.
      else CardLabel(state = label.first().uppercase(), trail = label.drop(1).map { it.uppercase() }, maxLines = 2, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    // The countdown at the end of the title's line, as on a day's card.
    Row {
      Text(reminder.text, style = cardTitleStyle(), maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).alignByBaseline())
      Spacer(Modifier.width(12.dp))
      trailing(Modifier.alignByBaseline())
    }
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      TextAction(
        "Done",
        {
          if (busy) return@TextAction
          busy = true
          haptics.performHapticFeedback(HapticFeedbackType.Confirm)
          scope.launch {
            // Scrolled away before the animation ends, the card takes it with it: it's done all the same.
            try {
              if (!reduced) warmth.animateTo(1f, tween(360, easing = Motion.EaseEntrance))
            } finally {
              onDone()
            }
            // Still here: it repeats, and cools down while its countdown rolls to the next date.
            warmth.animateTo(0f, tween(480, easing = Motion.EaseUi))
            busy = false
          }
        },
        vertical = 0.dp,
        icon = R.drawable.ic_check,
        onClickLabel = "Done: ${reminder.text}",
      )
      if (onTomorrow != null) TextAction("Tomorrow", { if (!busy) onTomorrow() }, vertical = 0.dp, color = MaterialTheme.colorScheme.onSurfaceVariant, onClickLabel = "Tomorrow: ${reminder.text}")
    }
  }
}

/**
 * Text revealed by a soft edge sweeping left to right, while it rises and goes from a blur to sharp, as
 * the habit tracker's greeting (home/HomeScreen.kt). The padding leaves room for italic overhangs and
 * the blur, which the layer would otherwise clip.
 */
@Composable
private fun RevealText(text: String, style: TextStyle, color: Color, progress: () -> Float) {
  Text(
    text,
    style = style,
    color = color,
    textAlign = TextAlign.Center,
    modifier =
      Modifier.layout { measurable, constraints ->
          val placeable = measurable.measure(constraints)
          val room = BLUR_ROOM.roundToPx()
          layout(placeable.width, placeable.height - 2 * room) { placeable.place(0, -room) }
        }
        .graphicsLayer {
          val p = progress()
          compositingStrategy = if (p < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
          translationY = (1f - p) * 8.dp.toPx()
          val blur = ((1f - p) * 8.dp.toPx()).roundToInt().toFloat()
          renderEffect = if (blur >= 1f) BlurEffect(blur, blur, TileMode.Decal) else null
        }
        .drawWithContent {
          val p = progress()
          drawContent()
          if (p < 1f) {
            val feather = size.width * 0.35f
            val start = p * (size.width + feather) - feather
            drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = start, endX = start + feather), blendMode = BlendMode.DstIn)
          }
        }
        .padding(horizontal = 12.dp, vertical = BLUR_ROOM),
  )
}

private val BLUR_ROOM = 10.dp

/**
 * The time, to the minute, while Home is on screen: countdowns and "today" follow the clock. Only
 * while the app is visible; coming back reads the clock at once.
 */
@Composable
private fun rememberMinute(): LocalDateTime {
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  val now by produceState(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)) {
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (true) {
        value = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
        delay(60_000 - System.currentTimeMillis() % 60_000 + 50)
      }
    }
  }
  return now
}
