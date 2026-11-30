package com.example

import com.example.viewmodel.BatchRenameConfig
import com.example.viewmodel.BatchRenameMode
import com.example.viewmodel.buildBatchRenamePreview
import com.example.viewmodel.toUrduDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class BatchRenameUnitTest {

    @Test
    fun findAndReplace_supportsUrduCharactersAndKeepsExtension() {
        val tempDir = Files.createTempDirectory("batch_urdu_test").toFile()
        try {
            val f1 = File(tempDir, "پرانی_فائل.txt").apply { writeText("1") }
            val f2 = File(tempDir, "پرانی_تصویر.png").apply { writeText("2") }

            val preview = buildBatchRenamePreview(
                files = listOf(f1, f2),
                config = BatchRenameConfig(
                    mode = BatchRenameMode.FIND_REPLACE,
                    findText = "پرانی",
                    replaceText = "نئی",
                    preserveExtension = true
                )
            )

            assertEquals("نئی_فائل.txt", preview[0].proposedName)
            assertEquals("نئی_تصویر.png", preview[1].proposedName)
            assertTrue(preview.all { it.isValid && !it.hasConflict && it.isChanged })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun sequentialNumbering_supportsUrduBaseNameAndUrduDigits() {
        val tempDir = Files.createTempDirectory("batch_seq_urdu").toFile()
        try {
            val f1 = File(tempDir, "a.apk").apply { writeText("1") }
            val f2 = File(tempDir, "b.apk").apply { writeText("2") }

            val preview = buildBatchRenamePreview(
                files = listOf(f1, f2),
                config = BatchRenameConfig(
                    mode = BatchRenameMode.SEQUENTIAL_NUMBERING,
                    baseName = "ایپ",
                    startNumber = 1,
                    paddingDigits = 2,
                    numberAsPrefix = false,
                    useUrduDigits = true
                )
            )

            assertEquals("ایپ_${"01".toUrduDigits()}.apk", preview[0].proposedName)
            assertEquals("ایپ_${"02".toUrduDigits()}.apk", preview[1].proposedName)
            assertTrue(preview.all { it.isValid && !it.hasConflict })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun findAndReplace_detectsCollisionWithExistingUnselectedFile() {
        val tempDir = Files.createTempDirectory("batch_collision").toFile()
        try {
            val selected = File(tempDir, "draft.txt").apply { writeText("1") }
            File(tempDir, "final.txt").apply { writeText("existing") }

            val preview = buildBatchRenamePreview(
                files = listOf(selected),
                config = BatchRenameConfig(
                    mode = BatchRenameMode.FIND_REPLACE,
                    findText = "draft",
                    replaceText = "final",
                    preserveExtension = true
                )
            )

            assertEquals("final.txt", preview[0].proposedName)
            assertTrue(preview[0].hasConflict)
            assertFalse(preview[0].hasConflict && !preview[0].isValid)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
