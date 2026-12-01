package com.example

import com.example.automation.AppUpdateManager
import com.example.data.local.MarketConfigEntity
import com.example.data.model.MarketConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun normalizeGithubRepo_handlesUrlsAndSlugs() {
        assertEquals("julio/maxbot-ads", AppUpdateManager.normalizeGithubRepo("julio/maxbot-ads"))
        assertEquals("julio/maxbot-ads", AppUpdateManager.normalizeGithubRepo("https://github.com/julio/maxbot-ads"))
        assertEquals("julio/maxbot-ads", AppUpdateManager.normalizeGithubRepo("https://github.com/julio/maxbot-ads.git"))
        assertEquals("julio/maxbot-ads", AppUpdateManager.normalizeGithubRepo("github.com/julio/maxbot-ads/releases"))
        assertEquals("", AppUpdateManager.normalizeGithubRepo("invalid"))
        assertEquals("", AppUpdateManager.normalizeGithubRepo(""))
    }

    @Test
    fun isRemoteVersionNewer_comparesVersionCodeAndTags() {
        assertTrue(
            AppUpdateManager.isRemoteVersionNewer(
                remoteTag = "v1.1",
                remoteVersionCode = 2,
                currentVersionName = "1.0",
                currentVersionCode = 1
            )
        )
        assertFalse(
            AppUpdateManager.isRemoteVersionNewer(
                remoteTag = "v1.1",
                remoteVersionCode = 2,
                currentVersionName = "1.1",
                currentVersionCode = 2
            )
        )
        assertTrue(
            AppUpdateManager.isRemoteVersionNewer(
                remoteTag = "v1.10",
                remoteVersionCode = null,
                currentVersionName = "1.2",
                currentVersionCode = 2
            )
        )
        assertFalse(
            AppUpdateManager.isRemoteVersionNewer(
                remoteTag = "v1.0",
                remoteVersionCode = null,
                currentVersionName = "1.0",
                currentVersionCode = 1
            )
        )
    }

    @Test
    fun marketConfigEntity_preservesGithubRepo() {
        val domain = MarketConfig(cupPerUsd = 330.0, githubRepo = "julio/maxbot-ads")
        val entity = MarketConfigEntity.fromDomain(domain)
        val restored = entity.toDomain()
        assertEquals("julio/maxbot-ads", restored.githubRepo)
        assertEquals(330.0, restored.cupPerUsd, 0.01)
    }
}
