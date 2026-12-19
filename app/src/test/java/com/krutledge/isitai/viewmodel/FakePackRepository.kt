package com.krutledge.isitai.viewmodel

import com.krutledge.isitai.data.model.ContentItem
import com.krutledge.isitai.data.model.DownloadState
import com.krutledge.isitai.data.model.PackMetadata
import com.krutledge.isitai.data.repository.PackRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakePackRepository : PackRepository {
    var availablePacks: List<PackMetadata> = emptyList()
    var installedPackIds: MutableSet<String> = mutableSetOf()
    var downloadFlows: MutableMap<String, Flow<DownloadState>> = mutableMapOf()
    var deletedPackIds: MutableList<String> = mutableListOf()
    var loadError: Exception? = null

    override suspend fun getAvailablePacks(): List<PackMetadata> {
        loadError?.let { throw it }
        return availablePacks
    }

    override fun downloadPack(packId: String): Flow<DownloadState> {
        return downloadFlows[packId] ?: flowOf()
    }

    override suspend fun deletePack(packId: String) {
        deletedPackIds.add(packId)
        installedPackIds.remove(packId)
    }

    override fun isInstalled(packId: String): Boolean = packId in installedPackIds

    override fun getInstalledPackIds(): List<String> = installedPackIds.toList()

    override fun getPackContent(packId: String): List<ContentItem> = emptyList()
}
