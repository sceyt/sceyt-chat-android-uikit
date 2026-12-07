package com.sceyt.chatuikit.persistence.differs

import com.google.common.truth.Truth.assertThat
import com.sceyt.chat.models.message.BodyAttribute
import com.sceyt.chat.models.message.MarkerTotal
import com.sceyt.chat.models.message.MessageState
import com.sceyt.chat.models.message.PinDetails.PinType
import com.sceyt.chat.models.message.ReactionTotal
import com.sceyt.chat.models.user.UserState
import com.sceyt.chatuikit.createMessage
import com.sceyt.chatuikit.data.models.messages.AttachmentTypeEnum
import com.sceyt.chatuikit.data.models.messages.MarkerType
import com.sceyt.chatuikit.data.models.messages.MessageDeliveryStatus
import com.sceyt.chatuikit.data.models.messages.PendingVoteData
import com.sceyt.chatuikit.data.models.messages.PollOption
import com.sceyt.chatuikit.data.models.messages.SceytAttachment
import com.sceyt.chatuikit.data.models.messages.SceytMarker
import com.sceyt.chatuikit.data.models.messages.SceytMessage
import com.sceyt.chatuikit.data.models.messages.SceytPinDetails
import com.sceyt.chatuikit.data.models.messages.SceytPollDetails
import com.sceyt.chatuikit.data.models.messages.SceytReactionTotal
import com.sceyt.chatuikit.data.models.messages.SceytUser
import com.sceyt.chatuikit.data.models.messages.Vote
import com.sceyt.chatuikit.presentation.components.channel.messages.adapters.reactions.ReactionItem
import org.junit.Test

class MessageDifferTest {
    private val base = createMessage(createdAt = 1L, id = 1L, tid = 1L)

    private fun assertBoth(
        a: SceytMessage,
        b: SceytMessage,
        expected: Boolean,
        property: (MessageDiff) -> Boolean
    ) {
        assertThat(property(a.diff(b))).isEqualTo(expected)
        assertThat(property(a.diffContent(b))).isEqualTo(expected)
    }

    @Test
    fun `identical messages have no difference`() {
        assertThat(base.diff(base.copy()).hasDifference()).isFalse()
        assertThat(base.diffContent(base.copy()).hasDifference()).isFalse()
        assertThat(base.diff(base.copy())).isEqualTo(MessageDiff.DEFAULT_FALSE)
        assertThat(base.diffContent(base.copy())).isEqualTo(MessageDiff.DEFAULT_FALSE)
    }

    @Test
    fun `state change marks edited`() {
        assertBoth(base, base.copy(state = MessageState.Edited), true) { it.edited }
        assertBoth(base, base.copy(), false) { it.edited }
    }

    @Test
    fun `body change marks body changed`() {
        assertBoth(base, base.copy(body = "hi"), true) { it.bodyChanged }
        assertBoth(base, base.copy(body = ""), false) { it.bodyChanged }
    }

    @Test
    fun `body attributes change marks body changed`() {
        val styled = base.copy(bodyAttributes = listOf(BodyAttribute("bold", 0, 1, null)))
        val otherStyled = base.copy(bodyAttributes = listOf(BodyAttribute("italic", 0, 1, null)))

        assertBoth(base, styled, true) { it.bodyChanged }
        assertBoth(styled, base, true) { it.bodyChanged }
        assertBoth(styled, otherStyled, true) { it.bodyChanged }
        assertBoth(styled, styled.copy(), false) { it.bodyChanged }
    }

    @Test
    fun `null body attributes equals empty body attributes`() {
        assertBoth(base, base.copy(bodyAttributes = emptyList()), false) { it.bodyChanged }
        assertBoth(base.copy(bodyAttributes = emptyList()), base, false) { it.bodyChanged }
    }

