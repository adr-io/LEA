package com.ioslauncher.launcher.ui.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import com.ioslauncher.launcher.R;
import com.ioslauncher.launcher.widget.WidgetHost;

public class WidgetContainer extends FrameLayout {

    public WidgetContainer(Context context) {
        super(context);
        init(context);
    }

    public WidgetContainer(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public WidgetContainer(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        LayoutInflater.from(context).inflate(R.layout.widget_container, this, true);
    }

    public void bindWidgetContainer(WidgetHost widgetHost) {
        // The widget host will handle binding views to this container
        // This is a placeholder for widget integration
    }
}