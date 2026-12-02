package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Campaign
import com.example.data.model.CampaignStatus
import com.example.data.model.ClientLead
import com.example.data.model.CurrencyDisplay
import com.example.data.model.LeadStage
import com.example.data.model.MarketConfig
import com.example.data.model.PostOutcome
import com.example.data.model.PostStatus
import com.example.data.model.ScheduledPost
import com.example.data.model.TiendaMaxProduct
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private const val LIST_SEPARATOR = "\u001F"

@Entity(tableName = "campaigns")
data class CampaignEntity(
    @PrimaryKey val id: String,
    val title: String,
    val goal: String,
    val cadence: String,
    val preferredHour: Int,
    val preferredMinute: Int,
    val tone: String,
    val status: String,
    val productSlugsRaw: String,
    val productNamesRaw: String,
    val postsGeneratedCount: Int,
    val postsPublishedCount: Int,
    val nextRunAtMillis: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): Campaign = Campaign(
        id = id,
        title = title,
        goal = goal,
        cadence = cadence,
        preferredHour = preferredHour,
        preferredMinute = preferredMinute,
        tone = tone,
        status = status,
        productSlugs = productSlugsRaw.split(LIST_SEPARATOR).filter { it.isNotBlank() },
        productNames = productNamesRaw.split(LIST_SEPARATOR).filter { it.isNotBlank() },
        postsGeneratedCount = postsGeneratedCount,
        postsPublishedCount = postsPublishedCount,
        nextRunAtMillis = nextRunAtMillis,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(c: Campaign, idOverride: String = c.id): CampaignEntity = CampaignEntity(
            id = idOverride,
            title = c.title,
            goal = c.goal,
            cadence = c.cadence,
            preferredHour = c.preferredHour,
            preferredMinute = c.preferredMinute,
            tone = c.tone,
            status = c.status,
            productSlugsRaw = c.productSlugs.joinToString(LIST_SEPARATOR),
            productNamesRaw = c.productNames.joinToString(LIST_SEPARATOR),
            postsGeneratedCount = c.postsGeneratedCount,
            postsPublishedCount = c.postsPublishedCount,
            nextRunAtMillis = c.nextRunAtMillis,
            createdAtMillis = c.createdAtMillis,
            updatedAtMillis = c.updatedAtMillis
        )
    }
}

