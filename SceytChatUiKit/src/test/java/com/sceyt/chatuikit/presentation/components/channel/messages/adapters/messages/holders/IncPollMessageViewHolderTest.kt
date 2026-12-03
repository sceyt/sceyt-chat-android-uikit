package com.sceyt.chatuikit.presentation.components.channel.messages.adapters.messages.holders

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.google.common.truth.Truth.assertThat
import com.sceyt.chatuikit.R
import com.sceyt.chatuikit.createMessage
import com.sceyt.chatuikit.data.models.messages.PollOption
import com.sceyt.chatuikit.data.models.messages.SceytPollDetails
import com.sceyt.chatuikit.data.models.messages.SceytReactionTotal
import com.sceyt.chatuikit.databinding.SceytItemIncPollMessageBinding
import com.sceyt.chatuikit.persistence.differs.MessageDiff
import com.sceyt.chatuikit.presentation.components.channel.messages.adapters.messages.MessageListItem
import com.sceyt.chatuikit.presentation.components.channel.messages.adapters.polls.PollOptionAdapter
import com.sceyt.chatuikit.presentation.components.channel.messages.adapters.reactions.ReactionItem
import com.sceyt.chatuikit.presentation.components.channel.messages.listeners.click.MessageClickListeners
import com.sceyt.chatuikit.styles.messages_list.item.MessageItemStyle
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IncPollMessageViewHolderTest {
    private val context = ContextThemeWrapper(RuntimeEnvironment.getApplication(), androidx.appcompat.R.style.Theme_AppCompat)
    private val binding = SceytItemIncPollMessageBinding.inflate(LayoutInflater.from(context))
    private val listeners = mock<MessageClickListeners.ClickListeners>()
    private val holder = IncPollMessageViewHolder(
        binding = binding,
        viewPoolReactions = RecyclerView.RecycledViewPool(),
        style = MessageItemStyle.Builder(context, null).build(),
        messageListeners = listeners,
        displayedListener = null,
    )

    @Test
    fun `binding a public poll renders its question options and results button`() {
        val item = pollItem()

        holder.bind(item, MessageDiff.DEFAULT)

        assertThat(binding.tvPollQuestion.text.toString()).isEqualTo(item.message.poll!!.name)
        assertThat(binding.tvPollType.text.toString()).isEqualTo(context.getString(R.string.sceyt_single_vote))
        val options = (binding.rvPollOptions.adapter as PollOptionAdapter).currentList
        assertThat(options.map { it.text }).containsExactly("Yes", "No").inOrder()
        assertThat(binding.divider.isVisible).isTrue()
        assertThat(binding.tvViewResults.isVisible).isTrue()
        assertThat(binding.tvViewResults.isEnabled).isTrue()
    }

    @Test
    fun `a finished anonymous poll with a reaction keeps its bubble width`() {
        val item = pollItem(anonymous = true, closed = true)
        val reaction = ReactionItem.Reaction(SceytReactionTotal("😂"), item.message.tid, isPending = false)
        holder.bind(
            item.copy(message = item.message.copy(messageReactions = listOf(reaction))),
            MessageDiff.DEFAULT,
        )

        val root = binding.root
        root.measure(
            View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        assertThat(binding.layoutDetails.width).isEqualTo(300)
        assertThat(binding.tvPollQuestion.lineCount).isEqualTo(1)
        assertThat(binding.tvPollType.lineCount).isEqualTo(1)
        assertThat(binding.tvPollType.text.toString()).isEqualTo(context.getString(R.string.sceyt_poll_finished))
        assertThat(binding.divider.isVisible).isFalse()
        assertThat(binding.tvViewResults.isVisible).isFalse()
        val reactions = root.findViewById<RecyclerView>(R.id.rvReactions)
        assertThat(reactions.isVisible).isTrue()
        assertThat(reactions.adapter!!.itemCount).isEqualTo(1)
    }

    @Test
    fun `message and results clicks use the latest item after the holder is reused`() {
        holder.bind(pollItem(tid = 1), MessageDiff.DEFAULT)
        val latestItem = pollItem(tid = 2)
        holder.bind(latestItem, MessageDiff.DEFAULT)

        binding.root.performClick()
        val longClickHandled = binding.root.performLongClick()
        binding.tvViewResults.performClick()

        assertThat(longClickHandled).isTrue()
        verify(listeners).onMessageClick(binding.root, latestItem)
        verify(listeners).onMessageLongClick(binding.root, latestItem)
        verify(listeners).onPollViewResultsClick(binding.root, latestItem)
    }

    private fun pollItem(tid: Long = 1, anonymous: Boolean = false, closed: Boolean = false): MessageListItem.MessageItem {
        val poll = SceytPollDetails(
            id = "poll-$tid",
            messageTid = tid,
            name = "Lunch?",
            description = "",
            anonymous = anonymous,
            allowMultipleVotes = false,
            allowVoteRetract = true,
            votesPerOption = mapOf("yes" to 1),
            options = listOf(PollOption("yes", "Yes", 0), PollOption("no", "No", 1)),
            votes = emptyList(),
            ownVotes = emptyList(),
            pendingVotes = null,
            createdAt = 1,
            updatedAt = 1,
            closedAt = 0,
            closed = closed,
        )
        return MessageListItem.MessageItem(
            createMessage(createdAt = 1, id = tid, tid = tid).copy(incoming = true, poll = poll),
        )
    }
}
