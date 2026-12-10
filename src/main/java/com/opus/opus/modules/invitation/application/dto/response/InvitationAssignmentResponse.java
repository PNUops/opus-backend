package com.opus.opus.modules.invitation.application.dto.response;

import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestMember;
import com.opus.opus.modules.invitation.domain.Invitation;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.MemberRoleType;
import com.opus.opus.modules.team.domain.Team;
import java.util.List;

public record InvitationAssignmentResponse(

        Long invitationId,

        Long memberId,

        String name,

        String email,

        MemberRoleType role,

        Long contestId,

        String contestName,

        Long contestMemberId,

        List<AssignedTeamResponse> teams
) {
    public static InvitationAssignmentResponse of(final Invitation invitation, final Member member,
                                                  final Contest contest, final ContestMember contestMember,
                                                  final List<Team> teams) {
        return new InvitationAssignmentResponse(
                invitation.getId(),
                member.getId(),
                member.getName(),
                member.getEmail(),
                invitation.getRole(),
                contest.getId(),
                contest.getContestName(),
                contestMember == null ? null : contestMember.getId(),
                teams.stream().map(AssignedTeamResponse::from).toList()
        );
    }

    public record AssignedTeamResponse(

            Long teamId,

            String teamName,

            String projectName
    ) {
        public static AssignedTeamResponse from(final Team team) {
            return new AssignedTeamResponse(team.getId(), team.getTeamName(), team.getProjectName());
        }
    }
}
