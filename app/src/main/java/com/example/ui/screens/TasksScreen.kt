package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AssignmentTask
import com.example.data.model.SubjectFolder
import com.example.data.model.TaskPriority
import com.example.ui.components.AssignmentItemCard
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.SectionHeader

private enum class TaskFilter(val label: String) {
    PENDING("Pending"),
    URGENT("Urgent"),
    COMPLETED("Completed"),
    ALL("All")
}

@Composable
fun TasksScreen(
    subjects: List<SubjectFolder>,
    assignments: List<AssignmentTask>,
    onToggleAssignment: (String, Boolean) -> Unit,
    onCreateAssignmentClick: () -> Unit,
    onEditAssignmentClick: (AssignmentTask) -> Unit,
    onDeleteAssignment: (String) -> Unit,
    onCreateSubjectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    var statusFilter by remember { mutableStateOf(TaskFilter.PENDING) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }

    val now = System.currentTimeMillis()
    val threeDaysMs = 3L * 24L * 60L * 60L * 1000L

    val filteredTasks = remember(assignments, statusFilter, selectedSubjectId, now) {
        assignments.filter { task ->
            val matchesSubject = selectedSubjectId == null || task.subjectId == selectedSubjectId
            val matchesStatus = when (statusFilter) {
                TaskFilter.ALL -> true
                TaskFilter.PENDING -> !task.completed
                TaskFilter.COMPLETED -> task.completed
                TaskFilter.URGENT -> !task.completed && (
                    task.priority == TaskPriority.HIGH.name || task.dueAtMillis <= now + threeDaysMs
                    )
            }
            matchesSubject && matchesStatus
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasks_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val openCount = assignments.count { !it.completed }
            SectionHeader(
                title = "Assignment Deadlines",
                subtitle = "$openCount open • ${assignments.count { it.completed }} completed",
                actionLabel = if (subjects.isNotEmpty()) "Add Task" else "New Folder",
                onActionClick = if (subjects.isNotEmpty()) onCreateAssignmentClick else onCreateSubjectClick
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TaskFilter.entries) { filter ->
                    FilterChip(
                        selected = statusFilter == filter,
                        onClick = { statusFilter = filter },
                        label = { Text(filter.label) },
                        shape = CircleShape
                    )
                }
            }
        }

        if (subjects.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSubjectId == null,
                            onClick = { selectedSubjectId = null },
                            label = { Text("All Subjects") },
                            shape = CircleShape
                        )
                    }
                    items(subjects, key = { it.id }) { sub ->
                        FilterChip(
                            selected = selectedSubjectId == sub.id,
                            onClick = {
                                selectedSubjectId = if (selectedSubjectId == sub.id) null else sub.id
                            },
                            label = { Text(sub.code.ifBlank { sub.name }) },
                            shape = CircleShape
                        )
                    }
                }
            }
        }

        if (subjects.isEmpty()) {
            item {
                EmptyStudyState(
                    title = "Create a subject folder first",
                    description = "Assignments belong to a subject folder so deadlines stay organized by course.",
                    primaryButtonLabel = "Create Folder",
                    onPrimaryClick = onCreateSubjectClick
                )
            }
        } else if (filteredTasks.isEmpty()) {
            item {
                EmptyStudyState(
                    title = if (assignments.isEmpty()) "No assignment deadlines yet" else "Nothing in ${statusFilter.label}",
                    description = "Add problem sets, essays, and lab reports with priority levels and due dates.",
                    primaryButtonLabel = "Add Deadline",
                    onPrimaryClick = onCreateAssignmentClick
                )
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                AssignmentItemCard(
                    assignment = task,
                    subject = subjectMap[task.subjectId],
                    onToggleCompleted = { done -> onToggleAssignment(task.id, done) },
                    onEdit = { onEditAssignmentClick(task) },
                    onDelete = { onDeleteAssignment(task.id) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
