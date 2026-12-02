package com.ioslauncher.launcher.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.util.Log

/**
 * Small wrapper around [AppWidgetHost]. Widget ids are allocated once and
 * persisted by the launcher so widgets survive a restart.
 */
class WidgetHost(context: Context) {

    private val appContext = context.applicationContext
    val host = AppWidgetHost(appContext, HOST_ID)
    private val manager = AppWidgetManager.getInstance(appContext)

    fun startListening() {
        try {
            host.startListening()
        } catch (e: Exception) {
            Log.e(TAG, "startListening failed", e)
        }
    }

    fun stopListening() {
        try {
            host.stopListening()
        } catch (e: Exception) {
            Log.e(TAG, "stopListening failed", e)
        }
    }

    fun onDestroy() {
        stopListening()
    }

    fun allocateWidgetId(): Int = host.allocateAppWidgetId()

    fun deleteWidget(widgetId: Int) {
        try {
            host.deleteAppWidgetId(widgetId)
        } catch (e: Exception) {
            Log.e(TAG, "deleteWidget failed", e)
        }
    }

    fun providerInfo(widgetId: Int): AppWidgetProviderInfo? =
        manager.getAppWidgetInfo(widgetId)

    fun createWidgetView(widgetId: Int): AppWidgetHostView? {
        val info = providerInfo(widgetId) ?: return null
        return try {
            host.createView(appContext, widgetId, info)
        } catch (e: Exception) {
            Log.e(TAG, "createView failed for $widgetId", e)
            null
        }
    }

    fun bindAllowed(widgetId: Int, provider: AppWidgetProviderInfo): Boolean {
        return manager.bindAppWidgetIdIfAllowed(widgetId, provider.provider)
    }

    private companion object {
        const val TAG = "WidgetHost"
        const val HOST_ID = 1024
    }
}
