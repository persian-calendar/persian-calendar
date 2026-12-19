package com.byagowi.persiancalendar

import android.content.Context
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.annotation.UiThreadTest
import com.byagowi.persiancalendar.ui.settings.widgetnotification.WidgetPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class WidgetConfigurationTest {
    @Test
    @UiThreadTest
    fun previewReusesRootAndUpdatesText() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preview = WidgetPreview(context)
        fun render(title: String) {
            preview.render(RemoteViews(context.packageName, R.layout.widget_age).apply {
                setTextViewText(R.id.textview_age_widget_title, title)
            })
        }
        render("First")
        val root = preview.getChildAt(0)
        render("Updated")
        assertSame(root, preview.getChildAt(0))
        assertEquals("Updated", preview.findViewById<TextView>(R.id.textview_age_widget_title).text)
    }
}
