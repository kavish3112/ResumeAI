package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.WarningAmber
import com.example.data.model.ApplicationStatus
import com.example.data.repository.JobFilterMatcher
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExternalJobPosting
import com.example.ui.ResumeViewModel
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobSearch(
    viewModel: ResumeViewModel,
    modifier: Modifier = Modifier,
    onCompareSkillGap: ((ExternalJobPosting) -> Unit)? = null,
    onOpenLazyJobsScreen: (() -> Unit)? = null,
    showFilterBar: Boolean = true
) {
    val context = LocalContext.current
    val externalJobs by viewModel.externalJobs.collectAsStateWithLifecycle()
    val filterState by viewModel.jobDiscoveryFilterState.collectAsStateWithLifecycle()
    val filteredJobs = remember(externalJobs, filterState) {
        JobFilterMatcher.filterExternalJobs(externalJobs, filterState)
    }
    val isLoading by viewModel.isExternalJobsLoading.collectAsStateWithLifecycle()
    val errorMsg by viewModel.externalJobsError.collectAsStateWithLifecycle()
    val queryState by viewModel.jobSearchQuery.collectAsStateWithLifecycle()
    val candidateSkills by viewModel.userSkillSetForGap.collectAsStateWithLifecycle()
    val targetRole by viewModel.targetRoleInput.collectAsStateWithLifecycle()

    val preferredRoleQuery = remember(queryState, targetRole, candidateSkills) {
        queryState.ifBlank { targetRole.ifBlank { candidateSkills.firstOrNull() ?: "Software Engineer" } }
    }
    var localQuery by remember(preferredRoleQuery) {
        mutableStateOf(preferredRoleQuery)
    }

    val roleOptions = remember(targetRole) {
        buildList {
            if (targetRole.isNotBlank()) add(targetRole.trim())
            addAll(
                listOf(
                    "Android Engineer",
                    "Full Stack Engineer",
                    "AI / ML Engineer",
                    "Product Manager",
                    "Growth Marketing",
                    "Data Analyst",
                    "DevOps / SRE"
                )
            )
        }.distinctBy { it.lowercase() }.take(7)
    }

    LaunchedEffect(preferredRoleQuery) {
        if (externalJobs.isEmpty() && !isLoading && errorMsg == null) {
            viewModel.searchExternalJobs(preferredRoleQuery, candidateSkills)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("job_search_component")
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TravelExplore,
                                contentDescription = "Live Job Search",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Live External Job Search",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Real-time postings matched to your resume skills",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = localQuery,
                        onValueChange = { localQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("job_search_query_input"),
                        label = { Text("Role or Skill Keyword") },
                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = { viewModel.searchExternalJobs(localQuery, candidateSkills) },
                        enabled = !isLoading,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("job_search_execute_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Search Jobs", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Search")
                        }
                    }
                }

                // Quick target job role selector chips
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Target Job Role:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roleOptions.forEachIndexed { idx, role ->
                        FilterChip(
                            selected = localQuery.equals(role, ignoreCase = true),
                            onClick = {
                                localQuery = role
                                viewModel.updateTargetRole(role)
                                viewModel.searchExternalJobs(role, candidateSkills)
                            },
                            label = { Text(role, fontSize = 11.sp) },
                            modifier = Modifier.testTag("job_search_role_chip_$idx")
                        )
                    }
                }

                // Quick skill filter pills from parsed resume
                if (candidateSkills.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Filter by your resume skills:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        candidateSkills.take(6).forEach { skill ->
                            FilterChip(
                                selected = localQuery.equals(skill, ignoreCase = true),
                                onClick = {
                                    localQuery = skill
                                    viewModel.searchExternalJobs(skill, candidateSkills)
                                },
                                label = { Text(skill, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                if (onOpenLazyJobsScreen != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpenLazyJobsScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_lazy_jobs_screen_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Full-Screen Job Feed", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (showFilterBar) {
            JobDiscoveryFilterBar(
                filterState = filterState,
                totalCount = externalJobs.size,
                filteredCount = filteredJobs.size,
                onFilterChange = { viewModel.updateJobDiscoveryFilter(it) },
                onResetFilters = { viewModel.resetJobDiscoveryFilters() },
                onApplyWithAi = {
                    viewModel.loadJobOpportunities(
                        targetRole = localQuery.ifBlank { targetRole }
                    )
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (!errorMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ScoreRose.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.WarningAmber, contentDescription = null, tint = ScoreRose, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = ScoreRose
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (isLoading && externalJobs.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Querying live job postings for \"$localQuery\"...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else if (externalJobs.isEmpty() && !isLoading) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No live postings found for \"$localQuery\"",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try a broader role title (e.g., Engineer, Product, Data, Marketing) and tap Search.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (filteredJobs.isEmpty() && externalJobs.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("job_search_filtered_empty"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No live jobs match your active filters",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try relaxing Remote/On-site, salary range, or job type filters (${externalJobs.size} total available).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { viewModel.resetJobDiscoveryFilters() },
                        modifier = Modifier.testTag("job_search_reset_filters_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Reset Filters", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Text(
                text = if (filterState.hasActiveFilters) {
                    "Showing ${filteredJobs.size} of ${externalJobs.size} filtered live openings:"
                } else {
                    "Found ${filteredJobs.size} live openings ranked by skill overlap:"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            filteredJobs.forEachIndexed { idx, job ->
                ExternalJobPostingCard(
                    index = idx + 1,
                    job = job,
                    onApply = {
                        val targetUrl = job.url.ifBlank {
                            "https://www.google.com/search?q=${Uri.encode("${job.companyName} ${job.title} careers")}"
                        }
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                        } catch (e: Exception) {
                            Toast.makeText(context, "Unable to open job link", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onCompareGap = {
                        viewModel.analyzeSkillGapForJob(job, candidateSkills)
                        onCompareSkillGap?.invoke(job)
                        Toast.makeText(context, "Loaded skill gap comparison for ${job.title}", Toast.LENGTH_SHORT).show()
                    },
                    onTrackJob = {
                        viewModel.trackJobPosting(
                            jobTitle = job.title,
                            companyName = job.companyName,
                            location = job.location,
                            salaryRange = job.salary,
                            jobUrl = job.url,
                            status = ApplicationStatus.SAVED
                        )
                        Toast.makeText(context, "Saved ${job.title} to Job Tracker!", Toast.LENGTH_SHORT).show()
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExternalJobPostingCard(
    index: Int,
    job: ExternalJobPosting,
    onApply: () -> Unit,
    onCompareGap: () -> Unit,
    onTrackJob: () -> Unit
) {
    val matchHigh = job.matchPercent >= 70
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("external_job_card_$index"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${job.companyName} • ${job.jobType}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (matchHigh) ScoreGreenContainer else ScoreAmberContainer
                    ) {
                        Text(
                            text = "${job.matchPercent}% Match",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (matchHigh) ScoreGreen else ScoreAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = job.source,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = job.location,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (job.salary.isNotBlank()) {
                    Text(
                        text = job.salary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ScoreGreen
                    )
                }
            }

            if (job.descriptionSnippet.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = job.descriptionSnippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }

            if (job.matchedSkills.isNotEmpty() || job.missingSkills.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    job.matchedSkills.take(4).forEach { s ->
                        Surface(shape = RoundedCornerShape(6.dp), color = ScoreGreenContainer.copy(alpha = 0.7f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = ScoreGreen, modifier = Modifier.size(11.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = s, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ScoreGreen)
                            }
                        }
                    }
                    job.missingSkills.take(3).forEach { gap ->
                        Surface(shape = RoundedCornerShape(6.dp), color = ScoreAmberContainer.copy(alpha = 0.7f)) {
                            Text(
                                text = "Gap: $gap",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = ScoreAmber
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCompareGap,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("compare_skill_gap_btn_$index"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Gaps", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onTrackJob,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("track_external_job_btn_$index"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Track", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onApply,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("external_apply_btn_$index"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Apply", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
