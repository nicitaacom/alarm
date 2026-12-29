package com.nicitaacom.alarm.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicitaacom.alarm.R
import com.nicitaacom.alarm.logic.SwipeResult
import com.nicitaacom.alarm.logic.swipeResult
import com.nicitaacom.alarm.logic.typedMatches
import com.nicitaacom.alarm.ring.RingItem
import kotlin.math.roundToInt

/** 1 tap stops. A timer has no Snooze. */
@Composable
fun TapControls(item: RingItem, onSnooze: () -> Unit, onStop: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (item.canSnooze) SnoozeButton(item.snoozeMinutes, onSnooze)
        PrimaryButton("Stop", onClick = onStop, modifier = Modifier.fillMaxWidth().height(88.dp), textSize = 28.sp)
    }
}

/** Stop only works after [RingItem.stopText] is typed. Snooze stays 1 tap. */
@Composable
fun TypeControls(item: RingItem, onSnooze: () -> Unit, onStop: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    val matches = typedMatches(typed, item.stopText)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Type to stop", style = MaterialTheme.typography.bodyMedium)
        Text(item.stopText, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            singleLine = true,
            // a suggested word would do the typing for you: the password keyboard suggests none, and the
            // typed letters stay visible
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (matches) onStop() }),
            modifier = Modifier.fillMaxWidth(),
        )
        PrimaryButton(
            "Stop",
            onClick = onStop,
            modifier = Modifier.fillMaxWidth().height(64.dp),
            enabled = matches,
            textSize = 24.sp,
        )
        SnoozeButton(item.snoozeMinutes, onSnooze)
    }
}

@Composable
private fun SnoozeButton(minutes: Int, onSnooze: () -> Unit) {
    SecondaryButton(
        "Snooze $minutes min",
        onClick = onSnooze,
        modifier = Modifier.fillMaxWidth().height(72.dp),
        textSize = 20.sp,
    )
}

/**
 * Swipe right to stop, left to snooze. The thumb starts in the middle, away from the screen edges
 * where Android reads a swipe as Back.
 */
@Composable
fun SwipeControl(snoozeMinutes: Int, onSnooze: () -> Unit, onStop: () -> Unit) {
    // right is Stop, also on a phone set to a right to left language
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val thumb = 72.dp
            val reach = with(LocalDensity.current) { ((maxWidth - thumb) / 2 - 8.dp).toPx() }
            var offset by remember { mutableFloatStateOf(0f) }
            val drag = rememberDraggableState { offset = (offset + it).coerceIn(-reach, reach) }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = MaterialTheme.colorScheme.onSecondaryContainer
                // 2 lines: in 1 line the thumb covers the end of it
                Text("\u2039 Snooze\n$snoozeMinutes min", color = color, textAlign = TextAlign.Center)
                Text("Stop \u203a", color = color)
            }
            Box(
                Modifier
                    .offset { IntOffset(offset.roundToInt(), 0) }
                    .size(thumb)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .draggable(
                        drag,
                        Orientation.Horizontal,
                        onDragStopped = {
                            when (swipeResult(offset, reach)) {
                                SwipeResult.STOP -> onStop()
                                SwipeResult.SNOOZE -> onSnooze()
                                SwipeResult.NONE -> animate(offset, 0f) { value, _ -> offset = value }
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_alarm),
                    contentDescription = "Swipe right to stop, left to snooze",
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}
