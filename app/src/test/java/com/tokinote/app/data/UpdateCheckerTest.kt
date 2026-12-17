package com.tokinote.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `patch and minor bumps are newer`() {
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0.0"))
        assertTrue(UpdateChecker.isNewer("1.1.0", "1.0.9"))
        assertTrue(UpdateChecker.isNewer("v2.0.0", "1.9.9"))
    }

    @Test
    fun `same version is not newer`() {
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.0"))
        assertFalse(UpdateChecker.isNewer("1.0", "1.0.0"))
    }

    @Test
    fun `stable beats its own pre-release`() {
        assertFalse(UpdateChecker.isNewer("1.0.0-beta.2", "1.0.0"))
        assertTrue(UpdateChecker.isNewer("1.0.0-beta.3", "1.0.0-beta.2"))
        assertTrue(UpdateChecker.isNewer("1.0.1-beta", "1.0.0"))
    }

    @Test
    fun `only the installed application id selects an update track`() {
        assertEquals(UpdateChecker.Track.Stable, UpdateChecker.trackFor("com.tokinote.app"))
        assertEquals(UpdateChecker.Track.Test, UpdateChecker.trackFor("com.tokinote.test.next"))
        assertEquals(UpdateChecker.Track.Unsupported, UpdateChecker.trackFor("com.tokinote.test.next.preview"))
        assertEquals(UpdateChecker.Track.Unsupported, UpdateChecker.trackFor("com.tokinote.test"))
    }

    @Test
    fun `stable excludes tests and prereleases and ignores missing apk`() {
        val releases = listOf(release("0.3.9"), release("0.4.0", true), release("0.4.1-beta.1", true),
            release("0.4.2").copy(apkUrl = null), release("Test.10", true))
        assertEquals("0.3.9", UpdateChecker.pickLatest(releases, UpdateChecker.Track.Stable)?.tag)
        assertNull(UpdateChecker.pickLatest(releases, UpdateChecker.Track.Unsupported))
    }

    @Test
    fun `test only accepts published Test tags and orders them numerically`() {
        val releases = listOf(release("0.3.9"), release("Test.2", true), release("Test.10", true),
            release("Test.20"), release("test-261201", true), release("Test.11", true).copy(apkUrl = null))
        assertEquals("Test.10", UpdateChecker.pickLatest(releases, UpdateChecker.Track.Test)?.tag)
        assertTrue(UpdateChecker.isNewer("Test.10", "Test.2"))
        assertFalse(UpdateChecker.isNewer("Test.2", "Test.10"))
        assertFalse(UpdateChecker.isNewer("Test.10", "Test.10"))
        assertFalse(UpdateChecker.isNewer("0.4.1", "Test.2"))
        assertFalse(UpdateChecker.isNewer("Test.2", "0.4.1"))
    }

    @Test
    fun `android asset names must match the selected track`() {
        assertEquals("TokiNote-0.3.9.apk", UpdateChecker.expectedApkName("v0.3.9", UpdateChecker.Track.Stable))
        assertEquals("TokiNoteTest.3.apk", UpdateChecker.expectedApkName("Test.3", UpdateChecker.Track.Test))
        assertTrue(UpdateChecker.matchesApkName("TokiNoteTest.3.apk", "Test.3", UpdateChecker.Track.Test))
        assertTrue(UpdateChecker.matchesApkName("TokiNoteTest-Test.2.apk", "Test.2", UpdateChecker.Track.Test))
        assertFalse(UpdateChecker.matchesApkName("TokiNoteTest.2.apk", "Test.3", UpdateChecker.Track.Test))
        assertNull(UpdateChecker.expectedApkName("Test.2", UpdateChecker.Track.Stable))
        assertNull(UpdateChecker.expectedApkName("0.3.9", UpdateChecker.Track.Test))
        assertNull(UpdateChecker.expectedApkName("0.3.9-beta.1", UpdateChecker.Track.Stable))
    }

    @Test
    fun `bN sorts before the same stable version and by integer`() {
        assertFalse(UpdateChecker.isNewer("0.1.1-b1", "0.1.1"))
        assertTrue(UpdateChecker.isNewer("0.1.1", "0.1.1-b1"))
        assertTrue(UpdateChecker.isNewer("0.1.1-b1", "0.1.0"))
        assertTrue(UpdateChecker.isNewer("0.1.1-b2", "0.1.1-b1"))
        assertTrue(UpdateChecker.isNewer("0.1.1-b10", "0.1.1-b2"))
        assertFalse(UpdateChecker.isNewer("0.1.1-b1", "0.1.1-b1"))
        assertFalse(UpdateChecker.isNewer("0.3.7-b4", "0.3.7-beta.4"))
        assertFalse(UpdateChecker.isNewer("0.3.7-beta.4", "0.3.7-b4"))
    }

    private fun release(version: String, prerelease: Boolean = false): ReleaseInfo = ReleaseInfo(
        tag = version,
        version = version.removePrefix("v"),
        notes = "",
        apkUrl = "https://example.com/${version.removePrefix("v")}.apk",
        pageUrl = "",
        isPrerelease = prerelease,
    )

}
