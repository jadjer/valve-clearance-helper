package by.jadjer.valveclearance.ui.viewmodel

import by.jadjer.valveclearance.MainDispatcherRule
import by.jadjer.valveclearance.fake.FakeVehicleRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VehicleHistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVehicleRepository()

    /**
     * ViewModel создаётся уже внутри теста: правило подменяет `Dispatchers.Main`
     * перед его запуском, а не в конструкторе тестового класса.
     */
    private fun viewModel() = VehicleHistoryViewModel(repository, vehicleId = 1L)

    @Test
    fun `long press marks the record and opens the selection`() {
        val viewModel = viewModel()

        assertFalse(viewModel.isSelectionMode.value)

        viewModel.startSelection(3L)

        assertTrue(viewModel.isSelectionMode.value)
        assertEquals(setOf(3L), viewModel.selection.value)
    }

    @Test
    fun `tapping a card marks and unmarks it`() {
        val viewModel = viewModel()
        viewModel.startSelection(3L)

        viewModel.toggleSelection(5L)
        assertEquals(setOf(3L, 5L), viewModel.selection.value)

        viewModel.toggleSelection(3L)
        assertEquals(setOf(5L), viewModel.selection.value)
    }

    @Test
    fun `closing the selection drops the marks`() {
        val viewModel = viewModel()
        viewModel.startSelection(3L)

        viewModel.exitSelection()

        assertFalse(viewModel.isSelectionMode.value)
        assertTrue(viewModel.selection.value.isEmpty())
    }

    @Test
    fun `deleting removes marked sessions and leaves the mode`() {
        val viewModel = viewModel()
        viewModel.startSelection(3L)
        viewModel.toggleSelection(5L)

        viewModel.deleteSelected()

        assertEquals(2, repository.deletedSessions.size)
        assertTrue(repository.deletedSessions.containsAll(listOf(3L, 5L)))
        assertFalse(viewModel.isSelectionMode.value)
        assertTrue(viewModel.selection.value.isEmpty())
        assertFalse(viewModel.deleteFailed.value)
    }

    @Test
    fun `nothing is deleted while the selection is empty`() {
        val viewModel = viewModel()
        viewModel.startSelection(3L)
        // Снятая единственная отметка не закрывает режим: удалять пока нечего.
        viewModel.toggleSelection(3L)

        viewModel.deleteSelected()

        assertTrue(repository.deletedSessions.isEmpty())
        assertTrue(viewModel.isSelectionMode.value)
    }

    @Test
    fun `failed deletion keeps the marks for a retry`() {
        repository.failSessionDeletion = true
        val viewModel = viewModel()
        viewModel.startSelection(3L)

        viewModel.deleteSelected()

        assertTrue(viewModel.deleteFailed.value)
        assertTrue(viewModel.isSelectionMode.value)
        assertEquals(setOf(3L), viewModel.selection.value)
    }
}
