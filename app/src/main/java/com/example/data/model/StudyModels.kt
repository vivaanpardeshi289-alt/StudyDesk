package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SubjectColor(
    val label: String,
    val accent: Color,
    val softContainer: Color,
    val onSoftContainer: Color,
    val darkContainer: Color,
    val onDarkContainer: Color
) {
    COBALT(
        label = "Cobalt",
        accent = Color(0xFF2847C8),
        softContainer = Color(0xFFDDE3FF),
        onSoftContainer = Color(0xFF0A1B66),
        darkContainer = Color(0xFF1D3185),
        onDarkContainer = Color(0xFFDDE3FF)
    ),
    TERRACOTTA(
        label = "Terracotta",
        accent = Color(0xFFD14B28),
        softContainer = Color(0xFFFFDBD1),
        onSoftContainer = Color(0xFF471204),
        darkContainer = Color(0xFF7D2710),
        onDarkContainer = Color(0xFFFFDBD1)
    ),
    EMERALD(
        label = "Emerald",
        accent = Color(0xFF147D64),
        softContainer = Color(0xFFC3F2E2),
        onSoftContainer = Color(0xFF04382B),
        darkContainer = Color(0xFF0B4F3F),
        onDarkContainer = Color(0xFFC3F2E2)
    ),
    PLUM(
        label = "Plum",
        accent = Color(0xFF7C3AED),
        softContainer = Color(0xFFEDE2FF),
        onSoftContainer = Color(0xFF2D0B66),
        darkContainer = Color(0xFF49228C),
        onDarkContainer = Color(0xFFEDE2FF)
    ),
    OCHRE(
        label = "Ochre",
        accent = Color(0xFFC6760A),
        softContainer = Color(0xFFFFE8C2),
        onSoftContainer = Color(0xFF452400),
        darkContainer = Color(0xFF6B4105),
        onDarkContainer = Color(0xFFFFE8C2)
    ),
    TEAL(
        label = "Teal",
        accent = Color(0xFF0284A8),
        softContainer = Color(0xFFCBEFFF),
        onSoftContainer = Color(0xFF003244),
        darkContainer = Color(0xFF054B63),
        onDarkContainer = Color(0xFFCBEFFF)
    ),
    CRIMSON(
        label = "Crimson",
        accent = Color(0xFFC42B5E),
        softContainer = Color(0xFFFFD9E3),
        onSoftContainer = Color(0xFF4A0620),
        darkContainer = Color(0xFF751438),
        onDarkContainer = Color(0xFFFFD9E3)
    ),
    SLATE(
        label = "Slate",
        accent = Color(0xFF475569),
        softContainer = Color(0xFFE2E8F0),
        onSoftContainer = Color(0xFF1E293B),
        darkContainer = Color(0xFF334155),
        onDarkContainer = Color(0xFFE2E8F0)
    );

    companion object {
        fun fromKey(raw: String): SubjectColor =
            entries.firstOrNull { it.name == raw } ?: COBALT
    }
}

enum class MaterialCategory(val label: String) {
    NOTES("Notes"),
    PDF("PDF"),
    SLIDES("Slides"),
    TEXTBOOK("Textbook"),
    LINK("Web Link"),
    PAPER("Past Paper"),
    VIDEO("Video");

    companion object {
        fun fromKey(raw: String): MaterialCategory =
            entries.firstOrNull { it.name == raw } ?: NOTES
    }
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromKey(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class ExamType(val label: String) {
    MIDTERM("Midterm"),
    FINAL("Final"),
    QUIZ("Quiz"),
    PRACTICAL("Practical"),
    ORAL("Oral");

    companion object {
        fun fromKey(raw: String): ExamType =
            entries.firstOrNull { it.name == raw } ?: MIDTERM
    }
}

@Keep
@IgnoreExtraProperties
data class SubjectFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val code: String = "",
    val instructor: String = "",
    val semester: String = "",
    val colorKey: String = SubjectColor.COBALT.name,
    val credits: Long = 3L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseMaterial(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val category: String = MaterialCategory.NOTES.name,
    val moduleTag: String = "",
    val resourceUrl: String = "",
    val attachmentName: String = "",
    val attachmentMimeType: String = "",
    val attachmentSizeLabel: String = "",
    val summary: String = "",
    val studied: Boolean = false,
    val starred: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssignmentTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val description: String = "",
    val dueAtMillis: Long = System.currentTimeMillis(),
    val priority: String = TaskPriority.MEDIUM.name,
    val completed: Boolean = false,
    val weightLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamSchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val examType: String = ExamType.MIDTERM.name,
    val examAtMillis: Long = System.currentTimeMillis(),
    val durationMinutes: Long = 90L,
    val location: String = "",
    val syllabusTopics: String = "",
    val prepared: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
