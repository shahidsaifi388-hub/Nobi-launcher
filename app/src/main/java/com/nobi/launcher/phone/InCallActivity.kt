package com.nobi.launcher.phone

import android.os.Bundle
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nobi.launcher.ui.theme.NobiTheme
import kotlinx.coroutines.delay

class InCallActivity : ComponentActivity() {
    private var proximity: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        val power = getSystemService(PowerManager::class.java)
        if (power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            proximity = power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "nobi:call")
        }
        setContent { NobiTheme { CallScreen(::finishAndRemoveTask, ::nearEar) } }
    }

    /** Screen goes dark against the ear so the cheek cannot press buttons. */
    private fun nearEar(on: Boolean) {
        val lock = proximity ?: return
        if (on && !lock.isHeld) lock.acquire(60 * 60 * 1000L)
        else if (!on && lock.isHeld) lock.release()
    }

    override fun onStop() {
        nearEar(false)
        super.onStop()
    }
}

@Composable
private fun CallScreen(done: () -> Unit, nearEar: (Boolean) -> Unit) {
    val context = LocalContext.current
    val snapshot by CallCenter.state.collectAsStateWithLifecycle()
    val call = CallCenter.main(snapshot.calls)
    val state = call?.let { CallCenter.stateOf(it) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var keypad by remember { mutableStateOf(false) }
    var tones by remember { mutableStateOf("") }
    val speaker = snapshot.audio?.route == CallAudioState.ROUTE_SPEAKER
    val bluetooth = snapshot.audio?.route == CallAudioState.ROUTE_BLUETOOTH

    LaunchedEffect(call == null) {
        if (call == null) {
            delay(600)
            done()
        }
    }
    LaunchedEffect(state) {
        while (state == Call.STATE_ACTIVE) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }
    LaunchedEffect(state, speaker) {
        nearEar((state == Call.STATE_ACTIVE || state == Call.STATE_DIALING) && !speaker)
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().padding(24.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (call == null || state == null) {
                Text("Call ended")
                return@Column
            }
            val number = CallCenter.number(call)
            val name = remember(number) { PhoneData.nameFor(context, number) }
            Spacer(Modifier.height(32.dp))
            Text(name ?: number.ifEmpty { "Unknown" }, fontSize = 32.sp, textAlign = TextAlign.Center)
            if (name != null) Text(number, color = Color.Gray)
            Text(
                when (state) {
                    Call.STATE_RINGING -> "Incoming call"
                    Call.STATE_DIALING, Call.STATE_CONNECTING -> "Calling…"
                    Call.STATE_HOLDING -> "On hold"
                    Call.STATE_ACTIVE -> T9.duration((now - call.details.connectTimeMillis) / 1000)
                    Call.STATE_SELECT_PHONE_ACCOUNT -> "Choose a SIM"
                    else -> "Ending…"
                },
                fontSize = 20.sp,
            )
            val others = snapshot.calls.size - 1
            if (others > 0) Text("$others other call(s)", color = Color.Gray)
            Spacer(Modifier.weight(1f))

            if (state == Call.STATE_SELECT_PHONE_ACCOUNT) SimPicker(call)
            if (keypad) {
                Text(tones, fontSize = 24.sp)
                listOf("123", "456", "789", "*0#").forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { d ->
                            Key(d, { tones += d; call.playDtmfTone(d); call.stopDtmfTone() })
                        }
                    }
                }
            }
            if (state != Call.STATE_RINGING && state != Call.STATE_SELECT_PHONE_ACCOUNT) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    val muted = snapshot.audio?.isMuted == true
                    FilterChip(muted, { CallCenter.service?.setMuted(!muted) }, { Text("Mute") })
                    FilterChip(keypad, { keypad = !keypad }, { Text("Keypad") })
                    @Suppress("DEPRECATION")
                    FilterChip(speaker, {
                        CallCenter.service?.setAudioRoute(
                            if (speaker) CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_SPEAKER,
                        )
                    }, { Text("Speaker") })
                    val hasBluetooth = (snapshot.audio?.supportedRouteMask ?: 0) and CallAudioState.ROUTE_BLUETOOTH != 0
                    if (hasBluetooth) {
                        @Suppress("DEPRECATION")
                        FilterChip(bluetooth, {
                            CallCenter.service?.setAudioRoute(
                                if (bluetooth) CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_BLUETOOTH,
                            )
                        }, { Text("BT") })
                    }
                }
                Row {
                    OutlinedButton({ if (state == Call.STATE_HOLDING) call.unhold() else call.hold() }) {
                        Text(if (state == Call.STATE_HOLDING) "Resume" else "Hold")
                    }
                    val held = snapshot.calls.firstOrNull { it != call && CallCenter.stateOf(it) == Call.STATE_HOLDING }
                    if (held != null) OutlinedButton({ held.unhold() }) { Text("Swap") }
                }
            }
            Spacer(Modifier.height(32.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Button(
                    { CallCenter.hangUp() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
                ) { Text(if (state == Call.STATE_RINGING) "Decline" else "End call") }
                if (state == Call.STATE_RINGING) {
                    Button(
                        { CallCenter.answer() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32), contentColor = Color.White),
                    ) { Text("Answer") }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun SimPicker(call: Call) {
    val context = LocalContext.current
    val accounts: List<PhoneAccountHandle> =
        call.details.intentExtras?.getParcelableArrayList<PhoneAccountHandle>(Call.AVAILABLE_PHONE_ACCOUNTS)
            ?: call.details.extras?.getParcelableArrayList<PhoneAccountHandle>(Call.AVAILABLE_PHONE_ACCOUNTS)
            ?: emptyList()
    val telecom = context.getSystemService(TelecomManager::class.java)
    accounts.forEachIndexed { i, handle ->
        val label = try {
            telecom.getPhoneAccount(handle)?.label?.toString()
        } catch (e: SecurityException) {
            null
        }
        Button({ call.phoneAccountSelected(handle, false) }) { Text(label ?: "SIM ${i + 1}") }
    }
}
