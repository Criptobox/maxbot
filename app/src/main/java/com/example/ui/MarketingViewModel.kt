package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.automation.AppUpdateManager
import com.example.automation.AppUpdateNotificationHelper
import com.example.automation.AppUpdateUiState
import com.example.automation.CampaignScheduler
import com.example.automation.FacebookShareHelper
import com.example.data.local.LocalCampaignRepository
import com.example.data.model.AgentCallPayload
import com.example.data.model.AgentMood
import com.example.data.model.Campaign
import com.example.data.model.CampaignCadence
import com.example.data.model.CampaignGoal
import com.example.data.model.CampaignStatus
import com.example.data.model.ClientLead
import com.example.data.model.CopyTone
import com.example.data.model.GeneratedFacebookPostDraft
import com.example.data.model.HavanaMarketAnalysis
import com.example.data.model.HavanaRecommendation
import com.example.data.model.LeadStage
import com.example.data.model.MarketConfig
import com.example.data.model.PostFormat
import com.example.data.model.PostOutcome
import com.example.data.model.PostStatus
import com.example.data.model.ScheduledPost
import com.example.data.model.TiendaMaxProduct
import com.example.data.model.VisualStyle
import com.example.data.model.buildLocalHavanaAnalysis
import com.example.data.model.localSolutionAngle
import com.example.data.remote.MarketingAiService
import com.example.data.remote.TiendaMaxCatalogService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class AgentAvatarState(
    val mood: AgentMood = AgentMood.HAPPY,
    val headline: String = "¡Listo para vender soluciones en La Habana!",
    val subtext: String = "Analizo qué necesita Cuba hoy y preparo tus anuncios en segundos."
)