    @Test
    fun `delivery status change marks status changed only for outgoing`() {
        val outgoing = base.copy(incoming = false, deliveryStatus = MessageDeliveryStatus.Sent)
        val incoming = base.copy(incoming = true, deliveryStatus = MessageDeliveryStatus.Sent)

        assertBoth(outgoing, outgoing.copy(deliveryStatus = MessageDeliveryStatus.Displayed), true) { it.statusChanged }
        assertBoth(outgoing, outgoing.copy(), false) { it.statusChanged }
        assertBoth(incoming, incoming.copy(deliveryStatus = MessageDeliveryStatus.Displayed), false) { it.statusChanged }
    }

    @Test
    fun `user avatar change marks avatar changed`() {
        val withAvatar = base.copy(user = user(avatar = "a.png"))

        assertBoth(withAvatar, withAvatar.copy(user = user(avatar = "b.png")), true) { it.avatarChanged }
        assertBoth(withAvatar, base, true) { it.avatarChanged }
        assertBoth(withAvatar, withAvatar.copy(), false) { it.avatarChanged }
    }

    @Test
    fun `null avatar equals blank avatar`() {
        assertBoth(base.copy(user = user(avatar = null)), base.copy(user = user(avatar = "")), false) { it.avatarChanged }
        assertBoth(base, base.copy(user = user(avatar = null)), false) { it.avatarChanged }
    }

    @Test
    fun `user name change marks name changed`() {
        val named = base.copy(user = user(first = "John", last = "Doe"))

        assertBoth(named, named.copy(user = user(first = "Jane", last = "Doe")), true) { it.nameChanged }
        assertBoth(named, named.copy(user = user(first = "John", last = "Smith")), true) { it.nameChanged }
        assertBoth(named, base, true) { it.nameChanged }
        assertBoth(named, named.copy(), false) { it.nameChanged }
    }

    @Test
    fun `reply count change marks reply count changed`() {
        assertBoth(base, base.copy(replyCount = 2L), true) { it.replyCountChanged }
        assertBoth(base, base.copy(), false) { it.replyCountChanged }
    }

    @Test
    fun `parent message change marks reply container changed`() {
        val parent = createMessage(createdAt = 1L, id = 10L, tid = 10L).copy(body = "parent", user = user("u1"))

        assertBoth(base, base.copy(parentMessage = parent), true) { it.replyContainerChanged }
        assertBoth(
            base.copy(parentMessage = parent),
            base.copy(parentMessage = parent.copy(tid = 11L)),
            true
        ) { it.replyContainerChanged }
        assertBoth(
            base.copy(parentMessage = parent),
            base.copy(parentMessage = parent.copy(body = "changed")),
            true
        ) { it.replyContainerChanged }
        assertBoth(
            base.copy(parentMessage = parent),
            base.copy(parentMessage = parent.copy(state = MessageState.Edited)),
            true
        ) { it.replyContainerChanged }
        assertBoth(
            base.copy(parentMessage = parent),
            base.copy(parentMessage = parent.copy(user = user("u2"))),
            true
        ) { it.replyContainerChanged }
        assertBoth(
            base.copy(parentMessage = parent),
            base.copy(parentMessage = parent.copy()),
            false
        ) { it.replyContainerChanged }
    }

    @Test
    fun `diff compares message reactions`() {
        val reacted = base.copy(messageReactions = listOf(reaction("x")))

        assertThat(base.diff(reacted).reactionsChanged).isTrue()
        assertThat(reacted.diff(base).reactionsChanged).isTrue()
        assertThat(reacted.diff(reacted.copy(messageReactions = listOf(reaction("y")))).reactionsChanged).isTrue()
        assertThat(reacted.diff(reacted.copy()).reactionsChanged).isFalse()
    }

    @Test
    fun `diff treats null and empty message reactions as equal`() {
        assertThat(base.diff(base.copy(messageReactions = emptyList())).reactionsChanged).isFalse()
        assertThat(base.copy(messageReactions = emptyList()).diff(base).reactionsChanged).isFalse()
    }

    @Test
    fun `diff ignores reaction totals when message reactions are null`() {
        val withTotals = base.copy(reactionTotals = listOf(ReactionTotal("x", 1, 0L)))

        assertThat(base.diff(withTotals).reactionsChanged).isFalse()
        assertThat(withTotals.diff(base).reactionsChanged).isFalse()
    }

