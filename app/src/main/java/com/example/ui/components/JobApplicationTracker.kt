package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ApplicationStatus
import com.example.data.model.JobApplicationItem
import com.example.ui.ResumeViewModel
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobApplicationTrackerDashboard(
    viewModel: ResumeViewModel,
    modifier: Modifier = Modifier
) {
    val applications by viewModel.jobApplications.collectAsState()
    var filterStatus by remember { mutableStateOf<ApplicationStatus?>(null) }
    var newJobTitle by remember { mutableStateOf("") }
    var newCompany by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }

    val visibleApps = remember(applications, filterStatus) {
        if (filterStatus == null) applications else applications.filter { it.status == filterStatus }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("job_application_tracker_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BookmarkAdded,
                                contentDescription = "Job Application Tracker",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Job Application Tracker (${applications.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Update status across Applied, Interviewing & Offered",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { showAddForm = !showAddForm },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("tracker_toggle_add_button")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontSize = 12.sp)
                }
            }

            if (showAddForm) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newJobTitle,
                        onValueChange = { newJobTitle = it },
                        label = { Text("Role Title") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tracker_new_role_input")
                    )
                    OutlinedTextField(
                        value = newCompany,
                        onValueChange = { newCompany = it },
                        label = { Text("Company") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tracker_new_company_input")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (newJobTitle.isNotBlank() && newCompany.isNotBlank()) {
                            viewModel.trackJobPosting(
                                jobTitle = newJobTitle.trim(),
                                companyName = newCompany.trim(),
                                status = ApplicationStatus.APPLIED
                            )
                            newJobTitle = ""
                            newCompany = ""
                            showAddForm = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("tracker_confirm_add_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Application to Tracker", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pipeline status filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filterStatus == null,
                    onClick = { filterStatus = null },
                    label = { Text("All (${applications.size})", fontSize = 11.sp) }
                )
                ApplicationStatus.entries.forEach { st ->
                    val cnt = applications.count { it.status == st }
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = st },
                        label = { Text("${st.label} ($cnt)", fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (visibleApps.isEmpty()) {
                Text(
                    text = "No tracked applications yet. Tap 'Add' above or click 'Track Job' on any matched role in Job Search.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                visibleApps.forEach { app ->
                    TrackedJobRow(
                        item = app,
                        onUpdateStatus = { newSt -> viewModel.updateJobApplicationStatus(app, newSt) },
                        onDelete = { viewModel.deleteJobApplication(app.id) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackedJobRow(
    item: JobApplicationItem,
    onUpdateStatus: (ApplicationStatus) -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = when (item.status) {
        ApplicationStatus.OFFERED -> ScoreGreen
        ApplicationStatus.INTERVIEWING -> SalaryPurple
        ApplicationStatus.APPLIED -> MaterialTheme.colorScheme.primary
        ApplicationStatus.SAVED -> ScoreAmber
        ApplicationStatus.REJECTED -> ScoreRose
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tracked_job_row_${item.companyName}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.jobTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.companyName} • ${item.location}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (item.status == ApplicationStatus.OFFERED) ScoreGreenContainer else badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = item.status.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Application",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    ApplicationStatus.APPLIED,
                    ApplicationStatus.INTERVIEWING,
                    ApplicationStatus.OFFERED,
                    ApplicationStatus.REJECTED
                ).forEach { st ->
                    FilterChip(
                        selected = item.status == st,
                        onClick = { onUpdateStatus(st) },
                        label = { Text(st.label, fontSize = 11.sp) }
                    )
                }
            }
        }
    }
}
