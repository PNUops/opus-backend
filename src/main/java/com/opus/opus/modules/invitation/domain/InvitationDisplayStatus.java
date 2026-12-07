package com.opus.opus.modules.invitation.domain;

import java.time.LocalDateTime;

public enum InvitationDisplayStatus {
    PENDING,
    EXPIRED,
    ACCEPTED,
    CANCELED;

    public static InvitationDisplayStatus of(final Invitation invitation, final InvitationToken latestToken,
                                             final LocalDateTime now) {
        if (invitation.isAccepted()) {
            return ACCEPTED;
        }
        if (invitation.isCanceled()) {
            return CANCELED;
        }
        if (latestToken.isExpired(now)) {
            return EXPIRED;
        }
        return PENDING;
    }
}
