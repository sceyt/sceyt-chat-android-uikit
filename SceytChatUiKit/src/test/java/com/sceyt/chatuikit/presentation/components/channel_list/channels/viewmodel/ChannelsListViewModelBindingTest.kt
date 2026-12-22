package com.sceyt.chatuikit.presentation.components.channel_list.channels.viewmodel

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.lifecycle.MutableLiveData
import com.sceyt.chatuikit.presentation.components.channel_list.channels.ChannelListView
import com.sceyt.chatuikit.presentation.components.channel_list.channels.components.ChannelsRV
import com.sceyt.chatuikit.presentation.components.channel_list.search.SearchChannelInputView
import com.sceyt.chatuikit.presentation.components.channel_list.search.listeners.event.InputChangedListener
import com.sceyt.chatuikit.presentation.components.channel_list.search.listeners.event.InputTextSubmitListener
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ChannelsListViewModelBindingTest {
    @Test
    fun bindingTheListAnimatesRowsOnlyWhileResumed() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val rv = ChannelsRV(activity)
        val defaultAnimator = rv.itemAnimator
        val listView = mock<ChannelListView>()
        whenever(listView.getChannelsRv()).thenReturn(rv)
        val viewModel = mock<ChannelsViewModel>()
        whenever(viewModel.state).thenReturn(MutableStateFlow(ChannelListState()))
        whenever(viewModel.pageStateLiveData).thenReturn(MutableLiveData())

        viewModel.bind(listView, activity)

        assertSame(defaultAnimator, rv.itemAnimator)
        controller.pause()
        assertNull(rv.itemAnimator)
        controller.resume()
        assertSame(defaultAnimator, rv.itemAnimator)
        controller.pause().stop().destroy()
    }

    @Test
    fun bindingSearchLoadsChannelsOnlyForANewQuery() {
        val viewModel = mock<ChannelsViewModel>()
        whenever(viewModel.searchQuery).thenReturn("current")
        val searchView = mock<SearchChannelInputView>()

        viewModel.bind(searchView)

        val changed = argumentCaptor<InputChangedListener>()
        val submitted = argumentCaptor<InputTextSubmitListener>()
        verify(searchView).setDebouncedTextChangeListener(changed.capture())
        verify(searchView).setOnQuerySubmitListener(submitted.capture())

        changed.firstValue.onInputChanged("current")
        submitted.firstValue.onQueryTextSubmit("current")
        verify(viewModel, never()).getChannels(any(), anyOrNull(), any())

        changed.firstValue.onInputChanged("typed")
        verify(viewModel).getChannels("typed", null, false)

        submitted.firstValue.onQueryTextSubmit("")
        verify(viewModel).getChannels("", null, true)
    }
}
