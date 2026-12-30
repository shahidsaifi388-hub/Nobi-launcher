package com.nobi.launcher.phone

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nobi.launcher.ui.components.Chips
import com.nobi.launcher.ui.components.Page
import com.nobi.launcher.ui.theme.NobiTheme

class PhoneActivity : ComponentActivity() {
    private val dialled = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) read(intent)
        setContent { NobiTheme { Phone(dialled.value, { dialled.value = it }, ::finish) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        read(intent)
    }

    /** Numbers tapped in other apps arrive here when Nobi is the phone app. */
    private fun read(intent: Intent) {
        intent.data?.takeIf { it.scheme == "tel" }?.let { dialled.value = it.schemeSpecificPart }
    }
}

private val permissions = buildList {
    add(Manifest.permission.CALL_PHONE)
    add(Manifest.permission.READ_CONTACTS)
    add(Manifest.permission.READ_CALL_LOG)
    add(Manifest.permission.READ_PHONE_STATE)
    add(Manifest.permission.ANSWER_PHONE_CALLS)
    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

private enum class Tab(val label: String) { KEYPAD("Keypad"), RECENTS("Recents"), CONTACTS("Contacts") }

@Composable
private fun Phone(number: String, onNumber: (String) -> Unit, close: () -> Unit) {
    val context = LocalContext.current
    val roles = remember { context.getSystemService(RoleManager::class.java) }
    var reload by remember { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableStateOf(Tab.KEYPAD) }
    var isDefault by remember { mutableStateOf(roles.isRoleHeld(RoleManager.ROLE_DIALER)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { reload++ }
    val askRole = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = roles.isRoleHeld(RoleManager.ROLE_DIALER)
        ask.launch(permissions)
    }
    LifecycleResumeEffect(Unit) {
        reload++; isDefault = roles.isRoleHeld(RoleManager.ROLE_DIALER)
        onPauseOrDispose { }
    }
    val contacts by produceState(emptyList<Contact>(), reload) { value = PhoneData.contacts(context) }
    val recents by produceState(emptyList<Recent>(), reload) { value = PhoneData.recents(context) }
    var chosen by remember { mutableStateOf<Contact?>(null) }
    BackHandler(onBack = close)

    Page("Phone", close, scroll = false) {
        if (!isDefault) {
            OutlinedButton({ askRole.launch(roles.createRequestRoleIntent(RoleManager.ROLE_DIALER)) }) {
                Text("Use Nobi call screen (make default phone app)")
            }
        }
        if (permissions.any { !PhoneData.has(context, it) }) {
            TextButton({ ask.launch(permissions) }) { Text("Allow phone, contacts and call history") }
        }
        Chips(Tab.entries, tab, { it.label }) { tab = it }
        when (tab) {
            Tab.KEYPAD -> Keypad(number, onNumber, contacts)
            Tab.RECENTS -> Recents(recents, onNumber) { tab = Tab.KEYPAD }
            Tab.CONTACTS -> Contacts(contacts) { chosen = it }
        }
    }

    chosen?.let { c ->
        AlertDialog(
            onDismissRequest = { chosen = null },
            title = { Text(c.name) },
            text = {
                Column {
                    Text(c.number)
                    TextButton({ PhoneData.call(context, c.number); chosen = null }) { Text("Call") }
                    TextButton({
                        PhoneData.start(context, Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", c.number, null)))
                    }) { Text("Message") }
                    TextButton({
                        val uri = ContactsContract.Contacts.getLookupUri(c.id, c.lookup)
                        PhoneData.start(context, Intent(Intent.ACTION_VIEW, uri))
                        chosen = null
                    }) { Text("View or edit") }
                }
            },
            confirmButton = { TextButton({ chosen = null }) { Text("Close") } },
        )
    }
}

private val letters = mapOf(
    '2' to "ABC", '3' to "DEF", '4' to "GHI", '5' to "JKL", '6' to "MNO", '7' to "PQRS", '8' to "TUV", '9' to "WXYZ",
    '0' to "+", '1' to "✉",
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Key(digit: Char, onClick: () -> Unit, onLong: (() -> Unit)? = null) {
    Box(
        Modifier.size(76.dp).clip(CircleShape).border(1.dp, Color.Gray, CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .semantics { contentDescription = "Key $digit" },
        Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(digit.toString(), fontSize = 28.sp)
            Text(letters[digit] ?: "", fontSize = 10.sp, color = Color.Gray)
        }
    }
}

@Composable
private fun ColumnScope.Keypad(number: String, onNumber: (String) -> Unit, contacts: List<Contact>) {
    val context = LocalContext.current
    val matches = remember(contacts, number) { T9.matches(contacts, number).take(20) }
    LazyColumn(Modifier.weight(1f)) {
        items(matches) { c -> PersonRow(c.name, c.number) { onNumber(c.number) } }
    }
    Text(number, Modifier.fillMaxWidth(), fontSize = 32.sp, textAlign = TextAlign.Center, maxLines = 1)
    listOf("123", "456", "789", "*0#").forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            row.forEach { d ->
                val long: (() -> Unit)? = when (d) {
                    '0' -> ({ onNumber("$number+") })
                    '1' -> ({ PhoneData.voicemail(context) })
                    else -> null
                }
                Key(d, { onNumber(number + d) }, long)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        TextButton(
            {
                PhoneData.start(
                    context,
                    Intent(ContactsContract.Intents.Insert.ACTION).setType(ContactsContract.RawContacts.CONTENT_TYPE)
                        .putExtra(ContactsContract.Intents.Insert.PHONE, number),
                )
            },
        ) { Text("Add contact") }
        Button({ PhoneData.call(context, number) }, enabled = number.isNotEmpty()) { Text("Call") }
        TextButton({ onNumber(number.dropLast(1)) }) { Text("⌫") }
        TextButton({ onNumber("") }) { Text("Clear") }
    }
}

@Composable
private fun PersonRow(title: String, detail: String, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = 8.dp)) {
            Text(title)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
        trailing?.invoke()
    }
}

@Composable
private fun Recents(list: List<Recent>, onNumber: (String) -> Unit, toKeypad: () -> Unit) {
    val context = LocalContext.current
    if (list.isEmpty()) Text("No calls to show.", Modifier.padding(24.dp))
    LazyColumn {
        items(list) { r ->
            val kind = when (r.type) {
                CallLog.Calls.INCOMING_TYPE -> "↙ Incoming"
                CallLog.Calls.OUTGOING_TYPE -> "↗ Outgoing"
                CallLog.Calls.MISSED_TYPE -> "✕ Missed"
                CallLog.Calls.REJECTED_TYPE -> "Declined"
                else -> "Call"
            }
            val time = DateUtils.getRelativeTimeSpanString(r.time).toString()
            PersonRow(
                r.name ?: r.number.ifEmpty { "Private number" },
                "$kind · $time · ${T9.duration(r.seconds)}",
                trailing = { TextButton({ onNumber(r.number); toKeypad() }) { Text("Edit") } },
            ) { PhoneData.call(context, r.number) }
        }
    }
}

@Composable
private fun Contacts(list: List<Contact>, onPick: (Contact) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search contacts") }, singleLine = true)
    val found = list.filter { it.name.contains(query, true) || it.number.contains(query) }
        .sortedByDescending { it.starred }
    if (found.isEmpty()) Text("No contacts to show.", Modifier.padding(24.dp))
    LazyColumn {
        items(found) { c -> PersonRow((if (c.starred) "★ " else "") + c.name, c.number) { onPick(c) } }
    }
}