    @Test
    fun `diffContent compares reaction totals`() {
        val withTotals = base.copy(reactionTotals = listOf(ReactionTotal("x", 1, 0L)))

        assertThat(base.diffContent(withTotals).reactionsChanged).isTrue()
        assertThat(withTotals.diffContent(base).reactionsChanged).isTrue()
        assertThat(withTotals.diffContent(withTotals.copy(reactionTotals = listOf(ReactionTotal("x", 2, 0L)))).reactionsChanged).isTrue()
        assertThat(withTotals.diffContent(withTotals.copy()).reactionsChanged).isFalse()
    }

    @Test
    fun `diffContent treats null and empty reaction totals as equal`() {
        assertThat(base.diffContent(base.copy(reactionTotals = emptyList())).reactionsChanged).isFalse()
        assertThat(base.copy(reactionTotals = emptyList()).diffContent(base).reactionsChanged).isFalse()
    }

    @Test
    fun `diff detects avatar and name visibility changes`() {
        assertThat(base.diff(base.copy(shouldShowAvatarAndName = true)).showAvatarAndNameChanged).isTrue()
        assertThat(base.diff(base.copy(disabledShowAvatarAndName = true)).showAvatarAndNameChanged).isTrue()
        assertThat(base.diff(base.copy()).showAvatarAndNameChanged).isFalse()
    }

    @Test
    fun `diffContent never reports avatar and name visibility changes`() {
        assertThat(base.diffContent(base.copy(shouldShowAvatarAndName = true)).showAvatarAndNameChanged).isFalse()
        assertThat(base.diffContent(base.copy(disabledShowAvatarAndName = true)).showAvatarAndNameChanged).isFalse()
    }

    @Test
    fun `attachment count change marks files changed`() {
        val withFile = base.copy(attachments = listOf(attachment()))
        val withTwoFiles = base.copy(attachments = listOf(attachment(), attachment()))

        assertBoth(base, withFile, true) { it.filesChanged }
        assertBoth(withFile, base, true) { it.filesChanged }
        assertBoth(withFile, withTwoFiles, true) { it.filesChanged }
        assertBoth(withFile, withFile.copy(), false) { it.filesChanged }
    }

    @Test
    fun `null attachments equals empty attachments`() {
        assertBoth(base, base.copy(attachments = emptyList()), false) { it.filesChanged }
        assertBoth(base.copy(attachments = emptyList()), base, false) { it.filesChanged }
    }

    @Test
    fun `selection change marks selection changed`() {
        assertBoth(base, base.copy(isSelected = true), true) { it.selectionChanged }
        assertBoth(base, base.copy(), false) { it.selectionChanged }
    }

    @Test
    fun `metadata change marks metadata changed`() {
        val withMetadata = base.copy(metadata = "{\"a\":1}")

        assertBoth(base, withMetadata, true) { it.metadataChanged }
        assertBoth(withMetadata, base, true) { it.metadataChanged }
        assertBoth(withMetadata, withMetadata.copy(metadata = "{\"a\":2}"), true) { it.metadataChanged }
        assertBoth(withMetadata, withMetadata.copy(), false) { it.metadataChanged }
    }

    @Test
    fun `null metadata equals blank metadata`() {
        assertBoth(base, base.copy(metadata = ""), false) { it.metadataChanged }
        assertBoth(base.copy(metadata = ""), base, false) { it.metadataChanged }
    }

    @Test
    fun `adding a poll marks poll changed`() {
        val withPoll = base.copy(poll = poll())

        assertBoth(base, withPoll, true) { it.pollChanged }
    }

    @Test
    fun `removing a poll marks poll changed`() {
        val withPoll = base.copy(poll = poll())

        assertBoth(withPoll, base, true) { it.pollChanged }
    }

    @Test
    fun `identical polls are not changed`() {
        assertBoth(base.copy(poll = poll()), base.copy(poll = poll()), false) { it.pollChanged }
    }

