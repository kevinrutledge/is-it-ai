package com.krutledge.isitai.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PackPathSafetyTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun validatePackId_acceptsAlphanumericHyphenAndUnderscore() {
        assertEquals("pack-1_extra", validatePackId("pack-1_extra"))
    }

    @Test
    fun validatePackId_rejectsTraversalAndSlashes() {
        assertThrows(IllegalArgumentException::class.java) { validatePackId("../escape") }
        assertThrows(IllegalArgumentException::class.java) { validatePackId("nested/pack") }
        assertThrows(IllegalArgumentException::class.java) { validatePackId("") }
    }

    @Test
    fun resolveContainedFile_allowsNestedRelativePaths() {
        val baseDir = tempFolder.newFolder("pack")
        val resolved = resolveContainedFile(baseDir, "images/sample.webp")
        assertEquals(File(baseDir, "images/sample.webp").canonicalPath, resolved.canonicalPath)
    }

    @Test
    fun resolveContainedFile_rejectsParentDirectoryEscape() {
        val baseDir = tempFolder.newFolder("pack")
        assertThrows(IllegalArgumentException::class.java) {
            resolveContainedFile(baseDir, "../outside.webp")
        }
        assertThrows(IllegalArgumentException::class.java) {
            resolveContainedFile(baseDir, "/etc/passwd")
        }
    }
}
