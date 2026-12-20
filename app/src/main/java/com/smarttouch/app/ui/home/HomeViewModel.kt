package com.smarttouch.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smarttouch.app.connection.ConnectionManager
import com.smarttouch.app.connection.ConnectionState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val connected: Boolean = false,
    val deviceName: String? = null,
    val connectionType: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(manager: ConnectionManager) : ViewModel() {
    val state: StateFlow<HomeUiState> = manager.state
        .map { s ->
            if (s is ConnectionState.Connected) HomeUiState(true, s.deviceName, s.type.label)
            else HomeUiState()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
