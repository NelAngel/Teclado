package com.smarttouch.app.ui.remote

import androidx.lifecycle.ViewModel
import com.smarttouch.app.connection.ConnectionManager
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.InputEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** ViewModel común de Touchpad, Teclado y Multimedia: solo envía eventos por la conexión activa. */
@HiltViewModel
class RemoteViewModel @Inject constructor(
    private val manager: ConnectionManager,
) : ViewModel() {
    val connection: StateFlow<ConnectionState> = manager.state
    fun send(event: InputEvent) = manager.send(event)
}
