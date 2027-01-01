package com.byagowi.persiancalendar

import android.content.Intent
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamCallbackTest {
    @Test
    fun clearsNonLocalCallbackButKeepsExtras() {
        val proxy = object : IBinder by Binder() {}
        val intent = Intent().putExtras(Bundle().apply { putBinder("binder", proxy) })
        assertTrue(intent.clearRemoteDreamCallback())
        assertNull(requireNotNull(intent.extras).getBinder("binder"))
    }

    @Test
    fun preservesLocalCallbackAndTitle() {
        val callback = Binder()
        val intent =
            Intent()
                .putExtras(Bundle().apply { putBinder("binder", callback) })
                .putExtra("title", "Calendar")
        assertFalse(intent.clearRemoteDreamCallback())
        assertSame(callback, intent.extras?.getBinder("binder"))
        assertEquals("Calendar", intent.getStringExtra("title"))
    }
}
