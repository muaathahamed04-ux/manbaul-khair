package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.FeeRecord
import com.example.model.FeeStatus
import com.example.model.Notice
import com.example.model.NoticeCategory
import com.example.model.Student
import com.example.model.UiState
import com.example.ui.components.EmptyMadrasaState
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentSelectorBar
import com.example.ui.theme.AbsentCrimson
import com.example.ui.theme.AbsentCrimsonContainer
import com.example.ui.theme.LeaveAmber
import com.example.ui.theme.LeaveAmberContainer
import com.example.ui.theme.PresentGreen
import com.example.ui.theme.PresentGreenContainer

@Composable
fun FeesAndNoticesScreen(
    strings: AppStrings,
    students: List<Student>,
    selectedStudent: Student?,
    feesState: UiState<List<FeeRecord>>,
    noticesState: UiState<List<Notice>>,
    onSelectStudent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                label = { Text(strings.subTabFees) },
                modifier = Modifier.testTag("fees_subtab_chip")
            )
            FilterChip(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                label = { Text(strings.subTabNotices) },
                modifier = Modifier.testTag("notices_subtab_chip")
            )
        }

        if (selectedSubTab == 0) {
            if (selectedStudent == null) {
                EmptyMadrasaState(
                    title = strings.noStudentsTitle,
                    subtitle = strings.noStudentsSubtitle
                )
            } else {
                StudentSelectorBar(
                    students = students,
                    selectedStudentId = selectedStudent.id,
                    onSelectStudent = onSelectStudent
                )
                FeesContent(strings = strings, feesState = feesState)
            }
        } else {
            NoticesContent(strings = strings, noticesState = noticesState)
        }
    }
}

@Composable
private fun FeesContent(
    strings: AppStrings,
    feesState: UiState<List<FeeRecord>>
) {
    when (feesState) {
        is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> EmptyMadrasaState(title = "Error", subtitle = feesState.message)
        is UiState.Success -> {
            if (feesState.data.isEmpty()) {
                EmptyMadrasaState(title = strings.subTabFees, subtitle = strings.noRecordsYet)
            } else {
                val paidTotal = feesState.data.filter { it.status == FeeStatus.PAID.name }.sumOf { it.amount }
                val pendingTotal = feesState.data.filter { it.status != FeeStatus.PAID.name }.sumOf { it.amount }
                val currency = feesState.data.firstOrNull()?.currency ?: "LKR"

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = PresentGreenContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (strings.language == AppLanguage.TAMIL) "செலுத்தியது" else "Total Paid",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PresentGreen
                                    )
                                    Text(
                                        text = "$currency $paidTotal",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PresentGreen
                                    )
                                }
                            }
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (pendingTotal > 0) LeaveAmberContainer else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (strings.language == AppLanguage.TAMIL) "நிலுவை" else "Pending Due",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pendingTotal > 0) LeaveAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$currency $pendingTotal",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pendingTotal > 0) LeaveAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(feesState.data, key = { it.id }) { fee ->
                        val status = FeeStatus.safeValueOf(fee.status)
                        val (bg, fg) = when (status) {
                            FeeStatus.PAID -> PresentGreenContainer to PresentGreen
                            FeeStatus.PENDING -> LeaveAmberContainer to LeaveAmber
                            FeeStatus.OVERDUE -> AbsentCrimsonContainer to AbsentCrimson
                        }
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = fee.monthLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = fee.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    StatusPill(
                                        label = strings.feeStatusLabel(status),
                                        containerColor = bg,
                                        contentColor = fg
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${fee.currency} ${fee.amount}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${strings.dueDateLabel}: ${fee.dueDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (status == FeeStatus.PAID && (fee.receiptNo.isNotBlank() || fee.paidDate.isNotBlank())) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ReceiptLong,
                                                contentDescription = null,
                                                tint = PresentGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${strings.receiptLabel}: ${fee.receiptNo.ifBlank { "—" }} • ${strings.paidDateLabel}: ${fee.paidDate}",
                                                style = MaterialTheme.typography.bodySmall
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
    }
}

@Composable
private fun NoticesContent(
    strings: AppStrings,
    noticesState: UiState<List<Notice>>
) {
    when (noticesState) {
        is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> EmptyMadrasaState(title = "Error", subtitle = noticesState.message)
        is UiState.Success -> {
            if (noticesState.data.isEmpty()) {
                EmptyMadrasaState(title = strings.subTabNotices, subtitle = strings.noRecordsYet)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(noticesState.data, key = { it.id }) { notice ->
                        val cat = NoticeCategory.safeValueOf(notice.category)
                        val title = if (strings.language == AppLanguage.TAMIL && notice.titleTamil.isNotBlank()) {
                            notice.titleTamil
                        } else notice.title
                        val body = if (strings.language == AppLanguage.TAMIL && notice.bodyTamil.isNotBlank()) {
                            notice.bodyTamil
                        } else notice.body

                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = if (notice.urgent) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                } else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = if (notice.urgent) 1.5.dp else 1.dp,
                                color = if (notice.urgent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        label = strings.noticeCategoryLabel(cat),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (notice.urgent) {
                                        StatusPill(
                                            label = if (strings.language == AppLanguage.TAMIL) "முக்கியம்" else "URGENT",
                                            containerColor = AbsentCrimsonContainer,
                                            contentColor = AbsentCrimson
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Campaign,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (notice.eventDate.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Event,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = notice.eventDate,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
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
}
