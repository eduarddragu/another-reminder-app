package dev.eduarddragu.anotherreminderapp.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import dev.eduarddragu.anotherreminderapp.ui.components.touchTarget
import dev.eduarddragu.anotherreminderapp.ui.components.labelStyle
import dev.eduarddragu.anotherreminderapp.ui.components.captionStyle
import dev.eduarddragu.anotherreminderapp.ui.components.cardTitleStyle
import dev.eduarddragu.anotherreminderapp.ui.components.Tile
import dev.eduarddragu.anotherreminderapp.ui.components.accentFill
import dev.eduarddragu.anotherreminderapp.ui.components.Section
import android.Manifest
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.animation.animateContentSize
import dev.eduarddragu.anotherreminderapp.ui.components.ConfirmDiscard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import dev.eduarddragu.anotherreminderapp.R
import dev.eduarddragu.anotherreminderapp.theme.Motion
import dev.eduarddragu.anotherreminderapp.ui.components.LineIcon
import dev.eduarddragu.anotherreminderapp.ui.components.PressCard
import dev.eduarddragu.anotherreminderapp.ui.components.SaveButton
import dev.eduarddragu.anotherreminderapp.ui.components.SpotMap
import dev.eduarddragu.anotherreminderapp.ui.components.lineStyle
import dev.eduarddragu.anotherreminderapp.ui.components.rememberArrival
import dev.eduarddragu.anotherreminderapp.ui.components.rememberReducedMotion
import dev.eduarddragu.anotherreminderapp.ui.components.rise
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dev.eduarddragu.anotherreminderapp.data.MapsLinks
import dev.eduarddragu.anotherreminderapp.data.Search
import dev.eduarddragu.anotherreminderapp.data.Store
import dev.eduarddragu.anotherreminderapp.domain.MapsShare
import dev.eduarddragu.anotherreminderapp.domain.Coordinates
import dev.eduarddragu.anotherreminderapp.domain.Data
import dev.eduarddragu.anotherreminderapp.domain.Place
import dev.eduarddragu.anotherreminderapp.domain.Spot
import dev.eduarddragu.anotherreminderapp.triggers.GeofenceReceiver
import dev.eduarddragu.anotherreminderapp.triggers.Notifications
import dev.eduarddragu.anotherreminderapp.ui.components.ButtonLabel
import dev.eduarddragu.anotherreminderapp.ui.components.CardLabel
import dev.eduarddragu.anotherreminderapp.ui.components.ConfirmDelete
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import dev.eduarddragu.anotherreminderapp.ui.components.Field
import dev.eduarddragu.anotherreminderapp.ui.components.ScreenTitle
import dev.eduarddragu.anotherreminderapp.ui.components.Screen
import dev.eduarddragu.anotherreminderapp.ui.components.TextAction

