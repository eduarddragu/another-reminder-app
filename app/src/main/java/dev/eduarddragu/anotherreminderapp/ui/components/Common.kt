package dev.eduarddragu.anotherreminderapp.ui.components

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import dev.eduarddragu.anotherreminderapp.R
import dev.eduarddragu.anotherreminderapp.theme.danger
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import dev.eduarddragu.anotherreminderapp.theme.Motion
import dev.eduarddragu.anotherreminderapp.theme.NumeralsSmall
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.VerticalAlignmentLine
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * Mono labels, hours and list numbers: two steps over the tracker's labelMedium. Nothing read to act on goes
 * under 13sp here, and nothing at all under 12.
 */
@Composable
fun labelStyle(): TextStyle = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 1.2.sp)

/** Mono captions beside something bigger: a countdown's unit, "DATE" over the date. */
@Composable
fun captionStyle(): TextStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.6.sp)

/** The heading of a section on every screen: mono capitals in the accent. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) =
  Text(text.uppercase(), style = labelStyle(), color = MaterialTheme.colorScheme.primary, modifier = modifier)

/** A section of a form: its label on the page, an [action] at the end of the label's row, then what's in it. */
@Composable
fun Section(label: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) =
  Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      SectionLabel(label, Modifier.weight(1f))
      action()
    }
    content()
  }

/**
 * Every text field, and the only thing with an outline: an outline means "type here". The section's label
 * names it, so it carries only a [placeholder]; [description] is what TalkBack says.
 */
@Composable
fun Field(
  value: String,
  onValueChange: (String) -> Unit,
  description: String,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  textAlign: TextAlign = TextAlign.Unspecified,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  singleLine: Boolean = false,
  trailing: @Composable () -> Unit = {},
) {
  val colors = MaterialTheme.colorScheme
  var focused by remember { mutableStateOf(false) }
  val edge by animateColorAsState(if (focused) colors.primary else colors.onSurfaceVariant, tween(Motion.SHORT, easing = Motion.EaseUi), label = "field edge")
  val style = MaterialTheme.typography.bodyLarge
  BasicTextField(
    value,
    onValueChange,
    modifier.onFocusChanged { focused = it.isFocused }.semantics { contentDescription = description },
    textStyle = style.copy(color = colors.onSurface, textAlign = textAlign),
    singleLine = singleLine,
    cursorBrush = SolidColor(colors.primary),
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    decorationBox = { inner ->
      Row(Modifier.border(if (focused) 2.dp else 1.dp, edge, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), propagateMinConstraints = true) {
          if (value.isEmpty()) Text(placeholder, style = style, color = colors.onSurfaceVariant)
          inner()
        }
        trailing()
      }
    },
  )
}

/**
 * The accent as a fill, and what's written on it. At night a solid accent slab is the brightest thing on screen,
 * brighter than the title: a warm fill with accent text instead.
 */
@Composable
fun accentFill(): Pair<Color, Color> =
  MaterialTheme.colorScheme.let { if (isSystemInDarkTheme()) it.primaryContainer to it.primary else it.primary to it.onPrimary }

/**
 * Something to tap in a form, told by its fill and never by an outline: a choice when [selected] is given
 * ([accentFill] once chosen), a button otherwise.
 */
