package com.mateszedlak.ledcontroller

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log

/**
 * Helper class to discover mDNS/NSD services (e.g. ESP8266 advertising _http._tcp.)
 * Usage: create, call start(), listen for callbacks, then stop() in onDestroy/onStop.
 */
class NsdHelper(
    context: Context,
    private val serviceType: String = "_http._tcp.", // Android expects a trailing dot removed when matching
    private val targetNameSubstring: String = "ledstrip" // part of the advertised service name
) {
    interface Callback {
        fun onDeviceFound(hostAddress: String, port: Int, fullUrl: String)
        fun onError(message: String)
    }

    private val nsdManager: NsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var resolving = false
    private var stopped = false

    fun start(callback: Callback) {
        stop() // ensure clean state
        stopped = false
        discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                callback.onError("Start failed: $errorCode")
                stopInternal()
            }
            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                callback.onError("Stop failed: $errorCode")
            }
            override fun onDiscoveryStarted(serviceType: String?) {
                Log.d(TAG, "Discovery started for $serviceType")
            }
            override fun onDiscoveryStopped(serviceType: String?) {
                Log.d(TAG, "Discovery stopped")
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo?) {
                Log.d(TAG, "Service lost: ${serviceInfo?.serviceName}")
            }
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (stopped) return
                Log.d(TAG, "Service found: name=${serviceInfo.serviceName} type=${serviceInfo.serviceType}")
                // Match service type and name substring
                if (serviceInfo.serviceType.contains(serviceType.trimEnd('.')) &&
                    serviceInfo.serviceName.contains(targetNameSubstring, ignoreCase = true) && !resolving) {
                    resolving = true
                    nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                            resolving = false
                            callback.onError("Resolve failed: $errorCode")
                        }
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            resolving = false
                            val host = resolved.host?.hostAddress
                            val port = resolved.port
                            if (host != null) {
                                val url = "http://$host:$port"
                                callback.onDeviceFound(host, port, url)
                                stopInternal()
                            } else {
                                callback.onError("Null host")
                            }
                        }
                    })
                }
            }
        }
        try {
            nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        } catch (e: Exception) {
            callback.onError("Discovery exception: ${e.message}")
        }
    }

    fun stop() {
        stopInternal()
    }

    private fun stopInternal() {
        stopped = true
        discoveryListener?.let {
            try { nsdManager.stopServiceDiscovery(it) } catch (e: Exception) { Log.w(TAG, "Stop failed", e) }
        }
        discoveryListener = null
        resolving = false
    }

    companion object { private const val TAG = "NsdHelper" }
}
