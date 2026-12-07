package com.opus.opus.modules.invitation.application.dto.response;

public record InvitationSummaryResponse(

        long total,

        long pending,

        long accepted,

        long expired,

        long canceled
) {
}
