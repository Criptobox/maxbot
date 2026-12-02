package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ScheduleSend
import androidx.compose.material.icons.automirrored.rounded.ScheduleSend
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.automation.AppUpdateManager
import com.example.automation.AppUpdateNotificationHelper
import com.example.automation.AppUpdateScheduler
import com.example.automation.AppUpdateUiState
import com.example.automation.CampaignNotificationHelper
import com.example.data.firebase.configureAppCheck
import com.example.data.local.LocalCampaignRepository
import com.example.data.local.MarketingDatabase
import com.example.data.remote.MarketingAiService
import com.example.data.remote.TiendaMaxCatalogService
import com.example.ui.MarketingViewModel
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.MarketRatesDialog
import com.example.ui.screens.AgentHomeScreen
import com.example.ui.screens.CampaignsScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.IncomingAgentCallScreen
import com.example.ui.screens.LeadsScreen
import com.example.ui.screens.PostPreviewSheet
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MaxBotTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface

private const val ROUTE_AGENT = "agent_radar"
private const val ROUTE_CATALOG = "solutions_catalog"
private const val ROUTE_CAMPAIGNS = "automated_campaigns"
private const val ROUTE_LEADS = "client_leads"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTab(ROUTE_AGENT, R.string.nav_agent, Icons.Rounded.SmartToy, Icons.Outlined.SmartToy, "tab_agent"),
    NavTab(ROUTE_CATALOG, R.string.nav_catalog, Icons.Rounded.Lightbulb, Icons.Outlined.Lightbulb, "tab_catalog"),
    NavTab(
        ROUTE_CAMPAIGNS,
        R.string.nav_campaigns,
        Icons.AutoMirrored.Rounded.ScheduleSend,
        Icons.AutoMirrored.Outlined.ScheduleSend,
        "tab_campaigns"
    ),
    NavTab(ROUTE_LEADS, R.string.nav_leads, Icons.Rounded.People, Icons.Outlined.People, "tab_leads")
)

