package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExamSchedule
import com.example.data.model.ExamType
import com.example.data.model.SubjectFolder
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.ExamItemCard
import com.example.ui.components.InteractiveExamCalendar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubjectBadge
import com.example.ui.theme.ExpressiveHeroShape
import com.example.ui.util.examCountdownShort
import com.example.ui.util.formatShortDateTime
import java.util.Calendar

@Composable
fun ExamsScreen(
    subjects: List<SubjectFolder>,
    exams: List<ExamSchedule>,
    onToggleExamPrepared: (String, Boolean) -> Unit,
    onCreateExamClick: () -> Unit,
    onScheduleExamOnDate: (Int, Int, Int) -> Unit,
    onEditExamClick: (ExamSchedule) -> Unit,
    onDeleteExam: (String) -> Unit,
    onCreateSubjectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val now = System.currentTimeMillis()
    val upcomingExams = remember(exams, now) {
        exams.filter { it.examAtMillis >= now - 3_600_000L }.sortedBy { it.examAtMillis }
    }
    val pastExams = remember(exams, now) {
        exams.filter { it.examAtMillis < now - 3_600_000L }.sortedByDescending { it.examAtMillis }
    }

    var viewMode by remember { mutableIntStateOf(0) } // 0 = Timeline, 1 = Calendar
    val initialCal = remember { Calendar.getInstance() }
    var calYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var calMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableStateOf<Int?>(initialCal.get(Calendar.DAY_OF_MONTH)) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("exams_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Exam Schedules",
                subtitle = "${upcomingExams.size} upcoming • ${pastExams.size} past",
                actionLabel = if (subjects.isNotEmpty()) "Add Exam" else "New Folder",
                onActionClick = if (subjects.isNotEmpty()) onCreateExamClick else onCreateSubjectClick
            )
        }

        // Next Exam Countdown Hero Card
        upcomingExams.firstOrNull()?.let { nextExam ->
            val subject = subjectMap[nextExam.subjectId]
            item {
                Surface(
                    shape = ExpressiveHeroShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.tertiaryContainer,
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "NEXT UP • ${ExamType.fromKey(nextExam.examType).label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ) {
                                    Text(
                                        text = examCountdownShort(nextExam.examAtMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Text(
                                text = nextExam.title,
                                style = MaterialTheme.typography.headlineMedium
                            )

                            SubjectBadge(subject = subject)

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Event,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = formatShortDateTime(nextExam.examAtMillis),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (nextExam.location.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Place,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = nextExam.location,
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

        // View Mode Switcher (Timeline vs Calendar)
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = viewMode == 0,
                    onClick = { viewMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.ViewAgenda,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text("Timeline")
                }
                SegmentedButton(
                    selected = viewMode == 1,
                    onClick = { viewMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text("Calendar")
                }
            }
        }

        if (subjects.isEmpty()) {
            item {
                EmptyStudyState(
                    title = "Create a subject folder first",
                    description = "Exams are linked to subject folders so you can track syllabus coverage and prep status.",
                    primaryButtonLabel = "Create Folder",
                    onPrimaryClick = onCreateSubjectClick
                )
            }
        } else if (viewMode == 1) {
            item {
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
                    onScheduleOnSelectedDay = onScheduleExamOnDate,
                    onExamClick = onEditExamClick
                )
            }
        } else {
            if (exams.isEmpty()) {
                item {
                    EmptyStudyState(
                        title = "No exams scheduled yet",
                        description = "Add your midterms, finals, quizzes, and room locations to see live countdowns.",
                        primaryButtonLabel = "Schedule Exam",
                        onPrimaryClick = onCreateExamClick
                    )
                }
            } else {
                if (upcomingExams.isNotEmpty()) {
                    item {
                        Text(
                            text = "Upcoming",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(upcomingExams, key = { it.id }) { exam ->
                        ExamItemCard(
                            exam = exam,
                            subject = subjectMap[exam.subjectId],
                            onTogglePrepared = { ready -> onToggleExamPrepared(exam.id, ready) },
                            onEdit = { onEditExamClick(exam) },
                            onDelete = { onDeleteExam(exam.id) }
                        )
                    }
                }
                if (pastExams.isNotEmpty()) {
                    item {
                        Text(
                            text = "Past Exams",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(pastExams, key = { it.id }) { exam ->
                        ExamItemCard(
                            exam = exam,
                            subject = subjectMap[exam.subjectId],
                            onTogglePrepared = { ready -> onToggleExamPrepared(exam.id, ready) },
                            onEdit = { onEditExamClick(exam) },
                            onDelete = { onDeleteExam(exam.id) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
