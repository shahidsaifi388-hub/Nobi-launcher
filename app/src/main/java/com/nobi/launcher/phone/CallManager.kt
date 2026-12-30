package com.nobi.launcher.phone

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import com.nobi.launcher.R
import kotlinx.coroutines.flow.MutableStateFlow

data class CallSnapshot(val calls: List<Call> = emptyList(), val audio: CallAudioState? = null, val tick: Long = 0)

/** Shared state between the system call service and the call screen. */
object CallCenter {
    val state = MutableStateFlow(CallSnapshot())
    var service: NobiCallService? = null

    fun changed() {
        val s = state.value
        state.value = s.copy(calls = service?.calls?.toList() ?: emptyList(), audio = service?.callAudioState, tick = s.tick + 1)
    }

    @Suppress("DEPRECATION")
    fun stateOf(call: Call): Int = if (Build.VERSION.SDK_INT >= 31) call.details.state else call.state

    /** The call the screen should be about: a ringing one first. */
    fun main(calls: List<Call>): Call? = calls.firstOrNull { stateOf(it) == Call.STATE_RINGING }
        ?: calls.firstOrNull { stateOf(it) != Call.STATE_HOLDING && stateOf(it) != Call.STATE_DISCONNECTED }
        ?: calls.firstOrNull()

    fun number(call: Call): String = call.details.handle?.schemeSpecificPart ?: ""

    fun answer() = main(state.value.calls)?.answer(VideoProfile.STATE_AUDIO_ONLY)

    fun hangUp() {
        val call = main(state.value.calls) ?: return
        if (stateOf(call) == Call.STATE_RINGING) call.reject(false, null) else call.disconnect()
    }
}

class NobiCallService : InCallService() {
    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = refresh()
        override fun onDetailsChanged(call: Call, details: Call.Details) = refresh()
    }

    override fun onCallAdded(call: Call) {
        CallCenter.service = this
        call.registerCallback(callback)
        refresh()
        // The notification covers the locked screen; this covers the rest.
        try {
            startActivity(Intent(this, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: RuntimeException) {
            // Background start refused: the notification is still there.
        }
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        refresh()
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) = CallCenter.changed()

    override fun onDestroy() {
        getSystemService(NotificationManager::class.java).cancel(ID)
        CallCenter.service = null
        CallCenter.state.value = CallSnapshot()
        super.onDestroy()
    }

    private fun refresh() {
        CallCenter.service = this
        CallCenter.changed()
        val manager = getSystemService(NotificationManager::class.java)
        val call = CallCenter.main(calls)
        if (call == null) manager.cancel(ID) else manager.notify(ID, notification(manager, call))
    }

    private fun notification(manager: NotificationManager, call: Call): Notification {
        val ringing = CallCenter.stateOf(call) == Call.STATE_RINGING
        val channel = if (ringing) "incoming" else "ongoing"
        manager.createNotificationChannel(
            NotificationChannel(
                channel, if (ringing) "Incoming calls" else "Ongoing calls",
                if (ringing) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_LOW,
            ).apply { setSound(null, null) }, // The system already rings.
        )
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags,
        )
        fun action(name: String, code: Int) = PendingIntent.getBroadcast(
            this, code, Intent(this, CallActionReceiver::class.java).setAction(name), flags,
        )
        val number = CallCenter.number(call)
        val name = PhoneData.nameFor(this, number) ?: number.ifEmpty { "Unknown" }
        val builder = Notification.Builder(this, channel)
            .setSmallIcon(R.drawable.icon)
            .setContentTitle(name)
            .setContentText(if (ringing) "Incoming call" else "Call in progress")
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setContentIntent(open)
        if (ringing) builder.setFullScreenIntent(open, true)
        val answer = action(CallActionReceiver.ANSWER, 1)
        val end = action(CallActionReceiver.END, 2)
        if (Build.VERSION.SDK_INT >= 31 && ringing) {
            val person = Person.Builder().setName(name).setImportant(true).build()
            builder.setStyle(Notification.CallStyle.forIncomingCall(person, end, answer))
        } else {
            if (ringing) builder.addAction(Notification.Action.Builder(null, "Answer", answer).build())
            builder.addAction(Notification.Action.Builder(null, if (ringing) "Decline" else "End", end).build())
        }
        return builder.build()
    }

    private companion object {
        const val ID = 7
    }
}

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ANSWER -> {
                CallCenter.answer()
                context.startActivity(Intent(context, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            END -> CallCenter.hangUp()
        }
    }

    companion object {
        const val ANSWER = "com.nobi.launcher.ANSWER"
        const val END = "com.nobi.launcher.END"
    }
}
