package com.krutledge.isitai.viewmodel

import com.krutledge.isitai.data.model.ContentItem
import com.krutledge.isitai.data.model.DownloadState
import com.krutledge.isitai.data.model.PackMetadata
import com.krutledge.isitai.testutil.FakeContentRepository
import com.krutledge.isitai.testutil.FakeUserPreferencesRepository
import com.krutledge.isitai.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PackViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var contentRepository: FakeContentRepository
    private lateinit var packRepository: FakePackRepository
    private lateinit var prefsRepository: FakeUserPreferencesRepository

    private val samplePacks = listOf(
        PackMetadata(id = "pack-1", name = "Viral News", description = "Newsroom cases", itemCount = 12, sizeMb = 2.1),
        PackMetadata(id = "pack-2", name = "Nature", description = "Wildlife shots", itemCount = 10, sizeMb = 1.8)
    )

    @Before
    fun setup() {
        contentRepository = FakeContentRepository().apply {
            items = listOf(
                ContentItem(id = "c1", filename = "images/a.webp", type = "ai"),
                ContentItem(id = "c2", filename = "images/b.webp", type = "real")
            )
        }
        packRepository = FakePackRepository().apply {
            availablePacks = samplePacks
            installedPackIds = mutableSetOf("pack-1")
        }
        prefsRepository = FakeUserPreferencesRepository()
    }

    @Test
    fun init_loadsPacksCoreCountAndDiskStates() = runTest {
        val viewModel = PackViewModel(contentRepository, packRepository, prefsRepository)
        advanceUntilIdle()

        assertEquals(2, viewModel.coreItemCount)
        assertEquals(samplePacks, viewModel.availablePacks)
        assertEquals(DownloadState.Installed, viewModel.downloadStates["pack-1"])
        assertEquals(DownloadState.NotDownloaded, viewModel.downloadStates["pack-2"])
        assertFalse(viewModel.isLoading)
        assertNull(viewModel.errorMessage)
    }

    @Test
    fun loadPacks_setsErrorMessageOnFailure() = runTest {
        packRepository.loadError = IllegalStateException("Network offline")
        val viewModel = PackViewModel(contentRepository, packRepository, prefsRepository)
        advanceUntilIdle()

        assertEquals("Network offline", viewModel.errorMessage)
        assertFalse(viewModel.isLoading)
    }

    @Test
    fun downloadPack_autoSelectsPackWhenInstalled() = runTest {
        packRepository.downloadFlows["pack-2"] = flowOf(
            DownloadState.Downloading(current = 1, total = 2),
            DownloadState.Installed
        )
        val viewModel = PackViewModel(contentRepository, packRepository, prefsRepository)
        advanceUntilIdle()

        viewModel.downloadPack("pack-2")
        advanceUntilIdle()

        assertEquals(DownloadState.Installed, viewModel.downloadStates["pack-2"])
        assertTrue("pack-2" in viewModel.selectedPackIds)
    }

    @Test
    fun deletePack_resetsDownloadStateAndDeselectsPack() = runTest {
        prefsRepository.saveSelectedPacks(setOf("core", "pack-1"))
        val viewModel = PackViewModel(contentRepository, packRepository, prefsRepository)
        advanceUntilIdle()

        viewModel.deletePack("pack-1")
        advanceUntilIdle()

        assertEquals(listOf("pack-1"), packRepository.deletedPackIds)
        assertEquals(DownloadState.NotDownloaded, viewModel.downloadStates["pack-1"])
        assertFalse("pack-1" in viewModel.selectedPackIds)
        assertTrue("core" in viewModel.selectedPackIds)
    }

    @Test
    fun loadPacks_cleansOrphanedSelectionsNotInstalledOnDisk() = runTest {
        prefsRepository.saveSelectedPacks(setOf("core", "pack-1", "deleted-pack"))
        val viewModel = PackViewModel(contentRepository, packRepository, prefsRepository)
        advanceUntilIdle()

        assertEquals(setOf("core", "pack-1"), viewModel.selectedPackIds)
    }
}
