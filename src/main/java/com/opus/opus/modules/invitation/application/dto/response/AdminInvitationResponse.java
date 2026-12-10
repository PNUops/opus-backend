package com.opus.opus.modules.invitation.application.dto.response;

import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.invitation.application.InvitationDisplayStatus;
import com.opus.opus.modules.invitation.domain.Invitation;
import com.opus.opus.modules.invitation.domain.InvitationToken;
import com.opus.opus.modules.member.domain.MemberRoleType;
import java.time.LocalDateTime;

public record AdminInvitationResponse(

        Long invitationId,

        Long contestId,

        String contestName,

        String name,

        String email,

        MemberRoleType role,

        InvitationDisplayStatus status,

        LocalDateTime issuedAt,

        LocalDateTime expiresAt,

        LocalDateTime processedAt,

        LocalDateTime serverTime
) {
    public static AdminInvitationResponse of(final InvitationToken latestToken, final Contest contest,
                                             final LocalDateTime serverTime) {
        final Invitation invitation = latestToken.getInvitation();
        return new AdminInvitationResponse(
                invitation.getId(),
                invitation.getContestId(),
                contest.getContestName(),
                invitation.getName(),
                invitation.getEmail(),
                invitation.getRole(),
                InvitationDisplayStatus.of(invitation, latestToken, serverTime),
                latestToken.getCreatedAt(),
                invitation.isClosed() ? null : latestToken.getExpiresAt(),
                invitation.getProcessedAt(),
                serverTime
        );
    }
}
