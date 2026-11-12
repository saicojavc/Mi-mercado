package com.saico.mimercado.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.saico.mimercado.core.domain.repository.ThemePreferencesRepository
import com.saico.mimercado.core.domain.usecase.theme.ObserveThemeModeUseCase
import com.saico.mimercado.core.domain.usecase.theme.SetThemeModeUseCase
import com.saico.mimercado.core.model.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class ThemePreferencesIntegrationTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var testDataStore: DataStore<Preferences>
    private lateinit var observeThemeModeUseCase: ObserveThemeModeUseCase
    private lateinit var setThemeModeUseCase: SetThemeModeUseCase

    @Before
    fun setUp() {
        val testFile = temporaryFolder.newFile("test_theme_preferences.preferences_pb")
        testDataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { testFile }
        )

        val repository = TestThemePreferencesRepository(testDataStore)
        observeThemeModeUseCase = ObserveThemeModeUseCase(repository)
        setThemeModeUseCase = SetThemeModeUseCase(repository)
    }

    @Test
    fun themePreferencesFlow_reflectsStateChangesAcrossUseCases() = testScope.runTest {
        // 1. Estado inicial por defecto
        val initialMode = observeThemeModeUseCase().first()
        assertEquals(ThemeMode.DARK, initialMode)

        // 2. Cambiar a modo Claro
        setThemeModeUseCase(ThemeMode.LIGHT)
        val lightMode = observeThemeModeUseCase().first()
        assertEquals(ThemeMode.LIGHT, lightMode)

        // 3. Cambiar a modo Sistema
        setThemeModeUseCase(ThemeMode.SYSTEM)
        val systemMode = observeThemeModeUseCase().first()
        assertEquals(ThemeMode.SYSTEM, systemMode)
    }
}

private class TestThemePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : ThemePreferencesRepository {

    private val key = stringPreferencesKey("theme_mode")

    override fun observeThemeMode(): Flow<ThemeMode> {
        return dataStore.data.map { prefs ->
            val mode = prefs[key] ?: ThemeMode.DARK.name
            ThemeMode.valueOf(mode)
        }
    }

    override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> = try {
        dataStore.edit { prefs ->
            prefs[key] = mode.name
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
