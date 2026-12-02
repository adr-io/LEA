package com.ioslauncher.launcher.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.IdRes
import com.ioslauncher.launcher.ui.view.LiquidGlassCard
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPx

class WidgetHost(private val context: Context) {
    
    private val appWidgetHost = AppWidgetHost(context, 1024)
    private val appWidgetManager = AppWidgetManager.getInstance(context)
    
    fun startListening() {
        appWidgetHost.startListening()
    }
    
    fun stopListening() {
        appWidgetHost.stopListening()
    }
    
    fun onDestroy() {
        stopListening()
    }
    
    fun allocateWidgetId(): Int {
        return appWidgetHost.allocateAppWidgetId()
    }
    
    fun createWidgetView(widgetId: Int, providerInfo: AppWidgetProviderInfo): AppWidgetHostView? {
        return try {
            appWidgetHost.createView(context, widgetId, providerInfo)
        } catch (e: Exception) {
            Log.e("WidgetHost", "Error creating widget view", e)
            null
        }
    }
    
    fun deleteWidget(widgetId: Int) {
        appWidgetHost.deleteAppWidgetId(widgetId)
    }
    
    fun getWidgetProviderInfo(widgetId: Int): AppWidgetProviderInfo? {
        return appWidgetManager.getAppWidgetInfo(widgetId)
    }
    
    fun updateWidget(widgetId: Int) {
        appWidgetManager.updateAppWidget(widgetId, 
            android.appwidget.AppWidgetProviderInfo().apply {
                // Trigger update
            }
        )
    }
}

class WidgetContainer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {
    
    private var widgetId = -1
    private var widgetView: AppWidgetHostView? = null
    private val widgetHost = WidgetHost(context)
    
    init {
        setClipChildren(false)
        setClipToPadding(false)
    }
    
    fun bindWidget(widgetId: Int, widgetView: AppWidgetHostView) {
        this.widgetId = widgetId
        this.widgetView = widgetView
        
        removeAllViews()
        
        val glassCard = LiquidGlassCard(context)
        glassCard.getGlassView().setCornerRadius(dpToPx(24).toFloat())
        
        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        widgetView.layoutParams = params
        glassCard.addView(widgetView)
        
        addView(glassCard)
    }
    
    fun getWidgetId(): Int = widgetId
    
    fun releaseWidget() {
        if (widgetId != -1) {
            widgetHost.deleteWidget(widgetId)
            widgetId = -1
            widgetView = null
            removeAllViews()
        }
    }
}

class WidgetPickerActivity : android.app.Activity() {
    
    private lateinit var widgetHost: WidgetHost
    private lateinit var widgetManager: AppWidgetManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        widgetHost = WidgetHost(this)
        widgetManager = AppWidgetManager.getInstance(this)
        
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICKER)
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetHost.allocateWidgetId())
        intent.putExtra(AppWidgetManager.EXTRA_CUSTOM_EXTRAS, Bundle().apply {
            putString("launcher", "ioslauncher")
        })
        
        startActivityForResult(intent, 1)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && data != null) {
            val widgetId = data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
            if (widgetId != -1) {
                val providerInfo = widgetManager.getAppWidgetInfo(widgetId)
                providerInfo?.let { info ->
                    val widgetView = widgetHost.createWidgetView(widgetId, info)
                    widgetView?.let { view ->
                        val result = Intent()
                        result.putExtra("widget_id", widgetId)
                        // Return widget info to launcher
                        setResult(RESULT_OK, result)
                    }
                }
            }
        }
        finish()
    }
}