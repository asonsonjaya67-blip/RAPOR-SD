package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.StudentGradeEntity
import com.example.data.repository.GradeCalculator
import com.example.ui.RaporViewModel
import com.example.ui.navigation.RaporRoutes
import com.example.ui.screens.CurriculumScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DescriptionsScreen
import com.example.ui.screens.ExtracurricularScreen
import com.example.ui.screens.GradesScreen
import com.example.ui.screens.RecapAndReportScreen
import com.example.ui.screens.SchoolIdentityScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.theme.RaporDigitalTheme

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RaporDigitalTheme {
                RaporDigitalApp()
            }
        }
    }
}

@Composable
fun RaporDigitalApp() {
    val context = LocalContext.current
    val viewModel: RaporViewModel = viewModel(factory = RaporViewModel.factory(context))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: RaporRoutes.ROUTE_DASHBOARD

    val primaryTabs = listOf(
        NavTabItem(
            route = RaporRoutes.ROUTE_DASHBOARD,
            label = "Beranda",
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home,
            testTag = "nav_dashboard"
        ),
        NavTabItem(
            route = RaporRoutes.ROUTE_STUDENTS,
            label = "Siswa",
            selectedIcon = Icons.Filled.Groups,
            unselectedIcon = Icons.Outlined.Groups,
            testTag = "nav_students"
        ),
        NavTabItem(
            route = RaporRoutes.ROUTE_GRADES,
            label = "Nilai",
            selectedIcon = Icons.Filled.EditNote,
            unselectedIcon = Icons.Outlined.EditNote,
            testTag = "nav_grades"
        ),
        NavTabItem(
            route = RaporRoutes.ROUTE_RECAP,
            label = "Rapor",
            selectedIcon = Icons.Filled.TableChart,
            unselectedIcon = Icons.Outlined.TableChart,
            testTag = "nav_recap"
        )
    )

    fun navigateToRoute(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToRoute(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    NavHost(
                        navController = navController,
                        startDestination = RaporRoutes.ROUTE_DASHBOARD,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(RaporRoutes.ROUTE_DASHBOARD) {
                            DashboardScreen(
                                state = uiState,
                                onSelectSchool = viewModel::selectSchool,
                                onSelectClass = viewModel::selectClassLevel,
                                onSelectSemester = viewModel::selectSemester,
                                onSelectAcademicYear = viewModel::selectAcademicYear,
                                onNavigate = { route -> navigateToRoute(route) }
                            )
                        }
                        composable(RaporRoutes.ROUTE_SCHOOL) {
                            SchoolIdentityScreen(
                                state = uiState,
                                onSelectSchool = viewModel::selectSchool,
                                onSaveSchool = viewModel::saveSchool,
                                onDeleteSchool = viewModel::deleteSchool,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(RaporRoutes.ROUTE_STUDENTS) {
                            StudentsScreen(
                                state = uiState,
                                onSaveStudent = viewModel::saveStudent,
                                onSaveStudentsBatch = viewModel::saveStudentsBatch,
                                onDeleteStudent = viewModel::deleteStudent,
                                onImportExcel = viewModel::importStudentsFromUri,
                                onExportExcel = viewModel::exportStudentsToUri,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(RaporRoutes.ROUTE_SUBJECTS) {
                            SubjectsScreen(
                                state = uiState,
                                onSaveSubject = viewModel::saveSubject,
                                onMoveSubject = viewModel::moveSubject,
                                onDeleteSubject = viewModel::deleteSubject,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(RaporRoutes.ROUTE_CURRICULUM) {
                            CurriculumScreen(
                                state = uiState,
                                onSaveObjective = viewModel::saveObjective,
                                onDeleteObjective = viewModel::deleteObjective,
                                onImportObjectivesFile = viewModel::importObjectivesFromUri,
                                onImportCpTextDocument = viewModel::importCpTextDocument,
                                onExportObjectivesFile = viewModel::exportObjectivesToUri,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(RaporRoutes.ROUTE_GRADES) {
                            GradesScreen(
                                state = uiState,
                                onSaveGrade = { studentId, subjectId, tpScores, salmScores, sasScore, existing, autoDesc ->
                                    viewModel.saveGrade(
                                        studentId = studentId,
                                        subjectId = subjectId,
                                        tpScores = tpScores,
                                        salmScores = salmScores,
                                        sasScore = sasScore,
                                        existingGrade = existing,
                                        autoGenerateDescription = autoDesc
                                    )
                                },
                                onSaveClassConfig = viewModel::saveClassConfig,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(RaporRoutes.ROUTE_DESCRIPTIONS) {
                            DescriptionsScreen(
                                state = uiState,
                                onGenerateSingle = { st, subj, grade ->
                                    viewModel.generateDescriptionForGrade(st, subj, grade)
                                },
                                onGenerateAllForSubject = viewModel::generateAllDescriptionsForSubject,
                                onSaveManualDescription = { st, subj, existing, manual ->
                                    val tp = GradeCalculator.parseScoreMap(existing?.tpScoresJson.orEmpty())
                                    val lm = GradeCalculator.parseScoreMap(existing?.salmScoresJson.orEmpty())
                                    viewModel.saveGrade(
                                        studentId = st.id,
                                        subjectId = subj.id,
                                        tpScores = tp,
                                        salmScores = lm,
                                        sasScore = existing?.sasScore,
                                        manualDescription = manual,
                                        existingGrade = existing,
                                        autoGenerateDescription = false
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(RaporRoutes.ROUTE_RECAP) {
                            RecapAndReportScreen(
                                state = uiState,
                                onExportRecapExcel = viewModel::exportRecapToUri,
                                onExportStudentPdf = viewModel::exportStudentPdfToUri,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(RaporRoutes.ROUTE_EXTRACURRICULAR) {
                            ExtracurricularScreen(
                                state = uiState,
                                onSaveExtracurricular = viewModel::saveExtracurricular,
                                onDeleteExtracurricular = viewModel::deleteExtracurricular,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
