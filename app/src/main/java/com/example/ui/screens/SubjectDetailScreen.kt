package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AssignmentTask
import com.example.data.model.CourseMaterial
import com.example.data.model.ExamSchedule
import com.example.data.model.MaterialCategory
import com.example.data.model.SubjectColor
import com.example.data.model.SubjectFolder
import com.example.ui.components.AssignmentItemCard
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.ExamItemCard
import com.example.ui.components.MaterialItemCard
import com.example.ui.theme.ExpressiveHeroShape
import com.example.ui.util.openResourceUri
import com.example.ui.util.resolvedContainer
import com.example.ui.util.resolvedOnContainer

private enum class MaterialFilter(val label: String) {
    ALL("All"),
    TO_STUDY("To Study"),
    STUDIED("Studied"),
    STARRED("Starred")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subject: SubjectFolder,
    materials: List<CourseMaterial>,
    assignments: List<AssignmentTask>,
    exams: List<ExamSchedule>,
    onBack: () -> Unit,
    onEditSubject: () -> Unit,
    onDeleteSubject: () -> Unit,
    onAddMaterial: () -> Unit,
    onEditMaterial: (CourseMaterial) -> Unit,
    onDeleteMaterial: (String) -> Unit,
    onToggleMaterialStudied: (String, Boolean) -> Unit,
    onToggleMaterialStarred: (String, Boolean) -> Unit,
    onAddAssignment: () -> Unit,
    onEditAssignment: (AssignmentTask) -> Unit,
    onToggleAssignment: (String, Boolean) -> Unit,
    onDeleteAssignment: (String) -> Unit,
    onAddExam: () -> Unit,
    onEditExam: (ExamSchedule) -> Unit,
    onToggleExamPrepared: (String, Boolean) -> Unit,
    onDeleteExam: (String) -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val subjectColor = SubjectColor.fromKey(subject.colorKey)
    var selectedTab by remember { mutableIntStateOf(0) }
    var materialFilter by remember { mutableStateOf(MaterialFilter.ALL) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var readingMaterial by remember { mutableStateOf<CourseMaterial?>(null) }

    val subjectMaterials = remember(materials, subject.id) {
        materials.filter { it.subjectId == subject.id }
    }
    val studiedCount = subjectMaterials.count { it.studied }
    val progress = if (subjectMaterials.isNotEmpty()) {
        studiedCount.toFloat() / subjectMaterials.size.toFloat()
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "subjectDetailProgress"
    )

    val filteredMaterials = remember(subjectMaterials, materialFilter) {
        when (materialFilter) {
            MaterialFilter.ALL -> subjectMaterials
            MaterialFilter.TO_STUDY -> subjectMaterials.filter { !it.studied }
            MaterialFilter.STUDIED -> subjectMaterials.filter { it.studied }
            MaterialFilter.STARRED -> subjectMaterials.filter { it.starred }
        }
    }

    val subjectAssignments = remember(assignments, subject.id) {
        assignments.filter { it.subjectId == subject.id }
    }
    val subjectExams = remember(exams, subject.id) {
        exams.filter { it.subjectId == subject.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("subject_detail_screen")
    ) {
        // Folder Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("subject_detail_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to folders"
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEditSubject,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit folder"
                    )
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete folder",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Expressive Folder Header Card
            item {
                Surface(
                    shape = ExpressiveHeroShape,
                    color = subjectColor.resolvedContainer(),
                    contentColor = subjectColor.resolvedOnContainer(),
                    border = BorderStroke(1.dp, subjectColor.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = subjectColor.accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = subject.code.ifBlank { "SUBJECT" },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (subject.semester.isNotBlank()) {
                                Text(
                                    text = subject.semester,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                text = "• ${subject.credits} cr",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        Text(
                            text = subject.name,
                            style = MaterialTheme.typography.headlineMedium
                        )

                        if (subject.instructor.isNotBlank()) {
                            Text(
                                text = "Instructor: ${subject.instructor}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$studiedCount of ${subjectMaterials.size} materials studied",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = subjectColor.accent,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(CircleShape)
                            )
                        }

                        Button(
                            onClick = onAddMaterial,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = subjectColor.accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_material_in_folder_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Upload PDF / Add Study Note")
                        }
                    }
                }
            }

            // Section Tabs inside Subject Folder
            item {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Materials (${subjectMaterials.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Deadlines (${subjectAssignments.size})") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Exams (${subjectExams.size})") }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MaterialFilter.entries) { filter ->
                                FilterChip(
                                    selected = materialFilter == filter,
                                    onClick = { materialFilter = filter },
                                    label = { Text(filter.label) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                    if (filteredMaterials.isEmpty()) {
                        item {
                            EmptyStudyState(
                                title = "No materials in this view",
                                description = "Upload lecture PDFs, attach study notes, and use the Studied checkbox to track your review.",
                                primaryButtonLabel = "Upload PDF / Note",
                                onPrimaryClick = onAddMaterial
                            )
                        }
                    } else {
                        items(filteredMaterials, key = { it.id }) { mat ->
                            MaterialItemCard(
                                material = mat,
                                subject = subject,
                                onToggleStudied = { studied -> onToggleMaterialStudied(mat.id, studied) },
                                onToggleStarred = { starred -> onToggleMaterialStarred(mat.id, starred) },
                                onOpenAttachment = {
                                    if (mat.resourceUrl.isNotBlank()) {
                                        openResourceUri(
                                            context = context,
                                            rawUrl = mat.resourceUrl,
                                            mimeType = mat.attachmentMimeType,
                                            onError = onNotifyMessage
                                        )
                                    } else {
                                        readingMaterial = mat
                                    }
                                },
                                onReadNote = { readingMaterial = mat },
                                onEdit = { onEditMaterial(mat) },
                                onDelete = { onDeleteMaterial(mat.id) }
                            )
                        }
                    }
                }

                1 -> {
                    if (subjectAssignments.isEmpty()) {
                        item {
                            EmptyStudyState(
                                title = "No assignments for ${subject.code.ifBlank { subject.name }}",
                                description = "Keep track of problem sets, essays, and project milestones here.",
                                primaryButtonLabel = "Add Deadline",
                                onPrimaryClick = onAddAssignment
                            )
                        }
                    } else {
                        items(subjectAssignments, key = { it.id }) { task ->
                            AssignmentItemCard(
                                assignment = task,
                                subject = subject,
                                onToggleCompleted = { done -> onToggleAssignment(task.id, done) },
                                onEdit = { onEditAssignment(task) },
                                onDelete = { onDeleteAssignment(task.id) }
                            )
                        }
                    }
                }

                2 -> {
                    if (subjectExams.isEmpty()) {
                        item {
                            EmptyStudyState(
                                title = "No exams scheduled",
                                description = "Add midterms, finals, or lab practicals with syllabus topics and room info.",
                                primaryButtonLabel = "Schedule Exam",
                                onPrimaryClick = onAddExam
                            )
                        }
                    } else {
                        items(subjectExams, key = { it.id }) { exam ->
                            ExamItemCard(
                                exam = exam,
                                subject = subject,
                                onTogglePrepared = { ready -> onToggleExamPrepared(exam.id, ready) },
                                onEdit = { onEditExam(exam) },
                                onDelete = { onDeleteExam(exam.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    // In-app Note / Material Reader Dialog
    readingMaterial?.let { mat ->
        val cat = MaterialCategory.fromKey(mat.category)
        AlertDialog(
            onDismissRequest = { readingMaterial = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = mat.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = listOfNotNull(
                            cat.label,
                            mat.moduleTag.takeIf { it.isNotBlank() },
                            if (mat.studied) "Studied" else "Not yet studied"
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (mat.attachmentName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Attached file: ${mat.attachmentName}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (mat.attachmentSizeLabel.isNotBlank()) {
                                    Text(
                                        text = "${mat.attachmentSizeLabel} • ${mat.attachmentMimeType}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = mat.summary.ifBlank { "No inline study notes added for this material yet." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (mat.resourceUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                openResourceUri(
                                    context = context,
                                    rawUrl = mat.resourceUrl,
                                    mimeType = mat.attachmentMimeType,
                                    onError = onNotifyMessage
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open File / External Link")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onToggleMaterialStudied(mat.id, !mat.studied)
                        readingMaterial = null
                    },
                    shape = CircleShape
                ) {
                    Text(if (mat.studied) "Mark Unstudied" else "Mark Studied")
                }
            },
            dismissButton = {
                TextButton(onClick = { readingMaterial = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${subject.name}\"?") },
            text = {
                Text("This removes the subject folder along with its ${subjectMaterials.size} materials, ${subjectAssignments.size} deadlines, and ${subjectExams.size} exams.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSubject()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete Folder")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
