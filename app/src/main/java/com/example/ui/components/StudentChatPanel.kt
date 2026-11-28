package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.Student
import com.example.model.StudentMessage
import com.example.model.UiState
import com.example.ui.theme.AbsentCrimson
import com.example.ui.theme.AbsentCrimsonContainer

@Composable
fun StudentChatPanel(
    strings: AppStrings,
    student: Student,
    messagesState: UiState<List<StudentMessage>>,
    currentUserId: String,
    isStaffMode: Boolean,
    isAdminUser: Boolean,
    consecutiveLeaveDays: Int,
    contactPhone: String,
    onSendMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }

    val quickReplies = remember(isStaffMode, consecutiveLeaveDays, strings.language) {
        if (isStaffMode) {
            val daysLabel = if (consecutiveLeaveDays >= 2) "$consecutiveLeaveDays " else ""
            listOf(
                if (strings.language == AppLanguage.TAMIL) {
                    "அஸ்ஸலாமு அலைக்கும், உங்கள் பிள்ளை தொடர்ந்து ${daysLabel}நாட்கள் மதரஸாவிற்கு வரவில்லை. நலமா? காரணம் தெரிவிக்கவும்."
                } else {
                    "Assalamu Alaikum, ${student.fullName} has been away for ${daysLabel}days. Is everything well? Please update us."
                },
                if (strings.language == AppLanguage.TAMIL) {
                    "உங்கள் பிள்ளையின் ஹிப்ழ் / பாட முன்னேற்றம் குறித்து பெற்றோர் நேரில் அல்லது இங்கு தொடர்பு கொள்ளவும்."
                } else {
                    "Please check in regarding ${student.fullName}'s class progress."
                }
            )
        } else {
            listOf(
                if (strings.language == AppLanguage.TAMIL) {
                    "அஸ்ஸலாமு அலைக்கும் உஸ்தாத், உடல்நிலை / குடும்பக் காரணத்தால் இன்று வர இயலவில்லை."
                } else {
                    "Assalamu Alaikum Ustad, my child is unable to attend today due to health/family reasons."
                },
                if (strings.language == AppLanguage.TAMIL) {
                    "இன்ஷா அல்லாஹ் நாளை வழக்கம்போல் மதரஸா வருவார்."
                } else {
                    "InshaAllah will attend madrasa tomorrow as usual."
                }
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (consecutiveLeaveDays >= 2) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = AbsentCrimsonContainer),
                border = BorderStroke(1.dp, AbsentCrimson.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = AbsentCrimson, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.continuousLeaveTitle(consecutiveLeaveDays),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AbsentCrimson
                        )
                        Text(
                            text = strings.continuousLeaveBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = AbsentCrimson
                        )
                    }
                }
            }
        }

        if (contactPhone.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$contactPhone")))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isStaffMode) "Call Parent" else strings.callOffice)
                }
                OutlinedButton(
                    onClick = {
                        val digits = contactPhone.filter { it.isDigit() }
                        if (digits.isNotEmpty()) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp")
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> EmptyMadrasaState(title = "Error", subtitle = messagesState.message)
                is UiState.Success -> {
                    val list = messagesState.data
                    if (list.isEmpty()) {
                        EmptyMadrasaState(
                            title = if (strings.language == AppLanguage.TAMIL) "தனிப்பட்ட செய்திகள்" else "Private Messages",
                            subtitle = if (strings.language == AppLanguage.TAMIL) {
                                "உஸ்தாத் மற்றும் பெற்றோர் இருவரும் எப்போது வேண்டுமானாலும் இங்கு தனிப்பட்ட முறையில் பேசலாம்."
                            } else {
                                "Parent and Ustad/Admin can message each other privately anytime here."
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.id }) { msg ->
                                val isMine = msg.senderUid == currentUserId
                                val canDelete = isAdminUser || (isStaffMode && isMine)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.widthIn(max = 310.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "${msg.senderName} (${msg.senderRole})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (canDelete) {
                                                    IconButton(
                                                        onClick = { onDeleteMessage(msg.id) },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = "Delete message",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = msg.body,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickReplies.forEach { tpl ->
                AssistChip(
                    onClick = { draft = tpl },
                    label = { Text(tpl.take(36) + if (tpl.length > 36) "..." else "") }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(strings.writeMessageHint) },
                maxLines = 3,
                modifier = Modifier.weight(1f).testTag("chat_message_input")
            )
            Button(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) {
                        onSendMessage(clean)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sendBtnLabel)
            }
        }
    }
}
