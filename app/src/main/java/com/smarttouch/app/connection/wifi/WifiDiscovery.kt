
package com.smarttouch.app.connection.wifi

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

data class DiscoveredHost(
    val name: String,
    val host: String,
    val port: Int
)

/**
 * Busca receptores anunciados por mDNS
 * en la red local (_smarttouch._tcp).
 */
@Singleton
class WifiDiscovery @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun scan(): Flow<List<DiscoveredHost>> = callbackFlow {
        val nsd = context.getSystemService(
            Context.NSD_SERVICE
        ) as NsdManager

        val found = LinkedHashMap<String, DiscoveredHost>()
        val pending = Channel<NsdServiceInfo>(Channel.UNLIMITED)

        fun publish() {
            val snapshot = synchronized(found) {
                found.values.toList()
            }
            trySend(snapshot)
        }

        val discoveryListener = object : NsdManager.DiscoveryListener {

            override fun onDiscoveryStarted(serviceType: String) {
                // Búsqueda iniciada.
            }

            override fun onServiceFound(info: NsdServiceInfo) {
                pending.trySend(info)
            }

            override fun onServiceLost(info: NsdServiceInfo) {
                synchronized(found) {
                    found.remove(info.serviceName)
                }
                publish()
            }

            override fun onDiscoveryStopped(serviceType: String) {
                // Búsqueda detenida.
            }

            override fun onStartDiscoveryFailed(
                serviceType: String,
                errorCode: Int
            ) {
                close(
                    IOException(
                        "No se pudo iniciar la búsqueda ($errorCode)"
                    )
                )
            }

            override fun onStopDiscoveryFailed(
                serviceType: String,
                errorCode: Int
            ) {
                // Error al detener la búsqueda.
            }
        }

        nsd.discoverServices(
            WifiProtocol.SERVICE_TYPE,
            NsdManager.PROTOCOL_DNS_SD,
            discoveryListener
        )

        // NsdManager solo permite resolver un servicio a la vez.
        val resolver = launch {
            for (info in pending) {
                val host = resolve(nsd, info) ?: continue

                synchronized(found) {
                    found[host.name] = host
                }

                publish()
            }
        }

        awaitClose {
            resolver.cancel()
            pending.close()

            runCatching {
                nsd.stopServiceDiscovery(discoveryListener)
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolve(
        nsd: NsdManager,
        info: NsdServiceInfo
    ): DiscoveredHost? =
        suspendCancellableCoroutine { cont ->

            nsd.resolveService(
                info,
                object : NsdManager.ResolveListener {

                    override fun onResolveFailed(
                        serviceInfo: NsdServiceInfo,
                        errorCode: Int
                    ) {
                        if (cont.isActive) {
                            cont.resume(null)
                        }
                    }

                    override fun onServiceResolved(
                        serviceInfo: NsdServiceInfo
                    ) {
                        val address = serviceInfo.host?.hostAddress

                        if (cont.isActive) {
                            cont.resume(
                                address?.let {
                                    DiscoveredHost(
                                        serviceInfo.serviceName,
                                        it,
                                        serviceInfo.port
                                    )
                                }
                            )
                        }
                    }
                }
            )
        }
}
