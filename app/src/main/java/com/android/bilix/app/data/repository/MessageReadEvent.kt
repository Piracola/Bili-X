package com.android.bilix.app.data.repository

import com.android.bilix.app.core.store.AccountSessionIdentity

internal sealed interface MessageReadEvent {
    data object Changed : MessageReadEvent

    data class PrivateSession(
        val talkerId: Long,
        val sessionType: Int,
        val ackSeqno: Long,
        val accountIdentity: AccountSessionIdentity,
    ) : MessageReadEvent
}
