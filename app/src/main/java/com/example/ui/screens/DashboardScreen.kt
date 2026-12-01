package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssignmentTask
import com.example.data.model.CourseMaterial
import com.example.data.model.ExamSchedule
import com.example.data.model.SubjectColor
import com.example.data.model.SubjectFolder
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.InteractiveExamCalendar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubjectBadge
import com.example.ui.theme.ExpressiveHeroShape
import com.example.ui.util.dueCountdownLabel
import com.example.ui.util.resolvedContainer
import com.example.ui.util.resolvedOnContainer
import java.util.Calendar

@Composable
fun DashboardScreen(
    subjects: List<SubjectFolder>,
    materials: List<CourseMaterial>,
    assignments: List<AssignmentTask>,
    exams: List<ExamSchedule>,
    onToggleAssignment: (String, Boolean) -> Unit,
    onOpenSubjectFolder: (String) -> Unit,
    onOpenTasksTab: () -> Unit,
    onOpenCoursesTab: () -> Unit,
    onOpenExamsTab: () -> Unit,
    onCreateSubjectClick: () -> Unit,
    onCreateAssignmentClick: () -> Unit,
    onScheduleExamOnDate: (Int, Int, Int) -> Unit,
    onEditExamClick: (ExamSchedule) -> Unit,
    onLoadSampleSemester: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val now = System.currentTimeMillis()
    val pendingAssignments = remember(assignments) {
        assignments.filter { !it.completed }.sortedBy { it.dueAtMillis }
    }
    val overdueCount = remember(pendingAssignments, now) {
        pendingAssignments.count { it.dueAtMillis < now }
    }
    val upcomingExams = remember(exams, now) {
        exams.filter { it.examAtMillis >= now - 3_600_000L }.sortedBy { it.examAtMillis }
    }

    val totalMaterials = materials.size
    val studiedMaterials = materials.count { it.studied }
    val materialProgress = if (totalMaterials > 0) studiedMaterials.toFloat() / totalMaterials.toFloat() else 0f
    val animatedMaterialProgress by animateFloatAsState(
        targetValue = materialProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dashboardMaterialProgress"
    )

    val initialCal = remember { Calendar.getInstance() }
    var calYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var calMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableStateOf<Int?>(initialCal.get(Calendar.DAY_OF_MONTH)) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. TOP 'SUMMARY' CARD — Upcoming Deadlines
        item {
            SummaryDeadlinesHeroCard(
                pendingAssignments = pendingAssignments,
                overdueCount = overdueCount,
                upcomingExamsCount = upcomingExams.size,
                subjectMap = subjectMap,
                onToggleAssignment = onToggleAssignment,
                onOpenTasksTab = onOpenTasksTab,
                onAddAssignment = onCreateAssignmentClick
            )
        }

        if (subjects.isEmpty()) {
            item {
                EmptyStudyState(
                    title = "Build your StudyDeck",
                    description = "Create folders for each subject, upload PDFs or notes, check off studied items, and track deadlines and exams in one place.",
                    primaryButtonLabel = "Create Folder",
                    onPrimaryClick = onCreateSubjectClick,
                    secondaryButtonLabel = "Load Sample Semester",
                    onSecondaryClick = onLoadSampleSemester
                )
            }
        } else {
            // 2. 'PROGRESS' SECTION FOR COURSE MATERIALS
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Course Materials Progress",
                        subtitle = "$studiedMaterials of $totalMaterials materials marked Studied",
                        actionLabel = "All Folders",
                        onActionClick = onOpenCoursesTab
                    )

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("materials_progress_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    CircularProgressIndicator(
                                        progress = { animatedMaterialProgress },
                                        color = MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.secondaryContainer,
                                        strokeWidth = 8.dp,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Text(
                                        text = "${(materialProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (totalMaterials == 0) {
                                            "Ready for your study files"
                                        } else if (studiedMaterials == totalMaterials) {
                                            "All course materials studied!"
                                        } else {
                                            "${totalMaterials - studiedMaterials} items left to review"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap a subject folder below to check off studied notes & PDFs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Per-subject breakdown bars
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                subjects.take(4).forEach { subject ->
                                    val subMaterials = materials.filter { it.subjectId == subject.id }
                                    val subStudied = subMaterials.count { it.studied }
                                    val subRatio = if (subMaterials.isNotEmpty()) {
                                        subStudied.toFloat() / subMaterials.size.toFloat()
                                    } else {
                                        0f
                                    }
                                    val subColor = SubjectColor.fromKey(subject.colorKey)

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onOpenSubjectFolder(subject.id) }
                                            .testTag("dashboard_subject_progress_${subject.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Folder,
                                                        contentDescription = null,
                                                        tint = subColor.accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = subject.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = "$subStudied/${subMaterials.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = subColor.accent
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { subRatio },
                                                color = subColor.accent,
                                                trackColor = subColor.resolvedContainer(),
                                                strokeCap = StrokeCap.Round,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. SUBJECT FOLDERS QUICK ACCESS DECK
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Subject Folders",
                        subtitle = "${subjects.size} active course${if (subjects.size > 1) "s" else ""}",
                        actionLabel = "New Folder",
                        onActionClick = onCreateSubjectClick
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(subjects, key = { it.id }) { subject ->
                            val subColor = SubjectColor.fromKey(subject.colorKey)
                            val count = materials.count { it.subjectId == subject.id }
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = subColor.resolvedContainer(),
                                contentColor = subColor.resolvedOnContainer(),
                                modifier = Modifier
                                    .width(170.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { onOpenSubjectFolder(subject.id) }
                                    .testTag("dashboard_folder_chip_${subject.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Book,
                                            contentDescription = null,
                                            tint = subColor.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = subject.code.ifBlank { "COURSE" },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Text(
                                        text = subject.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$count material${if (count == 1) "" else "s"}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. INTERACTIVE CALENDAR VIEW FOR EXAM SCHEDULES
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Exam Schedule Calendar",
                    subtitle = "Tap any highlighted date to inspect exams",
                    actionLabel = "Full Schedule",
                    onActionClick = onOpenExamsTab
                )
                InteractiveExamCalendar(
                    year = calYear,
                    monthZeroIndexed = calMonth,
                    selectedDay = selectedDay,
                    exams = exams,
                    subjectMap = subjectMap,
                    onPreviousMonth = {
                        if (calMonth == 0) {
                            calMonth = 11
                            calYear -= 1
                        } else {
                            calMonth -= 1
                        }
                        selectedDay = null
                    },
                    onNextMonth = {
                        if (calMonth == 11) {
                            calMonth = 0
                            calYear += 1
                        } else {
                            calMonth += 1
                        }
                        selectedDay = null
                    },
                    onSelectDay = { day ->
                        selectedDay = if (selectedDay == day) null else day
                    },
                    onScheduleOnSelectedDay = if (subjects.isNotEmpty()) onScheduleExamOnDate else null,
                    onExamClick = onEditExamClick,
                    modifier = Modifier.testTag("dashboard_exam_calendar")
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun SummaryDeadlinesHeroCard(
    pendingAssignments: List<AssignmentTask>,
    overdueCount: Int,
    upcomingExamsCount: Int,
    subjectMap: Map<String, SubjectFolder>,
    onToggleAssignment: (String, Boolean) -> Unit,
    onOpenTasksTab: () -> Unit,
    onAddAssignment: () -> Unit
) {
    Surface(
        shape = ExpressiveHeroShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_summary_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "SUMMARY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (overdueCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ) {
                                Text(
                                    text = "$overdueCount overdue",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = onOpenTasksTab,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "All (${pendingAssignments.size})",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = when {
                            pendingAssignments.isEmpty() -> "No pending deadlines"
                            pendingAssignments.size == 1 -> "1 upcoming deadline"
                            else -> "${pendingAssignments.size} upcoming deadlines"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "$upcomingExamsCount upcoming exam${if (upcomingExamsCount == 1) "" else "s"} on your schedule",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }

                if (pendingAssignments.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onAddAssignment)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AssignmentTurnedIn,
                                contentDescription = null
                            )
                            Text(
                                text = "You're all caught up! Tap to add a new deadline.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add assignment"
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pendingAssignments.take(3).forEach { task ->
                            val (dueLabel, isLate) = dueCountdownLabel(task.dueAtMillis)
                            val subject = subjectMap[task.subjectId]
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(onClick = onOpenTasksTab)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = task.completed,
                                        onCheckedChange = { checked -> onToggleAssignment(task.id, checked) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SubjectBadge(subject = subject)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                    tint = if (isLate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = dueLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isLate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        modifier = Modifier.size(18.dp)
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
