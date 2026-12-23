package com.sceyt.chatuikit.navigation

import android.app.Activity
import android.app.Application
import android.view.View
import com.sceyt.chatuikit.R
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class GlobalSearchDestinationTest {
    @Test
    fun openingSearchFromAViewKeepsTheSourceScreenOutOfTheTransition() {
        withActivity { activity ->
            val searchView = View(activity)
            activity.setContentView(searchView)
            assertNotNull(activity.window.sharedElementExitTransition)

            Destination.GlobalSearch(searchView).navigate(activity)

            assertNull(activity.window.sharedElementExitTransition)
        }
    }

    @Test
    fun openingSearchWithoutAViewLeavesTheSourceTransitionUnchanged() {
        withActivity { activity ->
            val transition = activity.window.sharedElementExitTransition

            Destination.GlobalSearch().navigate(activity)

            assertNotNull(transition)
            assertSame(transition, activity.window.sharedElementExitTransition)
        }
    }

    private fun withActivity(block: (Activity) -> Unit) {
        val controller = Robolectric.buildActivity(Activity::class.java)
        controller.get().setTheme(R.style.SceytAppTheme)
        controller.setup()
        try {
            block(controller.get())
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
