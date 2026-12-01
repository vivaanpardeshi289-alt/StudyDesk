package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.model.AssignmentTask
import com.example.data.model.CourseMaterial
import com.example.data.model.ExamSchedule
import com.example.data.model.SubjectFolder
import com.example.data.model.UiState
import com.example.data.repository.StudyRepository
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.sheets.AssignmentEditorSheet
import com.example.ui.sheets.ExamEditorSheet
import com.example.ui.sheets.MaterialEditorSheet
import com.example.ui.sheets.ProfileSheet
import com.example.ui.sheets.QuickCreateMenuSheet
import com.example.ui.sheets.SubjectFolderEditorSheet
import com.example.ui.viewmodel.StudyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collectLatest
import java.util.Calendar

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_COURSES = "courses"
const val ROUTE_TASKS = "tasks"
const val ROUTE_EXAMS = "exams"
const val ROUTE_SUBJECT_DETAIL = "subject/{subjectId}"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    NavDestination(ROUTE_DASHBOARD, R.string.nav_dashboard, Icons.Rounded.SpaceDashboard, Icons.Outlined.SpaceDashboard),
    NavDestination(ROUTE_COURSES, R.string.nav_courses, Icons.Rounded.Folder, Icons.Outlined.Folder),
    NavDestination(ROUTE_TASKS, R.string.nav_tasks, Icons.AutoMirrored.Rounded.Assignment, Icons.AutoMirrored.Outlined.Assignment),
    NavDestination(ROUTE_EXAMS, R.string.nav_exams, Icons.Rounded.Event, Icons.Outlined.Event)
)

