package com.hridoy.presence.ui

import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hridoy.presence.data.local.GameEntity
import com.hridoy.presence.data.local.HistoryEntity
import com.hridoy.presence.data.local.PresetEntity
import com.hridoy.presence.data.model.PresenceDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext

@Composable
fun DashboardPage(state: PresenceUiState, navigate: (String) -> Unit) {
    Page("Your presence, your way", "A personal control room for Discord activities.") {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF211332)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier
                    .background(Brush.linearGradient(listOf(Color(0xFF462276), Color(0xFF20152F))))
                    .padding(20.dp)
            ) {
                Text("DISCORD ACCOUNT", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD8B4FE))
                Spacer(Modifier.height(8.dp))
                Text(state.account?.globalName ?: state.account?.username ?: "Not connected", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(if (state.account == null) "Connect to view your account profile" else "Account linked · ${state.account.id}", color = Color(0xFFD5C9E2))
                Spacer(Modifier.height(16.dp))
                Button(onClick = { navigate(if (state.account == null) Destinations.PROFILE else Destinations.EDITOR) }) {
                    Text(if (state.account == null) "Connect Discord" else "Create activity")
                }
            }
        }
        SectionTitle("WORKSPACE")
        FeatureCard("Custom activity", "Build and preview a local activity preset.", Icons.Filled.Edit) { navigate(Destinations.EDITOR) }
        FeatureCard("Automatic detection", "Foreground app detection using Android Usage Access.", Icons.Filled.AutoAwesome) { navigate(Destinations.AUTOMATION) }
        FeatureCard("Media detection", "Read active media sessions when notification access is enabled.", Icons.Filled.LibraryMusic) { navigate(Destinations.MEDIA) }
        FeatureCard("Presets & history", "${state.presets.size} saved presets · ${state.history.size} recent entries", Icons.Filled.History) { navigate(Destinations.PRESETS) }
        InfoCard("Important: Preview is local only. Discord publishes mobile Rich Presence through its Social SDK; this build does not claim an activity is published.")
        state.message?.let { InfoCard(it) }
    }
}

@Composable
fun ProfilePage(
    state: PresenceUiState,
    login: ((String?) -> Unit) -> Unit,
    disconnect: () -> Unit
) {
    val context = LocalContext.current
    Page("Discord profile", "Official Discord OAuth 2.0 sign-in · identify scope only.") {
        val account = state.account
        if (account == null) {
            ProfileHero()
            Text("Connect your account securely in Discord’s authorization page. HRIDOY PRESENCE never asks for your password.")
            Button(
                onClick = {
                    login { url ->
                        if (url != null) context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                    }
                },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.AccountCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (state.isLoading) "Connecting…" else "CONTINUE WITH DISCORD")
            }
            InfoCard("To enable sign-in, set your Discord application ID and register the mobile redirect URI. See README.")
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (account.avatarUrl != null) {
                        AsyncImage(
                            account.avatarUrl,
                            contentDescription = "Discord avatar",
                            modifier = Modifier.size(96.dp).clip(CircleShape).background(Color(0xFF39284D), CircleShape)
                        )
                    } else {
                        Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(88.dp), tint = Color(0xFFD8B4FE))
                    }
                    account.bannerUrl?.let { banner ->
                        AsyncImage(
                            model = banner,
                            contentDescription = "Discord profile banner",
                            modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(account.globalName ?: account.username, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("@${account.username}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    ProfileValue("Discord user ID", account.id)
                    account.bannerUrl?.let { Text("Profile banner is available from Discord.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text("Bio is not returned by the authorized /users/@me endpoint used here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedButton(onClick = disconnect, modifier = Modifier.fillMaxWidth()) { Text("Disconnect account") }
        }
        state.message?.let { InfoCard(it) }
        if (state.isLoading) Text("Contacting Discord securely…", color = Color(0xFFD8B4FE))
    }
}

@Composable
fun EditorPage(draft: PresenceDraft, update: (PresenceDraft) -> Unit, save: () -> Unit) {
    Page("Custom RPC editor", "Edit a manual activity and see an immediate local preview.") {
        Text("ACTIVITY TYPE", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD8B4FE))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Playing", "Listening", "Watching", "Competing").forEach { type ->
                FilterChip(selected = draft.activityType == type, onClick = { update(draft.copy(activityType = type)) }, label = { Text(type) })
            }
        }
        DraftField("Activity name", draft.name, 128) { update(draft.copy(name = it)) }
        DraftField("Details", draft.details, 128) { update(draft.copy(details = it)) }
        DraftField("State", draft.state, 128) { update(draft.copy(state = it)) }
        SectionTitle("ARTWORK KEYS")
        Text("Use asset keys configured for your Discord Social SDK application. Artwork is not uploaded by this editor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DraftField("Large image key or URL", draft.largeImage, 256) { update(draft.copy(largeImage = it)) }
        DraftField("Large image hover text", draft.largeImageText, 128) { update(draft.copy(largeImageText = it)) }
        DraftField("Small image key or URL", draft.smallImage, 256) { update(draft.copy(smallImage = it)) }
        DraftField("Small image hover text", draft.smallImageText, 128) { update(draft.copy(smallImageText = it)) }
        SectionTitle("CUSTOM BUTTONS · MAXIMUM 2")
        DraftField("Button 1 label", draft.buttonOneLabel, 32) { update(draft.copy(buttonOneLabel = it)) }
        DraftField("Button 1 HTTPS URL", draft.buttonOneUrl, 512) { update(draft.copy(buttonOneUrl = it)) }
        DraftField("Button 2 label", draft.buttonTwoLabel, 32) { update(draft.copy(buttonTwoLabel = it)) }
        DraftField("Button 2 HTTPS URL", draft.buttonTwoUrl, 512) { update(draft.copy(buttonTwoUrl = it)) }
        SectionTitle("TIMING")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { update(draft.copy(startedAtEpochMillis = System.currentTimeMillis())) }) { Text("Start now") }
            OutlinedButton(onClick = { update(draft.copy(endsAtEpochMillis = System.currentTimeMillis() + 3_600_000)) }) { Text("End in 1h") }
            TextButton(onClick = { update(draft.copy(startedAtEpochMillis = null, endsAtEpochMillis = null)) }) { Text("Clear") }
        }
        PresencePreview(draft)
        Button(onClick = save, modifier = Modifier.fillMaxWidth()) { Text("Save local preset") }
        InfoCard("This is an editable local preview, not a published Discord activity. Android needs the official Social SDK integration to publish.")
    }
}