@Composable
fun Tile(onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean? = null, onClickLabel: String? = null, horizontal: Dp = 16.dp, content: @Composable RowScope.() -> Unit) {
  val colors = MaterialTheme.colorScheme
  val interaction = remember { MutableInteractionSource() }
  val press = pressScale(interaction)
  val (accent, onAccent) = accentFill()
  val fill by animateColorAsState(if (selected == true) accent else colors.surfaceContainerLow, tween(Motion.SHORT, easing = Motion.EaseUi), label = "tile")
  CompositionLocalProvider(LocalContentColor provides if (selected == true) onAccent else colors.onSurface, LocalTextStyle provides MaterialTheme.typography.labelLarge) {
    Row(
      modifier
        .graphicsLayer {
          scaleX = press.value
          scaleY = press.value
        }
        .clip(MaterialTheme.shapes.medium)
        .drawBehind { drawRect(fill) }
        .then(
          if (selected != null) Modifier.selectable(selected, interaction, indication = null, role = Role.RadioButton, onClick = onClick)
          else Modifier.clickable(interaction, indication = null, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
        )
        .heightIn(min = 48.dp)
        .padding(horizontal = horizontal, vertical = 12.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

/**
 * A text action at the edge of a row or on its own line: accent text with no button box, so it sits
 * exactly on the gutter (a TextButton centres short labels in a 58dp minimum width) and doesn't make
 * its line taller than the text beside it. [vertical] padding is part of its layout; the touch area
 * grows to 48dp either way without moving anything (see [touchTarget]). [color] is the accent; a way
 * out that shouldn't invite a tap can be muted.
 */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, vertical: Dp = 12.dp, color: Color = MaterialTheme.colorScheme.primary, @DrawableRes icon: Int? = null, iconColumn: Dp = 18.dp, iconGap: Dp = 6.dp, onClickLabel: String? = null) {
  val shown = if (enabled) color else color.copy(alpha = 0.38f)
  Row(
    modifier.touchTarget(Modifier.clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)).padding(vertical = vertical),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      Box(Modifier.width(iconColumn), contentAlignment = Alignment.Center) { LineIcon(icon, size = 18.dp, tint = shown) }
      Spacer(Modifier.width(iconGap))
    }
    Text(text, style = MaterialTheme.typography.labelLarge, color = shown)
  }
}

/** A button's content: its line icon, then the label. */
@Composable
fun ButtonLabel(@DrawableRes icon: Int, text: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    LineIcon(icon, size = 18.dp, tint = LocalContentColor.current)
    Spacer(Modifier.width(8.dp))
    Text(text)
  }
}

/** Asks before deleting: what goes, then "No" (muted, the safe way out) and "Yes, delete" in red. */
@Composable
fun ConfirmDelete(title: String, text: String, onYes: () -> Unit, onNo: () -> Unit) =
  Confirm(R.drawable.ic_trash, title, text, yes = "Yes, delete", no = "No", onYes = onYes, onNo = onNo)

/** Back out of an editor with unsaved changes. */
@Composable
fun ConfirmDiscard(onDiscard: () -> Unit, onKeep: () -> Unit) =
  Confirm(R.drawable.ic_trash, "Discard changes?", "What you changed here goes. Nothing else does.", yes = "Discard", no = "Keep editing", onYes = onDiscard, onNo = onKeep)

/**
 * The way out of a dialog, beside its [TextAction]. Not TextButtons: their own padding adds to the dialog's, and
 * the words float 12dp off the corner its text is aligned to.
 */
@Composable
fun DialogDismiss(text: String, onClick: () -> Unit) = TextAction(text, onClick, Modifier.padding(end = 16.dp), vertical = 0.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Confirm(@DrawableRes icon: Int, title: String, text: String, yes: String, no: String, onYes: () -> Unit, onNo: () -> Unit) {
  AlertDialog(
    onDismissRequest = onNo,
    icon = { LineIcon(icon, size = 24.dp, tint = danger) },
    title = { Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center) },
    text = { Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
    confirmButton = { TextAction(yes, onYes, vertical = 0.dp, color = danger) },
    dismissButton = { DialogDismiss(no, onNo) },
    shape = MaterialTheme.shapes.extraLarge,
  )
}

/**
 * Applies [clickable] (a click, a selection) on an area at least [size] each way, while the layout
 * keeps the content's own size: baselines, flush edges and line heights stay where they were, and the
 * extra area overlaps the neighbours. Unlike Compose's own touch slop, the grown area wins over a
 * clickable parent (a tap just beside "Keep going today" doesn't open the row). Intrinsic sizes are the
 * content's, so rows measured by intrinsics don't grow either.
 */
fun Modifier.touchTarget(clickable: Modifier, size: Dp = 48.dp): Modifier = this then TouchArea(size, grow = false) then clickable then TouchArea(size, grow = true)

// Where the content sits inside the grown area: the inner half reports it, the outer half reads it
// (alignment lines travel with each measurement, so nothing is shared between passes).
private val ContentLeft = VerticalAlignmentLine(::min)
private val ContentRight = VerticalAlignmentLine(::max)
private val ContentTop = HorizontalAlignmentLine(::min)
private val ContentBottom = HorizontalAlignmentLine(::max)

private data class TouchArea(val size: Dp, val grow: Boolean) : ModifierNodeElement<TouchAreaNode>() {
  override fun create() = TouchAreaNode(size, grow)

  override fun update(node: TouchAreaNode) {
    node.size = size
    node.grow = grow
  }
}

/**
 * [grow]: the inner half, which centres the content in at least [size] each way. Otherwise the outer
 * half, which lays out only the content's bounds and lets the rest overlap.
 */
private class TouchAreaNode(var size: Dp, var grow: Boolean) : Modifier.Node(), LayoutModifierNode {
  override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
    val target = size.roundToPx()
    // Room for the inner half to grow past the outer half's constraints.
    val slack = 2 * target
    if (grow) {
      // The outer half's own constraints again: the content measures as if nothing were around it.
      val own =
        Constraints(
          minWidth = constraints.minWidth,
          maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth - slack else Constraints.Infinity,
          minHeight = constraints.minHeight,
          maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight - slack else Constraints.Infinity,
        )
      val content = measurable.measure(own)
      val width = maxOf(content.width, target)
      val height = maxOf(content.height, target)
      val x = (width - content.width) / 2
      val y = (height - content.height) / 2
      val lines = mapOf(ContentLeft to x, ContentRight to x + content.width, ContentTop to y, ContentBottom to y + content.height)
      return layout(width, height, lines) { content.place(x, y) }
    }
    val loose =
      constraints.copy(
        maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + slack else Constraints.Infinity,
        maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight + slack else Constraints.Infinity,
      )
    val grown = measurable.measure(loose)
    val left = grown[ContentLeft]
    val top = grown[ContentTop]
    if (left == AlignmentLine.Unspecified || top == AlignmentLine.Unspecified) return layout(grown.width, grown.height) { grown.place(0, 0) }
    return layout(grown[ContentRight] - left, grown[ContentBottom] - top) { grown.place(-left, -top) }
  }

  override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) = measurable.minIntrinsicWidth(height)

  override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) = measurable.maxIntrinsicWidth(height)

  override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) = measurable.minIntrinsicHeight(width)

  override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) = measurable.maxIntrinsicHeight(width)
}

