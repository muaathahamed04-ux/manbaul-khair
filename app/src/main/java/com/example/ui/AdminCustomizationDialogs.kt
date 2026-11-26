package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MadrasaRepository
import com.example.i18n.AppStrings
import com.example.model.AdminAccessEntry
import com.example.model.EmailStaffEntry
import com.example.model.MadrasaInfo
import com.example.model.StaffMember
import com.example.ui.components.MadrasaBannerImage
import com.example.ui.components.encodePickedImageToBase64
import com.example.ui.components.rememberDecodedImageBitmap
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun EditBrandingAndThemeDialog(
    strings: AppStrings,
    current: MadrasaInfo,
    onDismiss: () -> Unit,
    onSave: (MadrasaInfo) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bannerBase64 by remember { mutableStateOf(current.bannerImageBase64) }
    var bgBase64 by remember { mutableStateOf(current.backgroundImageBase64) }
    var bgOpacity by remember { mutableIntStateOf(current.backgroundOpacity.coerceIn(0, 55)) }
    var cardOpacity by remember { mutableIntStateOf(current.cardOpacity.coerceIn(75, 100)) }
    var welcomeTitle by remember { mutableStateOf(current.welcomeBannerTitle) }
    var welcomeMessage by remember { mutableStateOf(current.welcomeBannerMessage) }
    var defaultFee by remember { mutableStateOf(current.defaultMonthlyFee.toString()) }
    var defaultCurrency by remember { mutableStateOf(current.defaultFeeCurrency.ifBlank { "LKR" }) }
    var customClassesCsv by remember { mutableStateOf(current.customClassesCsv) }

    var isEncodingImage by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingImage = true
                imageError = null
                runCatching { encodePickedImageToBase64(context, uri, maxDimensionPx = 900) }
                    .onSuccess { encoded -> bannerBase64 = encoded }
                    .onFailure { err -> imageError = err.localizedMessage ?: "Failed to load banner photo" }
                isEncodingImage = false
            }
        }
    }

    val backgroundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingImage = true
                imageError = null
                runCatching { encodePickedImageToBase64(context, uri, maxDimensionPx = 900) }
                    .onSuccess { encoded ->
                        bgBase64 = encoded
                        if (bgOpacity == 0) bgOpacity = 22
                    }
                    .onFailure { err -> imageError = err.localizedMessage ?: "Failed to load background photo" }
                isEncodingImage = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Branding, Photos & Transparency") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Madrasa Banner Photo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                MadrasaBannerImage(
                    bannerBase64 = bannerBase64,
                    contentDescription = stringResource(R.string.cd_madrasa_banner),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isEncodingImage,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Banner")
                    }
                    if (bannerBase64.isNotBlank()) {
                        IconButton(onClick = { bannerBase64 = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Reset banner")
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Premium Translucent App Background",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val bgPreview = rememberDecodedImageBitmap(bgBase64)
                if (bgPreview != null) {
                    androidx.compose.foundation.Image(
                        bitmap = bgPreview,
                        contentDescription = "App background preview",
                        contentScale = ContentScale.Crop,
                        alpha = (bgOpacity / 100f).coerceIn(0.15f, 1f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Text(
                        text = "No custom wallpaper chosen yet. Pick any Madrasa/Masjid photo from gallery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            backgroundPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isEncodingImage,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Background")
                    }
                    if (bgBase64.isNotBlank()) {
                        IconButton(onClick = { bgBase64 = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear background")
                        }
                    }
                }

                if (isEncodingImage) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Optimizing photo...", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (imageError != null) {
                    Text(
                        text = imageError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Column {
                    Text(
                        text = "Background Photo Opacity: $bgOpacity%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = bgOpacity.toFloat(),
                        onValueChange = { bgOpacity = it.roundToInt().coerceIn(0, 55) },
                        valueRange = 0f..55f
                    )
                }

                Column {
                    Text(
                        text = "Frosted Card Opacity: $cardOpacity%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = cardOpacity.toFloat(),
                        onValueChange = { cardOpacity = it.roundToInt().coerceIn(75, 100) },
                        valueRange = 75f..100f
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Parent Dashboard Welcome Banner",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = welcomeTitle,
                    onValueChange = { welcomeTitle = it },
                    label = { Text("Banner Title (Optional)") },
                    placeholder = { Text("Assalamu Alaikum") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = welcomeMessage,
                    onValueChange = { welcomeMessage = it },
                    label = { Text("Banner Message (Shown on Parent Home)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Text(
                    text = "Class & Fee Presets",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = defaultFee,
                        onValueChange = { defaultFee = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Default Fee") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = defaultCurrency,
                        onValueChange = { defaultCurrency = it },
                        label = { Text("Currency") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = customClassesCsv,
                    onValueChange = { customClassesCsv = it },
                    label = { Text("Class Presets (comma-separated)") },
                    placeholder = { Text("Hifz A, Hifz B, Nazira 1, Alim Year 1") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        current.copy(
                            bannerImageBase64 = bannerBase64,
                            backgroundImageBase64 = bgBase64,
                            backgroundOpacity = bgOpacity.coerceIn(0, 55),
                            cardOpacity = cardOpacity.coerceIn(75, 100),
                            welcomeBannerTitle = welcomeTitle,
                            welcomeBannerMessage = welcomeMessage,
                            defaultMonthlyFee = defaultFee.toLongOrNull()?.coerceIn(0L, 1_000_000L) ?: current.defaultMonthlyFee,
                            defaultFeeCurrency = defaultCurrency.ifBlank { "LKR" },
                            customClassesCsv = customClassesCsv
                        )
                    )
                    onDismiss()
                },
                enabled = !isEncodingImage
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )
}

@Composable
fun ManageTeamAccessDialog(
    strings: AppStrings,
    currentUserEmail: String,
    adminAccessList: List<AdminAccessEntry>,
    emailStaffList: List<EmailStaffEntry>,
    uidStaffList: List<StaffMember>,
    onDismiss: () -> Unit,
    onAddAdminByEmail: (email: String, name: String) -> Unit,
    onRemoveAdminByEmail: (email: String) -> Unit,
    onAddStaffByEmail: (email: String, name: String, designation: String) -> Unit,
    onRemoveStaffByEmail: (email: String) -> Unit
) {
    var roleIsAdmin by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var designationInput by remember { mutableStateOf("Hifz Ustad") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admins & Teachers (By Gmail)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add any Co-Admin or Teacher using their Google Email — they get instant access when they sign in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { roleIsAdmin = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (!roleIsAdmin) "✓ Teacher" else "Teacher")
                    }
                    OutlinedButton(
                        onClick = { roleIsAdmin = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (roleIsAdmin) "✓ Co-Admin" else "Co-Admin")
                    }
                }
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Google Email *") },
                    placeholder = { Text("example@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!roleIsAdmin) {
                    OutlinedTextField(
                        value = designationInput,
                        onValueChange = { designationInput = it },
                        label = { Text("Designation *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Button(
                    onClick = {
                        if (roleIsAdmin) {
                            onAddAdminByEmail(emailInput, nameInput)
                        } else {
                            onAddStaffByEmail(emailInput, nameInput, designationInput)
                        }
                        emailInput = ""
                        nameInput = ""
                    },
                    enabled = emailInput.contains("@") && nameInput.isNotBlank() && (roleIsAdmin || designationInput.isNotBlank()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        if (roleIsAdmin) Icons.Default.AdminPanelSettings else Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (roleIsAdmin) "Add Co-Admin" else "Add Teacher")
                }

                HorizontalDivider()

                Text("Primary Admins", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                MadrasaRepository.BOOTSTRAPPED_ADMIN_EMAILS.forEach { adminEmail ->
                    Text("• $adminEmail (Owner)", style = MaterialTheme.typography.bodySmall)
                }

                if (adminAccessList.isNotEmpty()) {
                    Text("Added Co-Admins", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    adminAccessList.forEach { entry ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(entry.email, style = MaterialTheme.typography.labelSmall)
                                }
                                if (!entry.email.equals(currentUserEmail.trim(), ignoreCase = true)) {
                                    IconButton(onClick = { onRemoveAdminByEmail(entry.email) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove co-admin", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                if (emailStaffList.isNotEmpty() || uidStaffList.isNotEmpty()) {
                    Text("Teachers / Ustads", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    emailStaffList.forEach { entry ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${entry.name} (${entry.designation})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(entry.email, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { onRemoveStaffByEmail(entry.email) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove teacher", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    uidStaffList.forEach { legacy ->
                        Text("• ${legacy.name} (${legacy.email})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(strings.saveLabel)
            }
        }
    )
}
