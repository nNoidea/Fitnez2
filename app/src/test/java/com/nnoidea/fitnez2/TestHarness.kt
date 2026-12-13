package com.nnoidea.fitnez2

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.service.SettingsService
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.TestDispatcher

/**
 * Creates a Compose UI test rule sharing [effectContext]'s scheduler with Room and DataStore.
 */
fun createDeterministicComposeRule(effectContext: CoroutineContext): ComposeContentTestRule =
    createComposeRule(ComposeUiTestConfig(effectContext = effectContext))

/**
 * Creates an Android Compose UI test rule sharing [effectContext]'s scheduler with Room and DataStore.
 */
fun createDeterministicAndroidComposeRule(
    effectContext: CoroutineContext
): AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
    createAndroidComposeRule<ComponentActivity>(ComposeUiTestConfig(effectContext = effectContext))

/**
 * Runs a suspending DB or DataStore call deterministically on [dispatcher] from synchronous
 * JUnit `@Before` or Compose UI test methods without spawning OS threads or deadlocking `runBlocking`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> runDeterministic(dispatcher: TestDispatcher, block: suspend () -> T): T {
    val deferred = CompletableDeferred<T>()
    CoroutineScope(dispatcher).launch {
        try {
            deferred.complete(block())
        } catch (t: Throwable) {
            deferred.completeExceptionally(t)
        }
    }
    var spins = 0
    while (!deferred.isCompleted && spins < 1_000) {
        dispatcher.scheduler.runCurrent()
        spins++
    }
    check(deferred.isCompleted) { "Suspending block did not complete on test dispatcher after $spins spins" }
    return deferred.getCompleted()
}

/**
 * Deterministic, zero-IO in-memory [DataStore] for unit and Compose tests.
 * Preserves atomic [updateData] semantics without spawning [kotlinx.coroutines.Dispatchers.IO] work.
 */
class InMemoryPreferencesDataStore(
    initial: Preferences = emptyPreferences()
) : DataStore<Preferences> {
    private val state = MutableStateFlow(initial)
    private val mutex = Mutex()

    override val data: Flow<Preferences> = state.asStateFlow()

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        mutex.withLock {
            val updated = transform(state.value)
            state.value = updated
            updated
        }
}

/**
 * Creates an in-memory [AppDatabase] whose queries, transactions, and invalidation tracking
 * execute on [queryContext] instead of Room's default background thread pool.
 */
fun createTestDatabase(
    context: Context,
    queryContext: CoroutineContext
): AppDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
    .allowMainThreadQueries()
    .setQueryCoroutineContext(queryContext)
    .build()

/**
 * Creates a [SettingsService] backed by an isolated, in-memory [DataStore].
 */
fun createTestSettingsService(
    dataStore: InMemoryPreferencesDataStore = InMemoryPreferencesDataStore()
): SettingsService = SettingsService(dataStore)
