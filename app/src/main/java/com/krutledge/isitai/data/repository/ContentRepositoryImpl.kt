package com.krutledge.isitai.data.repository

import android.content.Context
import com.krutledge.isitai.data.model.ContentItem
import com.krutledge.isitai.data.remote.ContentApiService
import kotlinx.serialization.json.Json
import java.io.File

class ContentRepositoryImpl(
    private val apiService: ContentApiService,
    private val context: Context
) : ContentRepository {
    private val json = Json { ignoreUnknownKeys = true }
    override suspend fun getContent(): List<ContentItem> {
        return try {
            apiService.getContentManifest()
        } catch (_: Exception) {
            loadFromAssets()
        }
    }

    override suspend fun getContent(selectedPackIds: Set<String>): List<ContentItem> {
        val coreItems = getContent()
        val downloadedItems = selectedPackIds
            .filter { it != "core" }
            .flatMap { packId -> loadPackFromDisk(packId) }
        return coreItems + downloadedItems
    }

    override fun resolveImageUrl(item: ContentItem): String {
        return if (item.packageId == "core") {
            "file:///android_asset/${item.filename}"
        } else {
            val packFile = File(context.filesDir, "packs/${item.packageId}/${item.filename}")
            "file://${packFile.absolutePath}"
        }
    }

    private fun loadFromAssets(): List<ContentItem> {
        val raw = context.assets.open("content.json")
            .bufferedReader().use { it.readText() }
        return json.decodeFromString(raw)
    }

    private fun loadPackFromDisk(packId: String): List<ContentItem> {
        val safePackId = try {
            validatePackId(packId)
        } catch (_: IllegalArgumentException) {
            return emptyList()
        }
        val manifestFile = File(context.filesDir, "packs/$safePackId/manifest.json")
        if (!manifestFile.exists()) return emptyList()
        return try {
            json.decodeFromString(manifestFile.readText())
        } catch (_: Exception) {
            emptyList()
        }
    }
}
