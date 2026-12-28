package com.nicitaacom.alarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicitaacom.alarm.R
import com.nicitaacom.alarm.logic.DB_STEP
import com.nicitaacom.alarm.logic.MAX_DB
import com.nicitaacom.alarm.logic.MIN_DB
import com.nicitaacom.alarm.logic.dbText
import com.nicitaacom.alarm.logic.snapDb

/** Volume in dB: the slider for a rough move, minus and plus for exactly [DB_STEP]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolumeControl(db: Float, onChange: (Float) -> Unit) {
    fun moveTo(target: Float) {
        val next = snapDb(target)
        if (next != db) onChange(next)
    }

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(R.drawable.ic_minus, "Quieter", { moveTo(db - DB_STEP) })
            Text(
                dbText(db),
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            StepButton(R.drawable.ic_plus, "Louder", { moveTo(db + DB_STEP) })
        }
        Slider(
            value = db,
            onValueChange = ::moveTo,
            valueRange = MIN_DB..MAX_DB,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "Volume"
                stateDescription = dbText(db)
            },
            thumb = { Box(Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) },
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    modifier = Modifier.height(10.dp),
                    drawStopIndicator = null,
                    thumbTrackGapSize = 0.dp,
                )
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val style = MaterialTheme.typography.bodySmall
            val color = MaterialTheme.colorScheme.onSurfaceVariant
            Text("${dbText(MIN_DB)}, almost silent", style = style, color = color)
            Text("${dbText(MAX_DB)}, loudest", style = style, color = color)
        }
    }
}
