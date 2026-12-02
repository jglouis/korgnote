package com.korgnote.app.ui

import com.korgnote.app.data.InMemorySettingsRepository
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WallpaperColorsSettingTest {
    @AfterTest
    fun reset() {
        WallpaperColors.on.value = false
    }

    @Test
    fun theAppsOwnColoursUnlessChosen() {
        val repo = InMemorySettingsRepository()
        assertFalse(repo.getWallpaperColors())
        assertFalse(SettingsForm.load(repo).wallpaperColors)
    }

    @Test
    fun savingTheChoiceKeepsItAndPutsItInForce() {
        val repo = InMemorySettingsRepository()
        val form = SettingsForm.load(repo).copy(wallpaperColors = true)
        form.save(repo)
        assertTrue(repo.getWallpaperColors())
        assertTrue(WallpaperColors.on.value)
        assertTrue(SettingsForm.load(repo).wallpaperColors)

        SettingsForm.load(repo).copy(wallpaperColors = false).save(repo)
        assertFalse(repo.getWallpaperColors())
        assertFalse(WallpaperColors.on.value)
    }
}
