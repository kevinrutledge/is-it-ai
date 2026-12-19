package com.krutledge.isitai.data.repository

import android.content.Context
import com.krutledge.isitai.data.local.FileDownloader
import com.krutledge.isitai.data.model.ContentItem
import com.krutledge.isitai.data.model.DownloadState
import com.krutledge.isitai.data.model.PackMetadata
import com.krutledge.isitai.data.remote.ContentApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val PACK_ID_PATTERN = Regex("^[A-Za-z0-9_-]+$")

internal fun validatePackId(packId: String): String {
    require(PACK_ID_PATTERN.matches(packId)) { "Invalid pack identifier: $packId" }
    return packId
}

internal fun resolveContainedFile(baseDir: File, relativePath: String): File {
    val candidate = File(relativePath)
    require(!candidate.isAbsolute) { "Absolute paths are not permitted: $relativePath" }
    val canonicalBase = baseDir.canonicalFile
    val resolved = File(canonicalBase, relativePath).canonicalFile
    val basePrefix = canonicalBase.path.trimEnd(File.separatorChar) + File.separatorChar
    require(resolved.path.startsWith(basePrefix)) { "Path escapes target directory: $relativePath" }
    return resolved
}

class PackRepositoryImpl(
    private val apiService: ContentApiService,
    private val fileDownloader: FileDownloader,
    private val context: Context,
    private val baseUrl: String
) : PackRepository {
    private val packsDir: File get() = File(context.filesDir, "packs")
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun getAvailablePacks(): List<PackMetadata> {
        return apiService.getPackManifest()
    }

    override fun downloadPack(packId: String): Flow<DownloadState> = flow {
        val safePackId = validatePackId(packId)
        val tempDir = File(packsDir, "${safePackId}_temp")
        val finalDir = File(packsDir, safePackId)
        try {
            tempDir.mkdirs()
            File(tempDir, "images").mkdirs()

            val items = apiService.getPackContent(safePackId)
            val total = items.size + 1

            emit(DownloadState.Downloading(current = 0, total = total))

            val manifestJson = json.encodeToString(items)
            File(tempDir, "manifest.json").writeText(manifestJson)
            emit(DownloadState.Downloading(current = 1, total = total))

            items.forEachIndexed { index, item ->
                val imageUrl = "${baseUrl}packs/$safePackId/${item.filename}"
                val destination = resolveContainedFile(tempDir, item.filename)
                destination.parentFile?.mkdirs()
                fileDownloader.downloadFile(imageUrl, destination)
                emit(DownloadState.Downloading(current = index + 2, total = total))
            }

            finalDir.deleteRecursively()
            if (!tempDir.renameTo(finalDir)) {
                tempDir.deleteRecursively()
                emit(DownloadState.Error("Failed to install pack"))
                return@flow
            }
            emit(DownloadState.Installed)
        } catch (e: Exception) {
            tempDir.deleteRecursively()
            emit(DownloadState.Error(e.message ?: "Download failed"))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun deletePack(packId: String) {
        val safePackId = validatePackId(packId)
        val packDir = File(packsDir, safePackId)
        packDir.deleteRecursively()
    }

    override fun isInstalled(packId: String): Boolean {
        val safePackId = try {
            validatePackId(packId)
        } catch (_: IllegalArgumentException) {
            return false
        }
        return File(packsDir, "$safePackId/manifest.json").exists()
    }

    override fun getInstalledPackIds(): List<String> {
        val dir = packsDir
        if (!dir.exists()) return emptyList()
        val dirs = dir.listFiles() ?: return emptyList()
        dirs.filter { it.isDirectory && it.name.endsWith("_temp") }
            .forEach { it.deleteRecursively() }
        return dirs
            .filter { it.isDirectory && !it.name.endsWith("_temp") && File(it, "manifest.json").exists() }
            .map { it.name }
    }

    override fun getPackContent(packId: String): List<ContentItem> {
        val safePackId = validatePackId(packId)
        val manifestFile = File(packsDir, "$safePackId/manifest.json")
        if (!manifestFile.exists()) return emptyList()
        val text = manifestFile.readText()
        return json.decodeFromString(text)
    }
}
