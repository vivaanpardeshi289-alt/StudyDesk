package com.example.ui.sheets

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssignmentTask
import com.example.data.model.CourseMaterial
import com.example.data.model.ExamSchedule
import com.example.data.model.ExamType
import com.example.data.model.MaterialCategory
import com.example.data.model.SubjectColor
import com.example.data.model.SubjectFolder
import com.example.data.model.TaskPriority
import com.example.ui.util.extractPickedDocumentInfo
import com.example.ui.util.formatShortDate
import com.example.ui.util.formatTimeOnly
import com.google.firebase.auth.FirebaseUser
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubjectFolderEditorSheet(
    initialSubject: SubjectFolder?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        code: String,
        instructor: String,
        semester: String,
        colorKey: String,
        credits: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialSubject) { mutableStateOf(initialSubject?.name ?: "") }
    var code by remember(initialSubject) { mutableStateOf(initialSubject?.code ?: "") }
    var instructor by remember(initialSubject) { mutableStateOf(initialSubject?.instructor ?: "") }
    var semester by remember(initialSubject) { mutableStateOf(initialSubject?.semester ?: "Fall 2026") }
    var colorKey by remember(initialSubject) { mutableStateOf(initialSubject?.colorKey ?: SubjectColor.COBALT.name) }
    var credits by remember(initialSubject) { mutableIntStateOf((initialSubject?.credits ?: 3L).toInt()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialSubject == null) "New Subject Folder" else "Edit Subject Folder",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text("Subject Name *") },
                placeholder = { Text("e.g., Operating Systems") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subject_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 24) code = it },
                    label = { Text("Course Code") },
                    placeholder = { Text("CS 401") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = semester,
                    onValueChange = { if (it.length <= 40) semester = it },
                    label = { Text("Term") },
                    placeholder = { Text("Fall 2026") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = instructor,
                onValueChange = { if (it.length <= 60) instructor = it },
                label = { Text("Instructor") },
                placeholder = { Text("Prof. Name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Folder Accent Color",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SubjectColor.entries.forEach { swatch ->
                        val selected = colorKey == swatch.name
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(swatch.accent)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else swatch.accent,
                                    shape = CircleShape
                                )
                                .clickable { colorKey = swatch.name }
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = swatch.label,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Course Credits", style = MaterialTheme.typography.labelLarge)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (credits > 0) credits -= 1 },
                        shape = CircleShape
                    ) { Text("-") }
                    Text(
                        text = "$credits",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { if (credits < 20) credits += 1 },
                        shape = CircleShape
                    ) { Text("+") }
                }
            }

            Button(
                onClick = {
                    onSave(name, code, instructor, semester, colorKey, credits.toLong())
                },
                enabled = name.isNotBlank() && !isSaving,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_subject_button")
            ) {
                Text(if (initialSubject == null) "Create Folder" else "Save Changes")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MaterialEditorSheet(
    subjects: List<SubjectFolder>,
    initialSubjectId: String?,
    initialMaterial: CourseMaterial?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        subjectId: String,
        title: String,
        category: String,
        moduleTag: String,
        resourceUrl: String,
        attachmentName: String,
        attachmentMimeType: String,
        attachmentSizeLabel: String,
        summary: String,
        studied: Boolean,
        starred: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var subjectId by remember(initialMaterial, initialSubjectId, subjects) {
        mutableStateOf(
            initialMaterial?.subjectId
                ?: initialSubjectId
                ?: subjects.firstOrNull()?.id.orEmpty()
        )
    }
    var title by remember(initialMaterial) { mutableStateOf(initialMaterial?.title ?: "") }
    var category by remember(initialMaterial) {
        mutableStateOf(initialMaterial?.category ?: MaterialCategory.NOTES.name)
    }
    var moduleTag by remember(initialMaterial) { mutableStateOf(initialMaterial?.moduleTag ?: "") }
    var resourceUrl by remember(initialMaterial) { mutableStateOf(initialMaterial?.resourceUrl ?: "") }
    var attachmentName by remember(initialMaterial) { mutableStateOf(initialMaterial?.attachmentName ?: "") }
    var attachmentMimeType by remember(initialMaterial) { mutableStateOf(initialMaterial?.attachmentMimeType ?: "") }
    var attachmentSizeLabel by remember(initialMaterial) { mutableStateOf(initialMaterial?.attachmentSizeLabel ?: "") }
    var summary by remember(initialMaterial) { mutableStateOf(initialMaterial?.summary ?: "") }
    var studied by remember(initialMaterial) { mutableStateOf(initialMaterial?.studied ?: false) }
    var starred by remember(initialMaterial) { mutableStateOf(initialMaterial?.starred ?: false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val info = extractPickedDocumentInfo(context, uri)
            resourceUrl = info.uriString
            attachmentName = info.displayName
            attachmentMimeType = info.mimeType
            attachmentSizeLabel = info.sizeLabel
            if (title.isBlank()) {
                title = info.displayName.substringBeforeLast('.').take(120)
            }
            if (info.mimeType.contains("pdf", ignoreCase = true) || info.displayName.endsWith(".pdf", ignoreCase = true)) {
                category = MaterialCategory.PDF.name
            } else if (info.extractedTextPreview.isNotBlank()) {
                category = MaterialCategory.NOTES.name
                if (summary.isBlank()) {
                    summary = info.extractedTextPreview
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialMaterial == null) "Upload Material or Note" else "Edit Course Material",
                style = MaterialTheme.typography.headlineMedium
            )

            // Integrated File-Upload Card for PDFs or Notes
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Attach PDF or Note File",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Select PDFs, lecture slides, or .txt/.md notes from your device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (attachmentName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = attachmentName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (attachmentSizeLabel.isNotBlank()) {
                                        Text(
                                            text = attachmentSizeLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        attachmentName = ""
                                        attachmentMimeType = ""
                                        attachmentSizeLabel = ""
                                        if (resourceUrl.startsWith("content://")) {
                                            resourceUrl = ""
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove attached file"
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            filePickerLauncher.launch(
                                arrayOf(
                                    "application/pdf",
                                    "text/*",
                                    "image/*",
                                    "application/msword",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                )
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (attachmentName.isBlank()) "Choose PDF or Note File" else "Replace Attached File")
                    }
                }
            }

            if (subjects.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Subject Folder *", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjects.forEach { sub ->
                            FilterChip(
                                selected = subjectId == sub.id,
                                onClick = { subjectId = sub.id },
                                label = { Text(sub.code.ifBlank { sub.name }) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Material Title *") },
                placeholder = { Text("e.g., Week 4 Lecture Notes") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("material_title_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Material Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MaterialCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat.name,
                            onClick = { category = cat.name },
                            label = { Text(cat.label) },
                            shape = CircleShape
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = moduleTag,
                    onValueChange = { if (it.length <= 40) moduleTag = it },
                    label = { Text("Module / Week") },
                    placeholder = { Text("Week 4") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = if (resourceUrl.startsWith("content://")) "" else resourceUrl,
                    onValueChange = { if (it.length <= 1000) resourceUrl = it },
                    label = { Text("Web URL (Optional)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    enabled = !resourceUrl.startsWith("content://"),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.3f)
                )
            }

            OutlinedTextField(
                value = summary,
                onValueChange = { if (it.length <= 4000) summary = it },
                label = { Text("Study Notes / Summary") },
                placeholder = { Text("Write key concepts, formulas, or paste notes...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("material_notes_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mark as Studied", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = studied,
                    onCheckedChange = { studied = it }
                )
            }

            Button(
                onClick = {
                    onSave(
                        subjectId,
                        title,
                        category,
                        moduleTag,
                        resourceUrl,
                        attachmentName,
                        attachmentMimeType,
                        attachmentSizeLabel,
                        summary,
                        studied,
                        starred
                    )
                },
                enabled = title.isNotBlank() && subjectId.isNotBlank() && !isSaving,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_material_button")
            ) {
                Text(if (initialMaterial == null) "Save to Folder" else "Update Material")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssignmentEditorSheet(
    subjects: List<SubjectFolder>,
    initialSubjectId: String?,
    initialAssignment: AssignmentTask?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        subjectId: String,
        title: String,
        description: String,
        dueAtMillis: Long,
        priority: String,
        completed: Boolean,
        weightLabel: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subjectId by remember(initialAssignment, initialSubjectId, subjects) {
        mutableStateOf(
            initialAssignment?.subjectId
                ?: initialSubjectId
                ?: subjects.firstOrNull()?.id.orEmpty()
        )
    }
    var title by remember(initialAssignment) { mutableStateOf(initialAssignment?.title ?: "") }
    var description by remember(initialAssignment) { mutableStateOf(initialAssignment?.description ?: "") }
    var weightLabel by remember(initialAssignment) { mutableStateOf(initialAssignment?.weightLabel ?: "") }
    var priority by remember(initialAssignment) {
        mutableStateOf(initialAssignment?.priority ?: TaskPriority.MEDIUM.name)
    }
    var dueAtMillis by remember(initialAssignment) {
        mutableLongStateOf(
            initialAssignment?.dueAtMillis ?: (System.currentTimeMillis() + 86_400_000L * 2)
        )
    }
    var completed by remember(initialAssignment) { mutableStateOf(initialAssignment?.completed ?: false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialAssignment == null) "New Assignment Deadline" else "Edit Assignment",
                style = MaterialTheme.typography.headlineMedium
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Subject Folder *", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subjects.forEach { sub ->
                        FilterChip(
                            selected = subjectId == sub.id,
                            onClick = { subjectId = sub.id },
                            label = { Text(sub.code.ifBlank { sub.name }) },
                            shape = CircleShape
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Assignment Title *") },
                placeholder = { Text("e.g., Problem Set 4") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assignment_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(formatShortDate(dueAtMillis))
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(formatTimeOnly(dueAtMillis))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Priority", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p.name,
                                onClick = { priority = p.name },
                                label = { Text(p.label) },
                                shape = CircleShape
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = weightLabel,
                    onValueChange = { if (it.length <= 30) weightLabel = it },
                    label = { Text("Weight") },
                    placeholder = { Text("15%") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 1000) description = it },
                label = { Text("Submission Notes") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(subjectId, title, description, dueAtMillis, priority, completed, weightLabel)
                },
                enabled = title.isNotBlank() && subjectId.isNotBlank() && !isSaving,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_assignment_button")
            ) {
                Text(if (initialAssignment == null) "Save Deadline" else "Update Deadline")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueAtMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtc ->
                            dueAtMillis = mergeDatePickingWithTime(pickedUtc, dueAtMillis)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember(dueAtMillis) { Calendar.getInstance().apply { timeInMillis = dueAtMillis } }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE)
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Due Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = dueAtMillis
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                        }
                        dueAtMillis = updated.timeInMillis
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExamEditorSheet(
    subjects: List<SubjectFolder>,
    initialSubjectId: String?,
    initialExamDateMillis: Long?,
    initialExam: ExamSchedule?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        subjectId: String,
        title: String,
        examType: String,
        examAtMillis: Long,
        durationMinutes: Long,
        location: String,
        syllabusTopics: String,
        prepared: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subjectId by remember(initialExam, initialSubjectId, subjects) {
        mutableStateOf(
            initialExam?.subjectId
                ?: initialSubjectId
                ?: subjects.firstOrNull()?.id.orEmpty()
        )
    }
    var title by remember(initialExam) { mutableStateOf(initialExam?.title ?: "") }
    var examType by remember(initialExam) { mutableStateOf(initialExam?.examType ?: ExamType.MIDTERM.name) }
    var examAtMillis by remember(initialExam, initialExamDateMillis) {
        mutableLongStateOf(
            initialExam?.examAtMillis
                ?: initialExamDateMillis
                ?: (System.currentTimeMillis() + 86_400_000L * 7)
        )
    }
    var durationMinutes by remember(initialExam) {
        mutableIntStateOf((initialExam?.durationMinutes ?: 90L).toInt())
    }
    var location by remember(initialExam) { mutableStateOf(initialExam?.location ?: "") }
    var syllabusTopics by remember(initialExam) { mutableStateOf(initialExam?.syllabusTopics ?: "") }
    var prepared by remember(initialExam) { mutableStateOf(initialExam?.prepared ?: false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialExam == null) "Schedule Exam" else "Edit Exam",
                style = MaterialTheme.typography.headlineMedium
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Subject Folder *", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subjects.forEach { sub ->
                        FilterChip(
                            selected = subjectId == sub.id,
                            onClick = { subjectId = sub.id },
                            label = { Text(sub.code.ifBlank { sub.name }) },
                            shape = CircleShape
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Exam Title *") },
                placeholder = { Text("e.g., Midterm Assessment") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_title_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Exam Format", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExamType.entries.forEach { type ->
                        FilterChip(
                            selected = examType == type.name,
                            onClick = { examType = type.name },
                            label = { Text(type.label) },
                            shape = CircleShape
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(formatShortDate(examAtMillis))
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(formatTimeOnly(examAtMillis))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Duration", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(45, 60, 90, 120, 180).forEach { mins ->
                        FilterChip(
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            label = { Text("${mins}m") },
                            shape = CircleShape
                        )
                    }
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { if (it.length <= 100) location = it },
                label = { Text("Room / Seat") },
                placeholder = { Text("Hall B • Seat 14") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = syllabusTopics,
                onValueChange = { if (it.length <= 1500) syllabusTopics = it },
                label = { Text("Syllabus & Prep Topics") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(
                        subjectId,
                        title,
                        examType,
                        examAtMillis,
                        durationMinutes.toLong(),
                        location,
                        syllabusTopics,
                        prepared
                    )
                },
                enabled = title.isNotBlank() && subjectId.isNotBlank() && !isSaving,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_exam_button")
            ) {
                Text(if (initialExam == null) "Schedule Exam" else "Update Exam")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = examAtMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtc ->
                            examAtMillis = mergeDatePickingWithTime(pickedUtc, examAtMillis)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember(examAtMillis) { Calendar.getInstance().apply { timeInMillis = examAtMillis } }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE)
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Exam Start Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = examAtMillis
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                        }
                        examAtMillis = updated.timeInMillis
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCreateMenuSheet(
    hasSubjects: Boolean,
    onDismiss: () -> Unit,
    onCreateSubject: () -> Unit,
    onUploadMaterial: () -> Unit,
    onAddAssignment: () -> Unit,
    onScheduleExam: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quick Add to StudyDeck",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            QuickActionRow(
                icon = Icons.Rounded.CreateNewFolder,
                title = "Create Subject Folder",
                subtitle = "Add a new course with accent color & code",
                enabled = true,
                onClick = {
                    onDismiss()
                    onCreateSubject()
                }
            )
            QuickActionRow(
                icon = Icons.Rounded.UploadFile,
                title = "Upload PDF / Study Note",
                subtitle = if (hasSubjects) "Attach files or write notes inside a subject folder" else "Create a subject folder first",
                enabled = hasSubjects,
                onClick = {
                    onDismiss()
                    onUploadMaterial()
                }
            )
            QuickActionRow(
                icon = Icons.AutoMirrored.Rounded.Assignment,
                title = "Add Assignment Deadline",
                subtitle = if (hasSubjects) "Track due dates, priority & grade weight" else "Create a subject folder first",
                enabled = hasSubjects,
                onClick = {
                    onDismiss()
                    onAddAssignment()
                }
            )
            QuickActionRow(
                icon = Icons.Rounded.Event,
                title = "Schedule Exam",
                subtitle = if (hasSubjects) "Add midterm, final, or quiz to exam calendar" else "Create a subject folder first",
                enabled = hasSubjects,
                onClick = {
                    onDismiss()
                    onScheduleExam()
                }
            )
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (enabled) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    user: FirebaseUser,
    subjectCount: Int,
    studiedCount: Int,
    totalMaterials: Int,
    pendingTasks: Int,
    upcomingExams: Int,
    onDismiss: () -> Unit,
    onLoadSampleSemester: () -> Unit,
    onSignOut: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val initial = (user.displayName?.firstOrNull() ?: user.email?.firstOrNull() ?: 'S').uppercaseChar()
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initial.toString(),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName ?: "Student Account",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = user.email ?: "Signed in with Google",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Workspace Snapshot", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "$subjectCount folders • $studiedCount/$totalMaterials materials studied • $pendingTasks deadlines open • $upcomingExams upcoming exams",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (subjectCount == 0) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onLoadSampleSemester()
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Load Sample Semester")
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Sign out")
            }
        }
    }
}

private fun mergeDatePickingWithTime(pickedUtcMillis: Long, existingLocalMillis: Long): Long {
    val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = pickedUtcMillis
    }
    val localCal = Calendar.getInstance().apply {
        timeInMillis = existingLocalMillis
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
    }
    return localCal.timeInMillis
}