    @Test
    fun `message without poll on both sides is not poll changed`() {
        assertBoth(base, base.copy(), false) { it.pollChanged }
    }

    @Test
    fun `poll field change marks poll changed`() {
        val vote = Vote("o1", 1L, null)
        val pending = PendingVoteData("p1", 1L, "o1", 1L, true, user("u1"))
        val changes = listOf(
            poll().copy(id = "other"),
            poll().copy(messageTid = 2L),
            poll().copy(name = "other"),
            poll().copy(description = "other"),
            poll().copy(anonymous = true),
            poll().copy(allowMultipleVotes = true),
            poll().copy(allowVoteRetract = true),
            poll().copy(votesPerOption = mapOf("o1" to 1)),
            poll().copy(options = listOf(PollOption("o1", "A", 0))),
            poll().copy(votes = listOf(vote)),
            poll().copy(ownVotes = listOf(vote)),
            poll().copy(pendingVotes = listOf(pending)),
            poll().copy(createdAt = 2L),
            poll().copy(updatedAt = 2L),
            poll().copy(closedAt = 2L),
            poll().copy(closed = true),
        )

        changes.forEach { changed ->
            assertThat(poll().pollChanged(changed)).isTrue()
            assertThat(changed.pollChanged(poll())).isTrue()
        }
    }

    @Test
    fun `poll text change ignores surrounding whitespace`() {
        assertThat(poll(name = "Question").pollChanged(poll(name = " Question "))).isFalse()
        assertThat(poll(description = "").pollChanged(poll(description = " "))).isFalse()
    }

    @Test
    fun `null pending votes equals empty pending votes`() {
        assertThat(poll().pollChanged(poll().copy(pendingVotes = emptyList()))).isFalse()
        assertThat(poll().copy(pendingVotes = emptyList()).pollChanged(poll())).isFalse()
    }

    @Test
    fun `poll changed against null is true`() {
        assertThat(poll().pollChanged(null)).isTrue()
    }

    @Test
    fun `identical poll is not changed`() {
        assertThat(poll().pollChanged(poll())).isFalse()
    }

    @Test
    fun `null pin details equals unpinned details`() {
        val unpinned = base.copy(pinDetails = pin(false))

        assertBoth(base, unpinned, false) { it.pinChanged }
        assertBoth(unpinned, base, false) { it.pinChanged }
    }

    @Test
    fun `pinning and unpinning marks pin changed`() {
        val pinned = base.copy(pinDetails = pin(true))

        assertBoth(base, pinned, true) { it.pinChanged }
        assertBoth(pinned, base, true) { it.pinChanged }
        assertBoth(pinned, base.copy(pinDetails = pin(false)), true) { it.pinChanged }
        assertBoth(pinned, pinned.copy(), false) { it.pinChanged }
    }

    @Test
    fun `self destruct state change on outgoing view once message`() {
        val closed = base.copy(incoming = false, viewOnce = true)
        val opened = closed.copy(markerTotals = listOf(MarkerTotal(MarkerType.Opened.value, 1)))

        assertBoth(closed, opened, true) { it.isSelfDestructedChanged }
        assertBoth(opened, closed, true) { it.isSelfDestructedChanged }
        assertBoth(closed, closed.copy(), false) { it.isSelfDestructedChanged }
        assertBoth(
            closed,
            closed.copy(markerTotals = listOf(MarkerTotal(MarkerType.Displayed.value, 1))),
            false
        ) { it.isSelfDestructedChanged }
    }

    @Test
    fun `self destruct state change on incoming view once message`() {
        val closed = base.copy(incoming = true, viewOnce = true)
        val opened = closed.copy(
            userMarkers = listOf(SceytMarker(1L, "u1", null, MarkerType.Opened.value, 1L))
        )

        assertBoth(closed, opened, true) { it.isSelfDestructedChanged }
        assertBoth(opened, closed, true) { it.isSelfDestructedChanged }
        assertBoth(closed, closed.copy(), false) { it.isSelfDestructedChanged }
    }

