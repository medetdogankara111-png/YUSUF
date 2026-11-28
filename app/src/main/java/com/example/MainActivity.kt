package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.CenterAlignedTopAppBar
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.WordEntity
import com.example.ui.components.AiAssistantSheet
import com.example.ui.components.BulkImportDialog
import com.example.ui.components.WordEditorDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StickyNotesScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.theme.WordNoteTheme
import com.example.ui.viewmodel.AiTab
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.WordNoteViewModel
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_STICKY_NOTES = "sticky_notes"
const val ROUTE_VOCABULARY = "vocabulary"
const val ROUTE_QUIZ = "quiz"
const val ROUTE_SETTINGS = "settings"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    NavDestination(ROUTE_DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavDestination(ROUTE_STICKY_NOTES, R.string.nav_sticky_notes, Icons.Filled.StickyNote2, Icons.Outlined.StickyNote2),
    NavDestination(ROUTE_VOCABULARY, R.string.nav_vocabulary, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    NavDestination(ROUTE_QUIZ, R.string.nav_quiz, Icons.Filled.Quiz, Icons.Outlined.Quiz),
    NavDestination(ROUTE_SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WordNoteViewModel = viewModel()
            val aiViewModel: AiViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            WordNoteTheme(themeMode = settings.themeMode) {
                WordNoteApp(
                    viewModel = viewModel,
                    aiViewModel = aiViewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordNoteApp(
    viewModel: WordNoteViewModel,
    aiViewModel: AiViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val allWords by viewModel.allWords.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val weeklyActivity by viewModel.weeklyActivity.collectAsStateWithLifecycle()

    val filteredVocab by viewModel.filteredVocabulary.collectAsStateWithLifecycle()
    val vocabSearch by viewModel.vocabSearch.collectAsStateWithLifecycle()
    val vocabStatus by viewModel.vocabStatusFilter.collectAsStateWithLifecycle()
    val vocabSort by viewModel.vocabSort.collectAsStateWithLifecycle()

    val filteredSticky by viewModel.filteredStickyNotes.collectAsStateWithLifecycle()
    val stickySearch by viewModel.stickySearch.collectAsStateWithLifecycle()
    val stickyCat by viewModel.stickyCategory.collectAsStateWithLifecycle()
    val categories by viewModel.availableCategories.collectAsStateWithLifecycle()
    val stickyMode by viewModel.stickyFilterMode.collectAsStateWithLifecycle()

    val quizState by viewModel.quizState.collectAsStateWithLifecycle()

    val isAiSheetOpen by aiViewModel.isSheetOpen.collectAsStateWithLifecycle()
    val activeAiTab by aiViewModel.activeTab.collectAsStateWithLifecycle()
    val chatMessages by aiViewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatLoading by aiViewModel.isChatLoading.collectAsStateWithLifecycle()
    val selectedWordForExplain by aiViewModel.selectedWordForExplain.collectAsStateWithLifecycle()
    val explainState by aiViewModel.explainState.collectAsStateWithLifecycle()
    val compareState by aiViewModel.compareState.collectAsStateWithLifecycle()
    val teacherState by aiViewModel.teacherState.collectAsStateWithLifecycle()
    val exerciseState by aiViewModel.exerciseState.collectAsStateWithLifecycle()
    val planState by aiViewModel.planState.collectAsStateWithLifecycle()

    var showWordEditor by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<WordEntity?>(null) }
    var showBulkImport by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "WORDNOTE",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { aiViewModel.openSheet(AiTab.CHAT) },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = stringResource(R.string.ai_fab_description)
                        )
                    },
                    text = { Text("WordNote AI") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("floating_ai_button")
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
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
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxSize()
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                stats = stats,
                                weeklyActivity = weeklyActivity,
                                recentWords = allWords,
                                dailyGoal = settings.dailyGoal,
                                onStartQuizClick = { navigateTo(ROUTE_QUIZ) },
                                onStickyNotesClick = { navigateTo(ROUTE_STICKY_NOTES) },
                                onAiTutorClick = { aiViewModel.openSheet(AiTab.TEACHER) },
                                onAddWordClick = {
                                    editingWord = null
                                    showWordEditor = true
                                },
                                onLoadStarterPack = { viewModel.loadStarterPack() }
                            )
                        }

                        composable(ROUTE_STICKY_NOTES) {
                            StickyNotesScreen(
                                words = filteredSticky,
                                searchQuery = stickySearch,
                                selectedCategory = stickyCat,
                                categories = categories,
                                filterMode = stickyMode,
                                onSearchChange = viewModel::setStickySearch,
                                onCategoryChange = viewModel::setStickyCategory,
                                onFilterModeChange = viewModel::setStickyFilterMode,
                                onShuffleClick = viewModel::shuffleStickyNotes,
                                onToggleLearned = viewModel::toggleLearned,
                                onToggleDifficult = viewModel::toggleDifficult,
                                onAskAi = { word -> aiViewModel.openWordExplorer(word) },
                                onAddWordClick = {
                                    editingWord = null
                                    showWordEditor = true
                                },
                                onLoadStarterPack = { viewModel.loadStarterPack() }
                            )
                        }

                        composable(ROUTE_VOCABULARY) {
                            VocabularyScreen(
                                words = filteredVocab,
                                totalWordCount = allWords.size,
                                searchQuery = vocabSearch,
                                statusFilter = vocabStatus,
                                sortOption = vocabSort,
                                onSearchChange = viewModel::setVocabSearch,
                                onStatusFilterChange = viewModel::setVocabStatusFilter,
                                onSortChange = viewModel::setVocabSort,
                                onAddClick = {
                                    editingWord = null
                                    showWordEditor = true
                                },
                                onBulkImportClick = { showBulkImport = true },
                                onEditWord = { w ->
                                    editingWord = w
                                    showWordEditor = true
                                },
                                onDeleteWord = viewModel::deleteWord,
                                onToggleLearned = viewModel::toggleLearned,
                                onToggleDifficult = viewModel::toggleDifficult,
                                onLoadStarterPack = viewModel::loadStarterPack,
                                onBuildExportJson = viewModel::buildExportJson,
                                onDirectDownloadJson = viewModel::downloadJsonToDevice,
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }

                        composable(ROUTE_QUIZ) {
                            QuizScreen(
                                quizState = quizState,
                                totalWordCount = allWords.size,
                                settings = settings,
                                onStartQuiz = viewModel::startQuiz,
                                onSelectOption = viewModel::selectQuizOption,
                                onNextQuestion = viewModel::nextQuizQuestion,
                                onExitQuiz = viewModel::exitQuiz,
                                onGoToVocabulary = { navigateTo(ROUTE_VOCABULARY) },
                                onClearError = viewModel::clearQuizError
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                totalWords = allWords.size,
                                onThemeChange = viewModel::setThemeMode,
                                onDailyGoalChange = viewModel::setDailyGoal,
                                onDefaultQuizDirectionChange = viewModel::setDefaultQuizDirection,
                                onDefaultQuizCountChange = viewModel::setDefaultQuizCount,
                                onBuildExportJson = viewModel::buildExportJson,
                                onBuildExportCsv = viewModel::buildExportCsv,
                                onDirectDownloadJson = viewModel::downloadJsonToDevice,
                                onImportJson = viewModel::importJson,
                                onImportCsv = viewModel::importCsv,
                                onResetStats = viewModel::resetLearningStatistics,
                                onDeleteAllWords = viewModel::deleteAllVocabulary,
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWordEditor) {
        WordEditorDialog(
            initialWord = editingWord,
            onDismiss = { showWordEditor = false },
            onSave = { eng, tr, ex, cat, colorIdx, learned, difficult ->
                val target = editingWord
                if (target == null) {
                    viewModel.addWord(eng, tr, ex, cat, colorIdx, learned, difficult) { res ->
                        if (res.isSuccess) showWordEditor = false
                    }
                } else {
                    viewModel.updateWord(
                        target.copy(
                            english = eng,
                            turkish = tr,
                            exampleSentence = ex,
                            category = cat,
                            noteColorIndex = colorIdx,
                            status = if (learned) com.example.data.local.LearningStatus.LEARNED else if (target.reviewCount > 0) com.example.data.local.LearningStatus.REVIEWING else com.example.data.local.LearningStatus.NEW,
                            difficultyLevel = if (difficult) com.example.data.local.DifficultyLevel.HARD else com.example.data.local.DifficultyLevel.MEDIUM
                        )
                    ) { res ->
                        if (res.isSuccess) showWordEditor = false
                    }
                }
            }
        )
    }

    if (showBulkImport) {
        BulkImportDialog(
            onPreviewParse = viewModel::previewBulkImport,
            onConfirmImport = { items ->
                viewModel.commitBulkImport(items) {
                    showBulkImport = false
                }
            },
            onDismiss = { showBulkImport = false }
        )
    }

    if (isAiSheetOpen) {
        AiAssistantSheet(
            aiViewModel = aiViewModel,
            activeTab = activeAiTab,
            chatMessages = chatMessages,
            isChatLoading = isChatLoading,
            selectedWordForExplain = selectedWordForExplain,
            explainState = explainState,
            compareState = compareState,
            teacherState = teacherState,
            exerciseState = exerciseState,
            planState = planState,
            words = allWords,
            stats = stats,
            dailyGoal = settings.dailyGoal,
            onSaveExampleToWord = viewModel::saveAiExampleToWord,
            onCopiedNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismiss = { aiViewModel.closeSheet() }
        )
    }
}
