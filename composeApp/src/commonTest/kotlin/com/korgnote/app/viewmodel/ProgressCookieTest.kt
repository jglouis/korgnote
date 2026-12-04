package com.korgnote.app.viewmodel

import com.korgnote.common.org.edit.CookieStyle
import com.korgnote.common.replica.DocumentStore
import com.korgnote.common.replica.InMemoryReplicaStorage
import com.korgnote.common.replica.SyncEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A heading's progress cookie from the long-press menu: added counted, switched, removed. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProgressCookieTest {

    private val path = "tasks.org"
    private val text = "#+TODO: NEXT | FINISHED\n* Garden      :home:\n** FINISHED Dig\n** NEXT Plant\n"
    private lateinit var repository: FakeSyncApi
    private lateinit var viewModel: NotesViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeSyncApi(mutableMapOf(path to text))
        val store = DocumentStore(InMemoryReplicaStorage())
        viewModel = NotesViewModel(SyncEngine(store, repository), store, background = UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun aCookieIsAddedCountedSwitchedAndRemovedWithTheFilesOwnKeywords() = runTest {
        viewModel.server.load()
        viewModel.onFileSelected(path)
        val heading = viewModel.note.content.indexOf("* Garden")

        viewModel.changes.setStatisticsCookieAt(heading, CookieStyle.Fraction)
        assertEquals("* Garden [1/2] :home:", viewModel.note.content.lines()[1])
        viewModel.changes.setStatisticsCookieAt(heading, CookieStyle.Percent)
        assertEquals("* Garden [50%] :home:", viewModel.note.content.lines()[1])
        viewModel.changes.setStatisticsCookieAt(heading, null)

        advanceUntilIdle()
        assertEquals(text.replace("      :home:", " :home:"), viewModel.note.content)
        assertEquals(viewModel.note.content, repository.files[path])
    }
}
