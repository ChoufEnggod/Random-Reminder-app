package com.feng.randomreminder.ui.theme

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ThemePreferenceStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun defaultThemeModeIsFollowSystem() = runTest {
        val store = createStore("default", backgroundScope)

        assertEquals(ThemeMode.FollowSystem, store.themeMode.first())
    }

    @Test
    fun savedLightThemeModeCanBeReadBack() = runTest {
        val store = createStore("light", backgroundScope)

        store.setThemeMode(ThemeMode.Light)

        assertEquals(ThemeMode.Light, store.themeMode.first())
    }

    @Test
    fun savedDarkThemeModeCanBeReadBack() = runTest {
        val store = createStore("dark", backgroundScope)

        store.setThemeMode(ThemeMode.Dark)

        assertEquals(ThemeMode.Dark, store.themeMode.first())
    }

    @Test
    fun invalidThemeModeFallsBackToFollowSystem() = runTest {
        val dataStore = createDataStore("invalid", backgroundScope)
        dataStore.edit { preferences ->
            preferences[ThemePreferenceStore.ThemeModePreferenceKey] = "unexpected"
        }
        val store = ThemePreferenceStore(dataStore)

        assertEquals(ThemeMode.FollowSystem, store.themeMode.first())
    }

    @Test
    fun defaultThemeColorIsDefaultPurple() = runTest {
        val store = createStore("default-color", backgroundScope)

        assertEquals(ThemeColor.DefaultPurple, store.themeColor.first())
    }

    @Test
    fun eachThemeColorCanBeReadBack() = runTest {
        ThemeColor.entries.forEach { color ->
            val store = createStore("color-${color.preferenceValue}", backgroundScope)

            store.setThemeColor(color)

            assertEquals(color, store.themeColor.first())
        }
    }

    @Test
    fun invalidThemeColorFallsBackToDefaultPurple() = runTest {
        val dataStore = createDataStore("invalid-color", backgroundScope)
        dataStore.edit { preferences ->
            preferences[ThemePreferenceStore.ThemeColorPreferenceKey] = "unexpected"
        }
        val store = ThemePreferenceStore(dataStore)

        assertEquals(ThemeColor.DefaultPurple, store.themeColor.first())
    }

    @Test
    fun themeModeAndThemeColorAreStoredIndependently() = runTest {
        val store = createStore("independent", backgroundScope)

        store.setThemeMode(ThemeMode.Dark)
        store.setThemeColor(ThemeColor.Green)

        assertEquals(ThemeMode.Dark, store.themeMode.first())
        assertEquals(ThemeColor.Green, store.themeColor.first())
    }

    private fun createStore(
        name: String,
        scope: CoroutineScope
    ): ThemePreferenceStore =
        ThemePreferenceStore(createDataStore(name, scope))

    private fun createDataStore(
        name: String,
        scope: CoroutineScope
    ) =
        PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = {
                File(temporaryFolder.root, "$name.preferences_pb")
            }
        )
}