@Composable
fun PlacesScreen(data: Data, onOpen: (Int?) -> Unit) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val arrival = rememberArrival(2 + minOf(data.places.size, 6), delayOf = { if (it < 2) 70L * it else 280L + Motion.STAGGER * (it - 2) }, durationOf = { Motion.ENTRANCE })
  val list = rememberLazyListState()
  // Hold a card, then drag it: the order lives here while dragging and is saved when it's let go.
  var order by remember(data.places) { mutableStateOf(data.places.map { it.id }) }
  var dragging by remember { mutableStateOf<Int?>(null) }
  var offset by remember { mutableFloatStateOf(0f) }
  fun drop() {
    // Against the store, not [data]: the gesture's callbacks outlive the composition that made them.
    if (order != Store.data.value.places.map { it.id }) Store.update(context) { it.reorderPlaces(order) }
    dragging = null
    offset = 0f
  }
  /** Swaps the dragged card with a neighbour once its middle has crossed the neighbour's. */
  fun follow(id: Int) {
    val items = list.layoutInfo.visibleItemsInfo
    val me = items.firstOrNull { it.key == id } ?: return
    val centre = me.offset + offset + me.size / 2f
    val index = order.indexOf(id)
    val below = order.getOrNull(index + 1)?.let { k -> items.firstOrNull { it.key == k } }
    val above = order.getOrNull(index - 1)?.let { k -> items.firstOrNull { it.key == k } }
    when {
      below != null && centre > below.offset + below.size / 2f -> {
        order = order.toMutableList().apply { add(index + 1, removeAt(index)) }
        offset -= (below.offset - me.offset).toFloat()
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
      }
      above != null && centre < above.offset + above.size / 2f -> {
        order = order.toMutableList().apply { add(index - 1, removeAt(index)) }
        offset += (me.offset - above.offset).toFloat()
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
      }
    }
  }

  val (accent, onAccent) = accentFill()
  Screen(bottomBar = { Button({ onOpen(null) }, shape = MaterialTheme.shapes.medium, colors = ButtonDefaults.buttonColors(accent, onAccent), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { ButtonLabel(R.drawable.ic_plus, "New place") } }, state = list) {
    item { ScreenTitle("Places", Modifier.padding(bottom = 24.dp).rise(arrival[0], 16.dp)) }
    if (data.places.isEmpty()) item { Text("No places yet. Add the supermarket first.", style = lineStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.rise(arrival[1])) }
    itemsIndexed(order.mapNotNull(data::place), key = { _, place -> place.id }) { index, place ->
      val waiting = data.reminders.count { it.placeId == place.id }
      val step = arrival[2 + minOf(index, 5)]
      val lifted = dragging == place.id
      val lift by animateFloatAsState(if (lifted) 1f else 0f, tween(Motion.SHORT, easing = Motion.EaseUi), label = "lift")
      val cardShape = MaterialTheme.shapes.large
      Box(
        Modifier.padding(bottom = 8.dp)
          // The others glide out of the way; the one in hand follows the finger instead.
          .then(if (lifted) Modifier else Modifier.animateItem(placementSpec = tween(Motion.LIST, easing = Motion.EaseUi)))
          .zIndex(if (lifted) 1f else 0f)
          .graphicsLayer {
            translationY = if (lifted) offset else 0f
            scaleX = 1f + 0.03f * lift
            scaleY = 1f + 0.03f * lift
            shadowElevation = 12.dp.toPx() * lift
            shape = cardShape
            clip = false
          }
          // Keyed on the places too: saving an order makes a new [order] state, and the old gesture would write to the old one.
          .pointerInput(place.id, data.places) {
            detectDragGesturesAfterLongPress(
              onDragStart = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                dragging = place.id
                offset = 0f
              },
              onDrag = { change, amount ->
                change.consume()
                offset += amount.y
                follow(place.id)
              },
              onDragEnd = { drop() },
              onDragCancel = { drop() },
            )
          }
      ) {
        PressCard(onClick = { onOpen(place.id) }, onClickLabel = "Edit", appear = { step.value }) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                LineIcon(R.drawable.ic_pin, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                CardLabel(lead = listOf(spots(place.spots.size).uppercase()), state = if (waiting > 0) (if (waiting == 1) "1 REMINDER" else "$waiting REMINDERS") else null, maxLines = 1)
              }
              Spacer(Modifier.height(8.dp))
              Text(place.name, style = cardTitleStyle(), color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            SpotMap(place.spots, Modifier.size(72.dp).clip(MaterialTheme.shapes.medium))
          }
        }
      }
    }
    if (data.places.isNotEmpty()) {
      item {
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (data.places.size > 1) Text("Hold a card to move it. Home lists place reminders in this order.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          OsmCredit()
        }
      }
    }
  }
}

/** OpenStreetMap's licence asks for this wherever its tiles show. */
@Composable
private fun OsmCredit(modifier: Modifier = Modifier) =
  Text("MAPS © OPENSTREETMAP CONTRIBUTORS", style = captionStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)

private fun spots(n: Int) = if (n == 1) "1 spot" else "$n spots"

// Spots as "lat|lng|label" strings: a label can hold any character but a newline-free "|"-split keeps the first two.
private val SpotsSaver =
  listSaver<List<Spot>, String>(
    save = { it.map { s -> "${s.lat}|${s.lng}|${s.label}" } },
    restore = { it.map { line -> line.split("|", limit = 3).let { (lat, lng, label) -> Spot(lat.toDouble(), lng.toDouble(), label) } } },
  )

