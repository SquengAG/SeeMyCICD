package com.squeng.seemycicd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.squeng.seemycicd.presentation.PassportPresenter
import com.squeng.seemycicd.presentation.PassportSection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PassportUiState(
    val thisBuild: PassportSection,
    /** `null` until the install source is known. */
    val howItGotHere: PassportSection? = null,
    /** `null` until the pipeline has been read once. */
    val pipeline: PassportSection? = null,
    val refreshing: Boolean = false,
)

class PassportViewModel(private val presenter: PassportPresenter) : ViewModel() {

    private val mutableState = MutableStateFlow(PassportUiState(thisBuild = presenter.thisBuild()))
    val state: StateFlow<PassportUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val section = presenter.howItGotHere()
            mutableState.update { it.copy(howItGotHere = section) }
        }
        refresh()
    }

    fun refresh() {
        if (mutableState.value.refreshing) return
        mutableState.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            val section = presenter.livePipeline()
            mutableState.update { it.copy(pipeline = section, refreshing = false) }
        }
    }
}
