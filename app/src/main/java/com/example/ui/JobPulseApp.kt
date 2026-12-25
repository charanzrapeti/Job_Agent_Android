package com.example.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.JobPulseRepository
import com.example.data.UiState
import com.example.ui.auth.SignInScreen
import com.example.ui.components.AppDrawerContent
import com.example.ui.components.DrawerDestination
import com.example.ui.screens.JobDetailsScreen
import com.example.ui.screens.JobsScreen
import com.example.ui.screens.MyDocumentsScreen
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.JobPulseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_JOBS = "jobs"
private const val ROUTE_DOCUMENTS = "documents"
private const val ROUTE_JOB_DETAILS = "job_details/{jobId}"

@Composable
fun JobPulseApp() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        SignInScreen(onAuthSuccess = { /* AuthStateListener drives transition directly to Jobs */ })
    } else {
        key(user.uid) {
            AuthenticatedPortal(
                uid = user.uid,
                displayName = user.displayName,
                email = user.email,
            )
        }
    }
}

@Composable
private fun AuthenticatedPortal(
    uid: String,
    displayName: String?,
    email: String?,
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: JobPulseViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                JobPulseViewModel(
                    repository = JobPulseRepository(db),
                    currentUserId = uid,
                    displayName = displayName,
                )
            }
        },
    )

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val jobsState by viewModel.jobsState.collectAsStateWithLifecycle()
    val masterDocsState by viewModel.masterDocumentsState.collectAsStateWithLifecycle()
    val selectedQueueFilter by viewModel.selectedQueueFilter.collectAsStateWithLifecycle()
    val newUpdateBanner by viewModel.newUpdateBanner.collectAsStateWithLifecycle()
    val saveStatus by viewModel.humanInputSaveStatus.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg,
            duration = SnackbarDuration.Short,
        )
        viewModel.clearToastMessage()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val currentDrawerDestination = if (currentRoute == ROUTE_DOCUMENTS) {
        DrawerDestination.MY_DOCUMENTS
    } else {
        DrawerDestination.JOBS
    }
    val gesturesEnabled = currentRoute == ROUTE_JOBS || currentRoute == ROUTE_DOCUMENTS

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = {
            AppDrawerContent(
                currentDestination = currentDrawerDestination,
                userEmail = email,
                userProfile = userProfile,
                onSelectDestination = { destination ->
                    scope.launch { drawerState.close() }
                    if (currentRoute != destination.route) {
                        navController.navigate(destination.route) {
                            popUpTo(ROUTE_JOBS) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                onSignOutClick = {
                    scope.launch {
                        drawerState.close()
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_JOBS,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(ROUTE_JOBS) {
                    JobsScreen(
                        jobsState = jobsState,
                        selectedQueueFilter = selectedQueueFilter,
                        newUpdateBanner = newUpdateBanner,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onSelectQueueFilter = viewModel::selectQueueFilter,
                        onViewDetails = { jobId ->
                            navController.navigate("job_details/${Uri.encode(jobId)}")
                        },
                        onRejectJob = { jobId -> viewModel.rejectJob(jobId) },
                        onMarkUpdateRead = viewModel::markUpdateRead,
                        onMarkAllUpdatesRead = viewModel::markAllUpdatesRead,
                        onDismissUpdateBanner = viewModel::dismissUpdateBanner,
                    )
                }

                composable(ROUTE_DOCUMENTS) {
                    MyDocumentsScreen(
                        docsState = masterDocsState,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onCreateDocument = viewModel::createMasterDocument,
                        onUpdateDocument = viewModel::updateMasterDocument,
                        onDeleteDocument = viewModel::deleteMasterDocument,
                    )
                }

                composable(
                    route = ROUTE_JOB_DETAILS,
                    arguments = listOf(navArgument("jobId") { type = NavType.StringType }),
                ) { entry ->
                    val jobId = entry.arguments?.getString("jobId").orEmpty()
                    val allJobs = (jobsState as? UiState.Success)?.data.orEmpty()
                    val job = allJobs.firstOrNull { it.id == jobId }
                    JobDetailsScreen(
                        job = job,
                        saveStatus = saveStatus,
                        onBack = { navController.popBackStack() },
                        onHumanInputsChanged = { text ->
                            viewModel.scheduleHumanInputsSave(jobId, text)
                        },
                        onSaveHumanInputs = { text ->
                            viewModel.saveHumanInputsNow(jobId, text)
                        },
                        onApprove = {
                            viewModel.approveJob(jobId)
                        },
                        onReject = {
                            viewModel.rejectJob(jobId) {
                                navController.popBackStack()
                            }
                        },
                        onResetSaveStatus = viewModel::resetSaveStatus,
                    )
                }
            }

            // Overlay snackbar cleanly inside a non-blocking Scaffold host
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.BottomCenter)
                    .padding(bottom = 80.dp, start = 16.dp, end = 16.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = TextPrimary,
                    contentColor = SurfaceWhite,
                )
            }
        }
    }
}