class MarketingViewModel(
    private val campaignRepository: LocalCampaignRepository,
    private val catalogService: TiendaMaxCatalogService,
    private val aiService: MarketingAiService
) : ViewModel() {

    private val _catalogState = MutableStateFlow<UiState<List<TiendaMaxProduct>>>(UiState.Loading)
    val catalogState: StateFlow<UiState<List<TiendaMaxProduct>>> = _catalogState.asStateFlow()

    private val _isOfflineCatalog = MutableStateFlow(false)
    val isOfflineCatalog: StateFlow<Boolean> = _isOfflineCatalog.asStateFlow()

    private val _lastSyncMillis = MutableStateFlow(0L)
    val lastSyncMillis: StateFlow<Long> = _lastSyncMillis.asStateFlow()

    private val _havanaAnalysisState = MutableStateFlow<UiState<HavanaMarketAnalysis>>(UiState.Loading)
    val havanaAnalysisState: StateFlow<UiState<HavanaMarketAnalysis>> = _havanaAnalysisState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("TODAS")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _avatarState = MutableStateFlow(AgentAvatarState())
    val avatarState: StateFlow<AgentAvatarState> = _avatarState.asStateFlow()

    private val _isGeneratingPost = MutableStateFlow(false)
    val isGeneratingPost: StateFlow<Boolean> = _isGeneratingPost.asStateFlow()

    private val _activePostPreview = MutableStateFlow<ScheduledPost?>(null)
    val activePostPreview: StateFlow<ScheduledPost?> = _activePostPreview.asStateFlow()

    private val _activeCallPayload = MutableStateFlow<AgentCallPayload?>(null)
    val activeCallPayload: StateFlow<AgentCallPayload?> = _activeCallPayload.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _selectedProductForCampaign = MutableStateFlow<TiendaMaxProduct?>(null)
    val selectedProductForCampaign: StateFlow<TiendaMaxProduct?> = _selectedProductForCampaign.asStateFlow()

    // Selección para el collage: hasta 4 productos con stock.
    private val _comboProducts = MutableStateFlow<List<TiendaMaxProduct>>(emptyList())
    val comboProducts: StateFlow<List<TiendaMaxProduct>> = _comboProducts.asStateFlow()

    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    val marketConfigState: StateFlow<MarketConfig> =
        campaignRepository.observeMarketConfig()
            .catch { emit(MarketConfig()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = MarketConfig()
            )

    val campaignsState: StateFlow<UiState<List<Campaign>>> =
        campaignRepository.observeCampaigns()
            .map<List<Campaign>, UiState<List<Campaign>>> { UiState.Success(it) }
            .catch { error ->
                Log.w(TAG, "Error observing local campaigns", error)
                emit(UiState.Error(error.message ?: "No se pudieron cargar las campañas."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val scheduledPostsState: StateFlow<UiState<List<ScheduledPost>>> =
        campaignRepository.observeScheduledPosts()
            .map<List<ScheduledPost>, UiState<List<ScheduledPost>>> { UiState.Success(it) }
            .catch { error ->
                Log.w(TAG, "Error observing local scheduled posts", error)
                emit(UiState.Error(error.message ?: "No se pudieron cargar las publicaciones."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val leadsState: StateFlow<UiState<List<ClientLead>>> =
        campaignRepository.observeClientLeads()
            .map<List<ClientLead>, UiState<List<ClientLead>>> { UiState.Success(it) }
            .catch { error ->
                Log.w(TAG, "Error observing leads", error)
                emit(UiState.Error(error.message ?: "No se pudieron cargar los clientes."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        loadCachedThenRefresh()
    }

    private fun loadCachedThenRefresh() {
        viewModelScope.launch {
            val cached = campaignRepository.getCachedCatalogProducts()
            if (cached != null) {
                _catalogState.value = UiState.Success(cached.first)
                _lastSyncMillis.value = cached.second
                _isOfflineCatalog.value = true
            }
            refreshCatalogAndAnalyzeHavana()
        }
    }

    fun refreshCatalogAndAnalyzeHavana() {
        // La tasa se sincroniza con la tienda en paralelo; si no hay conexión,
        // se mantiene la última guardada.
        viewModelScope.launch { syncStoreRate() }
        viewModelScope.launch {
            val existingCached = (_catalogState.value as? UiState.Success)?.data
            if (existingCached.isNullOrEmpty()) {
                _catalogState.value = UiState.Loading
            }
            _havanaAnalysisState.value = UiState.Loading
            _avatarState.value = AgentAvatarState(
                mood = AgentMood.WALK,
                headline = "Escaneando TiendaMax.org y La Habana...",
                subtext = "Buscando qué soluciones necesitan más las familias hoy en Cuba."
            )
            val result = catalogService.fetchLiveCatalog()
            result.onSuccess { products ->
                _catalogState.value = UiState.Success(products)
                _isOfflineCatalog.value = false
                campaignRepository.cacheCatalogProducts(products).onSuccess { syncedAt ->
                    _lastSyncMillis.value = syncedAt
                }
                analyzeHavanaMarket(products)
            }.onFailure { err ->
                Log.e(TAG, "Catalog fetch failed", err)
                val cachedFallback = campaignRepository.getCachedCatalogProducts()
                if (cachedFallback != null && cachedFallback.first.isNotEmpty()) {
                    _catalogState.value = UiState.Success(cachedFallback.first)
                    _lastSyncMillis.value = cachedFallback.second
                    _isOfflineCatalog.value = true
                    _havanaAnalysisState.value = UiState.Error(
                        "Sin conexión ahora mismo. Mostrando ${cachedFallback.first.size} soluciones guardadas en caché offline."
                    )
                    _avatarState.value = AgentAvatarState(
                        mood = AgentMood.SIT,
                        headline = "Modo offline activo",
                        subtext = "Puedes consultar precios, copiar respuestas y publicar tus anuncios guardados."
                    )
                } else {
                    val msg = err.localizedMessage ?: "No se pudo conectar con TiendaMax.org."
                    _catalogState.value = UiState.Error(msg)
                    _havanaAnalysisState.value = UiState.Error(msg)
                    _avatarState.value = AgentAvatarState(
                        mood = AgentMood.LOW_BATTERY,
                        headline = "Sin conexión con TiendaMax.org",
                        subtext = "Revisa tu internet para sincronizar soluciones y analizar La Habana."
                    )
                }
            }
        }
    }

    /**
     * Refresco ligero al volver a la app: solo catálogo y tasa, sin
     * re-analizar el mercado. Si la última sincronización tiene menos de
     * 15 minutos, no hace nada. Así los cambios de precio y stock de la
     * tienda oficial se ven solos, sin tocar el botón de actualizar.
     */
    fun refreshCatalogIfStale() {
        val lastSync = _lastSyncMillis.value
        if (lastSync == 0L) return // el refresco inicial ya está en marcha
        if (System.currentTimeMillis() - lastSync < STALE_AFTER_MILLIS) return
        viewModelScope.launch { syncStoreRate() }
        viewModelScope.launch {
            catalogService.fetchLiveCatalog().onSuccess { products ->
                _catalogState.value = UiState.Success(products)
                _isOfflineCatalog.value = false
                campaignRepository.cacheCatalogProducts(products).onSuccess { syncedAt ->
                    _lastSyncMillis.value = syncedAt
                }
            }.onFailure { err ->
                Log.w(TAG, "Refresco del catálogo al volver falló", err)
            }
        }
    }

    /**
     * Actualiza la tasa CUP desde tiendamax.org/config.json (tasaMN, del mercado
     * informal vía elTOQUE). Silenciosa: solo guarda si la tasa cambió y está
     * en un rango sensato. El ajuste manual del diálogo dura hasta la próxima
     * sincronización, que vuelve a poner la tasa de la tienda.
     */
    private suspend fun syncStoreRate() {
        catalogService.fetchStoreRate().onSuccess { rate ->
            if (rate < 100 || rate > 5000) {
                Log.w(TAG, "Tasa de TiendaMax fuera de rango: $rate, se mantiene la guardada.")
                return@onSuccess
            }
            val current = campaignRepository.getMarketConfigOnce()
            if (current.cupPerUsd != rate) {
                campaignRepository.saveMarketConfig(current.copy(cupPerUsd = rate))
                Log.i(TAG, "Tasa actualizada desde TiendaMax.org: 1 USD = ${rate.toInt()} CUP")
            }
        }.onFailure { err ->
            Log.w(TAG, "No se pudo actualizar la tasa desde TiendaMax.org", err)
        }
    }

    fun refreshHavanaAnalysis() {
        val products = (_catalogState.value as? UiState.Success)?.data
        if (products.isNullOrEmpty()) {
            refreshCatalogAndAnalyzeHavana()
            return
        }
        viewModelScope.launch {
            analyzeHavanaMarket(products)
        }
    }

    private suspend fun analyzeHavanaMarket(products: List<TiendaMaxProduct>) {
        _havanaAnalysisState.value = UiState.Loading
        _avatarState.value = AgentAvatarState(
            mood = AgentMood.PLAY,
            headline = "Analizando demanda en La Habana...",
            subtext = "Detectando urgencias reales y aprendiendo de tus publicaciones previas."
        )
        val recentPosts = campaignRepository.getRecentPosts(10)
        val recentIds = recentPosts.take(3).map { it.productId }.toSet()
        val feedbackSummary = buildFeedbackLearningSummary(recentPosts)

        val analysisResult = aiService.analyzeHavanaMarket(
            products = products,
            recentFeedbackSummary = feedbackSummary,
            recentProductIds = recentIds
        )
        analysisResult.onSuccess { analysis ->
            _havanaAnalysisState.value = UiState.Success(analysis)
            _avatarState.value = AgentAvatarState(
                mood = AgentMood.HAPPY,
                headline = analysis.topNeedLabel,
                subtext = analysis.pulseHeadline
            )
        }.onFailure { err ->
            // Sin IA (Firebase sin configurar) el Radar se arma en el teléfono,
            // igual que "Vender" desde la v1.8: el análisis local usa el
            // catálogo real con stock y nunca inventa productos. Si la IA
            // funciona, se usa su resultado como hasta ahora.
            Log.w(TAG, "IA no disponible para el Radar, usando análisis local", err)
            _bannerMessage.value = "Sin conexión a la IA: análisis armado en el teléfono."
            runCatching { buildLocalHavanaAnalysis(products, recentIds) }
                .onSuccess { analysis ->
                    _havanaAnalysisState.value = UiState.Success(analysis)
                    _avatarState.value = AgentAvatarState(
                        mood = AgentMood.HAPPY,
                        headline = analysis.topNeedLabel,
                        subtext = analysis.pulseHeadline
                    )
                }
                .onFailure { localErr ->
                    // Ni el fallback local pudo armarse (p. ej. catálogo sin
                    // stock): mensaje amistoso, nunca el texto crudo del error.
                    Log.e(TAG, "Local Havana analysis failed", localErr)
                    _havanaAnalysisState.value = UiState.Error(
                        "No se pudo armar el análisis. Revisa tu conexión y reintenta."
                    )
                    _avatarState.value = AgentAvatarState(
                        mood = AgentMood.HAPPY,
                        headline = "${products.size} soluciones listas en TiendaMax",
                        subtext = "Toca cualquier solución para generar tu anuncio de Facebook."
                    )
                }
        }
    }

    fun saveMarketConfig(config: MarketConfig) {
        viewModelScope.launch {
            campaignRepository.saveMarketConfig(config).onSuccess {
                _bannerMessage.value = "Tasa actualizada: 1 USD = ${config.cupPerUsd.toInt()} CUP"
            }.onFailure {
                _bannerMessage.value = "No se pudo guardar la configuración."
            }
        }
    }

    fun checkForAppUpdatesOnStartup(context: Context) {
        viewModelScope.launch {
            val saved = campaignRepository.getMarketConfigOnce()
            val effectiveRepo = AppUpdateManager.resolveEffectiveRepo(saved.githubRepo)
            if (effectiveRepo.isBlank()) {
                _appUpdateState.value = AppUpdateUiState.NoRepoConfigured
                return@launch
            }
            AppUpdateManager.fetchLatestRelease(effectiveRepo).onSuccess { release ->
                if (release != null) {
                    _appUpdateState.value = AppUpdateUiState.UpdateAvailable(release)
                    AppUpdateNotificationHelper.notifyIfNewRelease(context, release)
                } else {
                    _appUpdateState.value = AppUpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                }
            }
        }
    }

    fun checkForAppUpdates(context: Context, rawRepoInput: String? = null) {
        viewModelScope.launch {
            val currentConfig = campaignRepository.getMarketConfigOnce()
            val effectiveRepo = if (rawRepoInput != null) {
                val normalized = AppUpdateManager.normalizeGithubRepo(rawRepoInput)
                if (normalized.isBlank()) {
                    _appUpdateState.value = AppUpdateUiState.Error(
                        "Escribe el repositorio como usuario/repositorio o pega el enlace de GitHub."
                    )
                    return@launch
                }
                if (normalized != currentConfig.githubRepo) {
                    campaignRepository.saveMarketConfig(currentConfig.copy(githubRepo = normalized))
                }
                normalized
            } else {
                AppUpdateManager.resolveEffectiveRepo(currentConfig.githubRepo)
            }

            if (effectiveRepo.isBlank()) {
                _appUpdateState.value = AppUpdateUiState.NoRepoConfigured
                return@launch
            }

            _appUpdateState.value = AppUpdateUiState.Checking
            AppUpdateManager.fetchLatestRelease(effectiveRepo).onSuccess { release ->
                if (release != null) {
                    _appUpdateState.value = AppUpdateUiState.UpdateAvailable(release)
                    AppUpdateNotificationHelper.notifyIfNewRelease(context, release)
                } else {
                    _appUpdateState.value = AppUpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                }
            }.onFailure { err ->
                _appUpdateState.value = AppUpdateUiState.Error(
                    err.localizedMessage ?: "No se pudo consultar GitHub ahora mismo."
                )
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context) {
        val current = _appUpdateState.value
        val release = when (current) {
            is AppUpdateUiState.UpdateAvailable -> current.release
            is AppUpdateUiState.ReadyToInstall -> current.release
            else -> return
        }
        viewModelScope.launch {
            _appUpdateState.value = AppUpdateUiState.Downloading(release, 0)
            val result = AppUpdateManager.downloadApkUpdate(context, release) { progress ->
                _appUpdateState.value = AppUpdateUiState.Downloading(release, progress)
            }
            result.onSuccess { apkFile ->
                val canInstall = AppUpdateManager.canInstallPackages(context)
                _appUpdateState.value = AppUpdateUiState.ReadyToInstall(
                    release = release,
                    apkPath = apkFile.absolutePath,
                    needsInstallPermission = !canInstall
                )
                if (canInstall) {
                    AppUpdateManager.launchApkInstaller(context, apkFile.absolutePath).onFailure { err ->
                        _bannerMessage.value = err.localizedMessage ?: "No se pudo abrir el instalador."
                    }
                }
            }.onFailure { err ->
                _appUpdateState.value = AppUpdateUiState.Error(
                    err.localizedMessage ?: "Error al descargar el APK."
                )
            }
        }
    }

    fun installReadyApk(context: Context) {
        val ready = _appUpdateState.value as? AppUpdateUiState.ReadyToInstall ?: return
        if (!AppUpdateManager.canInstallPackages(context)) {
            _appUpdateState.value = ready.copy(needsInstallPermission = true)
            _bannerMessage.value = "Activa 'Permitir desde esta fuente' para instalar la actualización."
            return
        }
        AppUpdateManager.launchApkInstaller(context, ready.apkPath).onFailure { err ->
            _bannerMessage.value = err.localizedMessage ?: "No se pudo iniciar la instalación."
        }
    }

    fun refreshInstallPermissionState(context: Context) {
        val ready = _appUpdateState.value as? AppUpdateUiState.ReadyToInstall ?: return
        val canInstall = AppUpdateManager.canInstallPackages(context)
        if (ready.needsInstallPermission && canInstall) {
            _appUpdateState.value = ready.copy(needsInstallPermission = false)
            AppUpdateManager.launchApkInstaller(context, ready.apkPath)
        }
    }

    fun recordPostOutcome(postId: String, outcome: PostOutcome) {
        viewModelScope.launch {
            campaignRepository.updateScheduledPostOutcome(postId, outcome).onSuccess {
                _activePostPreview.value = _activePostPreview.value?.let { current ->
                    if (current.id == postId) current.copy(outcome = outcome.name) else current
                }
                _avatarState.value = when (outcome) {
                    PostOutcome.SOLD -> AgentAvatarState(
                        mood = AgentMood.HAPPY,
                        headline = "¡Venta registrada!",
                        subtext = "Aprendí que este ángulo convierte en La Habana y lo priorizaré."
                    )
                    PostOutcome.GOT_MESSAGES -> AgentAvatarState(
                        mood = AgentMood.PLAY,
                        headline = "¡Clientes escribiendo!",
                        subtext = "Anota los interesados en Clientes para hacerles seguimiento."
                    )
                    PostOutcome.NO_INTEREST -> AgentAvatarState(
                        mood = AgentMood.SIT,
                        headline = "Ajustando estrategia",
                        subtext = "Rotaré hacia otras soluciones de mayor demanda en La Habana."
                    )
                    PostOutcome.NONE -> _avatarState.value
                }
            }
        }
    }

    fun toggleComboProduct(product: TiendaMaxProduct) {
        val current = _comboProducts.value
        if (current.any { it.id == product.id }) {
            _comboProducts.value = current.filterNot { it.id == product.id }
            return
        }
        if (current.size >= MAX_COLLAGE_PRODUCTS) {
            _bannerMessage.value = "El collage lleva hasta $MAX_COLLAGE_PRODUCTS productos."
            return
        }
        _comboProducts.value = current + product
        _bannerMessage.value = "Collage: ${current.size + 1} producto(s). Toca 'Crear collage' cuando estén todos."
    }

    fun clearComboSelection() {
        _comboProducts.value = emptyList()
    }

    /**
     * Collage de varios productos en una sola publicación de Facebook:
     * una imagen con las fotos de cada producto y un texto con un breve
     * detalle de cada uno. Se arma en el teléfono, sin IA, así que
     * funciona aunque Firebase no esté configurado.
     */
    fun createCollagePost() {
        val products = _comboProducts.value
        if (products.size < 2 || _isGeneratingPost.value) return
        viewModelScope.launch {
            _isGeneratingPost.value = true
            val minPrice = products.minOf { it.precioActual }
            val lines = products.joinToString("\n") { product ->
                val detail = product.specs.firstOrNull()?.takeIf { it.isNotBlank() }
                    ?: product.subcategoria.ifBlank { product.categoria }
                "✅ ${product.nombre} — $${product.precioActual.toInt()} USD\n   $detail"
            }
            val post = ScheduledPost(
                productId = products.first().id,
                productName = "Collage TiendaMax: ${products.size} soluciones",
                productPrice = minPrice,
                productImageUrl = products.first().primaryImageUrl,
                extraImageUrls = products.drop(1).map { it.primaryImageUrl },
                productUrl = "https://tiendamax.org/",
                isCombo = true,
                comboSummary = products.joinToString(" + ") { it.nombre },
                solutionHeadline = "Varias soluciones desde $${minPrice.toInt()} USD",
                hook = "🔥 Todo esto en un solo lugar — soluciones reales para La Habana",
                body = "En TiendaMax.org tenemos esto disponible hoy:\n\n$lines",
                cta = "Escríbeme por WhatsApp para pedir cualquiera: https://wa.me/5354320170",
                hashtags = listOf("#TiendaMax", "#LaHabana", "#Cuba", "#Soluciones"),
                marketplaceTitle = "Soluciones TiendaMax — varios productos disponibles",
                marketplaceDescription = lines,
                whatsappStatusCopy = "🔥 ${products.size} soluciones en TiendaMax.org desde $${minPrice.toInt()} USD. Escríbeme por WhatsApp.",
                tone = CopyTone.PERSUASIVO.name,
                status = PostStatus.READY.name
            )
            val savedId = campaignRepository.createScheduledPost(post).getOrDefault("")
            _activePostPreview.value = post.copy(id = savedId)
            _comboProducts.value = emptyList()
            _avatarState.value = AgentAvatarState(
                mood = AgentMood.HAPPY,
                headline = "¡Collage listo!",
                subtext = "${products.size} soluciones en una sola publicación."
            )
            _isGeneratingPost.value = false
        }
    }

    fun addOrUpdateLead(
        context: Context,
        name: String,
        contact: String,
        municipality: String,
        solutionTitle: String,
        productId: Long,
        estimatedCommissionUsd: Double,
        stage: LeadStage,
        notes: String,
        followUpHours: Int
    ) {
        viewModelScope.launch {
            val followUpAt = if (followUpHours > 0) {
                System.currentTimeMillis() + followUpHours * 3600_000L
            } else {
                0L
            }
            val lead = ClientLead(
                name = name.trim().ifBlank { "Cliente Facebook" },
                contact = contact.trim(),
                municipality = municipality.trim().ifBlank { "La Habana" },
                solutionTitle = solutionTitle.trim().ifBlank { "Solución TiendaMax" },
                productId = productId,
                estimatedCommissionUsd = estimatedCommissionUsd,
                stage = stage.name,
                notes = notes.trim(),
                followUpAtMillis = followUpAt
            )
            campaignRepository.createOrUpdateLead(lead).onSuccess { leadId ->
                if (followUpAt > 0L) {
                    CampaignScheduler.scheduleLeadFollowUp(
                        context = context,
                        leadId = leadId,
                        leadName = lead.name,
                        municipality = lead.municipality,
                        solutionTitle = lead.solutionTitle,
                        triggerAtMillis = followUpAt
                    )
                    _bannerMessage.value = "Cliente guardado. Te recordaré en ${followUpHours}h."
                } else {
                    _bannerMessage.value = "Cliente '${lead.name}' guardado."
                }
            }
        }
    }

    fun updateLeadStage(context: Context, lead: ClientLead, stage: LeadStage) {
        viewModelScope.launch {
            campaignRepository.updateLeadStage(lead.id, stage).onSuccess {
                if (stage == LeadStage.SOLD || stage == LeadStage.DELIVERED) {
                    CampaignScheduler.cancelLeadFollowUp(context, lead.id)
                }
            }
        }
    }

    fun scheduleLeadReminder(context: Context, lead: ClientLead, hoursFromNow: Int) {
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + hoursFromNow * 3600_000L
            campaignRepository.updateLeadFollowUp(lead.id, triggerAt).onSuccess {
                CampaignScheduler.scheduleLeadFollowUp(
                    context = context,
                    leadId = lead.id,
                    leadName = lead.name,
                    municipality = lead.municipality,
                    solutionTitle = lead.solutionTitle,
                    triggerAtMillis = triggerAt
                )
                _bannerMessage.value = "Recordatorio activado para ${lead.name} en ${hoursFromNow}h."
            }
        }
    }

    fun deleteLead(context: Context, leadId: String) {
        viewModelScope.launch {
            CampaignScheduler.cancelLeadFollowUp(context, leadId)
            campaignRepository.deleteLead(leadId)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun openPostPreview(post: ScheduledPost) {
        _activePostPreview.value = post
    }

    fun closePostPreview() {
        _activePostPreview.value = null
    }

    fun preselectProductForCampaign(product: TiendaMaxProduct?) {
        _selectedProductForCampaign.value = product
    }

    fun handleIncomingCallLaunch(title: String?, pitch: String?, postId: String?) {
        viewModelScope.launch {
            val matchedPost = if (!postId.isNullOrBlank()) {
                campaignRepository.getPostById(postId)
            } else {
                (scheduledPostsState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.parsedStatus != PostStatus.PUBLISHED }
            }
            _activeCallPayload.value = AgentCallPayload(
                callTitle = title?.ifBlank { null } ?: "Hora clave en La Habana",
                solutionPitch = pitch?.ifBlank { null }
                    ?: matchedPost?.solutionHeadline?.ifBlank { matchedPost.productName }
                    ?: "Solución recomendada lista para publicar",
                reasonToPublishNow = if (matchedPost == null) {
                    "Tienes un recordatorio pendiente en tu agenda."
                } else {
                    "Tus clientes en Facebook están activos ahora mismo."
                },
                post = matchedPost
            )
        }
    }

    fun triggerAgentCallNow(campaign: Campaign? = null) {
        viewModelScope.launch {
            val readyPosts = (scheduledPostsState.value as? UiState.Success)?.data
                ?.filter { it.parsedStatus != PostStatus.PUBLISHED && it.parsedStatus != PostStatus.ARCHIVED }
                .orEmpty()

            val existingPost = if (campaign != null) {
                readyPosts.firstOrNull { it.campaignId == campaign.id } ?: readyPosts.firstOrNull()
            } else {
                readyPosts.firstOrNull()
            }

            if (existingPost != null) {
                _activeCallPayload.value = AgentCallPayload(
                    callTitle = campaign?.title ?: "Llamada de MaxBot • La Habana",
                    solutionPitch = existingPost.solutionHeadline.ifBlank { existingPost.productName },
                    reasonToPublishNow = "Es el horario recomendado en La Habana para publicar esta solución.",
                    post = existingPost
                )
                return@launch
            }

            val products = (_catalogState.value as? UiState.Success)?.data.orEmpty()
            val recentPosts = campaignRepository.getRecentPosts(6)
            val recentIds = recentPosts.take(3).map { it.productId }.toSet()

            val havanaRecs = (_havanaAnalysisState.value as? UiState.Success)?.data?.recommendations.orEmpty()
            val chosenRec = havanaRecs.firstOrNull { it.productId !in recentIds } ?: havanaRecs.firstOrNull()
            val targetProduct = chosenRec?.let { rec -> products.firstOrNull { it.id == rec.productId } }
                ?: pickNonRepeatingProduct(products, recentIds)

            if (targetProduct == null) {
                _bannerMessage.value = "Sincroniza el catálogo primero para que MaxBot pueda llamarte."
                return@launch
            }

            _isGeneratingPost.value = true
            _avatarState.value = AgentAvatarState(
                mood = AgentMood.PLAY,
                headline = "Preparando llamada de publicación...",
                subtext = "Redactando la solución antes de llamarte."
            )
            val aiResult = aiService.generateFacebookPost(
                product = targetProduct,
                tone = campaign?.parsedTone ?: CopyTone.PERSUASIVO,
                goal = campaign?.parsedGoal,
                havanaNeedContext = chosenRec?.problemSolved,
                marketConfig = marketConfigState.value,
                feedbackLearningContext = buildFeedbackLearningSummary(recentPosts)
            )
            _isGeneratingPost.value = false

            aiResult.onSuccess { draft ->
                val post = draft.toScheduledPost(
                    product = targetProduct,
                    campaignId = campaign?.id.orEmpty(),
                    tone = campaign?.parsedTone ?: CopyTone.PERSUASIVO,
                    status = PostStatus.READY
                )
                val savedId = campaignRepository.createScheduledPost(post).getOrDefault("")
                val savedPost = post.copy(id = savedId)
                _activeCallPayload.value = AgentCallPayload(
                    callTitle = campaign?.title ?: "MaxBot • Alerta La Habana",
                    solutionPitch = draft.solutionHeadline,
                    reasonToPublishNow = chosenRec?.whyHavanaNeedsIt?.ifBlank { null }
                        ?: "Alta demanda detectada en La Habana ahora mismo.",
                    post = savedPost
                )
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "No se pudo preparar la llamada."
            }
        }
    }

    fun switchActiveCallToUrgentTone() {
        val currentCall = _activeCallPayload.value ?: return
        val currentPost = currentCall.post ?: return
        val products = (_catalogState.value as? UiState.Success)?.data.orEmpty()
        val product = products.firstOrNull { it.id == currentPost.productId } ?: return
        if (_isGeneratingPost.value) return

        viewModelScope.launch {
            _isGeneratingPost.value = true
            val aiResult = aiService.generateFacebookPost(
                product = product,
                tone = CopyTone.URGENTE,
                goal = CampaignGoal.FLASH_SALE,
                havanaNeedContext = "Cambio solicitado por voz a tono urgente para cierre inmediato hoy en La Habana",
                marketConfig = marketConfigState.value
            )
            _isGeneratingPost.value = false
            aiResult.onSuccess { draft ->
                val updated = draft.toScheduledPost(
                    product = product,
                    campaignId = currentPost.campaignId,
                    tone = CopyTone.URGENTE,
                    status = currentPost.parsedStatus,
                    scheduledAtMillis = currentPost.scheduledAtMillis
                ).copy(id = currentPost.id)
                if (updated.id.isNotBlank()) {
                    campaignRepository.createScheduledPost(updated)
                }
                _activeCallPayload.value = currentCall.copy(
                    solutionPitch = draft.solutionHeadline,
                    post = updated
                )
                _bannerMessage.value = "Texto ajustado a tono Urgente."
            }
        }
    }

    fun dismissAgentCall() {
        _activeCallPayload.value = null
    }

    fun snoozeAgentCall15Min(context: Context) {
        val current = _activeCallPayload.value
        _activeCallPayload.value = null
        val triggerAt = System.currentTimeMillis() + 15 * 60_000L
        CampaignScheduler.scheduleAgentCall(
            context = context,
            workKey = current?.post?.id?.ifBlank { "snooze" } ?: "snooze",
            campaignTitle = current?.callTitle ?: "Recordatorio MaxBot",
            solutionPitch = current?.solutionPitch ?: "Tu solución sigue lista para Facebook",
            postId = current?.post?.id.orEmpty(),
            triggerAtMillis = triggerAt
        )
        _bannerMessage.value = "MaxBot te volverá a llamar en 15 minutos."
        _avatarState.value = AgentAvatarState(
            mood = AgentMood.SIT,
            headline = "Llamada pospuesta 15 min",
            subtext = "Te aviso de nuevo para que no pierdas el horario pico."
        )
    }

    fun generateFromHavanaRecommendation(rec: HavanaRecommendation) {
        val products = (_catalogState.value as? UiState.Success)?.data.orEmpty()
        val product = products.firstOrNull { it.id == rec.productId } ?: return
        generateSolutionPost(
            product = product,
            tone = CopyTone.PERSUASIVO,
            goal = CampaignGoal.FLASH_SALE,
            havanaNeedContext = "${rec.solutionTitle}: ${rec.problemSolved}. ${rec.whyHavanaNeedsIt}"
        )
    }

    fun generateSolutionPost(
        product: TiendaMaxProduct,
        tone: CopyTone = CopyTone.PERSUASIVO,
        goal: CampaignGoal? = null,
        campaignId: String = "",
        scheduledAtMillis: Long = System.currentTimeMillis(),
        havanaNeedContext: String? = null
    ) {
        if (_isGeneratingPost.value) return
        viewModelScope.launch {
            _isGeneratingPost.value = true
            _avatarState.value = AgentAvatarState(
                mood = AgentMood.PLAY,
                headline = "Creando paquete completo...",
                subtext = "Grupos, Marketplace, WhatsApp, Exterior, Reels, Revolico y collage multi-foto."
            )

            val recentPosts = campaignRepository.getRecentPosts(8)
            val aiResult = aiService.generateFacebookPost(
                product = product,
                tone = tone,
                goal = goal,
                havanaNeedContext = havanaNeedContext,
                marketConfig = marketConfigState.value,
                feedbackLearningContext = buildFeedbackLearningSummary(recentPosts)
            )
                        // Sin IA (Firebase sin configurar) el texto se arma en el teléfono:
            // "Vender" tiene que funcionar aunque la IA falle.
            val draft = aiResult.getOrElse { err ->
                Log.w(TAG, "IA no disponible, usando generador local", err)
                _bannerMessage.value = "Sin conexión a la IA: texto armado en el teléfono."
                buildLocalPostDraft(product, marketConfigState.value, havanaNeedContext, tone)
            }
            val newPost = draft.toScheduledPost(
                product = product,
                campaignId = campaignId,
                tone = tone,
                status = if (campaignId.isBlank()) PostStatus.READY else PostStatus.SCHEDULED,
                scheduledAtMillis = scheduledAtMillis
            )
            val saveResult = campaignRepository.createScheduledPost(newPost)
            saveResult.onSuccess { savedId ->
                val savedPost = newPost.copy(id = savedId)
                _activePostPreview.value = savedPost
                _avatarState.value = AgentAvatarState(
                    mood = AgentMood.HAPPY,
                    headline = "¡Paquete completo listo!",
                    subtext = draft.solutionHeadline
                )
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Error al guardar el borrador."
            }

            _isGeneratingPost.value = false
        }
    }

    /**
     * Generador local de textos, sin IA y sin Firebase: arma la publicación
     * en el teléfono con plantillas, en el estilo solución-primero del dueño.
     * Es el respaldo cuando la IA no está disponible (Firebase sin configurar):
     * "Vender" tiene que funcionar aunque la IA falle. Si Firebase se arregla,
     * la IA vuelve a tomar el mando; si no, este texto sigue funcionando.
     */
    private fun buildLocalPostDraft(
        product: TiendaMaxProduct,
        marketConfig: MarketConfig,
        havanaNeedContext: String? = null,
        tone: CopyTone = CopyTone.PERSUASIVO
    ): GeneratedFacebookPostDraft {
        val priceTag = marketConfig.formatPriceLabel(product.precioActual)
        val solutionHeadline = product.localSolutionAngle()
        val detail = product.specs.take(3).joinToString(" • ").ifBlank {
            "${product.categoria} ${product.subcategoria}".trim()
        }
        val discountNote = if (product.descuento > 0 && product.precioOriginal > product.precioActual) {
            " ¡En oferta! Antes $${product.precioOriginal.toInt()} USD, ahora $priceTag."
        } else {
            ""
        }
        val needNote = havanaNeedContext?.takeIf { it.isNotBlank() }?.let { "\n\n$it" } ?: ""
        val hook = if (tone == CopyTone.URGENTE) {
            "⏰ ¡HOY! ${product.nombre} — $solutionHeadline"
        } else {
            "🔥 ${product.nombre} — $solutionHeadline"
        }
        val body = "$solutionHeadline.\n\n${product.nombre} en TiendaMax.org, $priceTag.$discountNote\n$detail$needNote\n\nDisponible hoy en La Habana. Escríbeme por WhatsApp y te lo aparto: https://wa.me/5354320170"
        return GeneratedFacebookPostDraft(
            solutionHeadline = solutionHeadline,
            hook = hook,
            body = body,
            cta = "Escríbeme por WhatsApp para pedirlo: https://wa.me/5354320170",
            hashtags = listOf("#TiendaMax", "#LaHabana", "#Cuba", "#Soluciones"),
            marketplaceTitle = "${product.nombre} — $priceTag",
            marketplaceDescription = "$solutionHeadline. $detail. $priceTag. TiendaMax.org, La Habana.",
            whatsappStatusCopy = "🔥 ${product.nombre} — $priceTag en TiendaMax.org. Escríbeme por WhatsApp.",
            diasporaCopy = "Para la familia en Cuba: ${product.nombre} — $solutionHeadline. $priceTag en TiendaMax.org, La Habana. Escríbeme por WhatsApp: https://wa.me/5354320170",
            reelsScript = "$solutionHeadline: ${product.nombre}, $priceTag en TiendaMax. $detail. Escríbeme por WhatsApp.",
            replyPrice = "",
            replyDelivery = "",
            replyWarranty = "",
            bestTimeHint = "Hoy 7:30 PM La Habana"
        )
    }

    fun saveEditedPost(post: ScheduledPost, hook: String, body: String, cta: String, hashtags: List<String>) {
        viewModelScope.launch {
            campaignRepository.updateScheduledPostCopy(post.id, hook, body, cta, hashtags)
                .onSuccess {
                    _activePostPreview.value = post.copy(
                        hook = hook,
                        body = body,
                        cta = cta,
                        hashtags = hashtags
                    )
                    _bannerMessage.value = "Cambios guardados."
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "No se pudo guardar."
                }
        }
    }

    fun publishPostToFacebook(
        context: Context,
        post: ScheduledPost,
        format: PostFormat = PostFormat.FEED,
        visualStyle: VisualStyle = VisualStyle.COLLAGE_CARD
    ) {
        viewModelScope.launch {
            _activeCallPayload.value = null
            _avatarState.value = AgentAvatarState(
                mood = AgentMood.PLAY,
                headline = "Preparando ${format.shortLabel}...",
                subtext = if (format == PostFormat.REVOLICO) {
                    "Copiando título y descripción listos para Revolico."
                } else {
                    "Generando imagen (${visualStyle.label}) y copiando texto listo."
                }
            )
            val shareResult = FacebookShareHelper.launchFacebookShare(
                context = context,
                post = post,
                format = format,
                marketConfig = marketConfigState.value,
                visualStyle = visualStyle
            )
            shareResult.onSuccess { openedDirectApp ->
                if (post.id.isNotBlank() && post.parsedStatus != PostStatus.PUBLISHED) {
                    campaignRepository.updateScheduledPostStatus(post.id, PostStatus.PUBLISHED)
                    if (post.campaignId.isNotBlank()) {
                        campaignRepository.incrementCampaignMetrics(
                            campaignId = post.campaignId,
                            publishedDelta = 1,
                            nextRunAtMillis = System.currentTimeMillis() + 24 * 3600_000L
                        )
                    }
                }
                _activePostPreview.value = null
                _avatarState.value = AgentAvatarState(
                    mood = AgentMood.HAPPY,
                    headline = "¡Listo en ${format.shortLabel}!",
                    subtext = if (format == PostFormat.REVOLICO) {
                        "Título y descripción copiados. Pégalos en revolico.com."
                    } else if (openedDirectApp) {
                        "Solo pega el texto y publica. Anota a quienes te escriban."
                    } else {
                        "Texto copiado. Elige la app y publica."
                    }
                )
                _bannerMessage.value = if (format == PostFormat.REVOLICO) {
                    "¡Texto para Revolico copiado! Pega título y descripción en Revolico."
                } else {
                    "¡Texto para ${format.shortLabel} copiado! Pega y publica."
                }
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "No se pudo abrir para publicar."
            }
        }
    }

    fun launchQuickMomentCampaign(
        context: Context,
        momentTitle: String,
        goal: CampaignGoal,
        hour: Int,
        minute: Int,
        tone: CopyTone
    ) {
        val products = (_catalogState.value as? UiState.Success)?.data.orEmpty()
        if (products.isEmpty()) {
            _bannerMessage.value = "Espera a que sincronice el catálogo de TiendaMax."
            return
        }
        viewModelScope.launch {
            val recentIds = campaignRepository.getRecentPosts(6).take(3).map { it.productId }.toSet()
            val keywords = when (goal) {
                CampaignGoal.ENERGY_HOME -> listOf("INVERSOR", "BATER", "SOLAR", "PLANTA", "VENTILADOR")
                CampaignGoal.FLASH_SALE -> listOf("VENTILADOR", "AIRE", "NEVERA", "INVERSOR", "REFRIG")
                CampaignGoal.HIGH_COMMISSION -> emptyList()
                CampaignGoal.DAILY_BESTSELLERS -> emptyList()
            }
            val matched = products
                .filter { it.id !in recentIds }
                .filter { prod ->
                    keywords.isEmpty() || keywords.any { kw ->
                        prod.nombre.contains(kw, ignoreCase = true) ||
                            prod.categoria.contains(kw, ignoreCase = true)
                    }
                }
                .ifEmpty { products.filter { it.id !in recentIds } }
                .ifEmpty { products }
                .sortedByDescending { if (goal == CampaignGoal.HIGH_COMMISSION) it.comision else it.descuento.toDouble() }
                .take(4)

            createAutomatedCampaign(
                context = context,
                title = momentTitle,
                goal = goal,
                cadence = CampaignCadence.DAILY,
                hour = hour,
                minute = minute,
                tone = tone,
                selectedProducts = matched
            )
        }
    }

    fun createAutomatedCampaign(
        context: Context,
        title: String,
        goal: CampaignGoal,
        cadence: CampaignCadence,
        hour: Int,
        minute: Int,
        tone: CopyTone,
        selectedProducts: List<TiendaMaxProduct>
    ) {
        if (selectedProducts.isEmpty()) {
            _bannerMessage.value = "Selecciona al menos 1 solución de TiendaMax."
            return
        }
        viewModelScope.launch {
            _avatarState.value = AgentAvatarState(
                mood = AgentMood.PLAY,
                headline = "Activando campaña con llamada...",
                subtext = "Te llamaré automáticamente a las %02d:%02d para publicar en Facebook.".format(hour, minute)
            )

            val nextRunMillis = computeNextRunMillis(hour, minute)
            val cleanTitle = title.trim().ifBlank { "${goal.label} • La Habana" }.take(80)
            val campaign = Campaign(
                title = cleanTitle,
                goal = goal.name,
                cadence = cadence.name,
                preferredHour = hour,
                preferredMinute = minute,
                tone = tone.name,
                status = CampaignStatus.ACTIVE.name,
                productSlugs = selectedProducts.map { it.slug.ifBlank { it.id.toString() } }.take(20),
                productNames = selectedProducts.map { it.nombre.take(80) }.take(20),
                postsGeneratedCount = 1,
                postsPublishedCount = 0,
                nextRunAtMillis = nextRunMillis
            )

            val createResult = campaignRepository.createCampaign(campaign)
            createResult.onSuccess { campaignId ->
                val recentPosts = campaignRepository.getRecentPosts(6)
                val recentIds = recentPosts.take(3).map { it.productId }.toSet()
                val leadProduct = pickNonRepeatingProduct(selectedProducts, recentIds) ?: selectedProducts.first()
                var createdPostId = ""
                var solutionPitch = leadProduct.nombre

                val aiResult = aiService.generateFacebookPost(
                    product = leadProduct,
                    tone = tone,
                    goal = goal,
                    marketConfig = marketConfigState.value,
                    feedbackLearningContext = buildFeedbackLearningSummary(recentPosts)
                )
                aiResult.onSuccess { draft ->
                    solutionPitch = draft.solutionHeadline
                    val post = draft.toScheduledPost(
                        product = leadProduct,
                        campaignId = campaignId,
                        tone = tone,
                        status = PostStatus.SCHEDULED,
                        scheduledAtMillis = nextRunMillis
                    )
                    createdPostId = campaignRepository.createScheduledPost(post).getOrDefault("")
                }

                CampaignScheduler.scheduleAgentCall(
                    context = context,
                    workKey = campaignId,
                    campaignTitle = cleanTitle,
                    solutionPitch = solutionPitch,
                    postId = createdPostId,
                    triggerAtMillis = nextRunMillis
                )

                _avatarState.value = AgentAvatarState(
                    mood = AgentMood.HAPPY,
                    headline = "¡Campaña activada con llamada!",
                    subtext = "MaxBot te llamará a las %02d:%02d con tu anuncio listo.".format(hour, minute)
                )
                _bannerMessage.value = "Campaña '$cleanTitle' activada."
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "No se pudo crear la campaña."
            }
        }
    }

    fun toggleCampaignStatus(context: Context, campaign: Campaign) {
        viewModelScope.launch {
            val next = if (campaign.parsedStatus == CampaignStatus.ACTIVE) {
                CampaignStatus.PAUSED
            } else {
                CampaignStatus.ACTIVE
            }
            campaignRepository.updateCampaignStatus(campaign.id, next).onSuccess {
                if (next == CampaignStatus.PAUSED) {
                    CampaignScheduler.cancelAgentCall(context, campaign.id)
                    _avatarState.value = AgentAvatarState(
                        mood = AgentMood.SIT,
                        headline = "Campaña en pausa",
                        subtext = "'${campaign.title}' esperará hasta que la reactives."
                    )
                } else {
                    val nextRun = computeNextRunMillis(campaign.preferredHour, campaign.preferredMinute)
                    CampaignScheduler.scheduleAgentCall(
                        context = context,
                        workKey = campaign.id,
                        campaignTitle = campaign.title,
                        solutionPitch = campaign.productNames.firstOrNull() ?: "Solución TiendaMax",
                        triggerAtMillis = nextRun
                    )
                    _avatarState.value = AgentAvatarState(
                        mood = AgentMood.HAPPY,
                        headline = "¡Llamadas reactivadas!",
                        subtext = "'${campaign.title}' te avisará a las %02d:%02d.".format(
                            campaign.preferredHour,
                            campaign.preferredMinute
                        )
                    )
                }
            }
        }
    }

    fun generateNextPostForCampaign(campaign: Campaign, products: List<TiendaMaxProduct>) {
        if (products.isEmpty()) return
        viewModelScope.launch {
            val recentIds = campaignRepository.getRecentPosts(6).take(3).map { it.productId }.toSet()
            val campaignProducts = campaign.productSlugs.mapNotNull { slugOrId ->
                products.firstOrNull { it.slug == slugOrId || it.id.toString() == slugOrId }
            }.ifEmpty { products }

            val freshCandidates = campaignProducts.filter { it.id !in recentIds }
            val pool = freshCandidates.ifEmpty { campaignProducts }
            val nextIndex = campaign.postsGeneratedCount % pool.size
            val matchedProduct = pool[nextIndex]

            val nextRun = System.currentTimeMillis() + campaign.parsedCadence.intervalHours * 3600_000L
            generateSolutionPost(
                product = matchedProduct,
                tone = campaign.parsedTone,
                goal = campaign.parsedGoal,
                campaignId = campaign.id,
                scheduledAtMillis = System.currentTimeMillis()
            )
            campaignRepository.incrementCampaignMetrics(
                campaignId = campaign.id,
                generatedDelta = 1,
                nextRunAtMillis = nextRun
            )
        }
    }

    fun deleteCampaign(context: Context, campaignId: String) {
        viewModelScope.launch {
            CampaignScheduler.cancelAgentCall(context, campaignId)
            campaignRepository.deleteCampaign(campaignId)
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            campaignRepository.deleteScheduledPost(postId)
        }
    }

    private fun pickNonRepeatingProduct(
        products: List<TiendaMaxProduct>,
        recentIds: Set<Long>
    ): TiendaMaxProduct? {
        return products.firstOrNull { it.id !in recentIds } ?: products.firstOrNull()
    }

    private fun buildFeedbackLearningSummary(recentPosts: List<ScheduledPost>): String {
        val withFeedback = recentPosts.filter { it.parsedOutcome != PostOutcome.NONE }
        if (withFeedback.isEmpty()) return ""
        return withFeedback.take(6).joinToString("; ") { post ->
            "${post.solutionHeadline.ifBlank { post.productName }} -> ${post.parsedOutcome.label}"
        }
    }

    private fun computeNextRunMillis(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis() + 60_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun GeneratedFacebookPostDraft.toScheduledPost(
        product: TiendaMaxProduct,
        campaignId: String,
        tone: CopyTone,
        status: PostStatus,
        scheduledAtMillis: Long = System.currentTimeMillis()
    ): ScheduledPost = ScheduledPost(
        campaignId = campaignId,
        productId = product.id,
        productName = product.nombre,
        productPrice = product.precioActual,
        productImageUrl = product.primaryImageUrl,
        extraImageUrls = product.imagenes.filter { it.isNotBlank() }.distinct().take(4),
        productUrl = product.productUrl,
        commissionUsd = product.comision,
        solutionHeadline = solutionHeadline,
        hook = hook,
        body = body,
        cta = cta,
        hashtags = hashtags,
        marketplaceTitle = marketplaceTitle,
        marketplaceDescription = marketplaceDescription,
        whatsappStatusCopy = whatsappStatusCopy,
        diasporaCopy = diasporaCopy,
        reelsScript = reelsScript,
        replyPrice = replyPrice,
        replyDelivery = replyDelivery,
        replyWarranty = replyWarranty,
        outcome = PostOutcome.NONE.name,
        bestTimeHint = bestTimeHint,
        tone = tone.name,
        status = status.name,
        scheduledAtMillis = scheduledAtMillis
    )

    private companion object {
        const val TAG = "MarketingVM"
        const val STALE_AFTER_MILLIS = 15 * 60 * 1000L
        const val MAX_COLLAGE_PRODUCTS = 4
    }
}
