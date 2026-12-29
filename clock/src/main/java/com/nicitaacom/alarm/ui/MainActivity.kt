package com.nicitaacom.alarm.ui

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.nicitaacom.alarm.R
import com.nicitaacom.alarm.data.Alarm
import com.nicitaacom.alarm.data.MediaFiles
import com.nicitaacom.alarm.data.Store
import com.nicitaacom.alarm.ring.Ringing
import com.nicitaacom.alarm.ring.Scheduler
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var tab by mutableIntStateOf(TAB_ALARM)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            tab = intent.getIntExtra(EXTRA_TAB, TAB_ALARM)
            // only on a fresh start: later, a picked but not yet saved file would look unused
            MediaFiles.deleteUnused(this, Store.state.value)
        } else {
            tab = savedInstanceState.getInt(EXTRA_TAB)
        }
        Scheduler.scheduleAll(this)
        // while this screen is in front, a ring opens RingActivity: opened from the launcher during a ring, or a
        // ring that starts now
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                Ringing.current.map { it != null }.distinctUntilChanged().collect { ringing ->
                    if (ringing) startActivity(Intent(this@MainActivity, RingActivity::class.java))
                }
            }
        }
        setContent { ClockTheme { Home() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tab = intent.getIntExtra(EXTRA_TAB, tab)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(EXTRA_TAB, tab)
    }

    @Composable
    private fun Home() {
        val state by Store.state.collectAsState()
        // the alarm open in the editor: its starting values, kept across the file picker
        var editing by rememberSaveable(stateSaver = jsonSaver<Alarm?>(Alarm::toJson, Alarm::fromJson)) {
            mutableStateOf<Alarm?>(null)
        }
        var inSettings by rememberSaveable { mutableStateOf(false) }
        // what was typed on a tab is still there after another tab, the editor or the settings
        val tabs = rememberSaveableStateHolder()

        AskForNotifications()

        if (inSettings) {
            SettingsScreen(state.settings) { inSettings = false }
            return
        }
        val open = editing
        if (open != null) {
            AlarmEditor(open) { editing = null }
            return
        }
        Scaffold(
            bottomBar = {
                NavigationBar {
                    listOf(
                        Triple(TAB_ALARM, "Alarm", R.drawable.ic_alarm),
                        Triple(TAB_TIMER, "Timer", R.drawable.ic_timer),
                        Triple(TAB_STOPWATCH, "Secundomer", R.drawable.ic_stopwatch),
                    ).forEach { (index, label, icon) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(painterResource(icon), contentDescription = null) },
                            label = { Text(label) },
                            // the open tab is marked by its color, without a pill around the icon
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = Color.Transparent,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
                    IconSquareButton(R.drawable.ic_settings, "Settings", { inSettings = true })
                }
                MissingPermission()
                Box(Modifier.weight(1f)) {
                    tabs.SaveableStateProvider(tab) {
                        when (tab) {
                            TAB_TIMER -> TimerScreen(state)
                            TAB_STOPWATCH -> StopwatchScreen(state)
                            else -> AlarmScreen(state.alarms) { editing = it }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AskForNotifications() {
        val context = LocalContext.current
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    /** A card at the top when Android would keep a ringing alarm off the screen. */
    @Composable
    private fun MissingPermission() {
        val context = LocalContext.current
        var resumes by remember { mutableIntStateOf(0) }
        androidx.compose.runtime.DisposableEffect(Unit) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) resumes++
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        // read again after each return from the phone's settings
        val problem = remember(resumes) {
            when {
                !manager.areNotificationsEnabled() ->
                    "Notifications are off, so a ringing alarm cannot show Stop" to
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

                Build.VERSION.SDK_INT >= 34 && !manager.canUseFullScreenIntent() ->
                    "Full screen alarms are off" to
                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                            .setData(Uri.parse("package:${context.packageName}"))

                else -> null
            }
        } ?: return

        Card(Modifier.fillMaxWidth().padding(12.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(problem.first)
                PrimaryButton("Allow", onClick = { context.startActivity(problem.second) })
            }
        }
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_ALARM = 0
        const val TAB_TIMER = 1
        const val TAB_STOPWATCH = 2
    }
}
