package com.smarttouch.app.ui.remote

import androidx.lifecycle.ViewModel
import com.smarttouch.app.connection.ConnectionManager
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.MouseButton
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** ViewModel común de Touchpad/Joystick, Teclado y Multimedia: solo envía eventos por la conexión activa. */
@HiltViewModel
class RemoteViewModel @Inject constructor(
    private val manager: ConnectionManager,
) : ViewModel() {
    val connection: StateFlow<ConnectionState> = manager.state
    fun send(event: InputEvent) = manager.send(event)

    fun click(button: MouseButton) {
        send(InputEvent.MouseButtonEvent(button, true))
        send(InputEvent.MouseButtonEvent(button, false))
    }
}