@Composable
fun GameCatalogScreen(state: PresenceUiState, save: (String, String, String) -> Unit, delete: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var packageName by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("Android") }
    var search by remember { mutableStateOf("") }
    Page("Game catalog", "Build your own local catalog. No third-party metadata or artwork is fabricated.") {
        DraftField("Game name", title, 80) { title = it }
        DraftField("Android package / platform game ID", packageName, 180) { packageName = it }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Android", "Xbox", "Nintendo Switch", "Custom").forEach {
                FilterChip(selected = platform == it, onClick = { platform = it }, label = { Text(it) })
            }
        }
        Button(onClick = { save(title, packageName, platform); title = ""; packageName = "" }, modifier = Modifier.fillMaxWidth()) {
            Text("Add to my catalog")
        }
        InfoCard("Xbox and Nintendo game metadata providers are not configured. Add entries you own manually; artwork/descriptions are not guessed.")
        DraftField("Search catalog", search, 100) { search = it }
        val matches = state.games.filter { it.title.contains(search, true) || it.packageName.contains(search, true) }
        if (matches.isEmpty()) Text("No matching local entries yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        matches.forEach { GameRow(it, delete) }
    }
}

@Composable
private fun GameRow(game: GameEntity, delete: (String) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(game.title, fontWeight = FontWeight.SemiBold)
                Text("${game.platform} · ${game.packageName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { delete(game.packageName) }) { Text("Remove") }
        }
    }
}

