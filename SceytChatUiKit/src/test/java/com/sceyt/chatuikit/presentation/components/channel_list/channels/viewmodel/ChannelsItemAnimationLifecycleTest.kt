package com.sceyt.chatuikit.presentation.components.channel_list.channels.viewmodel

import android.app.Application
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sceyt.chatuikit.extensions.animateItemsWhileResumed
import com.sceyt.chatuikit.presentation.components.channel_list.channels.components.ChannelsRV
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ChannelsItemAnimationLifecycleTest {
    @Test
    fun pausingWhileChatsRemainsAttachedClearsPendingMoveOffsets() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val rv = RecyclerView(activity).apply {
            layoutManager = LinearLayoutManager(activity)
            itemAnimator = ChannelsRV(activity).itemAnimator
        }
        rv.animateItemsWhileResumed(activity)
        val adapter = RowsAdapter()
        rv.adapter = adapter
        activity.setContentView(rv)
        rv.layoutRows()
        adapter.moveFirstRow()
        rv.layoutRows()

        assertTrue("A reorder should have a pending move", rv.isAnimating)
        assertTrue("The pending move should translate row views", rv.hasTranslatedRows())

        controller.pause()

        assertTrue("Opening another activity can pause without detaching Chats", rv.isAttachedToWindow)
        assertFalse("Pausing should immediately clear any unfinished row translations", rv.hasTranslatedRows())
        assertFalse("Pausing should complete RecyclerView item animations", rv.isAnimating)

        adapter.moveFirstRow()
        rv.layoutRows()
        assertFalse("Updates while paused should have no item animations", rv.isAnimating)
        assertFalse("Rows updated while paused should have no move offsets", rv.hasTranslatedRows())

        controller.resume()
        adapter.moveFirstRow()
        rv.layoutRows()
        assertTrue("The original row animator should work again after returning", rv.isAnimating)
        controller.pause().stop().destroy()
    }

    @Test
    fun usesTheConfiguredAnimatorWhenTheScreenIsResumed() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).create()
        val activity = controller.get()
        val rv = ChannelsRV(activity)
        val defaultAnimator = rv.itemAnimator
        rv.animateItemsWhileResumed(activity)

        assertSame(defaultAnimator, rv.itemAnimator)
        controller.start().resume()
        assertSame(defaultAnimator, rv.itemAnimator)

        rv.itemAnimator = null
        controller.pause().resume()
        assertNull(rv.itemAnimator)
        controller.pause().stop().destroy()
    }

    @Test
    fun keepsAnAnimatorClearedBeforeTheScreenIsResumed() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).create()
        val activity = controller.get()
        val rv = ChannelsRV(activity)
        rv.animateItemsWhileResumed(activity)

        rv.itemAnimator = null
        controller.start().resume()
        assertNull(rv.itemAnimator)
        controller.pause().stop().destroy()
    }

    @Test
    fun pausingBeforeAPendingMoveStartsNotifiesFinishListeners() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val rv = RecyclerView(activity).apply {
            layoutManager = LinearLayoutManager(activity)
            itemAnimator = ChannelsRV(activity).itemAnimator
        }
        rv.animateItemsWhileResumed(activity)
        val adapter = RowsAdapter()
        rv.adapter = adapter
        activity.setContentView(rv)
        rv.layoutRows()
        adapter.moveFirstRow()
        rv.layoutRows()

        var finishedCalls = 0
        rv.itemAnimator?.isRunning { finishedCalls++ }
        assertEquals("The move should still be pending", 0, finishedCalls)

        controller.pause()
        assertEquals("Pausing should finish the pending move", 1, finishedCalls)

        controller.resume()
        adapter.moveFirstRow()
        rv.layoutRows()
        rv.itemAnimator?.runPendingAnimations()
        rv.itemAnimator?.endAnimations()
        assertEquals("A later move should not call the old listener", 1, finishedCalls)
        controller.pause().stop().destroy()
    }

    @Test
    fun keepsTheAnimatorWhenTheListIsBoundToANewOwner() {
        val rv = ChannelsRV(RuntimeEnvironment.getApplication())
        val defaultAnimator = rv.itemAnimator
        val firstOwner = TestLifecycleOwner()
        rv.animateItemsWhileResumed(firstOwner)
        firstOwner.lifecycle.currentState = Lifecycle.State.RESUMED
        firstOwner.lifecycle.currentState = Lifecycle.State.DESTROYED

        val secondOwner = TestLifecycleOwner()
        rv.animateItemsWhileResumed(secondOwner)
        secondOwner.lifecycle.currentState = Lifecycle.State.RESUMED

        assertSame(defaultAnimator, rv.itemAnimator)
    }

    private fun RecyclerView.layoutRows() {
        measure(
            View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
        )
        layout(0, 0, 500, 400)
    }

    private fun RecyclerView.hasTranslatedRows(): Boolean =
        (0 until childCount).any { getChildAt(it).translationY != 0f }

    private class TestLifecycleOwner : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)
    }

    private class RowsAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private val rows = mutableListOf("First", "Second", "Third")

        fun moveFirstRow() {
            rows.add(1, rows.removeAt(0))
            notifyItemMoved(0, 1)
        }

        override fun getItemCount() = rows.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view = View(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 100)
            }
            return object : RecyclerView.ViewHolder(view) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            holder.itemView.contentDescription = rows[position]
        }
    }
}
