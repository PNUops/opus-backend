package com.opus.opus.modules.invitation.application;

import com.opus.opus.modules.invitation.domain.Invitation;
import com.opus.opus.modules.invitation.domain.InvitationToken;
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
