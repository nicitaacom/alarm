package com.nicitaacom.alarm.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicitaacom.alarm.data.MediaFiles
import com.nicitaacom.alarm.ring.RingItem
import com.nicitaacom.alarm.ring.RingService
import com.nicitaacom.alarm.ring.Ringing

/** The full screen over the lock screen while something rings. */
class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            ClockTheme {
                val item by Ringing.current.collectAsState()
                LaunchedEffect(item) { if (item == null) finish() }
                // Back must not hide a ringing alarm: only Stop and Snooze end it
                BackHandler {}
                item?.let { RingScreen(it) }
            }
        }
    }

    @Composable
    private fun RingScreen(item: RingItem) {
        val image = remember(item.imagePath) {
            item.imagePath?.let { MediaFiles.loadImage(it, 1600) }?.asImageBitmap()
        }
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(item.subtitle, fontSize = if (item.isTimer) 28.sp else 64.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (image != null) {
                        Image(
                            image,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                        )
                    }
                }
                if (item.canSnooze) {
                    FilledTonalButton(
                        onClick = { RingService.send(this@RingActivity, RingService.ACTION_SNOOZE) },
                        modifier = Modifier.fillMaxWidth().height(72.dp),
                    ) { Text("Snooze ${RingService.SNOOZE_MINUTES} min", fontSize = 20.sp) }
                    Spacer(Modifier.height(16.dp))
                }
                Button(
                    onClick = { RingService.send(this@RingActivity, RingService.ACTION_STOP) },
                    modifier = Modifier.fillMaxWidth().height(88.dp),
                ) { Text("Stop", fontSize = 28.sp) }
            }
        }
    }
}
