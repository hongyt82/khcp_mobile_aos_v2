package com.procedure.mobile.network

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log

class NetworkReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return
        val capabilities = cm.getNetworkCapabilities(network) ?: return
        val connected = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)

        if (connected) {
            Log.d("SQN", "Network is connected and SendQueueManager is running")
            SendQueueManager.retryAll(context)
        }
    }
}