/**
 * A card's mono label: muted parts joined by " · ", with only [state] (done, new, a review, now) in
 * the accent. The parts are given in place, so a habit named like a state word stays muted.
 */
@Composable
fun CardLabel(modifier: Modifier = Modifier, lead: List<String> = emptyList(), state: String? = null, trail: List<String> = emptyList(), maxLines: Int = Int.MAX_VALUE) {
  val colors = MaterialTheme.colorScheme
  Text(
    buildAnnotatedString {
      var first = true
      fun separate() {
        if (!first) append(" · ")
        first = false
      }
      lead.forEach {
        separate()
        append(it)
      }
      if (state != null) {
        separate()
        withStyle(SpanStyle(color = colors.primary)) { append(state) }
      }
      trail.forEach {
        separate()
        append(it)
      }
    },
    style = labelStyle(),
    color = colors.onSurfaceVariant,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}


/** "01 ..." rows (how it works), arriving one at a time from [startDelay]. */
@Composable
fun NumberedSteps(items: List<String>, startDelay: Long) {
  val arrival = rememberArrival(items.size, delayOf = { startDelay + Motion.STAGGER * it.toLong() }, durationOf = { Motion.ENTRANCE })
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    items.forEachIndexed { index, item ->
      Row(Modifier.rise(arrival[index], 8.dp)) {
        Text("%02d".format(index + 1), style = labelStyle(), color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(32.dp).alignByBaseline())
        Text(item, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.alignByBaseline())
      }
    }
  }
}

/** The title of every card (a day, a place, a reminder) and the values set beside it, one step over the items under it. The serif is for a screen's own title. */
fun cardTitleStyle(): TextStyle = NumeralsSmall.copy(fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = 0.sp)

/** As tall as a card title's first line, scaling with the system's text size so leading icons and chevrons stay centred on it. */
@Composable
fun cardTitleLine(): Dp = with(LocalDensity.current) { cardTitleStyle().lineHeight.toDp() }

/** The serif italic line under a title (Home's "Waiting for you at Esselunga."), as the habit tracker's. */
@Composable
fun lineStyle(): TextStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium)

/** A line icon (res/drawable/ic_*.xml, 24dp, 1.75 stroke). */
@Composable
fun LineIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Dp = 22.dp, tint: Color = MaterialTheme.colorScheme.primary) =
  Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = modifier.size(size))

/**
 * Every card: a tonal surface that dips when pressed (settling back critically damped), can warm up
 * to the accent container ([warmth], 0 to 1), and arrives with [appear] (0 to 1, rising 24dp). All
 * three are read at draw time, so they never recompose the card.
 */
@Composable
fun PressCard(onClick: (() -> Unit)?, onClickLabel: String?, modifier: Modifier = Modifier, warmth: () -> Float = { 0f }, appear: () -> Float = { 1f }, content: @Composable ColumnScope.() -> Unit) {
  val colors = MaterialTheme.colorScheme
  val interaction = remember { MutableInteractionSource() }
  val press = pressScale(interaction)
  val open = colors.surfaceContainerLow
  val warm = colors.primaryContainer
  Column(
    modifier
      .fillMaxWidth()
      .graphicsLayer {
        val p = appear()
        alpha = p
        translationY = (1f - p) * 24.dp.toPx()
        scaleX = press.value
        scaleY = press.value
      }
      .clip(MaterialTheme.shapes.large)
      .drawBehind { drawRect(lerp(open, warm, warmth())) }
      // Without [onClick] it's the same card, only not pressable (a list that is edited in place).
      .then(if (onClick != null) Modifier.clickable(interaction, indication = null, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else Modifier)
      .padding(20.dp),
    content = content,
  )
}

/**
 * Save at the bottom of an editor: stays warm while it can't save yet (only its label dims), as the
 * habit tracker's log form, so the bar never turns into a grey slab.
 */
@Composable
fun SaveButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "Save") {
  val (accent, onAccent) = accentFill()
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = MaterialTheme.shapes.medium,
    colors = ButtonDefaults.buttonColors(accent, onAccent, disabledContainerColor = accent, disabledContentColor = onAccent.copy(alpha = 0.5f)),
    modifier = modifier.heightIn(min = 48.dp),
  ) { ButtonLabel(R.drawable.ic_check, label) }
}