@Entity(tableName = "scheduled_posts")
data class ScheduledPostEntity(
    @PrimaryKey val id: String,
    val campaignId: String,
    val productId: Long,
    val productName: String,
    val productPrice: Double,
    val productImageUrl: String,
    val extraImageUrlsRaw: String = "",
    val productUrl: String,
    val commissionUsd: Double,
    val isCombo: Boolean = false,
    val comboSummary: String = "",
    val solutionHeadline: String,
    val hook: String,
    val body: String,
    val cta: String,
    val hashtagsRaw: String,
    val marketplaceTitle: String = "",
    val marketplaceDescription: String = "",
    val whatsappStatusCopy: String = "",
    val diasporaCopy: String = "",
    val reelsScript: String = "",
    val replyPrice: String = "",
    val replyDelivery: String = "",
    val replyWarranty: String = "",
    val outcome: String = PostOutcome.NONE.name,
    val bestTimeHint: String,
    val tone: String,
    val status: String,
    val scheduledAtMillis: Long,
    val createdAtMillis: Long
) {
    fun toDomain(): ScheduledPost = ScheduledPost(
        id = id,
        campaignId = campaignId,
        productId = productId,
        productName = productName,
        productPrice = productPrice,
        productImageUrl = productImageUrl,
        extraImageUrls = extraImageUrlsRaw.split(LIST_SEPARATOR).filter { it.isNotBlank() },
        productUrl = productUrl,
        commissionUsd = commissionUsd,
        isCombo = isCombo,
        comboSummary = comboSummary,
        solutionHeadline = solutionHeadline,
        hook = hook,
        body = body,
        cta = cta,
        hashtags = hashtagsRaw.split(LIST_SEPARATOR).filter { it.isNotBlank() },
        marketplaceTitle = marketplaceTitle,
        marketplaceDescription = marketplaceDescription,
        whatsappStatusCopy = whatsappStatusCopy,
        diasporaCopy = diasporaCopy,
        reelsScript = reelsScript,
        replyPrice = replyPrice,
        replyDelivery = replyDelivery,
        replyWarranty = replyWarranty,
        outcome = outcome,
        bestTimeHint = bestTimeHint,
        tone = tone,
        status = status,
        scheduledAtMillis = scheduledAtMillis,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(p: ScheduledPost, idOverride: String = p.id): ScheduledPostEntity =
            ScheduledPostEntity(
                id = idOverride,
                campaignId = p.campaignId,
                productId = p.productId,
                productName = p.productName,
                productPrice = p.productPrice,
                productImageUrl = p.productImageUrl,
                extraImageUrlsRaw = p.extraImageUrls.joinToString(LIST_SEPARATOR),
                productUrl = p.productUrl,
                commissionUsd = p.commissionUsd,
                isCombo = p.isCombo,
                comboSummary = p.comboSummary,
                solutionHeadline = p.solutionHeadline,
                hook = p.hook,
                body = p.body,
                cta = p.cta,
                hashtagsRaw = p.hashtags.joinToString(LIST_SEPARATOR),
                marketplaceTitle = p.marketplaceTitle,
                marketplaceDescription = p.marketplaceDescription,
                whatsappStatusCopy = p.whatsappStatusCopy,
                diasporaCopy = p.diasporaCopy,
                reelsScript = p.reelsScript,
                replyPrice = p.replyPrice,
                replyDelivery = p.replyDelivery,
                replyWarranty = p.replyWarranty,
                outcome = p.outcome,
                bestTimeHint = p.bestTimeHint,
                tone = p.tone,
                status = p.status,
                scheduledAtMillis = p.scheduledAtMillis,
                createdAtMillis = p.createdAtMillis
            )
    }
}

@Entity(tableName = "market_config")
data class MarketConfigEntity(
    @PrimaryKey val id: Int = 1,
// Valor inicial; se actualiza solo desde tiendamax.org/config.json (tasaMN).
    val cupPerUsd: Double = 985.0,
    val mlcPerUsd: Double = 1.15,
    val preferredCurrency: String = CurrencyDisplay.USD_AND_CUP.name,
    val favoriteGroupsRaw: String = "",
    val githubRepo: String = ""
) {
    fun toDomain(): MarketConfig = MarketConfig(
        cupPerUsd = cupPerUsd,
        mlcPerUsd = mlcPerUsd,
        preferredCurrency = CurrencyDisplay.entries.firstOrNull { it.name == preferredCurrency }
            ?: CurrencyDisplay.USD_AND_CUP,
        favoriteGroups = favoriteGroupsRaw.split(LIST_SEPARATOR).filter { it.isNotBlank() }
            .ifEmpty { MarketConfig().favoriteGroups },
        githubRepo = githubRepo
    )

    companion object {
        fun fromDomain(config: MarketConfig): MarketConfigEntity = MarketConfigEntity(
            id = 1,
            cupPerUsd = config.cupPerUsd,
            mlcPerUsd = config.mlcPerUsd,
            preferredCurrency = config.preferredCurrency.name,
            favoriteGroupsRaw = config.favoriteGroups.joinToString(LIST_SEPARATOR),
            githubRepo = config.githubRepo
        )
    }
}

@Entity(tableName = "cached_catalog")
data class CachedCatalogEntity(
    @PrimaryKey val id: Int = 1,
    val productsJson: String,
    val syncedAtMillis: Long
)

