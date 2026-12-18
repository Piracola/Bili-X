package com.android.bilix.app.feature.profile

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WallpaperImageImportTest {
    @Test
    fun importedWallpaperKeepsOriginalBytesAndDoesNotOverwritePreviousSelection() {
        val directory = Files.createTempDirectory("wallpaper-test").toFile()
        try {
            val bytes = byteArrayOf(1, 2, 3, 4)
            var closed = false
            val first = copyWallpaperImage(directory, {
                object : ByteArrayInputStream(bytes) {
                    override fun close() {
                        closed = true
                        super.close()
                    }
                }
            }, { it.readBytes().contentEquals(bytes) })
            val second = copyWallpaperImage(directory, { bytes.inputStream() }, { true })

            assertTrue(closed)
            assertTrue(first != second)
            assertContentEquals(bytes, first.readBytes())
            assertContentEquals(bytes, second.readBytes())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun unreadableEmptyAndInvalidSourcesLeaveNoPartialWallpaper() {
        val directory = Files.createTempDirectory("wallpaper-test").toFile()
        try {
            assertFailsWith<IOException> { copyWallpaperImage(directory, { null }, { true }) }
            assertFailsWith<IOException> {
                copyWallpaperImage(directory, { byteArrayOf().inputStream() }, { true })
            }
            assertFailsWith<IOException> {
                copyWallpaperImage(directory, { byteArrayOf(1).inputStream() }, { false })
            }
            assertFailsWith<SecurityException> {
                copyWallpaperImage(directory, { throw SecurityException("permission expired") }, { true })
            }
            assertEquals(0, directory.listFiles()!!.size)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun ownedWallpaperFileOnlyReturnsFilesInsideAppFilesDir() {
        val root = Files.createTempDirectory("wallpaper-root").toFile()
        val outside = Files.createTempDirectory("wallpaper-outside").toFile()
        try {
            val insideDir = File(root, "images").apply { mkdirs() }
            val inside = File(insideDir, "profile_bg_1.jpg").apply { writeBytes(byteArrayOf(1)) }
            val spaced = File(insideDir, "壁纸 图.jpg").apply { writeBytes(byteArrayOf(1)) }
            val sibling = File(root.parentFile, root.name + "-sibling").apply { mkdirs() }
            val siblingFile = File(sibling, "profile_bg_1.jpg").apply { writeBytes(byteArrayOf(1)) }
            val outsideFile = File(outside, "profile_bg_1.jpg").apply { writeBytes(byteArrayOf(1)) }
            val link = File(root, "link")
            val linked = runCatching { Files.createSymbolicLink(link.toPath(), outside.toPath()) }.isSuccess

            assertTrue(spaced.toURI().toString().contains("%"))
            assertEquals(inside.canonicalFile, ownedWallpaperFile(root, inside.toURI().toString())?.canonicalFile)
            assertEquals(spaced.canonicalFile, ownedWallpaperFile(root, spaced.toURI().toString())?.canonicalFile)
            assertNull(ownedWallpaperFile(root, siblingFile.toURI().toString()))
            if (linked) {
                assertNull(ownedWallpaperFile(root, File(link, "profile_bg_1.jpg").toURI().toString()))
            }
            assertNull(ownedWallpaperFile(root, outsideFile.toURI().toString()))
            assertNull(ownedWallpaperFile(root, "https://example.com/a.jpg"))
            assertNull(ownedWallpaperFile(root, "content://media/1"))
            assertNull(ownedWallpaperFile(root, null))
            assertNull(ownedWallpaperFile(root, insideDir.toURI().toString()))
            val traversal = root.toURI().toString().trimEnd('/') + "/../" + outside.name + "/profile_bg_1.jpg"
            assertNull(ownedWallpaperFile(root, traversal))
        } finally {
            root.deleteRecursively()
            outside.deleteRecursively()
            File(root.parentFile, root.name + "-sibling").deleteRecursively()
        }
    }

    @Test
    fun interruptedReadClosesSourceAndRemovesPartialCopy() {
        val directory = Files.createTempDirectory("wallpaper-test").toFile()
        var closed = false
        try {
            assertFailsWith<IOException> {
                copyWallpaperImage(directory, {
                    object : ByteArrayInputStream(byteArrayOf(1, 2)) {
                        private var reads = 0
                        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                            if (reads++ > 0) throw IOException("provider disconnected")
                            return super.read(buffer, offset, 1)
                        }
                        override fun close() {
                            closed = true
                            super.close()
                        }
                    }
                }, { true })
            }
            assertTrue(closed)
            assertEquals(0, directory.listFiles()!!.size)
        } finally {
            directory.deleteRecursively()
        }
    }
}
