package com.sceyt.chatuikit.persistence.differs

import com.sceyt.chatuikit.data.hasDiff
import com.sceyt.chatuikit.data.models.channels.SceytChannel
import com.sceyt.chatuikit.persistence.extensions.equalsIgnoreNull
import com.sceyt.chatuikit.persistence.extensions.getPeer
import com.sceyt.chatuikit.persistence.extensions.isDirect

data class ChannelDiff(
    val subjectChanged: Boolean,
    val avatarViewChanged: Boolean,
    val lastMessageChanged: Boolean,
    val lastMessageStatusChanged: Boolean,
    val messagesClearedAtChanged: Boolean,
    val unreadCountChanged: Boolean,
    val muteStateChanged: Boolean,
    val presenceStateChanged: Boolean,
    val markedUsUnreadChanged: Boolean,
    val lastReadMsdChanged: Boolean,
    val peerBlockedChanged: Boolean,
    val activityStateChanged: Boolean,
    val membersChanged: Boolean,
    val metadataUpdated: Boolean,
    val urlUpdated: Boolean,
    val pinStateChanged: Boolean,
    val autoDeleteStateChanged: Boolean,
) {
    fun hasDifference(): Boolean {
        return subjectChanged || avatarViewChanged || lastMessageChanged || lastMessageStatusChanged ||
            messagesClearedAtChanged || unreadCountChanged || muteStateChanged || presenceStateChanged ||
            markedUsUnreadChanged || lastReadMsdChanged || peerBlockedChanged || activityStateChanged ||
            membersChanged || metadataUpdated || urlUpdated || pinStateChanged || autoDeleteStateChanged
    }

    companion object {
        val DEFAULT = ChannelDiff(
            subjectChanged = true,
            avatarViewChanged = true,
            lastMessageChanged = true,
            lastMessageStatusChanged = true,
            messagesClearedAtChanged = true,
            unreadCountChanged = true,
            muteStateChanged = true,
            presenceStateChanged = true,
            markedUsUnreadChanged = true,
            lastReadMsdChanged = true,
            peerBlockedChanged = true,
            activityStateChanged = true,
            membersChanged = true,
            metadataUpdated = true,
            urlUpdated = true,
            pinStateChanged = true,
            autoDeleteStateChanged = true
        )

        val DEFAULT_FALSE = ChannelDiff(
            subjectChanged = false,
            avatarViewChanged = false,
            lastMessageChanged = false,
            lastMessageStatusChanged = false,
            messagesClearedAtChanged = false,
            unreadCountChanged = false,
            muteStateChanged = false,
            presenceStateChanged = false,
            markedUsUnreadChanged = false,
            lastReadMsdChanged = false,
            peerBlockedChanged = false,
            activityStateChanged = false,
            membersChanged = false,
            metadataUpdated = false,
            urlUpdated = false,
            pinStateChanged = false,
            autoDeleteStateChanged = false
        )
    }
}

fun SceytChannel.diff(other: SceytChannel): ChannelDiff {
    val peer = getPeer()
    val otherPeer = other.getPeer()
    val isDirect = isDirect()
    val lastMessageParent = lastMessage?.parentMessage
    val otherLastMessageParent = other.lastMessage?.parentMessage
    val lastMessageChanged = lastMessage != other.lastMessage
        || lastMessage?.body.equalsIgnoreNull(other.lastMessage?.body).not()
        || lastMessage?.state != other.lastMessage?.state
        || lastMessage?.bodyAttributes.equalsIgnoreNull(other.lastMessage?.bodyAttributes).not()
        || lastMessageParent?.body.equalsIgnoreNull(otherLastMessageParent?.body).not()
        || lastMessageParent?.state != otherLastMessageParent?.state
    val pendingReactionChanged = pendingReactions != other.pendingReactions
    val userReactionsChanged =
        pendingReactionChanged || newReactions?.maxOfOrNull { it.id } != other.newReactions?.maxOfOrNull { it.id }
    val lastDraftMessageChanged = draftMessage != other.draftMessage
    val membersCountChanged = memberCount != other.memberCount || userRole != other.userRole
    val peerBlockedChanged = isDirect && peer?.user?.blocked != otherPeer?.user?.blocked
    val subjectChanged = isGroup && other.isGroup && subject.orEmpty() != other.subject.orEmpty()
    return ChannelDiff(
        subjectChanged = subjectChanged,
        avatarViewChanged = !iconUrl.equalsIgnoreNull(other.iconUrl),
        lastMessageChanged = lastMessageChanged || userReactionsChanged || lastDraftMessageChanged,
        lastMessageStatusChanged = lastMessage?.deliveryStatus != other.lastMessage?.deliveryStatus,
        messagesClearedAtChanged = messagesClearedAt != other.messagesClearedAt,
        unreadCountChanged = newMessageCount != other.newMessageCount,
        muteStateChanged = muted != other.muted,
        presenceStateChanged = isDirect && peer?.user?.presence?.hasDiff(otherPeer?.user?.presence) == true,
        markedUsUnreadChanged = unread != other.unread,
        lastReadMsdChanged = lastDisplayedMessageId != other.lastDisplayedMessageId,
        peerBlockedChanged = peerBlockedChanged,
        activityStateChanged = !events.equalsIgnoreNull(other.events),
        membersChanged = membersCountChanged,
        metadataUpdated = !metadata.equalsIgnoreNull(other.metadata),
        urlUpdated = !uri.equalsIgnoreNull(other.uri),
        pinStateChanged = pinnedAt != other.pinnedAt,
        autoDeleteStateChanged = autoDeleteEnabled != other.autoDeleteEnabled
    )
}