@Entity(tableName = "client_leads")
data class ClientLeadEntity(
    @PrimaryKey val id: String,
    val name: String,
    val contact: String,
    val municipality: String,
    val solutionTitle: String,
    val productId: Long,
    val estimatedCommissionUsd: Double,
    val stage: String,
    val notes: String,
    val followUpAtMillis: Long,
    val createdAtMillis: Long
) {
    fun toDomain(): ClientLead = ClientLead(
        id = id,
        name = name,
        contact = contact,
        municipality = municipality,
        solutionTitle = solutionTitle,
        productId = productId,
        estimatedCommissionUsd = estimatedCommissionUsd,
        stage = stage,
        notes = notes,
        followUpAtMillis = followUpAtMillis,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(lead: ClientLead, idOverride: String = lead.id): ClientLeadEntity =
            ClientLeadEntity(
                id = idOverride,
                name = lead.name,
                contact = lead.contact,
                municipality = lead.municipality,
                solutionTitle = lead.solutionTitle,
                productId = lead.productId,
                estimatedCommissionUsd = lead.estimatedCommissionUsd,
                stage = lead.stage,
                notes = lead.notes,
                followUpAtMillis = lead.followUpAtMillis,
                createdAtMillis = lead.createdAtMillis
            )
    }
}

@Dao
interface MarketingDao {
    @Query("SELECT * FROM campaigns ORDER BY nextRunAtMillis DESC")
    fun observeCampaigns(): Flow<List<CampaignEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaign(entity: CampaignEntity)

