package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AssignmentTask
import com.example.data.model.CourseMaterial
import com.example.data.model.ExamSchedule
import com.example.data.model.ExamType
import com.example.data.model.MaterialCategory
import com.example.data.model.SubjectColor
import com.example.data.model.SubjectFolder
import com.example.data.model.TaskPriority
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    fun observeSubjects(userId: String): Flow<List<SubjectFolder>> =
        observeSubcollection(userId, "subjects", SubjectFolder::class.java)

    fun observeMaterials(userId: String): Flow<List<CourseMaterial>> =
        observeSubcollection(userId, "materials", CourseMaterial::class.java)

    fun observeAssignments(userId: String): Flow<List<AssignmentTask>> =
        observeSubcollection(userId, "assignments", AssignmentTask::class.java)

    fun observeExams(userId: String): Flow<List<ExamSchedule>> =
        observeSubcollection(userId, "exams", ExamSchedule::class.java)

    private fun <T : Any> observeSubcollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val uid = requireUserId(userId)
        val path = "users/$uid/$subcollection"
        emitAll(
            userRoot(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSubject(
        userId: String,
        subjectId: String?,
        name: String,
        code: String,
        instructor: String,
        semester: String,
        colorKey: String,
        credits: Long
    ): Result<String> {
        val cleanName = name.trim()
        val cleanCode = code.trim().take(24)
        val cleanInstructor = instructor.trim().take(60)
        val cleanSemester = semester.trim().take(40)
        val validColor = SubjectColor.fromKey(colorKey).name
        val safeCredits = credits.coerceIn(0L, 20L)

        var path = "users/$userId/subjects"
        return try {
            val uid = requireUserId(userId)
            require(cleanName.isNotEmpty() && cleanName.length <= 80) {
                "Subject name must be between 1 and 80 characters."
            }
            val collection = userRoot(uid).collection("subjects")
            if (subjectId.isNullOrBlank()) {
                val docRef = collection.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "code" to cleanCode,
                        "instructor" to cleanInstructor,
                        "semester" to cleanSemester,
                        "colorKey" to validColor,
                        "credits" to safeCredits,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = collection.document(subjectId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "code" to cleanCode,
                        "instructor" to cleanInstructor,
                        "semester" to cleanSemester,
                        "colorKey" to validColor,
                        "credits" to safeCredits,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(subjectId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (subjectId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun deleteSubjectCascade(userId: String, subjectId: String): Result<Unit> {
        var path = "users/$userId/subjects/$subjectId"
        return try {
            val uid = requireUserId(userId)
            require(subjectId.isNotBlank()) { "Subject ID must not be blank." }
            val root = userRoot(uid)
            val materialDocs = root.collection("materials").whereEqualTo("subjectId", subjectId).get().await()
            val assignmentDocs = root.collection("assignments").whereEqualTo("subjectId", subjectId).get().await()
            val examDocs = root.collection("exams").whereEqualTo("subjectId", subjectId).get().await()

            val allRefs = buildList {
                addAll(materialDocs.documents.map { it.reference })
                addAll(assignmentDocs.documents.map { it.reference })
                addAll(examDocs.documents.map { it.reference })
                add(root.collection("subjects").document(subjectId))
            }
            allRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMaterial(
        userId: String,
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
        starred: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val validCategory = MaterialCategory.fromKey(category).name
        val cleanModule = moduleTag.trim().take(40)
        val cleanUrl = resourceUrl.trim().take(1000)
        val cleanAttName = attachmentName.trim().take(160)
        val cleanAttMime = attachmentMimeType.trim().take(100)
        val cleanAttSize = attachmentSizeLabel.trim().take(40)
        val cleanSummary = summary.trim().take(4000)

        var path = "users/$userId/materials"
        return try {
            val uid = requireUserId(userId)
            require(subjectId.isNotBlank()) { "Please select a subject folder." }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "Material title must be between 1 and 120 characters."
            }
            val collection = userRoot(uid).collection("materials")
            if (materialId.isNullOrBlank()) {
                val docRef = collection.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "subjectId" to subjectId,
                        "title" to cleanTitle,
                        "category" to validCategory,
                        "moduleTag" to cleanModule,
                        "resourceUrl" to cleanUrl,
                        "attachmentName" to cleanAttName,
                        "attachmentMimeType" to cleanAttMime,
                        "attachmentSizeLabel" to cleanAttSize,
                        "summary" to cleanSummary,
                        "studied" to studied,
                        "starred" to starred,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = collection.document(materialId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "subjectId" to subjectId,
                        "title" to cleanTitle,
                        "category" to validCategory,
                        "moduleTag" to cleanModule,
                        "resourceUrl" to cleanUrl,
                        "attachmentName" to cleanAttName,
                        "attachmentMimeType" to cleanAttMime,
                        "attachmentSizeLabel" to cleanAttSize,
                        "summary" to cleanSummary,
                        "studied" to studied,
                        "starred" to starred,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (materialId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun toggleMaterialStudied(userId: String, materialId: String, studied: Boolean): Result<Unit> {
        val path = "users/$userId/materials/$materialId"
        return try {
            val uid = requireUserId(userId)
            require(materialId.isNotBlank()) { "Material ID must not be blank." }
            userRoot(uid).collection("materials").document(materialId)
                .update(
                    mapOf(
                        "studied" to studied,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMaterialStarred(userId: String, materialId: String, starred: Boolean): Result<Unit> {
        val path = "users/$userId/materials/$materialId"
        return try {
            val uid = requireUserId(userId)
            require(materialId.isNotBlank()) { "Material ID must not be blank." }
            userRoot(uid).collection("materials").document(materialId)
                .update(
                    mapOf(
                        "starred" to starred,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMaterial(userId: String, materialId: String): Result<Unit> {
        val path = "users/$userId/materials/$materialId"
        return try {
            val uid = requireUserId(userId)
            require(materialId.isNotBlank()) { "Material ID must not be blank." }
            userRoot(uid).collection("materials").document(materialId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAssignment(
        userId: String,
        assignmentId: String?,
        subjectId: String,
        title: String,
        description: String,
        dueAtMillis: Long,
        priority: String,
        completed: Boolean,
        weightLabel: String
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim().take(1000)
        val validPriority = TaskPriority.fromKey(priority).name
        val cleanWeight = weightLabel.trim().take(30)

        var path = "users/$userId/assignments"
        return try {
            val uid = requireUserId(userId)
            require(subjectId.isNotBlank()) { "Please select a subject folder." }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "Assignment title must be between 1 and 120 characters."
            }
            require(dueAtMillis > 0L) { "Please select a valid due date." }

            val collection = userRoot(uid).collection("assignments")
            if (assignmentId.isNullOrBlank()) {
                val docRef = collection.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "subjectId" to subjectId,
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "dueAtMillis" to dueAtMillis,
                        "priority" to validPriority,
                        "completed" to completed,
                        "weightLabel" to cleanWeight,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = collection.document(assignmentId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "subjectId" to subjectId,
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "dueAtMillis" to dueAtMillis,
                        "priority" to validPriority,
                        "completed" to completed,
                        "weightLabel" to cleanWeight,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (assignmentId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun toggleAssignmentCompleted(userId: String, assignmentId: String, completed: Boolean): Result<Unit> {
        val path = "users/$userId/assignments/$assignmentId"
        return try {
            val uid = requireUserId(userId)
            require(assignmentId.isNotBlank()) { "Assignment ID must not be blank." }
            userRoot(uid).collection("assignments").document(assignmentId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAssignment(userId: String, assignmentId: String): Result<Unit> {
        val path = "users/$userId/assignments/$assignmentId"
        return try {
            val uid = requireUserId(userId)
            require(assignmentId.isNotBlank()) { "Assignment ID must not be blank." }
            userRoot(uid).collection("assignments").document(assignmentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveExam(
        userId: String,
        examId: String?,
        subjectId: String,
        title: String,
        examType: String,
        examAtMillis: Long,
        durationMinutes: Long,
        location: String,
        syllabusTopics: String,
        prepared: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val validType = ExamType.fromKey(examType).name
        val safeDuration = durationMinutes.coerceIn(5L, 600L)
        val cleanLocation = location.trim().take(100)
        val cleanSyllabus = syllabusTopics.trim().take(1500)

        var path = "users/$userId/exams"
        return try {
            val uid = requireUserId(userId)
            require(subjectId.isNotBlank()) { "Please select a subject folder." }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "Exam title must be between 1 and 120 characters."
            }
            require(examAtMillis > 0L) { "Please select a valid exam date and time." }

            val collection = userRoot(uid).collection("exams")
            if (examId.isNullOrBlank()) {
                val docRef = collection.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "subjectId" to subjectId,
                        "title" to cleanTitle,
                        "examType" to validType,
                        "examAtMillis" to examAtMillis,
                        "durationMinutes" to safeDuration,
                        "location" to cleanLocation,
                        "syllabusTopics" to cleanSyllabus,
                        "prepared" to prepared,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = collection.document(examId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "subjectId" to subjectId,
                        "title" to cleanTitle,
                        "examType" to validType,
                        "examAtMillis" to examAtMillis,
                        "durationMinutes" to safeDuration,
                        "location" to cleanLocation,
                        "syllabusTopics" to cleanSyllabus,
                        "prepared" to prepared,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (examId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun toggleExamPrepared(userId: String, examId: String, prepared: Boolean): Result<Unit> {
        val path = "users/$userId/exams/$examId"
        return try {
            val uid = requireUserId(userId)
            require(examId.isNotBlank()) { "Exam ID must not be blank." }
            userRoot(uid).collection("exams").document(examId)
                .update(
                    mapOf(
                        "prepared" to prepared,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExam(userId: String, examId: String): Result<Unit> {
        val path = "users/$userId/exams/$examId"
        return try {
            val uid = requireUserId(userId)
            require(examId.isNotBlank()) { "Exam ID must not be blank." }
            userRoot(uid).collection("exams").document(examId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Optional user-triggered starter workspace setup for first-time users who want
     * example folders, materials, deadlines, and exams to explore right away.
     */
    suspend fun loadSampleSemester(userId: String): Result<Unit> {
        val rootPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val root = userRoot(uid)
            val now = System.currentTimeMillis()
            val dayMs = TimeUnit.DAYS.toMillis(1)

            val csRef = root.collection("subjects").document()
            val bioRef = root.collection("subjects").document()
            val desRef = root.collection("subjects").document()

            // Commit parent subject folders first so exists() rule checks succeed for child docs.
            db.batch().apply {
                set(
                    csRef,
                    mapOf(
                        "userId" to uid,
                        "name" to "Algorithms & Systems",
                        "code" to "CS 301",
                        "instructor" to "Prof. Elena Vance",
                        "semester" to "Winter Term",
                        "colorKey" to SubjectColor.COBALT.name,
                        "credits" to 4L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    bioRef,
                    mapOf(
                        "userId" to uid,
                        "name" to "Molecular Biology",
                        "code" to "BIO 214",
                        "instructor" to "Dr. Marcus Chen",
                        "semester" to "Winter Term",
                        "colorKey" to SubjectColor.EMERALD.name,
                        "credits" to 3L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    desRef,
                    mapOf(
                        "userId" to uid,
                        "name" to "Interaction Design",
                        "code" to "DES 180",
                        "instructor" to "Prof. Aria Patel",
                        "semester" to "Winter Term",
                        "colorKey" to SubjectColor.TERRACOTTA.name,
                        "credits" to 3L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()

            db.batch().apply {
                // Materials
                set(
                    root.collection("materials").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to csRef.id,
                        "title" to "Dynamic Programming & Memoization Guide",
                        "category" to MaterialCategory.NOTES.name,
                        "moduleTag" to "Week 4",
                        "resourceUrl" to "",
                        "attachmentName" to "",
                        "attachmentMimeType" to "",
                        "attachmentSizeLabel" to "",
                        "summary" to "1. Identify overlapping subproblems\n2. Define recurrence relation\n3. Choose top-down memoization vs bottom-up tabulation\n4. Reconstruct optimal path with parent pointers.",
                        "studied" to true,
                        "starred" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    root.collection("materials").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to csRef.id,
                        "title" to "Shortest Paths & Dijkstra Proof Slides",
                        "category" to MaterialCategory.SLIDES.name,
                        "moduleTag" to "Week 5",
                        "resourceUrl" to "https://ocw.mit.edu",
                        "attachmentName" to "",
                        "attachmentMimeType" to "",
                        "attachmentSizeLabel" to "",
                        "summary" to "Relaxation invariant, binary heap priority queue O((V+E)logV), and Bellman-Ford for negative edges.",
                        "studied" to false,
                        "starred" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    root.collection("materials").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to bioRef.id,
                        "title" to "CRISPR-Cas9 Mechanism Summary",
                        "category" to MaterialCategory.NOTES.name,
                        "moduleTag" to "Module 3",
                        "resourceUrl" to "",
                        "attachmentName" to "",
                        "attachmentMimeType" to "",
                        "attachmentSizeLabel" to "",
                        "summary" to "Guide RNA targeting, PAM sequence recognition (5'-NGG-3'), double-strand break repair via NHEJ vs HDR.",
                        "studied" to true,
                        "starred" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    root.collection("materials").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to desRef.id,
                        "title" to "Material Expressive Motion Principles",
                        "category" to MaterialCategory.NOTES.name,
                        "moduleTag" to "Unit 2",
                        "resourceUrl" to "https://m3.material.io",
                        "attachmentName" to "",
                        "attachmentMimeType" to "",
                        "attachmentSizeLabel" to "",
                        "summary" to "Spring physics for tactile transitions, container morphing, and typography scale contrast.",
                        "studied" to false,
                        "starred" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // Assignments
                set(
                    root.collection("assignments").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to csRef.id,
                        "title" to "Problem Set 4: Graph Algorithms",
                        "description" to "Submit Kotlin/Python solutions and runtime analysis for parts A-C.",
                        "dueAtMillis" to now + dayMs * 2,
                        "priority" to TaskPriority.HIGH.name,
                        "completed" to false,
                        "weightLabel" to "15%",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    root.collection("assignments").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to bioRef.id,
                        "title" to "Lab Report: Gel Electrophoresis",
                        "description" to "Include annotated ladder image and error discussion.",
                        "dueAtMillis" to now + dayMs * 4,
                        "priority" to TaskPriority.MEDIUM.name,
                        "completed" to false,
                        "weightLabel" to "10%",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    root.collection("assignments").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to desRef.id,
                        "title" to "Prototype Critique Deck",
                        "description" to "Export interactive flow frames and accessibility audit notes.",
                        "dueAtMillis" to now + dayMs * 6,
                        "priority" to TaskPriority.LOW.name,
                        "completed" to true,
                        "weightLabel" to "12%",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // Exams
                set(
                    root.collection("exams").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to csRef.id,
                        "title" to "CS 301 Midterm Assessment",
                        "examType" to ExamType.MIDTERM.name,
                        "examAtMillis" to now + dayMs * 5,
                        "durationMinutes" to 120L,
                        "location" to "Turing Hall 101 • Seat B14",
                        "syllabusTopics" to "Recurrences, Greedy Proofs, Dynamic Programming, Shortest Paths",
                        "prepared" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    root.collection("exams").document(),
                    mapOf(
                        "userId" to uid,
                        "subjectId" to bioRef.id,
                        "title" to "Molecular Genetics Practical",
                        "examType" to ExamType.PRACTICAL.name,
                        "examAtMillis" to now + dayMs * 9,
                        "durationMinutes" to 90L,
                        "location" to "BioSciences Lab 3C",
                        "syllabusTopics" to "PCR Primer Design, CRISPR Targeting, Gel Interpretation",
                        "prepared" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, rootPath)
            Result.failure(e)
        }
    }
}