@Composable
fun StudyDeckApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedStudyDeck(user = user)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedStudyDeck(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudyViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudyViewModel(StudyRepository(db), user.uid)
            }
        }
    )

    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()
    val materialsState by viewModel.materialsState.collectAsStateWithLifecycle()
    val assignmentsState by viewModel.assignmentsState.collectAsStateWithLifecycle()
    val examsState by viewModel.examsState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD
    val isTopLevel = currentRoute in TopDestinations.map { it.route }

    // Sheet states
    var showQuickCreateSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectFolder?>(null) }
    var showSubjectSheet by remember { mutableStateOf(false) }

    var showMaterialSheet by remember { mutableStateOf(false) }
    var editingMaterial by remember { mutableStateOf<CourseMaterial?>(null) }
    var preselectedSubjectId by remember { mutableStateOf<String?>(null) }

    var showAssignmentSheet by remember { mutableStateOf(false) }
    var editingAssignment by remember { mutableStateOf<AssignmentTask?>(null) }

    var showExamSheet by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamSchedule?>(null) }
    var preselectedExamDateMillis by remember { mutableStateOf<Long?>(null) }

    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val materials = (materialsState as? UiState.Success)?.data.orEmpty()
    val assignments = (assignmentsState as? UiState.Success)?.data.orEmpty()
    val exams = (examsState as? UiState.Success)?.data.orEmpty()

    val isLoading = subjectsState is UiState.Loading ||
        materialsState is UiState.Loading ||
        assignmentsState is UiState.Loading ||
        examsState is UiState.Loading

    val firstError = listOf(subjectsState, materialsState, assignmentsState, examsState)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (isTopLevel) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "S",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                        },
                        actions = {
                            val initial = (user.displayName?.firstOrNull()
                                ?: user.email?.firstOrNull()
                                ?: 'S').uppercaseChar()
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { showProfileSheet = true }
                                    .testTag("profile_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Text(
                                        text = initial.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useRail && isTopLevel) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (isTopLevel) {
                    ExtendedFloatingActionButton(
                        onClick = { showQuickCreateSheet = true },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Add") },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("main_add_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && isTopLevel) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .navigationBarsPadding()
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        when {
                            isLoading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                            firstError != null -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Unable to load study workspace",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = firstError.message,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                NavHost(
                                    navController = navController,
                                    startDestination = ROUTE_DASHBOARD
                                ) {
                                    composable(ROUTE_DASHBOARD) {
                                        DashboardScreen(
                                            subjects = subjects,
                                            materials = materials,
                                            assignments = assignments,
                                            exams = exams,
                                            onToggleAssignment = viewModel::toggleAssignmentCompleted,
                                            onOpenSubjectFolder = { subId ->
                                                navController.navigate("subject/$subId")
                                            },
                                            onOpenTasksTab = { navigateTop(ROUTE_TASKS) },
                                            onOpenCoursesTab = { navigateTop(ROUTE_COURSES) },
                                            onOpenExamsTab = { navigateTop(ROUTE_EXAMS) },
                                            onCreateSubjectClick = {
                                                editingSubject = null
                                                showSubjectSheet = true
                                            },
                                            onCreateAssignmentClick = {
                                                if (subjects.isEmpty()) {
                                                    editingSubject = null
                                                    showSubjectSheet = true
                                                } else {
                                                    editingAssignment = null
                                                    preselectedSubjectId = null
                                                    showAssignmentSheet = true
                                                }
                                            },
                                            onScheduleExamOnDate = { year, month, day ->
                                                val cal = Calendar.getInstance().apply {
                                                    set(year, month, day, 9, 0, 0)
                                                }
                                                preselectedExamDateMillis = cal.timeInMillis
                                                editingExam = null
                                                preselectedSubjectId = null
                                                showExamSheet = true
                                            },
                                            onEditExamClick = { exam ->
                                                editingExam = exam
                                                preselectedExamDateMillis = null
                                                showExamSheet = true
                                            },
                                            onLoadSampleSemester = viewModel::loadSampleSemester
                                        )
                                    }

                                    composable(ROUTE_COURSES) {
                                        CoursesScreen(
                                            subjects = subjects,
                                            materials = materials,
                                            assignments = assignments,
                                            exams = exams,
                                            onOpenSubjectFolder = { subId ->
                                                navController.navigate("subject/$subId")
                                            },
                                            onCreateSubjectClick = {
                                                editingSubject = null
                                                showSubjectSheet = true
                                            },
                                            onEditSubjectClick = { subject ->
                                                editingSubject = subject
                                                showSubjectSheet = true
                                            },
                                            onLoadSampleSemester = viewModel::loadSampleSemester
                                        )
                                    }

                                    composable(ROUTE_TASKS) {
                                        TasksScreen(
                                            subjects = subjects,
                                            assignments = assignments,
                                            onToggleAssignment = viewModel::toggleAssignmentCompleted,
                                            onCreateAssignmentClick = {
                                                editingAssignment = null
                                                preselectedSubjectId = null
                                                showAssignmentSheet = true
                                            },
                                            onEditAssignmentClick = { task ->
                                                editingAssignment = task
                                                showAssignmentSheet = true
                                            },
                                            onDeleteAssignment = viewModel::deleteAssignment,
                                            onCreateSubjectClick = {
                                                editingSubject = null
                                                showSubjectSheet = true
                                            }
                                        )
                                    }

                                    composable(ROUTE_EXAMS) {
                                        ExamsScreen(
                                            subjects = subjects,
                                            exams = exams,
                                            onToggleExamPrepared = viewModel::toggleExamPrepared,
                                            onCreateExamClick = {
                                                editingExam = null
                                                preselectedExamDateMillis = null
                                                preselectedSubjectId = null
                                                showExamSheet = true
                                            },
                                            onScheduleExamOnDate = { year, month, day ->
                                                val cal = Calendar.getInstance().apply {
                                                    set(year, month, day, 9, 0, 0)
                                                }
                                                preselectedExamDateMillis = cal.timeInMillis
                                                editingExam = null
                                                preselectedSubjectId = null
                                                showExamSheet = true
                                            },
                                            onEditExamClick = { exam ->
                                                editingExam = exam
                                                preselectedExamDateMillis = null
                                                showExamSheet = true
                                            },
                                            onDeleteExam = viewModel::deleteExam,
                                            onCreateSubjectClick = {
                                                editingSubject = null
                                                showSubjectSheet = true
                                            }
                                        )
                                    }

                                    composable(
                                        route = ROUTE_SUBJECT_DETAIL,
                                        arguments = listOf(navArgument("subjectId") { type = NavType.StringType })
                                    ) { entry ->
                                        val subjectId = entry.arguments?.getString("subjectId").orEmpty()
                                        val subject = subjects.firstOrNull { it.id == subjectId }
                                        if (subject == null) {
                                            LaunchedEffect(Unit) {
                                                navController.popBackStack()
                                            }
                                        } else {
                                            SubjectDetailScreen(
                                                subject = subject,
                                                materials = materials,
                                                assignments = assignments,
                                                exams = exams,
                                                onBack = { navController.popBackStack() },
                                                onEditSubject = {
                                                    editingSubject = subject
                                                    showSubjectSheet = true
                                                },
                                                onDeleteSubject = {
                                                    viewModel.deleteSubjectCascade(subject.id) {
                                                        navController.popBackStack()
                                                    }
                                                },
                                                onAddMaterial = {
                                                    editingMaterial = null
                                                    preselectedSubjectId = subject.id
                                                    showMaterialSheet = true
                                                },
                                                onEditMaterial = { mat ->
                                                    editingMaterial = mat
                                                    preselectedSubjectId = subject.id
                                                    showMaterialSheet = true
                                                },
                                                onDeleteMaterial = viewModel::deleteMaterial,
                                                onToggleMaterialStudied = viewModel::toggleMaterialStudied,
                                                onToggleMaterialStarred = viewModel::toggleMaterialStarred,
                                                onAddAssignment = {
                                                    editingAssignment = null
                                                    preselectedSubjectId = subject.id
                                                    showAssignmentSheet = true
                                                },
                                                onEditAssignment = { task ->
                                                    editingAssignment = task
                                                    showAssignmentSheet = true
                                                },
                                                onToggleAssignment = viewModel::toggleAssignmentCompleted,
                                                onDeleteAssignment = viewModel::deleteAssignment,
                                                onAddExam = {
                                                    editingExam = null
                                                    preselectedExamDateMillis = null
                                                    preselectedSubjectId = subject.id
                                                    showExamSheet = true
                                                },
                                                onEditExam = { exam ->
                                                    editingExam = exam
                                                    preselectedExamDateMillis = null
                                                    showExamSheet = true
                                                },
                                                onToggleExamPrepared = viewModel::toggleExamPrepared,
                                                onDeleteExam = viewModel::deleteExam,
                                                onNotifyMessage = viewModel::notifyMessage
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
    }

    if (showQuickCreateSheet) {
        QuickCreateMenuSheet(
            hasSubjects = subjects.isNotEmpty(),
            onDismiss = { showQuickCreateSheet = false },
            onCreateSubject = {
                editingSubject = null
                showSubjectSheet = true
            },
            onUploadMaterial = {
                editingMaterial = null
                preselectedSubjectId = null
                showMaterialSheet = true
            },
            onAddAssignment = {
                editingAssignment = null
                preselectedSubjectId = null
                showAssignmentSheet = true
            },
            onScheduleExam = {
                editingExam = null
                preselectedExamDateMillis = null
                preselectedSubjectId = null
                showExamSheet = true
            }
        )
    }

    if (showSubjectSheet) {
        SubjectFolderEditorSheet(
            initialSubject = editingSubject,
            isSaving = isMutating,
            onDismiss = { showSubjectSheet = false },
            onSave = { name, code, instructor, semester, colorKey, credits ->
                viewModel.saveSubject(
                    subjectId = editingSubject?.id,
                    name = name,
                    code = code,
                    instructor = instructor,
                    semester = semester,
                    colorKey = colorKey,
                    credits = credits,
                    onSaved = { showSubjectSheet = false }
                )
            }
        )
    }

    if (showMaterialSheet) {
        MaterialEditorSheet(
            subjects = subjects,
            initialSubjectId = preselectedSubjectId,
            initialMaterial = editingMaterial,
            isSaving = isMutating,
            onDismiss = { showMaterialSheet = false },
            onSave = { subjectId, title, category, moduleTag, resourceUrl, attName, attMime, attSize, summary, studied, starred ->
                viewModel.saveMaterial(
                    materialId = editingMaterial?.id,
                    subjectId = subjectId,
                    title = title,
                    category = category,
                    moduleTag = moduleTag,
                    resourceUrl = resourceUrl,
                    attachmentName = attName,
                    attachmentMimeType = attMime,
                    attachmentSizeLabel = attSize,
                    summary = summary,
                    studied = studied,
                    starred = starred,
                    onSaved = { showMaterialSheet = false }
                )
            }
        )
    }

    if (showAssignmentSheet) {
        AssignmentEditorSheet(
            subjects = subjects,
            initialSubjectId = preselectedSubjectId,
            initialAssignment = editingAssignment,
            isSaving = isMutating,
            onDismiss = { showAssignmentSheet = false },
            onSave = { subjectId, title, description, dueAtMillis, priority, completed, weightLabel ->
                viewModel.saveAssignment(
                    assignmentId = editingAssignment?.id,
                    subjectId = subjectId,
                    title = title,
                    description = description,
                    dueAtMillis = dueAtMillis,
                    priority = priority,
                    completed = completed,
                    weightLabel = weightLabel,
                    onSaved = { showAssignmentSheet = false }
                )
            }
        )
    }

    if (showExamSheet) {
        ExamEditorSheet(
            subjects = subjects,
            initialSubjectId = preselectedSubjectId,
            initialExamDateMillis = preselectedExamDateMillis,
            initialExam = editingExam,
            isSaving = isMutating,
            onDismiss = { showExamSheet = false },
            onSave = { subjectId, title, examType, examAtMillis, durationMinutes, location, syllabusTopics, prepared ->
                viewModel.saveExam(
                    examId = editingExam?.id,
                    subjectId = subjectId,
                    title = title,
                    examType = examType,
                    examAtMillis = examAtMillis,
                    durationMinutes = durationMinutes,
                    location = location,
                    syllabusTopics = syllabusTopics,
                    prepared = prepared,
                    onSaved = { showExamSheet = false }
                )
            }
        )
    }

    if (showProfileSheet) {
        val now = System.currentTimeMillis()
        ProfileSheet(
            user = user,
            subjectCount = subjects.size,
            studiedCount = materials.count { it.studied },
            totalMaterials = materials.size,
            pendingTasks = assignments.count { !it.completed },
            upcomingExams = exams.count { it.examAtMillis >= now - 3_600_000L },
            onDismiss = { showProfileSheet = false },
            onLoadSampleSemester = viewModel::loadSampleSemester,
            onSignOut = {
                signOutUser(credentialManager = credentialManager, scope = scope)
            }
        )
    }
}
