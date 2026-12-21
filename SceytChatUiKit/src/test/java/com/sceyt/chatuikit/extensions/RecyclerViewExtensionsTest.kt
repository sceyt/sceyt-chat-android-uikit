package com.sceyt.chatuikit.extensions

import android.app.Activity
import android.app.Application
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class RecyclerViewExtensionsTest {
    @Test
    fun visibleRowsAndTheirOffsetsFollowScrolling() {
        val controller = Robolectric.buildActivity(Activity::class.java).setup()
        try {
            val rv = RecyclerView(controller.get()).apply {
                layoutManager = LinearLayoutManager(context)
                adapter = RowsAdapter()
            }
            controller.get().setContentView(rv)
            shadowOf(Looper.getMainLooper()).idle()
            rv.measure(
                View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(150, View.MeasureSpec.EXACTLY),
            )
            rv.layout(0, 0, 500, 150)

            assertTrue(rv.isThePositionVisible(0))
            assertTrue(rv.isThePositionVisible(1))
            assertFalse(rv.isThePositionVisible(2))
            assertTrue(rv.checkIsNotVisibleItem(2))
            assertFalse(rv.checkIsNotVisibleItem(1))
            assertEquals(100, rv.getChildTopByPosition(1))
            assertEquals(-1, rv.getChildTopByPosition(2))

            val scrollDistances = mutableListOf<Int>()
            rv.addRVScrollListener(onScrolled = { _, _, dy -> scrollDistances += dy })
            rv.scrollBy(0, 100)

            assertEquals(listOf(100), scrollDistances)
            assertFalse(rv.isThePositionVisible(0))
            assertTrue(rv.isThePositionVisible(2))
            assertEquals(0, rv.getChildTopByPosition(1))
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun rowsWithoutALayoutManagerHaveNoVisiblePositionOrOffset() {
        val controller = Robolectric.buildActivity(Activity::class.java).setup()
        try {
            val rv = RecyclerView(controller.get())
            assertFalse(rv.isThePositionVisible(0))
            assertEquals(-1, rv.getChildTopByPosition(0))
        } finally {
            controller.pause().stop().destroy()
        }
    }

    private class RowsAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = 10

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val row = View(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 100)
            }
            return object : RecyclerView.ViewHolder(row) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
    }
}
