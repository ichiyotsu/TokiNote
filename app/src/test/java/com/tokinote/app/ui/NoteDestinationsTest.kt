package com.tokinote.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteDestinationsTest {
    @Test fun groupsStatisticsAndSettingsAreBottomBarDestinations() {
        listOf(Dest.Groups, Dest.Calendar, Dest.Settings).forEach { page ->
            assertTrue(page.isTopLevel())
            assertEquals(0, page.depth())
            assertEquals(page, decodeDest(page.encode()))
        }
    }

    @Test fun groupContentAndSettingDetailsRoundTripAsSecondLevelPages() {
        listOf(Dest.GroupNotes("group-a"), Dest.SettingsDetail(SettingsPage.Data)).forEach { page ->
            assertFalse(page.isTopLevel())
            assertEquals(1, page.depth())
            assertEquals(page, decodeDest(page.encode()))
        }
        assertNull(decodeDest("group:"))
        assertNull(decodeDest("settings:unknown"))
    }

    @Test fun previousPhotoAndStatisticsRoutesCanStillBeRestored() {
        assertEquals(Dest.Album, decodeDest("album"))
        assertEquals(Dest.Calendar, decodeDest("calendar"))
        assertEquals(Dest.MediaViewer("note-a", 2), decodeDest("media:note-a:2"))
    }
}