@Composable
fun PlaceEditor(data: Data, id: Int?, incoming: MapsShare?, onIncomingConsumed: () -> Unit, onSaved: (Int) -> Unit, onClose: () -> Unit) {
  val context = LocalContext.current
  val existing = id?.let(data::place)
  var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
  var spots by rememberSaveable(stateSaver = SpotsSaver) { mutableStateOf(existing?.spots.orEmpty()) }
  // The search follows the name until it's edited: "Esselunga Lorenteggio" is typed once.
  var query by rememberSaveable { mutableStateOf("") }
  var queryEdited by rememberSaveable { mutableStateOf(false) }
  val shownQuery = if (queryEdited) query else name
  var results by remember { mutableStateOf(emptyList<Search.Found>()) }
  var searching by remember { mutableStateOf(false) }
  var locating by remember { mutableStateOf(false) }
  var note by rememberSaveable { mutableStateOf<String?>(null) }
  var confirmDelete by rememberSaveable { mutableStateOf(false) }
  var confirmDiscard by rememberSaveable { mutableStateOf(false) }
  var saved by remember { mutableStateOf(false) }
  val waiting = existing?.let { p -> data.reminders.count { it.placeId == p.id } } ?: 0
  // Positions, not labels: a label filled in on its own isn't a change to confirm.
  val dirty = name != existing?.name.orEmpty() || spots.map { it.lat to it.lng } != existing?.spots.orEmpty().map { it.lat to it.lng }
  // On a place that has its spots, finding another stays folded behind "Add another spot" until wanted.
  var findOpen by rememberSaveable { mutableStateOf(existing == null || existing.spots.isEmpty()) }
  BackHandler(dirty && !saved) { confirmDiscard = true }

  val haptics = LocalHapticFeedback.current
  val focus = LocalFocusManager.current
  val labelScope = rememberCoroutineScope()
  fun add(spot: Spot) {
    if (spots.any { it.samePlace(spot) }) return
    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    spots = spots + spot
    // Bare coordinates: what's there is looked up and shown in their place.
    if (spot.label.isBlank()) labelScope.launch { Search.label(spot)?.let { label -> spots = spots.map { if (it.samePlace(spot) && it.label.isBlank()) it.copy(label = label) else it } } }
  }

  fun locate() {
    locating = true
    note = null
    currentSpot(context) { spot ->
      locating = false
      if (spot == null) note = "No position yet. Is location on?"
      else add(spot.copy(label = "Where I was, ${LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))}"))
    }
  }
  val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
    if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true) locate() else note = "No location, no idea where you are. Allow it, or search instead."
  }
  val parsed = Coordinates.parse(shownQuery)
  val scope = rememberCoroutineScope()
  var running by remember { mutableStateOf<Job?>(null) }

  /** Lists what the first of [queries] to match anything finds, nearest first, and says how it went. */
  suspend fun list(queries: List<String>, some: String?, none: String) {
    // Around the phone's last position, else around this place's own spots.
    val near = lastSpot(context) ?: spots.firstOrNull()
    var found: List<Search.Found>? = emptyList()
    for (q in queries) {
      found = Search.find(q, near)
      if (found == null || found.isNotEmpty()) break
    }
    results = found.orEmpty()
    note = when {
      found == null -> "Search didn't answer. Check the connection, or paste coordinates."
      found.isEmpty() -> none
      else -> some
    }
    searching = false
  }

  fun search() {
    val q = shownQuery.trim()
    if (q.isEmpty() || searching) return
    searching = true
    note = null
    running = scope.launch { list(listOf(q), some = null, none = "Nothing called that. Add the street or the city.") }
  }

  /**
   * A Google Maps place, shared to the app or pasted as a link: its spot when it carries one, else a search
   * for its name and address (a phone's share link expands to "/maps/place/<address>" with no coordinates),
   * so the right branch is picked from a list rather than guessed.
   */
  fun take(share: MapsShare) {
    findOpen = true
    if (name.isBlank()) share.name?.let { name = it }
    note = null
    // A search still running would put its results over these.
    running?.cancel()
    searching = true
    scope.launch {
      val resolved = share.spot?.let { MapsLinks.Resolved(it, null) } ?: share.link?.let { MapsLinks.resolve(it) }
      val place = resolved?.place
      if (name.isBlank()) place?.let { name = it.substringBefore(",") }
      val spot = resolved?.spot
      if (spot != null) {
        add(spot.copy(label = listOfNotNull(share.name, share.address).joinToString(" · ").ifBlank { place.orEmpty() }))
        note = "Added from Google Maps."
        searching = false
        return@launch
      }
      // The whole name and address first, then the address alone; the right branch is picked from the list.
      list((share.query ?: place)?.let(MapsShare::searches).orEmpty(), some = "Found it. Pick the right one.", none = "Maps sent something I couldn't place. Search it here.")
    }
  }

  /** The search field's action: a pasted Google Maps link is a place, not words to look for. */
  fun submit() = if (shownQuery.contains("://")) take(MapsShare.parse(shownQuery)) else search()

  // Spots with no label (from before labels) get their address, looked up once when the page opens;
  // pasted coordinates get theirs as they're added (see add()).
  LaunchedEffect(Unit) {
    for (spot in spots.filter { it.label.isBlank() }) {
      val label = Search.label(spot) ?: continue
      fun named(list: List<Spot>) = list.map { if (it.samePlace(spot) && it.label.isBlank()) it.copy(label = label) else it }
      spots = named(spots)
      // Kept straight away on a saved place that has this spot: a label isn't an edit to confirm.
      val placeId = existing?.id ?: continue
      Store.update(context) { d -> d.place(placeId)?.let { p -> d.upsert(p.copy(spots = named(p.spots))) } ?: d }
    }
  }

  // Consuming the share changes this effect's key; the work runs in the screen's scope, so it isn't cancelled.
  LaunchedEffect(incoming) {
    val share = incoming ?: return@LaunchedEffect
    onIncomingConsumed()
    take(share)
  }

  val snackbar = remember { SnackbarHostState() }
  val done = rememberDone(snackbar)
  val arrival = rememberArrival(4)
  val pulse = rememberLocatingPulse(locating || searching)

  @Composable
  fun FindCard(label: String, modifier: Modifier) {
    Section(label, modifier.animateContentSize(tween(Motion.LIST, easing = Motion.EaseUi))) {
      val canSearch = parsed == null && shownQuery.isNotBlank() && !searching
      Field(
        shownQuery,
        {
          query = it
          queryEdited = true
          results = emptyList()
          // It was about the words before these.
          note = null
        },
        "Search a shop or an address",
        Modifier.fillMaxWidth(),
        placeholder = "Shop, address or Maps link",
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
        trailing = {
          Box(Modifier.touchTarget(Modifier.clickable(enabled = canSearch, role = Role.Button) { submit() }.semantics { contentDescription = "Search" })) {
            LineIcon(R.drawable.ic_search, tint = if (canSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
          }
        },
      )
      // One line under the field, whatever there is to say: how the search went comes before how to search.
      Text(
        if (searching) "Searching…" else note ?: if (parsed != null) "That's a position. No search needed." else "Like \u201cEsselunga viale Piave\u201d. Coordinates work too.",
        style = MaterialTheme.typography.bodyMedium,
        color = if (note != null && !searching) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp).graphicsLayer { alpha = if (searching) pulse.value else 1f },
      )
      if (parsed != null) TextAction("Add these coordinates", { add(parsed); query = ""; queryEdited = true }, vertical = 4.dp, icon = R.drawable.ic_plus)
      // The list stays after a pick, so three branches are three taps. New results scroll into view:
      // under the keyboard and the bottom bar they'd go unseen.
      val showResults = remember { BringIntoViewRequester() }
      LaunchedEffect(results) { if (results.isNotEmpty()) showResults.bringIntoView() }
      if (results.isNotEmpty()) Spacer(Modifier.height(1.dp).bringIntoViewRequester(showResults))
      results.forEach { found ->
        val added = spots.any { it.samePlace(found.spot) }
        Row(
          Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(enabled = !added, onClickLabel = "Add ${found.title} as a spot") {
            add(found.spot.copy(label = listOf(found.title, found.address).distinct().joinToString(" · ")))
            if (name.isBlank()) name = found.title
          }.padding(vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LineIcon(R.drawable.ic_pin, size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(Modifier.width(12.dp))
          Column(Modifier.weight(1f)) {
            Text(found.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(found.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
          }
          Spacer(Modifier.width(8.dp))
          LineIcon(if (added) R.drawable.ic_check else R.drawable.ic_plus, size = 20.dp)
        }
      }
      if (results.isNotEmpty()) OsmCredit()
      Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tile(
          { if (!locating) { if (hasFine(context)) locate() else askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) } },
          Modifier.weight(1f).fillMaxHeight().graphicsLayer { alpha = if (locating) pulse.value else 1f },
        ) { ButtonLabel(R.drawable.ic_locate, if (locating) "Locating…" else "Where I am") }
        Tile({ openInMaps(context, if (name.isBlank()) "geo:0,0" else "geo:0,0?q=${Uri.encode(name)}") }, Modifier.weight(1f).fillMaxHeight()) { ButtonLabel(R.drawable.ic_map, "Google Maps") }
      }
      Text("In Google Maps: tap the shop, Share, then pick this app.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
  }

  @Composable
  fun PlaceCard(modifier: Modifier) {
    // Another one of these, on the row that counts them; the search opens only when asked for.
    Section(spots(spots.size), modifier, action = { if (existing != null && !findOpen) TextAction("Add another spot", { findOpen = true }, vertical = 0.dp, icon = R.drawable.ic_plus) }) {
      Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentColor = MaterialTheme.colorScheme.onSurface)) {
        // The place as it sits on the ground: every spot inside its radius.
        Box(Modifier.fillMaxWidth().height(168.dp)) {
          SpotMap(spots, Modifier.fillMaxSize())
          // On a scrap of the card, so the streets don't run through it.
          OsmCredit(Modifier.align(Alignment.BottomEnd).padding(horizontal = 16.dp, vertical = 10.dp).clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f)).padding(horizontal = 6.dp, vertical = 2.dp))
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).animateContentSize(tween(Motion.LIST, easing = Motion.EaseUi))) {
          spots.forEachIndexed { index, spot ->
            // The number on the label's first line, as in NumberedSteps.
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
              Text("%02d".format(index + 1), style = labelStyle(), color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(32.dp).alignByBaseline())
              Column(
                Modifier.weight(1f).alignByBaseline().clickable(onClickLabel = "Open spot ${index + 1} in Maps") {
                  openInMaps(context, "geo:${spot.lat},${spot.lng}?q=${spot.lat},${spot.lng}(${Uri.encode(spot.label.ifBlank { name.ifBlank { "Spot" } })})")
                }
              ) {
                Text(spot.label.ifBlank { Coordinates.format(spot) }, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
              }
              Spacer(Modifier.width(8.dp))
              TextAction("Remove", { spots = spots.filterNot { it.samePlace(spot) } }, Modifier.alignByBaseline(), vertical = 0.dp, color = MaterialTheme.colorScheme.onSurfaceVariant, onClickLabel = "Remove spot ${index + 1}")
            }
          }
        }
      }
    }
  }

  Screen(
    snackbar = snackbar,
    bottomBar = {
      if (existing != null) TextAction("Delete", { confirmDelete = true }, color = MaterialTheme.colorScheme.onSurfaceVariant, icon = R.drawable.ic_trash)
      SaveButton(
        enabled = name.isNotBlank() && spots.isNotEmpty(),
        onClick = {
          // Once: the screen is still tappable while it slides away.
          if (saved) return@SaveButton
          saved = true
          // An open line on its list closes first, which keeps what was typed.
          focus.clearFocus()
          val placeId = id ?: data.newId()
          Store.update(context) { it.upsert(Place(placeId, name.trim(), spots)) }
          onSaved(placeId)
        },
        modifier = Modifier.weight(1f),
      )
    }
  ) {
    item { ScreenTitle(if (existing == null) "New place" else name.ifBlank { "Place" }, Modifier.padding(bottom = 24.dp).rise(arrival[0], 16.dp)) }
    // First on a new place; last on one that has it, where the title already says it.
    fun LazyListScope.name(top: Dp) = item(key = "name") {
      Section("Name", Modifier.padding(top = top).rise(arrival[1]).animateItem()) {
        Field(name, { name = it }, "Name", Modifier.fillMaxWidth(), placeholder = "Like Esselunga", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
      }
    }
    if (existing == null) name(top = 0.dp)
    // The place and what's waiting there are one thing: its list is here too, editable the same way as on Home.
    if (existing != null) {
      item(key = "todo") {
        Section("Things to do here", Modifier.animateItem()) {
          PressCard(onClick = null, onClickLabel = null) {
            Column(Modifier.animateContentSize(tween(Motion.LIST, easing = Motion.EaseUi))) {
              val waitingHere = data.reminders.filter { it.placeId == existing.id }
              if (waitingHere.isEmpty()) Text("Nothing yet. Add the first thing.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              PlaceChecklist(existing.id, existing.name, waitingHere, done)
            }
          }
        }
      }
    }
    // A place being edited shows what it is first; a new one starts by finding it.
    if (existing != null && spots.isNotEmpty()) {
      item(key = "place") { PlaceCard(Modifier.padding(top = 24.dp).rise(arrival[2]).animateItem()) }
      if (findOpen) item(key = "find") { FindCard("Add another spot", Modifier.padding(top = 24.dp).rise(arrival[3]).animateItem()) }
    } else {
      item(key = "find") { FindCard("Find it", Modifier.padding(top = 24.dp).rise(arrival[2]).animateItem()) }
      if (spots.isNotEmpty()) item(key = "place") { PlaceCard(Modifier.padding(top = 24.dp).rise(arrival[3]).animateItem()) }
    }
    if (existing != null) name(top = 24.dp)
  }

  if (confirmDelete && existing != null) {
    ConfirmDelete(
      title = "Delete ${existing.name}?",
      text = when (waiting) {
        0 -> "Its spots go with it."
        1 -> "Its spots go with it, and so does its reminder."
        else -> "Its spots go with it, and so do its $waiting reminders."
      },
      onYes = {
        confirmDelete = false
        deletePlace(context, existing.id)
        onClose()
      },
      onNo = { confirmDelete = false },
    )
  }
  if (confirmDiscard) ConfirmDiscard(onDiscard = { confirmDiscard = false; onClose() }, onKeep = { confirmDiscard = false })
}

/** The place and its reminders, with its notification (the place's id), which would list things gone. */
private fun deletePlace(context: Context, id: Int) {
  Notifications.cancel(context, id)
  GeofenceReceiver.forget(context, id)
  Store.update(context) { it.removePlace(id) }
}

/** Google Maps if it's there, any map app otherwise. */
private fun openInMaps(context: Context, geo: String) {
  val intent = Intent(Intent.ACTION_VIEW, Uri.parse(geo))
  runCatching { context.startActivity(Intent(intent).setPackage("com.google.android.apps.maps")) }.recoverCatching { context.startActivity(intent) }
}

private fun hasFine(context: Context) = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** The phone's last known position, if location is allowed and it has one; never waits for a fix. */
@SuppressLint("MissingPermission") // checked first
private suspend fun lastSpot(context: Context): Spot? {
  if (!hasFine(context)) return null
  return suspendCancellableCoroutine { continuation ->
    LocationServices.getFusedLocationProviderClient(context).lastLocation
      .addOnSuccessListener { continuation.resume(it?.let { l -> Spot(l.latitude, l.longitude) }) }
      .addOnFailureListener { continuation.resume(null) }
  }
}

@SuppressLint("MissingPermission") // only called with the fine location permission
private fun currentSpot(context: Context, onResult: (Spot?) -> Unit) {
  LocationServices.getFusedLocationProviderClient(context)
    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
    .addOnSuccessListener { location -> onResult(location?.let { Spot(it.latitude, it.longitude) }) }
    .addOnFailureListener { onResult(null) }
}

/** "Locating…" breathes while the phone looks for a fix; still with animations off. */
@Composable
private fun rememberLocatingPulse(locating: Boolean): State<Float> {
  if (!locating || rememberReducedMotion()) return remember { mutableFloatStateOf(1f) }
  return rememberInfiniteTransition(label = "locating").animateFloat(1f, 0.55f, infiniteRepeatable(tween(900, easing = Motion.EaseLoop), RepeatMode.Reverse), label = "pulse")
}
