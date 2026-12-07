package com.sceyt.chatuikit.persistence.differs

import com.google.common.truth.Truth.assertThat
import com.sceyt.chat.models.message.BodyAttribute
import com.sceyt.chat.models.message.MessageState
import com.sceyt.chat.models.role.Role
import com.sceyt.chat.models.user.PresenceState
import com.sceyt.chat.models.user.UserState
import com.sceyt.chatuikit.SceytChatUIFacade
import com.sceyt.chatuikit.createChannel
import com.sceyt.chatuikit.createMessage
import com.sceyt.chatuikit.data.models.channels.DraftMessage
import com.sceyt.chatuikit.data.models.channels.SceytChannel
import com.sceyt.chatuikit.data.models.channels.SceytMember
import com.sceyt.chatuikit.data.models.messages.MessageDeliveryStatus
import com.sceyt.chatuikit.data.models.messages.PendingReactionData
import com.sceyt.chatuikit.data.models.messages.SceytPresence
import com.sceyt.chatuikit.data.models.messages.SceytReaction
import com.sceyt.chatuikit.data.models.messages.SceytUser
import com.sceyt.chatuikit.koin.SceytKoinApp
import com.sceyt.chatuikit.presentation.components.channel.header.helpers.ChannelEventData
import com.sceyt.chatuikit.presentation.components.channel.input.data.ChannelEventEnum
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ChannelDifferTest {
    private val message = createMessage(createdAt = 1L, id = 1L, tid = 1L)
    private val direct = createChannel(id = 1L, pinnedAt = 0L, createdAt = 1L, lastMessage = message)
    private val group = direct.copy(type = "group", subject = "Group")
    private val chatUIFacade = mock<SceytChatUIFacade>()

    @Before
    fun setUp() {
        stopKoin()
        whenever(chatUIFacade.myId).thenReturn("me")
        SceytKoinApp.koinApp = startKoin {
            modules(module { single { chatUIFacade } })
        }
    }

    @After
    fun tearDown() {
        SceytKoinApp.koinApp = null
        stopKoin()
    }

    private fun assertDiff(
        a: SceytChannel,
        b: SceytChannel,
        expected: Boolean,
        property: (ChannelDiff) -> Boolean
    ) {
        assertThat(property(a.diff(b))).isEqualTo(expected)
    }

    @Test
    fun `identical channels have no difference`() {
        assertThat(direct.diff(direct.copy()).hasDifference()).isFalse()
        assertThat(direct.diff(direct.copy())).isEqualTo(ChannelDiff.DEFAULT_FALSE)
        assertThat(group.diff(group.copy()).hasDifference()).isFalse()
    }

    @Test
    fun `group subject change marks subject changed`() {
        assertDiff(group, group.copy(subject = "Other"), true) { it.subjectChanged }
        assertDiff(group, group.copy(), false) { it.subjectChanged }
    }

    @Test
    fun `null group subject equals blank subject`() {
        assertDiff(group.copy(subject = null), group.copy(subject = ""), false) { it.subjectChanged }
    }

    @Test
    fun `subject change is ignored for direct channels`() {
        assertDiff(direct, direct.copy(subject = "Other"), false) { it.subjectChanged }
    }

    @Test
    fun `subject change is ignored when channel type changes`() {
        assertDiff(group, direct.copy(subject = "Other"), false) { it.subjectChanged }
        assertDiff(direct, group, false) { it.subjectChanged }
    }

    @Test
    fun `group avatar change marks avatar view changed`() {
        val withAvatar = group.copy(avatarUrl = "a.png")

        assertDiff(withAvatar, withAvatar.copy(avatarUrl = "b.png"), true) { it.avatarViewChanged }
        assertDiff(withAvatar, group.copy(avatarUrl = ""), true) { it.avatarViewChanged }
        assertDiff(withAvatar, withAvatar.copy(), false) { it.avatarViewChanged }
    }

    @Test
    fun `null group avatar equals blank avatar`() {
        assertDiff(group.copy(avatarUrl = null), group.copy(avatarUrl = ""), false) { it.avatarViewChanged }
    }

    @Test
    fun `direct avatar follows the peer avatar`() {
        val peerWithAvatar = direct.copy(members = listOf(member("peer", avatar = "a.png")))
        val peerWithOtherAvatar = direct.copy(members = listOf(member("peer", avatar = "b.png")))

        assertDiff(peerWithAvatar, peerWithOtherAvatar, true) { it.avatarViewChanged }
        assertDiff(peerWithAvatar, peerWithAvatar.copy(), false) { it.avatarViewChanged }
        assertDiff(peerWithAvatar, peerWithAvatar.copy(avatarUrl = "ignored.png"), false) { it.avatarViewChanged }
    }

    @Test
    fun `last message replaced marks last message changed`() {
        val other = direct.copy(lastMessage = createMessage(createdAt = 2L, id = 2L, tid = 2L))

        assertDiff(direct, other, true) { it.lastMessageChanged }
        assertDiff(direct, direct.copy(lastMessage = null), true) { it.lastMessageChanged }
        assertDiff(direct.copy(lastMessage = null), direct, true) { it.lastMessageChanged }
        assertDiff(direct.copy(lastMessage = null), direct.copy(lastMessage = null), false) { it.lastMessageChanged }
    }

    @Test
    fun `last message body change marks last message changed`() {
        assertDiff(direct, direct.copy(lastMessage = message.copy(body = "hi")), true) { it.lastMessageChanged }
        assertDiff(direct, direct.copy(lastMessage = message.copy(body = "  ")), false) { it.lastMessageChanged }
    }

    @Test
    fun `last message state change marks last message changed`() {
        assertDiff(
            direct,
            direct.copy(lastMessage = message.copy(state = MessageState.Edited)),
            true
        ) { it.lastMessageChanged }
    }

    @Test
    fun `last message body attributes change is detected both ways`() {
        val styled = direct.copy(
            lastMessage = message.copy(bodyAttributes = listOf(BodyAttribute("bold", 0, 1, null)))
        )

        assertDiff(direct, styled, true) { it.lastMessageChanged }
        assertDiff(styled, direct, true) { it.lastMessageChanged }
        assertDiff(styled, styled.copy(), false) { it.lastMessageChanged }
    }

    @Test
    fun `null last message body attributes equals empty`() {
        val empty = direct.copy(lastMessage = message.copy(bodyAttributes = emptyList()))

        assertDiff(direct, empty, false) { it.lastMessageChanged }
        assertDiff(empty, direct, false) { it.lastMessageChanged }
    }

    @Test
    fun `last message parent change marks last message changed`() {
        val parent = createMessage(createdAt = 1L, id = 10L, tid = 10L).copy(body = "parent")
        val withParent = direct.copy(lastMessage = message.copy(parentMessage = parent))

        assertDiff(
            withParent,
            direct.copy(lastMessage = message.copy(parentMessage = parent.copy(body = "changed"))),
            true
        ) { it.lastMessageChanged }
        assertDiff(
            withParent,
            direct.copy(lastMessage = message.copy(parentMessage = parent.copy(state = MessageState.Edited))),
            true
        ) { it.lastMessageChanged }
        assertDiff(withParent, withParent.copy(), false) { it.lastMessageChanged }
    }

    @Test
    fun `pending reactions change marks last message changed`() {
        val pending = pendingReaction("like")

        assertDiff(direct, direct.copy(pendingReactions = listOf(pending)), true) { it.lastMessageChanged }
        assertDiff(direct.copy(pendingReactions = listOf(pending)), direct, true) { it.lastMessageChanged }
        assertDiff(
            direct.copy(pendingReactions = listOf(pending)),
            direct.copy(pendingReactions = listOf(pending)),
            false
        ) { it.lastMessageChanged }
    }

    @Test
    fun `new reaction with a higher id marks last message changed`() {
        val first = direct.copy(newReactions = listOf(reaction(1L)))
        val second = direct.copy(newReactions = listOf(reaction(1L), reaction(2L)))

        assertDiff(first, second, true) { it.lastMessageChanged }
        assertDiff(direct, first, true) { it.lastMessageChanged }
        assertDiff(first, first.copy(), false) { it.lastMessageChanged }
    }

    @Test
    fun `draft message change marks last message changed`() {
        val draft = draft("hello")

        assertDiff(direct, direct.copy(draftMessage = draft), true) { it.lastMessageChanged }
        assertDiff(direct.copy(draftMessage = draft), direct.copy(draftMessage = draft.copy(body = "bye")), true) { it.lastMessageChanged }
        assertDiff(direct.copy(draftMessage = draft), direct.copy(draftMessage = draft.copy()), false) { it.lastMessageChanged }
    }

    @Test
    fun `last message delivery status change marks status changed`() {
        val sent = direct.copy(lastMessage = message.copy(deliveryStatus = MessageDeliveryStatus.Sent))
        val displayed = direct.copy(lastMessage = message.copy(deliveryStatus = MessageDeliveryStatus.Displayed))

        assertDiff(sent, displayed, true) { it.lastMessageStatusChanged }
        assertDiff(sent, sent.copy(), false) { it.lastMessageStatusChanged }
        assertDiff(sent, direct.copy(lastMessage = null), true) { it.lastMessageStatusChanged }
    }

    @Test
    fun `messages cleared at change marks cleared changed`() {
        assertDiff(direct, direct.copy(messagesClearedAt = 5L), true) { it.messagesClearedAtChanged }
        assertDiff(direct, direct.copy(), false) { it.messagesClearedAtChanged }
    }

    @Test
    fun `new message count change marks unread count changed`() {
        assertDiff(direct, direct.copy(newMessageCount = 3L), true) { it.unreadCountChanged }
        assertDiff(direct, direct.copy(), false) { it.unreadCountChanged }
    }

    @Test
    fun `muted change marks mute state changed`() {
        assertDiff(direct, direct.copy(muted = true), true) { it.muteStateChanged }
        assertDiff(direct, direct.copy(), false) { it.muteStateChanged }
    }

    @Test
    fun `peer presence change marks presence changed for direct channels`() {
        val online = direct.copy(members = listOf(member("peer", presence = presence(PresenceState.Online))))
        val offline = direct.copy(members = listOf(member("peer", presence = presence(PresenceState.Offline))))
        val otherStatus = direct.copy(members = listOf(member("peer", presence = presence(PresenceState.Online, status = "busy"))))
        val otherActive = direct.copy(members = listOf(member("peer", presence = presence(PresenceState.Online, lastActiveAt = 9L))))

        assertDiff(online, offline, true) { it.presenceStateChanged }
        assertDiff(online, otherStatus, true) { it.presenceStateChanged }
        assertDiff(online, otherActive, true) { it.presenceStateChanged }
        assertDiff(online, online.copy(), false) { it.presenceStateChanged }
    }

    @Test
    fun `presence change is ignored for group channels`() {
        val online = group.copy(members = listOf(member("peer", presence = presence(PresenceState.Online))))
        val offline = group.copy(members = listOf(member("peer", presence = presence(PresenceState.Offline))))

        assertDiff(online, offline, false) { it.presenceStateChanged }
    }

    @Test
    fun `unread marker change marks marked us unread changed`() {
        assertDiff(direct, direct.copy(unread = true), true) { it.markedUsUnreadChanged }
        assertDiff(direct, direct.copy(), false) { it.markedUsUnreadChanged }
    }

    @Test
    fun `last displayed message change marks last read changed`() {
        assertDiff(direct, direct.copy(lastDisplayedMessageId = 7L), true) { it.lastReadMsdChanged }
        assertDiff(direct, direct.copy(), false) { it.lastReadMsdChanged }
    }

    @Test
    fun `peer blocked change marks peer blocked changed for direct channels`() {
        val blocked = direct.copy(members = listOf(member("peer", blocked = true)))
        val notBlocked = direct.copy(members = listOf(member("peer", blocked = false)))

        assertDiff(blocked, notBlocked, true) { it.peerBlockedChanged }
        assertDiff(notBlocked, blocked, true) { it.peerBlockedChanged }
        assertDiff(blocked, blocked.copy(), false) { it.peerBlockedChanged }
    }

    @Test
    fun `peer blocked change is ignored for group channels`() {
        val blocked = group.copy(members = listOf(member("peer", blocked = true)))
        val notBlocked = group.copy(members = listOf(member("peer", blocked = false)))

        assertDiff(blocked, notBlocked, false) { it.peerBlockedChanged }
    }

    @Test
    fun `events change marks activity state changed`() {
        val typing = direct.copy(events = listOf(ChannelEventData(direct, user("u1"), ChannelEventEnum.Typing)))
        val sameUserTyping = direct.copy(events = listOf(ChannelEventData(direct, user("u1"), ChannelEventEnum.Recording)))
        val otherUserTyping = direct.copy(events = listOf(ChannelEventData(direct, user("u2"), ChannelEventEnum.Typing)))

        assertDiff(direct, typing, true) { it.activityStateChanged }
        assertDiff(typing, direct, true) { it.activityStateChanged }
        assertDiff(typing, otherUserTyping, true) { it.activityStateChanged }
        assertDiff(typing, sameUserTyping, false) { it.activityStateChanged }
        assertDiff(typing, typing.copy(), false) { it.activityStateChanged }
    }

    @Test
    fun `null events equals empty events`() {
        assertDiff(direct, direct.copy(events = emptyList()), false) { it.activityStateChanged }
        assertDiff(direct.copy(events = emptyList()), direct, false) { it.activityStateChanged }
    }

    @Test
    fun `member count or role change marks members changed`() {
        assertDiff(direct, direct.copy(memberCount = 5L), true) { it.membersChanged }
        assertDiff(direct, direct.copy(userRole = "admin"), true) { it.membersChanged }
        assertDiff(direct, direct.copy(), false) { it.membersChanged }
    }

    @Test
    fun `metadata change marks metadata updated`() {
        val withMetadata = direct.copy(metadata = "{\"a\":1}")

        assertDiff(direct, withMetadata, true) { it.metadataUpdated }
        assertDiff(withMetadata, direct, true) { it.metadataUpdated }
        assertDiff(withMetadata, withMetadata.copy(metadata = "{\"a\":2}"), true) { it.metadataUpdated }
        assertDiff(withMetadata, withMetadata.copy(), false) { it.metadataUpdated }
    }

    @Test
    fun `null metadata equals blank metadata`() {
        assertDiff(direct, direct.copy(metadata = ""), false) { it.metadataUpdated }
        assertDiff(direct.copy(metadata = ""), direct, false) { it.metadataUpdated }
    }

    @Test
    fun `uri change marks url updated`() {
        val withUri = direct.copy(uri = "chat")

        assertDiff(direct, withUri, true) { it.urlUpdated }
        assertDiff(withUri, direct, true) { it.urlUpdated }
        assertDiff(withUri, withUri.copy(uri = "other"), true) { it.urlUpdated }
        assertDiff(withUri, withUri.copy(), false) { it.urlUpdated }
    }

    @Test
    fun `null uri equals blank uri`() {
        assertDiff(direct, direct.copy(uri = ""), false) { it.urlUpdated }
        assertDiff(direct.copy(uri = ""), direct, false) { it.urlUpdated }
    }

    @Test
    fun `pinned at change marks pin state changed`() {
        assertDiff(direct, direct.copy(pinnedAt = 5L), true) { it.pinStateChanged }
        assertDiff(direct.copy(pinnedAt = 5L), direct, true) { it.pinStateChanged }
        assertDiff(direct, direct.copy(), false) { it.pinStateChanged }
    }

    @Test
    fun `auto delete toggle marks auto delete state changed`() {
        val enabled = direct.copy(messageRetentionPeriod = 60L)

        assertDiff(direct, enabled, true) { it.autoDeleteStateChanged }
        assertDiff(enabled, direct, true) { it.autoDeleteStateChanged }
        assertDiff(enabled, enabled.copy(messageRetentionPeriod = 120L), false) { it.autoDeleteStateChanged }
        assertDiff(direct, direct.copy(), false) { it.autoDeleteStateChanged }
    }

    @Test
    fun `has difference reflects every flag`() {
        val flags = listOf(
            ChannelDiff.DEFAULT_FALSE.copy(subjectChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(avatarViewChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(lastMessageChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(lastMessageStatusChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(messagesClearedAtChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(unreadCountChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(muteStateChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(presenceStateChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(markedUsUnreadChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(lastReadMsdChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(peerBlockedChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(activityStateChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(membersChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(metadataUpdated = true),
            ChannelDiff.DEFAULT_FALSE.copy(urlUpdated = true),
            ChannelDiff.DEFAULT_FALSE.copy(pinStateChanged = true),
            ChannelDiff.DEFAULT_FALSE.copy(autoDeleteStateChanged = true),
        )

        assertThat(ChannelDiff.DEFAULT_FALSE.hasDifference()).isFalse()
        assertThat(ChannelDiff.DEFAULT.hasDifference()).isTrue()
        flags.forEach { assertThat(it.hasDifference()).isTrue() }
    }

    private fun user(
        id: String,
        avatar: String? = null,
        presence: SceytPresence? = null,
        blocked: Boolean = false
    ) = SceytUser(
        id = id,
        username = id,
        firstName = "",
        lastName = "",
        avatarURL = avatar,
        metadataMap = null,
        presence = presence,
        state = UserState.Active,
        blocked = blocked
    )

    private fun member(
        id: String,
        avatar: String? = null,
        presence: SceytPresence? = null,
        blocked: Boolean = false
    ) = SceytMember(Role("member"), user(id, avatar, presence, blocked))

    private fun presence(
        state: PresenceState,
        status: String = "",
        lastActiveAt: Long = 0L
    ) = SceytPresence(state, status, lastActiveAt)

    private fun pendingReaction(key: String) = PendingReactionData(
        messageId = 1L,
        key = key,
        score = 1,
        count = 1L,
        createdAt = 1L,
        isAdd = true,
        incomingMsg = false
    )

    private fun reaction(id: Long) = SceytReaction(
        id = id,
        messageId = 1L,
        key = "like",
        score = 1,
        reason = "",
        createdAt = 1L,
        user = null,
        pending = false
    )

    private fun draft(body: String) = DraftMessage(
        channelId = 1L,
        body = body,
        createdAt = 1L,
        mentionUsers = null,
        replyOrEditMessage = null,
        isReply = false,
        bodyAttributes = null,
        attachments = null,
        voiceAttachment = null,
        viewOnce = false
    )
}
