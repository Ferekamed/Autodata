package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.AutoDataRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutUser
import com.example.data.local.LanguagePreferences
import com.example.localization.AppStrings
import com.example.localization.LanguageMode
import com.example.ui.components.AutoDataTopBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OemLookupResultScreen
import com.example.ui.screens.PaywallSheet
import com.example.ui.screens.VehicleDetailScreen
import com.example.ui.theme.AutoDataProTheme
import com.example.ui.theme.ObsidianBg
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory App Check setup with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Edge-to-Edge display
        enableEdgeToEdge()

        setContent {
            AutoDataProTheme {
                AutoDataAppRoot()
            }
        }
    }
}

@Composable
fun AutoDataAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePreferences = remember(context) { LanguagePreferences(context.applicationContext) }
    val languageMode by languagePreferences.languageModeFlow.collectAsStateWithLifecycle(
        initialValue = LanguageMode.BILINGUAL
    )

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            languageMode = languageMode,
            onLanguageSelected = { mode ->
                scope.launch { languagePreferences.setLanguageMode(mode) }
            },
            onAuthSuccess = { },
        )
    } else {
        key(user.uid) {
            AuthenticatedAutoDataDeck(
                currentUserId = user.uid,
                languagePreferences = languagePreferences,
            )
        }
    }
}

@Composable
private fun AuthenticatedAutoDataDeck(
    currentUserId: String,
    languagePreferences: LanguagePreferences,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                MainViewModel(
                    repository = AutoDataRepository(app),
                    languagePreferences = languagePreferences,
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val languageMode by viewModel.languageMode.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val vinInput by viewModel.vinInput.collectAsStateWithLifecycle()
    val vinPreview by viewModel.vinPreview.collectAsStateWithLifecycle()
    val selectedCycleYear by viewModel.selectedCycleYear.collectAsStateWithLifecycle()
    val oemInput by viewModel.oemInput.collectAsStateWithLifecycle()
    val vehicleState by viewModel.vehicleState.collectAsStateWithLifecycle()
    val oemState by viewModel.oemState.collectAsStateWithLifecycle()
    val recentVehicles by viewModel.recentVehicles.collectAsStateWithLifecycle()
    val recentOemParts by viewModel.recentOemParts.collectAsStateWithLifecycle()
    val activeVehicleTab by viewModel.activeVehicleTab.collectAsStateWithLifecycle()
    val mileageInput by viewModel.mileageInput.collectAsStateWithLifecycle()
    val skeletonSection by viewModel.skeletonSection.collectAsStateWithLifecycle()
    val skeletonSearchQuery by viewModel.skeletonSearchQuery.collectAsStateWithLifecycle()
    val selectedSkeletonPartKey by viewModel.selectedSkeletonPartKey.collectAsStateWithLifecycle()
    val showPaywall by viewModel.showPaywallSheet.collectAsStateWithLifecycle()
    val billingBusy by viewModel.billingBusy.collectAsStateWithLifecycle()
    val billingMessage by viewModel.billingMessage.collectAsStateWithLifecycle()

    val copyToClipboard: (String) -> Unit = { code ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("OEM Code", code))
        scope.launch {
            snackbarHostState.showSnackbar("${AppStrings.copiedFeedback(languageMode)}: $code")
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AutoDataTopBar(
                languageMode = languageMode,
                profile = profile,
                onLanguageSelected = viewModel::setLanguageMode,
                onLicenseClick = { viewModel.setPaywallVisible(true) },
                onSignOutClick = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                    )
                },
            )
        },
    ) { innerPadding ->
        val activeOem = (oemState as? UiState.Success)?.data
        val activeVehicle = (vehicleState as? UiState.Success)?.data

        val contentModifier = Modifier
            .padding(innerPadding)
            .navigationBarsPadding()
            .imePadding()

        when {
            activeOem != null -> {
                OemLookupResultScreen(
                    result = activeOem,
                    languageMode = languageMode,
                    onBack = viewModel::clearOemResult,
                    onCopyCode = copyToClipboard,
                    modifier = contentModifier,
                )
            }

            activeVehicle != null -> {
                VehicleDetailScreen(
                    vehicle = activeVehicle,
                    languageMode = languageMode,
                    activeTab = activeVehicleTab,
                    mileageInput = mileageInput,
                    skeletonSection = skeletonSection,
                    skeletonSearchQuery = skeletonSearchQuery,
                    selectedSkeletonPartKey = selectedSkeletonPartKey,
                    resolvePartSpec = viewModel::resolveSkeletonPartSpec,
                    onBack = viewModel::clearVehicleResult,
                    onRefreshLive = { viewModel.submitVinSearch(activeVehicle.vin, forceRefresh = true) },
                    onSelectTab = viewModel::setVehicleTab,
                    onMileageChange = viewModel::onMileageChange,
                    onSkeletonSectionSelected = viewModel::setSkeletonSection,
                    onSkeletonSearchChange = viewModel::onSkeletonSearchChange,
                    onSkeletonPartSelected = viewModel::selectSkeletonPart,
                    onCopyCode = copyToClipboard,
                    onReverseLookupOem = { oemCode -> viewModel.submitOemSearch(oemCode) },
                    modifier = contentModifier,
                )
            }

            else -> {
                HomeScreen(
                    languageMode = languageMode,
                    profile = profile,
                    vinInput = vinInput,
                    vinPreview = vinPreview,
                    selectedCycleYear = selectedCycleYear,
                    oemInput = oemInput,
                    vehicleState = vehicleState,
                    oemState = oemState,
                    recentVehicles = recentVehicles,
                    recentOemParts = recentOemParts,
                    onVinInputChange = viewModel::onVinInputChange,
                    onSelectCycleYear = viewModel::selectCycleYear,
                    onOemInputChange = viewModel::onOemInputChange,
                    onSubmitVin = { viewModel.submitVinSearch() },
                    onSubmitOem = { viewModel.submitOemSearch() },
                    onSelectRecentVehicle = viewModel::openCachedVehicle,
                    onSelectRecentOem = viewModel::openCachedOem,
                    onOpenPaywall = { viewModel.setPaywallVisible(true) },
                    modifier = contentModifier,
                )
            }
        }

        if (showPaywall) {
            PaywallSheet(
                languageMode = languageMode,
                profile = profile,
                plans = viewModel.billingGateway.getAvailablePlans(),
                isBusy = billingBusy,
                statusMessage = billingMessage,
                onSelectPlan = viewModel::purchaseProPlan,
                onDismiss = { viewModel.setPaywallVisible(false) },
            )
        }
    }
}