    @Query("UPDATE campaigns SET status = :status, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateCampaignStatus(id: String, status: String, updatedAt: Long)

    @Query(
        "UPDATE campaigns SET postsGeneratedCount = postsGeneratedCount + :genDelta, " +
            "postsPublishedCount = postsPublishedCount + :pubDelta, " +
            "nextRunAtMillis = :nextRunAt, updatedAtMillis = :updatedAt WHERE id = :id"
    )
    suspend fun incrementCampaignMetrics(
        id: String,
        genDelta: Int,
        pubDelta: Int,
        nextRunAt: Long,
        updatedAt: Long
    )

    @Query("DELETE FROM campaigns WHERE id = :id")
    suspend fun deleteCampaign(id: String)

    @Query("SELECT * FROM scheduled_posts ORDER BY scheduledAtMillis DESC")
    fun observeScheduledPosts(): Flow<List<ScheduledPostEntity>>

    @Query("SELECT * FROM scheduled_posts ORDER BY createdAtMillis DESC LIMIT :limit")
    suspend fun getRecentPosts(limit: Int): List<ScheduledPostEntity>

    @Query("SELECT * FROM scheduled_posts WHERE id = :id LIMIT 1")
    suspend fun getPostById(id: String): ScheduledPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScheduledPost(entity: ScheduledPostEntity)

    @Query(
        "UPDATE scheduled_posts SET hook = :hook, body = :body, cta = :cta, hashtagsRaw = :hashtagsRaw " +
            "WHERE id = :id"
    )
    suspend fun updateScheduledPostCopy(
        id: String,
        hook: String,
        body: String,
        cta: String,
        hashtagsRaw: String
    )

    @Query("UPDATE scheduled_posts SET status = :status WHERE id = :id")
    suspend fun updateScheduledPostStatus(id: String, status: String)

    @Query("UPDATE scheduled_posts SET outcome = :outcome WHERE id = :id")
    suspend fun updateScheduledPostOutcome(id: String, outcome: String)

    @Query("DELETE FROM scheduled_posts WHERE id = :id")
    suspend fun deleteScheduledPost(id: String)

    @Query("SELECT * FROM market_config WHERE id = 1 LIMIT 1")
    fun observeMarketConfig(): Flow<MarketConfigEntity?>

    @Query("SELECT * FROM market_config WHERE id = 1 LIMIT 1")
    suspend fun getMarketConfigOnce(): MarketConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMarketConfig(entity: MarketConfigEntity)

    @Query("SELECT * FROM cached_catalog WHERE id = 1 LIMIT 1")
    suspend fun getCachedCatalog(): CachedCatalogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCachedCatalog(entity: CachedCatalogEntity)

    @Query("SELECT * FROM client_leads ORDER BY createdAtMillis DESC")
    fun observeClientLeads(): Flow<List<ClientLeadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClientLead(entity: ClientLeadEntity)

    @Query("UPDATE client_leads SET stage = :stage WHERE id = :id")
    suspend fun updateClientLeadStage(id: String, stage: String)

    @Query("UPDATE client_leads SET followUpAtMillis = :followUpAtMillis WHERE id = :id")
    suspend fun updateClientLeadFollowUp(id: String, followUpAtMillis: Long)

    @Query("DELETE FROM client_leads WHERE id = :id")
    suspend fun deleteClientLead(id: String)
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN marketplaceTitle TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN marketplaceDescription TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN whatsappStatusCopy TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN replyPrice TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN replyDelivery TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN replyWarranty TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN outcome TEXT NOT NULL DEFAULT 'NONE'")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS market_config (
                id INTEGER NOT NULL PRIMARY KEY,
                cupPerUsd REAL NOT NULL,
                mlcPerUsd REAL NOT NULL,
                preferredCurrency TEXT NOT NULL,
                favoriteGroupsRaw TEXT NOT NULL
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN extraImageUrlsRaw TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN isCombo INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN comboSummary TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN diasporaCopy TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scheduled_posts ADD COLUMN reelsScript TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cached_catalog (
                id INTEGER NOT NULL PRIMARY KEY,
                productsJson TEXT NOT NULL,
                syncedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS client_leads (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                contact TEXT NOT NULL,
                municipality TEXT NOT NULL,
                solutionTitle TEXT NOT NULL,
                productId INTEGER NOT NULL,
                estimatedCommissionUsd REAL NOT NULL,
                stage TEXT NOT NULL,
                notes TEXT NOT NULL,
                followUpAtMillis INTEGER NOT NULL,
                createdAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE market_config ADD COLUMN githubRepo TEXT NOT NULL DEFAULT ''")
    }
}

@Database(
    entities = [
        CampaignEntity::class,
        ScheduledPostEntity::class,
        MarketConfigEntity::class,
        CachedCatalogEntity::class,
        ClientLeadEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MarketingDatabase : RoomDatabase() {
    abstract fun marketingDao(): MarketingDao

    companion object {
        @Volatile
        private var INSTANCE: MarketingDatabase? = null

        fun getInstance(context: Context): MarketingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MarketingDatabase::class.java,
                    "maxbot_marketing.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class LocalCampaignRepository(private val dao: MarketingDao) {
    private val moshi: Moshi by lazy {
        Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }
    private val catalogListType = Types.newParameterizedType(List::class.java, TiendaMaxProduct::class.java)
    private val catalogAdapter by lazy { moshi.adapter<List<TiendaMaxProduct>>(catalogListType) }

    fun observeCampaigns(): Flow<List<Campaign>> =
        dao.observeCampaigns().map { list -> list.map { it.toDomain() } }

    fun observeScheduledPosts(): Flow<List<ScheduledPost>> =
        dao.observeScheduledPosts().map { list -> list.map { it.toDomain() } }

    fun observeMarketConfig(): Flow<MarketConfig> =
        dao.observeMarketConfig().map { it?.toDomain() ?: MarketConfig() }

    fun observeClientLeads(): Flow<List<ClientLead>> =
        dao.observeClientLeads().map { list -> list.map { it.toDomain() } }

    suspend fun getMarketConfigOnce(): MarketConfig =
        dao.getMarketConfigOnce()?.toDomain() ?: MarketConfig()

    suspend fun saveMarketConfig(config: MarketConfig): Result<Unit> = runCatching {
        dao.upsertMarketConfig(MarketConfigEntity.fromDomain(config))
    }

    suspend fun cacheCatalogProducts(products: List<TiendaMaxProduct>): Result<Long> = runCatching {
        val now = System.currentTimeMillis()
        val json = catalogAdapter.toJson(products)
        dao.saveCachedCatalog(CachedCatalogEntity(id = 1, productsJson = json, syncedAtMillis = now))
        now
    }

    suspend fun getCachedCatalogProducts(): Pair<List<TiendaMaxProduct>, Long>? = runCatching {
        val cached = dao.getCachedCatalog() ?: return@runCatching null
        // El caché viejo puede traer productos agotados: solo se devuelven
        // los que tienen stock (las tarjetas digitales tampoco se muestran).
        val items = catalogAdapter.fromJson(cached.productsJson).orEmpty()
            .filter { it.stock > 0 && !it.digital }
        if (items.isEmpty()) null else items to cached.syncedAtMillis
    }.getOrNull()

    suspend fun createOrUpdateLead(lead: ClientLead): Result<String> = runCatching {
        val id = lead.id.ifBlank { UUID.randomUUID().toString() }
        dao.upsertClientLead(ClientLeadEntity.fromDomain(lead, idOverride = id))
        id
    }

    suspend fun updateLeadStage(leadId: String, stage: LeadStage): Result<Unit> = runCatching {
        dao.updateClientLeadStage(leadId, stage.name)
    }

    suspend fun updateLeadFollowUp(leadId: String, followUpAtMillis: Long): Result<Unit> = runCatching {
        dao.updateClientLeadFollowUp(leadId, followUpAtMillis)
    }

    suspend fun deleteLead(leadId: String): Result<Unit> = runCatching {
        dao.deleteClientLead(leadId)
    }

    suspend fun getRecentPosts(limit: Int = 12): List<ScheduledPost> =
        dao.getRecentPosts(limit).map { it.toDomain() }

    suspend fun getPostById(postId: String): ScheduledPost? =
        dao.getPostById(postId)?.toDomain()

    suspend fun createCampaign(campaign: Campaign): Result<String> = runCatching {
        val id = campaign.id.ifBlank { UUID.randomUUID().toString() }
        dao.upsertCampaign(CampaignEntity.fromDomain(campaign, idOverride = id))
        id
    }

    suspend fun updateCampaignStatus(campaignId: String, status: CampaignStatus): Result<Unit> =
        runCatching {
            dao.updateCampaignStatus(campaignId, status.name, System.currentTimeMillis())
        }

    suspend fun incrementCampaignMetrics(
        campaignId: String,
        generatedDelta: Int = 0,
        publishedDelta: Int = 0,
        nextRunAtMillis: Long
    ): Result<Unit> = runCatching {
        dao.incrementCampaignMetrics(
            id = campaignId,
            genDelta = generatedDelta,
            pubDelta = publishedDelta,
            nextRunAt = nextRunAtMillis,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteCampaign(campaignId: String): Result<Unit> = runCatching {
        dao.deleteCampaign(campaignId)
    }

    suspend fun createScheduledPost(post: ScheduledPost): Result<String> = runCatching {
        val id = post.id.ifBlank { UUID.randomUUID().toString() }
        dao.upsertScheduledPost(ScheduledPostEntity.fromDomain(post, idOverride = id))
        id
    }

    suspend fun updateScheduledPostCopy(
        postId: String,
        hook: String,
        body: String,
        cta: String,
        hashtags: List<String>
    ): Result<Unit> = runCatching {
        dao.updateScheduledPostCopy(
            id = postId,
            hook = hook.trim(),
            body = body.trim(),
            cta = cta.trim(),
            hashtagsRaw = hashtags.joinToString(LIST_SEPARATOR)
        )
    }

    suspend fun updateScheduledPostStatus(postId: String, status: PostStatus): Result<Unit> =
        runCatching {
            dao.updateScheduledPostStatus(postId, status.name)
        }

    suspend fun updateScheduledPostOutcome(postId: String, outcome: PostOutcome): Result<Unit> =
        runCatching {
            dao.updateScheduledPostOutcome(postId, outcome.name)
        }

    suspend fun deleteScheduledPost(postId: String): Result<Unit> = runCatching {
        dao.deleteScheduledPost(postId)
    }
}
