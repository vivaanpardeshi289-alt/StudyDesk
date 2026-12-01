package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AssignmentTask
import com.example.data.model.CourseMaterial
import com.example.data.model.ExamSchedule
import com.example.data.model.SubjectFolder
import com.example.data.model.UiState
import com.example.data.repository.StudyRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudyViewModel(
    private val repository: StudyRepository,
    private val currentUserId: String
) : ViewModel() {

    val subjectsState: StateFlow<UiState<List<SubjectFolder>>> =
        repository.observeSubjects(currentUserId)
            .map { list -> list.sortedBy { it.name.lowercase() } }
            .asUiState("subjects")

    val materialsState: StateFlow<UiState<List<CourseMaterial>>> =
        repository.observeMaterials(currentUserId)
            .map { list -> list.sortedByDescending { it.starred } }
            .asUiState("materials")

    val assignmentsState: StateFlow<UiState<List<AssignmentTask>>> =
        repository.observeAssignments(currentUserId)
            .map { list -> list.sortedWith(compareBy<AssignmentTask> { it.completed }.thenBy { it.dueAtMillis }) }
            .asUiState("assignments")

    val examsState: StateFlow<UiState<List<ExamSchedule>>> =
        repository.observeExams(currentUserId)
            .map { list -> list.sortedBy { it.examAtMillis } }
            .asUiState("exams")

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private fun <T> Flow<List<T>>.asUiState(tagLabel: String): StateFlow<UiState<List<T>>> =
        map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tagLabel"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun saveSubject(
        subjectId: String?,
        name: String,
        code: String,
        instructor: String,
        semester: String,
        colorKey: String,
        credits: Long,
        onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveSubject(
                userId = currentUserId,
                subjectId = subjectId,
                name = name,
                code = code,
                instructor = instructor,
                semester = semester,
                colorKey = colorKey,
                credits = credits
            )
            _isMutating.value = false
            result.onSuccess { id ->
                _snackbarEvents.tryEmit(if (subjectId == null) "Subject folder created" else "Subject folder updated")
                onSaved(id)
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save subject folder")
            }
        }
    }

    fun deleteSubjectCascade(subjectId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteSubjectCascade(currentUserId, subjectId)
            _isMutating.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Subject folder deleted")
                onDeleted()
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not delete subject folder")
            }
        }
    }

    fun saveMaterial(
        materialId: String?,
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
        starred: Boolean,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveMaterial(
                userId = currentUserId,
                materialId = materialId,
                subjectId = subjectId,
                title = title,
                category = category,
                moduleTag = moduleTag,
                resourceUrl = resourceUrl,
                attachmentName = attachmentName,
                attachmentMimeType = attachmentMimeType,
                attachmentSizeLabel = attachmentSizeLabel,
                summary = summary,
                studied = studied,
                starred = starred
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (materialId == null) "Material added to folder" else "Material updated")
                onSaved()
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save material")
            }
        }
    }

    fun toggleMaterialStudied(materialId: String, studied: Boolean) {
        viewModelScope.launch {
            repository.toggleMaterialStudied(currentUserId, materialId, studied)
                .onFailure { e ->
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not update studied status")
                }
        }
    }

    fun toggleMaterialStarred(materialId: String, starred: Boolean) {
        viewModelScope.launch {
            repository.toggleMaterialStarred(currentUserId, materialId, starred)
                .onFailure { e ->
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not update star status")
                }
        }
    }

    fun deleteMaterial(materialId: String) {
        viewModelScope.launch {
            repository.deleteMaterial(currentUserId, materialId)
                .onSuccess { _snackbarEvents.tryEmit("Material removed") }
                .onFailure { e ->
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not delete material")
                }
        }
    }

    fun saveAssignment(
        assignmentId: String?,
        subjectId: String,
        title: String,
        description: String,
        dueAtMillis: Long,
        priority: String,
        completed: Boolean,
        weightLabel: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveAssignment(
                userId = currentUserId,
                assignmentId = assignmentId,
                subjectId = subjectId,
                title = title,
                description = description,
                dueAtMillis = dueAtMillis,
                priority = priority,
                completed = completed,
                weightLabel = weightLabel
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (assignmentId == null) "Deadline added" else "Deadline updated")
                onSaved()
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save assignment")
            }
        }
    }

    fun toggleAssignmentCompleted(assignmentId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleAssignmentCompleted(currentUserId, assignmentId, completed)
                .onFailure { e ->
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not update deadline status")
                }
        }
    }

    fun deleteAssignment(assignmentId: String) {
        viewModelScope.launch {
            repository.deleteAssignment(currentUserId, assignmentId)
                .onSuccess { _snackbarEvents.tryEmit("Deadline deleted") }
                .onFailure { e ->
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not delete deadline")
                }
        }
    }

    fun saveExam(
        examId: String?,
        subjectId: String,
        title: String,
        examType: String,
        examAtMillis: Long,
        durationMinutes: Long,
        location: String,
        syllabusTopics: String,
        prepared: Boolean,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveExam(
                userId = currentUserId,
                examId = examId,
                subjectId = subjectId,
                title = title,
                examType = examType,
                examAtMillis = examAtMillis,
                durationMinutes = durationMinutes,
                location = location,
                syllabusTopics = syllabusTopics,
                prepared = prepared
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (examId == null) "Exam scheduled" else "Exam updated")
                onSaved()
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not save exam")
            }
        }
    }

    fun toggleExamPrepared(examId: String, prepared: Boolean) {
        viewModelScope.launch {
            repository.toggleExamPrepared(currentUserId, examId, prepared)
                .onFailure { e ->
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not update exam status")
                }
        }
    }

    fun deleteExam(examId: String) {
        viewModelScope.launch {
            repository.deleteExam(currentUserId, examId)
                .onSuccess { _snackbarEvents.tryEmit("Exam deleted") }
                .onFailure { e ->
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not delete exam")
                }
        }
    }

    fun loadSampleSemester() {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.loadSampleSemester(currentUserId)
            _isMutating.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Sample semester loaded!")
            }.onFailure { e ->
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Could not load sample semester")
            }
        }
    }

    fun notifyMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private companion object {
        const val TAG = "StudyViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
