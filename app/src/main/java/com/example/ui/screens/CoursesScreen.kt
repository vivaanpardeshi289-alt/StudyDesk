package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.CourseMaterial
import com.example.data.model.ExamSchedule
import com.example.data.model.SubjectFolder
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubjectFolderCard

@Composable
fun CoursesScreen(
    subjects: List<SubjectFolder>,
    materials: List<CourseMaterial>,
    assignments: List<AssignmentTask>,
    exams: List<ExamSchedule>,
    onOpenSubjectFolder: (String) -> Unit,
    onCreateSubjectClick: () -> Unit,
    onEditSubjectClick: (SubjectFolder) -> Unit,
    onLoadSampleSemester: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val now = System.currentTimeMillis()

    val filteredSubjects = remember(subjects, searchQuery) {
        if (searchQuery.isBlank()) subjects
        else {
            val q = searchQuery.trim().lowercase()
            subjects.filter {
                it.name.lowercase().contains(q) ||
                    it.code.lowercase().contains(q) ||
                    it.instructor.lowercase().contains(q)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("courses_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Subject Folders",
                subtitle = "${subjects.size} folder${if (subjects.size == 1) "" else "s"} • Organize PDFs, slides & notes",
                actionLabel = "New Folder",
                onActionClick = onCreateSubjectClick
            )
        }

        if (subjects.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search subject folders or course codes...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search subjects"
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_subjects_input")
                )
            }
        }

        if (subjects.isEmpty()) {
            item {
                EmptyStudyState(
                    title = "No subject folders yet",
                    description = "Create a folder for each class to store lecture PDFs, study notes, and track studied progress.",
                    primaryButtonLabel = "Create Folder",
                    onPrimaryClick = onCreateSubjectClick,
                    secondaryButtonLabel = "Load Sample Semester",
                    onSecondaryClick = onLoadSampleSemester
                )
            }
        } else if (filteredSubjects.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No folders match \"$searchQuery\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Try searching by course name, code, or instructor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredSubjects, key = { it.id }) { subject ->
                val subMaterials = materials.filter { it.subjectId == subject.id }
                val studiedCount = subMaterials.count { it.studied }
                val pendingTasks = assignments.count { it.subjectId == subject.id && !it.completed }
                val upcomingExams = exams.count { it.subjectId == subject.id && it.examAtMillis >= now - 3_600_000L }

                SubjectFolderCard(
                    subject = subject,
                    materialCount = subMaterials.size,
                    studiedCount = studiedCount,
                    pendingTaskCount = pendingTasks,
                    upcomingExamCount = upcomingExams,
                    onClick = { onOpenSubjectFolder(subject.id) },
                    onEdit = { onEditSubjectClick(subject) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
