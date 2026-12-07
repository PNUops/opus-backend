package com.opus.opus.modules.invitation.domain.dao;

import com.opus.opus.modules.invitation.domain.InvitationStatus;

public record InvitationStatusCountResult(

        InvitationStatus status,

        long count
) {
}
