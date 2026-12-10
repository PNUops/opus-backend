package com.opus.opus.modules.invitation.application.dto.response;

import com.opus.opus.modules.invitation.application.InvitationHistoryType;
import com.opus.opus.modules.member.domain.Member;
import java.time.LocalDateTime;

public record InvitationHistoryResponse(

        InvitationHistoryType type,

        LocalDateTime occurredAt,

        Long processorId,

        String processorName
) {
    public static InvitationHistoryResponse of(final InvitationHistoryType type, final LocalDateTime occurredAt,
                                               final Long processorId, final Member processor) {
        return new InvitationHistoryResponse(type, occurredAt, processorId,
                processor == null ? null : processor.getName());
    }
}
