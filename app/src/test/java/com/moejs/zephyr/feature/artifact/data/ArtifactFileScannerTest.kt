package com.moejs.zephyr.feature.artifact.data

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files

class ArtifactFileScannerTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun matchesConfiguredSuffixesRecursivelyOutsideGradleOutput() {
        val root = temporary.newFolder()
        File(root, "nested/output").mkdirs()
        File(root, "nested/output/app.APK").writeText("apk")
        File(root, "bundle.aab").writeText("bundle")
        File(root, "notes.txt").writeText("notes")
        File(root, "partial.apk.tmp").writeText("partial")
        val result = ArtifactFileScanner.scan(root, listOf(".apk", ".aab"))
        assertEquals(setOf("app.APK", "bundle.aab"), result.files.map { it.name }.toSet())
        assertTrue(result.directories.any { it.name == "output" })
    }

    @Test fun watchesEmptyDirectoriesAndDiscoversNewFiles() {
        val root = temporary.newFolder()
        val output = File(root, "output").apply { mkdirs() }
        val initial = ArtifactFileScanner.scan(root, listOf(".zip"))
        assertTrue(initial.files.isEmpty())
        assertTrue(initial.directories.any { it.canonicalFile == output.canonicalFile })
        File(output, "new.zip").writeText("data")
        assertEquals("new.zip", ArtifactFileScanner.scan(root, listOf(".zip")).files.single().name)
    }

    @Test fun skipsCachesAndDoesNotFollowSymlinkCyclesOrEscapeRoot() {
        val root = temporary.newFolder()
        val outside = temporary.newFolder()
        File(outside, "outside.zip").writeText("outside")
        File(root, "node_modules/pkg").mkdirs()
        File(root, "node_modules/pkg/cache.zip").writeText("cache")
        Files.createSymbolicLink(File(root, "cycle").toPath(), root.toPath())
        Files.createSymbolicLink(File(root, "outside").toPath(), outside.toPath())
        File(root, "build").mkdirs()
        File(root, "build/result.zip").writeText("result")
        assertEquals(listOf("result.zip"), ArtifactFileScanner.scan(root, listOf(".zip")).files.map { it.name })
    }

    @Test fun normalizesSuffixesAndRejectsInvalidFilters() {
        assertEquals(listOf(".apk", ".tar.gz", ".zip"), parseArtifactSuffixes("APK, *.tar.gz，.zip; .apk"))
        for (raw in listOf("", "*", ".", "apk, ../zip", "apk, *.")) {
            assertTrue(raw, parseArtifactSuffixes(raw).isEmpty())
        }
    }
}
