package com.example.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ConnectivityObserver(context: Context) {

  private val connectivityManager =
    runCatching {
      context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()

  private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
  val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

  private var callbackRegistered = false

  private val networkCallback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        _isOnline.value = true
      }

      override fun onLost(network: Network) {
        _isOnline.value = checkCurrentlyOnline()
      }

      override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
        val connected =
          capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        _isOnline.value = connected
      }
    }

  init {
    registerSafely()
  }

  private fun registerSafely() {
    val cm = connectivityManager ?: return
    if (callbackRegistered) return
    runCatching {
      val request =
        NetworkRequest.Builder()
          .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
          .build()
      cm.registerNetworkCallback(request, networkCallback)
      callbackRegistered = true
    }.onFailure {
      runCatching {
        cm.registerDefaultNetworkCallback(networkCallback)
        callbackRegistered = true
      }
    }
  }

  fun refreshStatus(): Boolean {
    val online = checkCurrentlyOnline()
    _isOnline.value = online
    return online
  }

  private fun checkCurrentlyOnline(): Boolean {
    val cm = connectivityManager ?: return false
    return runCatching {
      val network = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(network) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
          caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
          caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
          caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
    }.getOrDefault(false)
  }

  fun unregister() {
    if (callbackRegistered) {
      runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
      callbackRegistered = false
    }
  }
}
