package com.glassapp.overlay.overlay

import android.content.Context
import android.content.Intent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.glassapp.overlay.data.GlassPreferencesRepository
import com.glassapp.overlay.data.InstalledAppsRepository
import com.glassapp.overlay.data.MiniAppType
import com.glassapp.overlay.service.FloatingOverlayService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings
import org.robolectric.shadows.ShadowWindowManagerImpl

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FloatingWindowManagerTest {

    @Test
    fun overlayWindows_preserveNonBlockingTouchFlagsAndOutsideTouchDismiss() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ShadowSettings.setCanDrawOverlays(true)
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val shadowWm = shadowOf(windowManager) as ShadowWindowManagerImpl

        val manager = FloatingWindowManager(
            context = context,
            prefsRepo = GlassPreferencesRepository(context),
            appsRepo = InstalledAppsRepository(context)
        )

        try {
            manager.showOrb()
            val afterOrbViews = shadowWm.views
            assertEquals(2, afterOrbViews.size)

            val orbRoot = afterOrbViews[0]
            val orbParams = orbRoot.layoutParams as WindowManager.LayoutParams
            assertNotEquals(0, orbParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            assertNotEquals(0, orbParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)

            val dismissRoot = afterOrbViews[1]
            val dismissParams = dismissRoot.layoutParams as WindowManager.LayoutParams
            assertEquals(View.GONE, dismissRoot.visibility)
            assertNotEquals(0, dismissParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)

            manager.toggleDockMenu()
            val afterDockViews = shadowWm.views
            assertEquals(3, afterDockViews.size)

            val dockRoot = afterDockViews[2]
            val dockParams = dockRoot.layoutParams as WindowManager.LayoutParams
            assertNotEquals(0, dockParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            assertNotEquals(0, dockParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
            assertNotEquals(0, dockParams.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)

            val outsideEvent = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_OUTSIDE, 0f, 0f, 0)
            dockRoot.dispatchTouchEvent(outsideEvent)
            outsideEvent.recycle()
            assertEquals(2, shadowWm.views.size)

            manager.openMiniApp(MiniAppType.NOTES)
            val afterMiniAppViews = shadowWm.views
            assertEquals(3, afterMiniAppViews.size)
            val windowRoot = afterMiniAppViews[2]
            val windowParams = windowRoot.layoutParams as WindowManager.LayoutParams
            assertNotEquals(0, windowParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            assertNotEquals(0, windowParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
            assertNotEquals(0, windowParams.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)
            assertTrue(manager.windows.value.size == 1)
        } finally {
            manager.destroy()
            ShadowSettings.setCanDrawOverlays(false)
        }
    }

    @Test
    fun floatingOverlayService_handlesStartWithoutAndWithOverlayPermissionSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        ShadowSettings.setCanDrawOverlays(false)
        val noPermService = Robolectric.buildService(
            FloatingOverlayService::class.java,
            Intent(context, FloatingOverlayService::class.java).apply {
                action = FloatingOverlayService.ACTION_START_ORB
            }
        ).create().startCommand(0, 1).get()
        noPermService.onDestroy()
        assertFalse(FloatingOverlayService.isRunning.value)

        ShadowSettings.setCanDrawOverlays(true)
        val serviceController = Robolectric.buildService(
            FloatingOverlayService::class.java,
            Intent(context, FloatingOverlayService::class.java).apply {
                action = FloatingOverlayService.ACTION_START_ORB
            }
        ).create().startCommand(0, 2)
        assertTrue(FloatingOverlayService.isRunning.value)
        serviceController.destroy()
        assertFalse(FloatingOverlayService.isRunning.value)
        ShadowSettings.setCanDrawOverlays(false)
    }

    @Test
    fun inwardSwipeOnEdgeHandle_opensSidebarDock() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ShadowSettings.setCanDrawOverlays(true)
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val shadowWm = shadowOf(windowManager) as ShadowWindowManagerImpl

        val manager = FloatingWindowManager(
            context = context,
            prefsRepo = GlassPreferencesRepository(context),
            appsRepo = InstalledAppsRepository(context)
        )

        try {
            manager.showOrb()
            assertEquals(2, shadowWm.views.size)
            val orbRoot = shadowWm.views[0]

            val down = MotionEvent.obtain(0L, 10L, MotionEvent.ACTION_DOWN, 400f, 300f, 0)
            orbRoot.dispatchTouchEvent(down)
            down.recycle()

            // Default handle is on the right edge, so swiping inward means dx < -touchSlop
            val swipeLeft = MotionEvent.obtain(0L, 40L, MotionEvent.ACTION_MOVE, 340f, 302f, 0)
            orbRoot.dispatchTouchEvent(swipeLeft)
            swipeLeft.recycle()

            val up = MotionEvent.obtain(0L, 60L, MotionEvent.ACTION_UP, 340f, 302f, 0)
            orbRoot.dispatchTouchEvent(up)
            up.recycle()

            assertEquals(3, shadowWm.views.size)
        } finally {
            manager.destroy()
            ShadowSettings.setCanDrawOverlays(false)
        }
    }
}