    @Test
    fun `self destruct is ignored unless both messages are view once`() {
        val opened = base.copy(
            incoming = false,
            viewOnce = true,
            markerTotals = listOf(MarkerTotal(MarkerType.Opened.value, 1))
        )
        val closedNotViewOnce = base.copy(incoming = false, viewOnce = false)

        assertThat(opened.isSelfDestructedChanged(closedNotViewOnce)).isFalse()
        assertThat(closedNotViewOnce.isSelfDestructedChanged(opened)).isFalse()
        assertThat(closedNotViewOnce.isSelfDestructedChanged(closedNotViewOnce.copy())).isFalse()
    }

    @Test
    fun `info row changes on edit status or pin`() {
        assertThat(MessageDiff.DEFAULT_FALSE.infoRowChanged()).isFalse()
        assertThat(MessageDiff.DEFAULT_FALSE.copy(edited = true).infoRowChanged()).isTrue()
        assertThat(MessageDiff.DEFAULT_FALSE.copy(statusChanged = true).infoRowChanged()).isTrue()
        assertThat(MessageDiff.DEFAULT_FALSE.copy(pinChanged = true).infoRowChanged()).isTrue()
        assertThat(MessageDiff.DEFAULT_FALSE.copy(bodyChanged = true).infoRowChanged()).isFalse()
    }

    @Test
    fun `has difference reflects every flag`() {
        val flags = listOf(
            MessageDiff.DEFAULT_FALSE.copy(edited = true),
            MessageDiff.DEFAULT_FALSE.copy(bodyChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(statusChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(avatarChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(nameChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(replyCountChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(replyContainerChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(reactionsChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(showAvatarAndNameChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(filesChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(selectionChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(metadataChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(pollChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(pinChanged = true),
            MessageDiff.DEFAULT_FALSE.copy(isSelfDestructedChanged = true),
        )

        assertThat(MessageDiff.DEFAULT_FALSE.hasDifference()).isFalse()
        assertThat(MessageDiff.DEFAULT.hasDifference()).isTrue()
        flags.forEach { assertThat(it.hasDifference()).isTrue() }
    }

    @Test
    fun `to string lists the flags`() {
        val text = MessageDiff.DEFAULT.toString()

        assertThat(text).contains("edited: true")
        assertThat(text).contains("pinChanged: true")
        assertThat(text).contains("viewOnceStateChanged: true")
    }

    private fun user(
        id: String = "u1",
        first: String = "",
        last: String = "",
        avatar: String? = null
    ) = SceytUser(
        id = id,
        username = id,
        firstName = first,
        lastName = last,
        avatarURL = avatar,
        metadataMap = null,
        presence = null,
        state = UserState.Active,
        blocked = false
    )

    private fun reaction(key: String) =
        ReactionItem.Reaction(SceytReactionTotal(key), 1L, false)

    private fun pin(isPinned: Boolean) =
        SceytPinDetails(
            isPinned = isPinned,
            pinnedTill = 0L,
            pinType = PinType.SHARED
        )

    private fun poll(name: String = "Question", description: String = "") = SceytPollDetails(
        id = "p1",
        messageTid = 1L,
        name = name,
        description = description,
        anonymous = false,
        allowMultipleVotes = false,
        allowVoteRetract = false,
        votesPerOption = emptyMap(),
        options = emptyList(),
        votes = emptyList(),
        ownVotes = emptyList(),
        pendingVotes = null,
        createdAt = 1L,
        updatedAt = 1L,
        closedAt = 0L,
        closed = false
    )

    private fun attachment() = SceytAttachment(
        id = 1L,
        messageId = 1L,
        messageTid = 1L,
        userId = null,
        name = "a.txt",
        type = AttachmentTypeEnum.File.value,
        metadata = null,
        fileSize = 1L,
        createdAt = 1L,
        url = null,
        filePath = null,
        transferState = null,
        progressPercent = null,
        originalFilePath = null,
        linkPreviewDetails = null,
    )
}