private data class LaunchCallIntentData(
    val title: String?,
    val pitch: String?,
    val postId: String?,
    val nonce: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    private var launchCallState by mutableStateOf<LaunchCallIntentData?>(null)
    private var openUpdateDialogOnLaunch by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        CampaignNotificationHelper.ensureChannel(this)
        AppUpdateNotificationHelper.ensureChannel(this)
        AppUpdateScheduler.schedulePeriodicChecks(this)
        extractCallIntent(intent)

        enableEdgeToEdge()

        setContent {
            MaxBotTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBg
                ) {
                    MaxBotAppShell(
                        launchCallData = launchCallState,
                        onLaunchCallConsumed = { launchCallState = null },
                        openUpdateDialogFromNotification = openUpdateDialogOnLaunch,
                        onUpdateNotificationConsumed = { openUpdateDialogOnLaunch = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractCallIntent(intent)
    }

    private fun extractCallIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(CampaignNotificationHelper.EXTRA_INCOMING_CALL, false) == true) {
            launchCallState = LaunchCallIntentData(
                title = intent.getStringExtra(CampaignNotificationHelper.EXTRA_CALL_TITLE),
                pitch = intent.getStringExtra(CampaignNotificationHelper.EXTRA_SOLUTION_PITCH),
                postId = intent.getStringExtra(CampaignNotificationHelper.EXTRA_POST_ID)
            )
        }
        if (intent?.getBooleanExtra(AppUpdateNotificationHelper.EXTRA_OPEN_UPDATE_DIALOG, false) == true) {
            openUpdateDialogOnLaunch = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaxBotAppShell(
    launchCallData: LaunchCallIntentData?,
    onLaunchCallConsumed: () -> Unit,
    openUpdateDialogFromNotification: Boolean,
    onUpdateNotificationConsumed: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val viewModel: MarketingViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = MarketingDatabase.getInstance(app)
                MarketingViewModel(
                    campaignRepository = LocalCampaignRepository(db.marketingDao()),
                    catalogService = TiendaMaxCatalogService(),
                    aiService = MarketingAiService()
                )
            }
        }
    )

    LaunchedEffect(launchCallData?.nonce) {
        if (launchCallData != null) {
            viewModel.handleIncomingCallLaunch(
                title = launchCallData.title,
                pitch = launchCallData.pitch,
                postId = launchCallData.postId
            )
            onLaunchCallConsumed()
        }
    }

    // Al volver a la app, el catálogo se actualiza solo si la última
    // sincronización tiene más de 15 minutos: precios y stock siempre
    // al día con la tienda oficial, sin gastar datos a cada rato.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCatalogIfStale()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_AGENT

    val avatarState by viewModel.avatarState.collectAsStateWithLifecycle()
    val marketConfig by viewModel.marketConfigState.collectAsStateWithLifecycle()
    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val isOfflineCatalog by viewModel.isOfflineCatalog.collectAsStateWithLifecycle()
    val comboProducts by viewModel.comboProducts.collectAsStateWithLifecycle()
    val havanaAnalysisState by viewModel.havanaAnalysisState.collectAsStateWithLifecycle()
    val campaignsState by viewModel.campaignsState.collectAsStateWithLifecycle()
    val postsState by viewModel.scheduledPostsState.collectAsStateWithLifecycle()
    val leadsState by viewModel.leadsState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isGeneratingPost by viewModel.isGeneratingPost.collectAsStateWithLifecycle()
    val activePostPreview by viewModel.activePostPreview.collectAsStateWithLifecycle()
    val activeCallPayload by viewModel.activeCallPayload.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val preselectedProduct by viewModel.selectedProductForCampaign.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()

    var showRatesDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.checkForAppUpdatesOnStartup(context)
    }

    LaunchedEffect(openUpdateDialogFromNotification) {
        if (openUpdateDialogFromNotification) {
            showUpdateDialog = true
            viewModel.checkForAppUpdates(context)
            onUpdateNotificationConsumed()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshInstallPermissionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val callPayload = activeCallPayload
    if (callPayload != null) {
        BackHandler {
            viewModel.dismissAgentCall()
        }
        IncomingAgentCallScreen(
            callPayload = callPayload,
            marketConfig = marketConfig,
            isBusy = isGeneratingPost,
            onPublishNow = { post, format, visualStyle ->
                viewModel.publishPostToFacebook(context, post, format, visualStyle)
            },
            onSwitchUrgentTone = { viewModel.switchActiveCallToUrgentTone() },
            onEditPost = { post ->
                viewModel.dismissAgentCall()
                viewModel.openPostPreview(post)
            },
            onSnooze15Min = { viewModel.snoozeAgentCall15Min(context) },
            onDismiss = { viewModel.dismissAgentCall() }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = ObsidianSurface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        val hasUpdate = appUpdateState is AppUpdateUiState.UpdateAvailable ||
                            appUpdateState is AppUpdateUiState.ReadyToInstall
                        IconButton(
                            onClick = { showUpdateDialog = true },
                            modifier = Modifier.testTag("topbar_update_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (hasUpdate) {
                                        Badge(containerColor = EmeraldMint)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "Buscar actualización de la app",
                                    tint = if (hasUpdate) EmeraldMint else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showRatesDialog = true },
                            modifier = Modifier.testTag("topbar_rates_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CurrencyExchange,
                                contentDescription = "Tasa CUP/MLC y grupos",
                                tint = ElectricAmber
                            )
                        }
                        IconButton(
                            onClick = { viewModel.triggerAgentCallNow() },
                            modifier = Modifier.testTag("topbar_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Recibir llamada del agente",
                                tint = EmeraldMint
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(containerColor = ObsidianSurface) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricAmber,
                                    selectedTextColor = ElectricAmber,
                                    indicatorColor = ElectricAmber.copy(alpha = 0.16f)
                                )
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
                if (isExpanded) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricAmber,
                                    selectedTextColor = ElectricAmber,
                                    indicatorColor = ElectricAmber.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_AGENT,
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                    ) {
                        composable(ROUTE_AGENT) {
                            AgentHomeScreen(
                                avatarState = avatarState,
                                marketConfig = marketConfig,
                                catalogState = catalogState,
                                havanaAnalysisState = havanaAnalysisState,
                                campaignsState = campaignsState,
                                postsState = postsState,
                                appUpdateState = appUpdateState,
                                isGeneratingPost = isGeneratingPost,
                                onRefreshHavanaAnalysis = { viewModel.refreshHavanaAnalysis() },
                                onTriggerCallNow = { viewModel.triggerAgentCallNow() },
                                onOpenRatesDialog = { showRatesDialog = true },
                                onOpenUpdateDialog = { showUpdateDialog = true },
                                onLaunchQuickMoment = { title, goal, hour, minute, tone ->
                                    viewModel.launchQuickMomentCampaign(
                                        context = context,
                                        momentTitle = title,
                                        goal = goal,
                                        hour = hour,
                                        minute = minute,
                                        tone = tone
                                    )
                                },
                                onGenerateFromRecommendation = { rec ->
                                    viewModel.generateFromHavanaRecommendation(rec)
                                },
                                onOpenPost = { post -> viewModel.openPostPreview(post) },
                                onPublishPost = { post, format, visualStyle ->
                                    viewModel.publishPostToFacebook(context, post, format, visualStyle)
                                },
                                onRecordPostOutcome = { postId, outcome ->
                                    viewModel.recordPostOutcome(postId, outcome)
                                },
                                onDeletePost = { id -> viewModel.deletePost(id) },
                                onNavigateToCampaigns = { navigateToTab(ROUTE_CAMPAIGNS) }
                            )
                        }
                        composable(ROUTE_CATALOG) {
                            CatalogScreen(
                                catalogState = catalogState,
                                marketConfig = marketConfig,
                                isOfflineCatalog = isOfflineCatalog,
                                comboProducts = comboProducts,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                isGeneratingPost = isGeneratingPost,
                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                onCategorySelect = { viewModel.selectCategory(it) },
                                onOpenRatesDialog = { showRatesDialog = true },
                                onRefresh = { viewModel.refreshCatalogAndAnalyzeHavana() },
                                onQuickFacebookPost = { product, tone ->
                                    viewModel.generateSolutionPost(product, tone)
                                },
                                onComboClick = { product ->
                                    viewModel.toggleComboProduct(product)
                                },
                                onCancelCombo = { viewModel.clearComboSelection() },
                                onCreateCollage = { viewModel.createCollagePost() },
                                onAddToCampaign = { product ->
                                    viewModel.preselectProductForCampaign(product)
                                    navigateToTab(ROUTE_CAMPAIGNS)
                                }
                            )
                        }
                        composable(ROUTE_CAMPAIGNS) {
                            CampaignsScreen(
                                campaignsState = campaignsState,
                                catalogState = catalogState,
                                preselectedProduct = preselectedProduct,
                                isGeneratingPost = isGeneratingPost,
                                onClearPreselectedProduct = { viewModel.preselectProductForCampaign(null) },
                                onCreateCampaign = { title, goal, cadence, hour, minute, tone, selectedProducts ->
                                    viewModel.createAutomatedCampaign(
                                        context = context,
                                        title = title,
                                        goal = goal,
                                        cadence = cadence,
                                        hour = hour,
                                        minute = minute,
                                        tone = tone,
                                        selectedProducts = selectedProducts
                                    )
                                },
                                onToggleStatus = { campaign -> viewModel.toggleCampaignStatus(context, campaign) },
                                onGenerateNextPost = { campaign, products ->
                                    viewModel.generateNextPostForCampaign(campaign, products)
                                },
                                onTestCampaignCall = { campaign -> viewModel.triggerAgentCallNow(campaign) },
                                onDeleteCampaign = { id -> viewModel.deleteCampaign(context, id) }
                            )
                        }
                        composable(ROUTE_LEADS) {
                            LeadsScreen(
                                leadsState = leadsState,
                                marketConfig = marketConfig,
                                onAddLead = { name, contact, municipality, solution, prodId, comm, stage, notes, hours ->
                                    viewModel.addOrUpdateLead(
                                        context = context,
                                        name = name,
                                        contact = contact,
                                        municipality = municipality,
                                        solutionTitle = solution,
                                        productId = prodId,
                                        estimatedCommissionUsd = comm,
                                        stage = stage,
                                        notes = notes,
                                        followUpHours = hours
                                    )
                                },
                                onUpdateStage = { lead, stage ->
                                    viewModel.updateLeadStage(context, lead, stage)
                                },
                                onScheduleReminder = { lead, hours ->
                                    viewModel.scheduleLeadReminder(context, lead, hours)
                                },
                                onDeleteLead = { leadId ->
                                    viewModel.deleteLead(context, leadId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRatesDialog) {
        MarketRatesDialog(
            initialConfig = marketConfig,
            onDismiss = { showRatesDialog = false },
            onSave = { updated -> viewModel.saveMarketConfig(updated) }
        )
    }

    if (showUpdateDialog) {
        AppUpdateDialog(
            updateState = appUpdateState,
            configuredRepo = marketConfig.githubRepo,
            onCheckUpdates = { rawRepo -> viewModel.checkForAppUpdates(context, rawRepo) },
            onDownloadAndInstall = { viewModel.downloadAndInstallUpdate(context) },
            onInstallReadyApk = { viewModel.installReadyApk(context) },
            onOpenUnknownSourcesSettings = {
                context.startActivity(AppUpdateManager.buildUnknownSourcesSettingsIntent(context))
            },
            onDismiss = { showUpdateDialog = false }
        )
    }

    val previewPost = activePostPreview
    if (previewPost != null) {
        PostPreviewSheet(
            post = previewPost,
            marketConfig = marketConfig,
            onDismiss = { viewModel.closePostPreview() },
            onSaveEdits = { hook, body, cta, hashtags ->
                viewModel.saveEditedPost(previewPost, hook, body, cta, hashtags)
            },
            onRecordOutcome = { postId, outcome ->
                viewModel.recordPostOutcome(postId, outcome)
            },
            onAddLeadFromPost = { name, contact, municipality, solution, prodId, comm, stage, notes, hours ->
                viewModel.addOrUpdateLead(
                    context = context,
                    name = name,
                    contact = contact,
                    municipality = municipality,
                    solutionTitle = solution,
                    productId = prodId,
                    estimatedCommissionUsd = comm,
                    stage = stage,
                    notes = notes,
                    followUpHours = hours
                )
            },
            onPublishFacebook = { editedPost, format, visualStyle ->
                viewModel.publishPostToFacebook(context, editedPost, format, visualStyle)
            }
        )
    }
}
