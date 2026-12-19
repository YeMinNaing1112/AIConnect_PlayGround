package dev.portfolio.tensorpass.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class PreviewViewModel @Inject constructor(private val state: SavedStateHandle) : ViewModel() {
    val showNotice: StateFlow<Boolean> = state.getStateFlow(NOTICE, true)

    fun dismissNotice() {
        state[NOTICE] = false
    }

    private companion object {
        const val NOTICE = "show_notice"
    }
}