@Composable
fun AutomationScreen(state: PresenceUiState, refresh: () -> Unit, detect: () -> Unit) {
    val context = LocalContext.current
    var monitoring by remember { mutableStateOf(false) }
    LaunchedEffect(monitoring, state.usageAccessGranted) {
        while (monitoring && state.usageAccessGranted && coroutineContext.isActive) {
            detect()
            delay(5_000)
        }
    }
    Page("Automatic detection", "Foreground app detection is opt-in and limited by Android.") {
        PermissionRow("Usage Access", state.usageAccessGranted, "Reads recent foreground application package names.") {
            context.startActivity(Intent(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        Button(onClick = { refresh(); detect() }, enabled = state.usageAccessGranted, modifier = Modifier.fillMaxWidth()) {
            Text("Scan foreground app")
        }
        OutlinedButton(
            onClick = { monitoring = !monitoring },
            enabled = state.usageAccessGranted,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (monitoring) "Stop while this screen is open" else "Start foreground monitoring") }
        state.detectedPackage?.let { InfoCard("Detected package: $it") }
        Text("Monitoring runs only while this screen remains visible and reports recent external app events; Android may not expose a continuous current-game signal. This version does not run a background service, read internal game events, or publish activities. Manual presets remain independent.")
        SectionTitle("SAVED ANDROID APPS")
        state.games.filter { it.platform == "Android" }.forEach { Text("• ${it.title} · ${it.packageName}") }
        if (state.games.none { it.platform == "Android" }) {
            Text("Add Android package names from Game Catalog to keep a local game list.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun MediaScreen(state: PresenceUiState) {
    val context = LocalContext.current
    val enabled = remember { isNotificationAccessEnabled(context) }
    Page("Media detection", "Uses Android’s user-enabled media notification access.") {
        PermissionRow("Notification access", enabled, "Reads metadata exposed by active media sessions.") {
            context.startActivity(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        state.mediaTrack?.let { track ->
            InfoCard(
                listOfNotNull(
                    "Title: ${track.title}",
                    track.artist?.let { "Artist: $it" },
                    track.album?.let { "Album: $it" },
                    "App: ${track.packageName}",
                    if (track.isPlaying) "Playing" else "Paused"
                ).joinToString(" · ")
            )
        } ?: Text("No active media session is currently visible.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Available fields depend on the media app: title, artist, package and playback state. Notifications are never copied to a server. Media presence is preview-only until Social SDK publishing is configured.")
    }
}

@Composable
fun PresetsScreen(
    state: PresenceUiState,
    restore: (PresetEntity) -> Unit,
    duplicate: (PresetEntity) -> Unit,
    delete: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    Page("Presets", "Your saved activities stay in the local Room database.") {
        DraftField("Search presets", search, 100) { search = it }
        val presets = state.presets.filter { it.name.contains(search, true) || it.details.contains(search, true) }
        if (presets.isEmpty()) InfoCard("No presets yet. Create one in Custom.")
        presets.forEach { preset ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(preset.name, fontWeight = FontWeight.Bold)
                    Text(listOf(preset.details, preset.state).filter(String::isNotBlank).joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { restore(preset) }) { Text("Edit / restore") }
                        TextButton(onClick = { duplicate(preset) }) { Text("Duplicate") }
                        TextButton(onClick = { delete(preset.id) }) { Text("Delete") }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(history: List<HistoryEntity>, clear: () -> Unit) {
    Page("Activity history", "Local records of saved activity configurations; not Discord publish events.") {
        OutlinedButton(onClick = clear, enabled = history.isNotEmpty()) { Text("Clear history") }
        if (history.isEmpty()) InfoCard("No local activity history.")
        history.forEach {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(it.name, fontWeight = FontWeight.SemiBold)
                    Text(listOf(it.details, it.state).filter(String::isNotBlank).joinToString(" · "))
                    Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it.occurredAt)), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun PermissionsScreen(state: PresenceUiState, refresh: () -> Unit, openProfile: () -> Unit) {
    val context = LocalContext.current
    val notificationEnabled = remember { isNotificationAccessEnabled(context) }
    Page("Permissions center", "Access is requested only when you choose the feature.") {
        PermissionRow("Discord authorization", state.account != null, "OAuth identify scope for your own profile.") {
            openProfile()
        }
        PermissionRow("Usage Access", state.usageAccessGranted, "Foreground app package detection.") {
            context.startActivity(Intent(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        PermissionRow("Notification / media access", notificationEnabled, "Media-session metadata only.") {
            context.startActivity(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        InfoCard("No microphone, contacts, location, or notification-posting permission is requested. Background monitoring is not enabled in this version.")
        OutlinedButton(onClick = refresh) { Text("Refresh permission status") }
    }
}

@Composable
fun SettingsScreen(
    state: PresenceUiState,
    disconnect: () -> Unit,
    clearHistory: () -> Unit,
    setManualPriority: (Boolean) -> Unit,
    setAutomaticSwitching: (Boolean) -> Unit,
    setDetectionPaused: (Boolean) -> Unit
) {
    Page("Settings", "Account and local application preferences.") {
        SectionTitle("ACTIVITY PRIORITY")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Manual activity takes priority", modifier = Modifier.weight(1f))
            Switch(checked = state.preferences.manualPriority, onCheckedChange = setManualPriority)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Allow automatic switching", modifier = Modifier.weight(1f))
            Switch(
                checked = state.preferences.automaticSwitching,
                onCheckedChange = setAutomaticSwitching,
                enabled = !state.preferences.detectionPaused
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pause detection", modifier = Modifier.weight(1f))
            Switch(checked = state.preferences.detectionPaused, onCheckedChange = setDetectionPaused)
        }
        Text("These preferences are saved locally. This version does not publish or switch Discord activities automatically.")
        SectionTitle("ACCOUNT")
        Text(state.account?.let { "Connected as ${it.globalName ?: it.username}" } ?: "Discord is not connected.")
        OutlinedButton(onClick = disconnect, enabled = state.account != null, modifier = Modifier.fillMaxWidth()) {
            Text("Disconnect Discord")
        }
        SectionTitle("DATA")
        Text("Appearance · Dark purple")
        OutlinedButton(onClick = clearHistory, modifier = Modifier.fillMaxWidth()) { Text("Clear activity history") }
        InfoCard("Version 1.0.0 · Local-first · Your OAuth credentials are encrypted with an Android Keystore key.")
    }
}

@Composable
private fun PresencePreview(draft: PresenceDraft) {
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(draft.startedAtEpochMillis, draft.endsAtEpochMillis) {
        while (coroutineContext.isActive && (draft.startedAtEpochMillis != null || draft.endsAtEpochMillis != null)) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202127)), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("LIVE PREVIEW · NOT PUBLISHED", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD8B4FE))
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    if (draft.largeImage.startsWith("https://")) {
                        AsyncImage(
                            model = draft.largeImage,
                            contentDescription = draft.largeImageText.ifBlank { "Activity artwork" },
                            modifier = Modifier.size(64.dp).background(Color(0xFF38215A), RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            Modifier.size(64.dp).background(
                                Brush.linearGradient(listOf(Color(0xFF985EFF), Color(0xFF38215A))),
                                RoundedCornerShape(14.dp)
                            ),
                            contentAlignment = Alignment.Center
                        ) { Text(draft.name.firstOrNull()?.uppercase() ?: "H", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                    }
                    if (draft.smallImage.isNotBlank()) {
                        Surface(
                            modifier = Modifier.size(22.dp).align(Alignment.BottomEnd),
                            shape = CircleShape,
                            color = Color(0xFF8B5CF6)
                        ) { Text("•", color = Color.White, modifier = Modifier.padding(start = 7.dp)) }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(draft.activityType, color = Color(0xFFB8B8BE))
                    Text(draft.name.ifBlank { "Your activity name" }, fontWeight = FontWeight.Bold)
                    Text(draft.details.ifBlank { "Activity details" }, color = Color(0xFFD0CFD5))
                    Text(draft.state.ifBlank { "Activity state" }, color = Color(0xFFB8B8BE))
                }
            }
            if (draft.startedAtEpochMillis != null) {
                Spacer(Modifier.height(10.dp))
                val elapsed = ((now - draft.startedAtEpochMillis).coerceAtLeast(0) / 1_000)
                val hours = elapsed / 3_600
                val minutes = elapsed % 3_600 / 60
                val seconds = elapsed % 60
                Text(
                    "Elapsed · ${"%02d:%02d:%02d".format(hours, minutes, seconds)}",
                    color = Color(0xFFB8B8BE),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            draft.endsAtEpochMillis?.let { end ->
                val remaining = ((end - now).coerceAtLeast(0) / 1_000)
                Text("Ends in · ${remaining / 60}m ${remaining % 60}s", color = Color(0xFFB8B8BE), style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(draft.buttonOneLabel, draft.buttonTwoLabel).filter(String::isNotBlank).forEach {
                    OutlinedButton(onClick = {}, enabled = false) { Text(it) }
                }
            }
        }
    }
    draft.validationError()?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun Page(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B0812)).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
            Spacer(Modifier.height(12.dp))
        }
    )
}

@Composable
private fun DraftField(label: String, value: String, maxLength: Int, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= maxLength) onValueChange(it) },
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        supportingText = { Text("${value.length}/$maxLength") }
    )
}

@Composable
private fun FeatureCard(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color(0xFFD8B4FE), modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun InfoCard(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF241A31)), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFFD8B4FE))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = Color(0xFFD8B4FE), fontWeight = FontWeight.Bold)
}

@Composable
private fun ProfileHero() {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(62.dp), tint = Color(0xFFD8B4FE))
            Text("Your Discord, securely linked", fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Text("No passwords or user tokens are collected.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfileValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, reason: String, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (granted) Icons.Filled.Shield else Icons.Filled.Lock, contentDescription = null, tint = if (granted) Color(0xFF9CE7B4) else Color(0xFFD8B4FE))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onClick) { Text(if (granted) "Open" else "Grant") }
        }
    }
}

@Composable
private fun ToolsScreen(navigate: (String) -> Unit) {
    Page("Tools", "Choose a feature.") {
        listOf(
            Triple("Game Catalog", Destinations.GAMES, Icons.Filled.VideogameAsset),
            Triple("Automatic Detection", Destinations.AUTOMATION, Icons.Filled.AutoAwesome),
            Triple("Media Detection", Destinations.MEDIA, Icons.Filled.LibraryMusic),
            Triple("Presets", Destinations.PRESETS, Icons.Filled.Tune),
            Triple("Activity History", Destinations.HISTORY, Icons.Filled.History),
            Triple("Permissions Center", Destinations.PERMISSIONS, Icons.Filled.Shield),
            Triple("Settings", Destinations.SETTINGS, Icons.Filled.Settings)
        ).forEach { (title, route, icon) ->
            FeatureCard(title, "Open $title", icon) { navigate(route) }
        }
    }
}

private fun isNotificationAccessEnabled(context: android.content.Context): Boolean {
    val enabled = AndroidSettings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
    return enabled.split(':').any { it.contains(context.packageName) }
}
