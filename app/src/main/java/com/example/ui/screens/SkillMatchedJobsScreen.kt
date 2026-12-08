package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ApplicationStatus
import com.example.data.model.ExternalJobPosting
import com.example.data.model.JobDiscoveryFilterState
import com.example.data.repository.JobFilterMatcher
import com.example.ui.ResumeViewModel
import com.example.ui.components.ExternalJobPostingCard
import com.example.ui.components.JobDiscoveryFilterBar
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.ScoreRose

@Composable
fun SkillMatchedJobsScreen(
    viewModel: ResumeViewModel,
    onBack: () -> Unit,
    onCompareSkillGap: (ExternalJobPosting) -> Unit = {}
) {
    val context = LocalContext.current
    val parsedResume by viewModel.parsedResumeState.collectAsStateWithLifecycle()
    val userSkillSet by viewModel.userSkillSetForGap.collectAsStateWithLifecycle()
    val salarySkills by viewModel.salaryEstimatorSkills.collectAsStateWithLifecycle()
    val targetRole by viewModel.targetRoleInput.collectAsStateWithLifecycle()
    val externalJobs by viewModel.externalJobs.collectAsStateWithLifecycle()
    val isLoading by viewModel.isExternalJobsLoading.collectAsStateWithLifecycle()
    val errorMsg by viewModel.externalJobsError.collectAsStateWithLifecycle()
    val activeQuery by viewModel.jobSearchQuery.collectAsStateWithLifecycle()
    val filterState by viewModel.jobDiscoveryFilterState.collectAsStateWithLifecycle()

    val parsedSkills = remember(parsedResume, userSkillSet, salarySkills) {
        when {
            parsedResume?.technicalSkills?.isNotEmpty() == true -> parsedResume!!.technicalSkills
            userSkillSet.isNotEmpty() -> userSkillSet
            else -> salarySkills
        }
    }

    val defaultRoleQuery = remember(parsedResume, targetRole, parsedSkills, activeQuery) {
        activeQuery.ifBlank {
            parsedResume?.targetRole?.takeIf { it.isNotBlank() }
                ?: targetRole.ifBlank { parsedSkills.firstOrNull() ?: "Software Engineer" }
        }
    }

    val roleOptions = remember(targetRole, parsedResume) {
        buildList {
            if (targetRole.isNotBlank()) add(targetRole.trim())
            parsedResume?.targetRole?.takeIf { it.isNotBlank() }?.let { add(it.trim()) }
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

    val skillsKey = remember(parsedSkills) { parsedSkills.joinToString("|") }
    LaunchedEffect(defaultRoleQuery, skillsKey) {
        if ((externalJobs.isEmpty() || !activeQuery.equals(defaultRoleQuery, ignoreCase = true)) && !isLoading) {
            viewModel.searchExternalJobs(defaultRoleQuery, parsedSkills)
        }
    }

    SkillMatchedJobsContent(
        parsedSkills = parsedSkills,
        initialQuery = defaultRoleQuery,
        jobs = externalJobs,
        isLoading = isLoading,
        errorMessage = errorMsg,
        roleOptions = roleOptions,
        filterState = filterState,
        onFilterChange = { viewModel.updateJobDiscoveryFilter(it) },
        onResetFilters = { viewModel.resetJobDiscoveryFilters() },
        onSelectRole = { role ->
            viewModel.updateTargetRole(role)
            viewModel.searchExternalJobs(role, parsedSkills)
        },
        onSearchBySkills = { query, skills ->
            viewModel.searchExternalJobs(query, skills)
        },
        onApplyJob = { job ->
            val targetUrl = job.url.ifBlank {
                "https://www.google.com/search?q=${Uri.encode("${job.companyName} ${job.title} careers")}"
            }
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open job link", Toast.LENGTH_SHORT).show()
            }
        },
        onCompareGap = { job ->
            viewModel.analyzeSkillGapForJob(job, parsedSkills)
            onCompareSkillGap(job)
        },
        onTrackJob = { job ->
            viewModel.trackJobPosting(
                jobTitle = job.title,
                companyName = job.companyName,
                location = job.location,
                salaryRange = job.salary,
                jobUrl = job.url,
                status = ApplicationStatus.SAVED
            )
            Toast.makeText(context, "Saved ${job.title} to Job Tracker!", Toast.LENGTH_SHORT).show()
        },
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SkillMatchedJobsContent(
    parsedSkills: List<String>,
    initialQuery: String,
    jobs: List<ExternalJobPosting>,
    isLoading: Boolean,
    errorMessage: String?,
    onSearchBySkills: (String, List<String>) -> Unit,
    onApplyJob: (ExternalJobPosting) -> Unit,
    onCompareGap: (ExternalJobPosting) -> Unit,
    onTrackJob: (ExternalJobPosting) -> Unit,
    onBack: () -> Unit,
    roleOptions: List<String> = emptyList(),
    onSelectRole: ((String) -> Unit)? = null,
    filterState: JobDiscoveryFilterState? = null,
    onFilterChange: ((JobDiscoveryFilterState) -> Unit)? = null,
    onResetFilters: (() -> Unit)? = null
) {
    var searchInput by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedSkillFilter by remember { mutableStateOf<String?>(null) }
    var localFilterState by remember { mutableStateOf(JobDiscoveryFilterState()) }
    val activeFilter = filterState ?: localFilterState

    val displayedJobs = remember(jobs, selectedSkillFilter, activeFilter) {
        val filterMatched = JobFilterMatcher.filterExternalJobs(jobs, activeFilter)
        val activeSkill = selectedSkillFilter
        if (activeSkill.isNullOrBlank()) {
            filterMatched
        } else {
            filterMatched.filter { job ->
                job.matchedSkills.any { it.contains(activeSkill, ignoreCase = true) } ||
                    job.requiredSkills.any { it.contains(activeSkill, ignoreCase = true) } ||
                    job.title.contains(activeSkill, ignoreCase = true) ||
                    job.descriptionSnippet.contains(activeSkill, ignoreCase = true)
            }
        }
    }

    BackHandler { onBack() }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("skill_matched_jobs_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WorkOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Skill-Matched Job Postings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Fetched from your parsed resume skills (${parsedSkills.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("skill_jobs_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    ThemeToggleButton()
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
                    .testTag("parsed_skill_jobs_lazy_column"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header_controls") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.TravelExplore,
                                    contentDescription = "Parsed Skill Job Search",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Jobs Ranked by Parsed Resume Skills",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchInput,
                                    onValueChange = { searchInput = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("skill_jobs_search_input"),
                                    label = { Text("Role or Parsed Skill") },
                                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Button(
                                    onClick = {
                                        selectedSkillFilter = null
                                        onSearchBySkills(searchInput, parsedSkills)
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .height(54.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("skill_jobs_fetch_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Fetch Jobs",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Fetch", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (roleOptions.isNotEmpty()) {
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
                                            selected = searchInput.equals(role, ignoreCase = true),
                                            onClick = {
                                                selectedSkillFilter = null
                                                searchInput = role
                                                if (onSelectRole != null) {
                                                    onSelectRole(role)
                                                } else {
                                                    onSearchBySkills(role, parsedSkills)
                                                }
                                            },
                                            label = { Text(role, fontSize = 11.sp) },
                                            modifier = Modifier.testTag("skill_jobs_role_chip_$idx")
                                        )
                                    }
                                }
                            }

                            if (parsedSkills.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Parsed Resume Skills (tap to filter & search):",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedSkillFilter == null,
                                        onClick = {
                                            selectedSkillFilter = null
                                            onSearchBySkills(searchInput, parsedSkills)
                                        },
                                        label = { Text("All (${parsedSkills.size})", fontSize = 11.sp) },
                                        modifier = Modifier.testTag("parsed_skill_filter_all")
                                    )
                                    parsedSkills.take(10).forEachIndexed { idx, skill ->
                                        FilterChip(
                                            selected = selectedSkillFilter.equals(skill, ignoreCase = true),
                                            onClick = {
                                                selectedSkillFilter = if (selectedSkillFilter.equals(skill, true)) null else skill
                                                if (selectedSkillFilter != null) {
                                                    searchInput = skill
                                                    onSearchBySkills(skill, parsedSkills)
                                                }
                                            },
                                            label = { Text(skill, fontSize = 11.sp) },
                                            modifier = Modifier.testTag("parsed_skill_filter_chip_$idx")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "filter_bar") {
                    JobDiscoveryFilterBar(
                        filterState = activeFilter,
                        totalCount = jobs.size,
                        filteredCount = displayedJobs.size,
                        onFilterChange = { updated ->
                            if (onFilterChange != null) {
                                onFilterChange(updated)
                            } else {
                                localFilterState = updated
                            }
                        },
                        onResetFilters = {
                            selectedSkillFilter = null
                            if (onResetFilters != null) {
                                onResetFilters()
                            } else {
                                localFilterState = JobDiscoveryFilterState()
                            }
                        },
                        onApplyWithAi = {
                            onSearchBySkills(searchInput, parsedSkills)
                        }
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    item(key = "error_banner") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ScoreRose.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = ScoreRose,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ScoreRose
                                )
                            }
                        }
                    }
                }

                if (isLoading && displayedJobs.isEmpty()) {
                    item(key = "loading_state") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Fetching job postings matching your resume skills...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                } else if (displayedJobs.isEmpty() && jobs.isNotEmpty()) {
                    item(key = "filtered_empty_state") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("skill_jobs_filtered_empty"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterAltOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No postings match your active filters",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${jobs.size} job(s) matched your skills before filtering by work mode, salary range, or job type.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        selectedSkillFilter = null
                                        if (onResetFilters != null) {
                                            onResetFilters()
                                        } else {
                                            localFilterState = JobDiscoveryFilterState()
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("skill_jobs_reset_filters_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Reset Filters", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else if (displayedJobs.isEmpty()) {
                    item(key = "empty_state") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("skill_jobs_empty_state"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TravelExplore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No matching postings yet for \"$searchInput\"",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Parse or scan your resume to auto-populate skills, or tap Fetch with a broader role title.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    item(key = "results_count") {
                        Text(
                            text = if (activeFilter.hasActiveFilters) {
                                "Showing ${displayedJobs.size} of ${jobs.size} postings (${activeFilter.summaryTags().joinToString(" • ")})"
                            } else {
                                "Showing ${displayedJobs.size} postings matched to your resume skills"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    itemsIndexed(
                        items = displayedJobs,
                        key = { index, job -> "${job.id}_$index" }
                    ) { index, job ->
                        ExternalJobPostingCard(
                            index = index + 1,
                            job = job,
                            onApply = { onApplyJob(job) },
                            onCompareGap = { onCompareGap(job) },
                            onTrackJob = { onTrackJob(job) }
                        )
                    }
                }
            }
        }
    }
}
