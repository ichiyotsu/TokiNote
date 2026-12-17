package com.tokinote.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteDestinationsTest {
    @Test fun remainingBottomBarDestinationsAreTopLevel() {
        listOf(Dest.Notes, Dest.Focus, Dest.Settings).forEach { page ->
            assertTrue(page.isTopLevel())
            assertEquals(0, page.depth())
            assertEquals(page, decodeDest(page.encode()))
        }
    }

    @Test fun groupContentAndSettingDetailsRoundTripAsSecondLevelPages() {
        listOf(Dest.GroupNotes("group-a"), Dest.SettingsDetail(SettingsPage.Data),
            Dest.SettingsDetail(SettingsPage.Groups), Dest.SettingsDetail(SettingsPage.Statistics)).forEach { page ->
            assertFalse(page.isTopLevel())
            assertEquals(1, page.depth())
            assertEquals(page, decodeDest(page.encode()))
        }
        assertNull(decodeDest("group:"))
        assertNull(decodeDest("settings:unknown"))
    }

    @Test fun previousPhotoAndStatisticsRoutesCanStillBeRestored() {
        assertEquals(Dest.Album, decodeDest("album"))
        assertEquals(Dest.SettingsDetail(SettingsPage.Statistics), decodeDest("calendar"))
        assertEquals(Dest.SettingsDetail(SettingsPage.Groups), decodeDest("groups"))
        assertEquals(Dest.MediaViewer("note-a", 2), decodeDest("media:note-a:2"))
    }
}
