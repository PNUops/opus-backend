package com.opus.opus.modules.invitation.application;

import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.INVALID_INVITATION_STATUS;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.NOT_ACCEPTED_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.NOT_FOUND_INVITATION;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_FOUND_MEMBER;

import com.opus.opus.modules.contest.application.convenience.ContestConvenience;
import com.opus.opus.modules.contest.application.convenience.ContestMemberConvenience;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestMember;
import com.opus.opus.modules.invitation.application.convenience.InvitationConvenience;
import com.opus.opus.modules.invitation.application.dto.response.AdminInvitationResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationAssignmentResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationHistoryResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationSummaryResponse;
import com.opus.opus.modules.invitation.domain.Invitation;
import com.opus.opus.modules.invitation.domain.InvitationStatus;
import com.opus.opus.modules.invitation.domain.InvitationToken;
import com.opus.opus.modules.invitation.domain.dao.InvitationRepository;
import com.opus.opus.modules.invitation.domain.dao.InvitationStatusCountResult;
import com.opus.opus.modules.invitation.domain.dao.InvitationTokenRepository;
import com.opus.opus.modules.invitation.exception.InvitationException;
import com.opus.opus.modules.member.application.convenience.MemberConvenience;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.exception.MemberException;
import com.opus.opus.modules.team.application.convenience.TeamConvenience;
import com.opus.opus.modules.team.domain.Team;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvitationQueryService {

    private static final String REPLACED_STATUS = "REPLACED";

    private final InvitationRepository invitationRepository;
    private final InvitationTokenRepository invitationTokenRepository;

    private final InvitationConvenience invitationConvenience;
    private final ContestConvenience contestConvenience;
    private final ContestMemberConvenience contestMemberConvenience;
    private final MemberConvenience memberConvenience;
    private final TeamConvenience teamConvenience;

    public InvitationResponse getInvitation(final String token) {
        final InvitationToken invitationToken = invitationConvenience.getValidateExistToken(token);
        final Invitation invitation = invitationToken.getInvitation();
        final Contest contest = contestConvenience.getValidateExistContest(invitation.getContestId());
        final LocalDateTime now = LocalDateTime.now();

        final String status = resolveStatus(invitation, invitationToken, now);
        return InvitationResponse.from(contest, invitation, invitationToken, status, now);
    }

    public Page<AdminInvitationResponse> getAdminInvitations(final String keyword, final String status,
                                                             final Long contestId, final int page, final int size) {
        final InvitationDisplayStatus displayStatus = parseDisplayStatus(status);
        final String escapedKeyword = (keyword == null || keyword.isBlank())
                ? null
                : escapeLikePattern(keyword.strip());
        final LocalDateTime now = LocalDateTime.now();

        final Page<InvitationToken> latestTokens = invitationTokenRepository.findLatestTokens(contestId,
                toInvitationStatus(displayStatus), aliveAt(displayStatus, now), expiredAt(displayStatus, now),
                escapedKeyword, PageRequest.of(page, size));
        final Map<Long, Contest> contests = contestConvenience.getContestsByIds(latestTokens.stream()
                .map(token -> token.getInvitation().getContestId())
                .distinct()
                .toList());

        return latestTokens.map(token -> AdminInvitationResponse.of(token,
                contests.get(token.getInvitation().getContestId()), now));
    }

    public InvitationSummaryResponse getInvitationSummary(final Long contestId) {
        final Map<InvitationStatus, Long> counts = invitationRepository.countByStatus(contestId).stream()
                .collect(Collectors.toMap(InvitationStatusCountResult::status, InvitationStatusCountResult::count));
        final long expired = invitationTokenRepository.countExpiredPending(contestId, LocalDateTime.now());
        final long pendingOrExpired = counts.getOrDefault(InvitationStatus.PENDING, 0L);
        final long accepted = counts.getOrDefault(InvitationStatus.ACCEPTED, 0L);
        final long canceled = counts.getOrDefault(InvitationStatus.CANCELED, 0L);

        return new InvitationSummaryResponse(pendingOrExpired + accepted + canceled, pendingOrExpired - expired,
                accepted, expired, canceled);
    }

    public List<InvitationHistoryResponse> getInvitationHistories(final Long invitationId) {
        final Invitation invitation = getValidateExistInvitation(invitationId);
        final List<InvitationToken> tokens = invitationTokenRepository.findAllByInvitationIdOrderByIdAsc(invitationId);
        final List<HistoryEvent> events = collectHistoryEvents(invitation, tokens, LocalDateTime.now());

        final Map<Long, Member> processors = memberConvenience.findAllByIdIncludingDeleted(events.stream()
                        .map(HistoryEvent::processorId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList())
                .stream()
                .collect(Collectors.toMap(Member::getId, Function.identity()));

        return events.stream()
                .map(event -> InvitationHistoryResponse.of(event.type(), event.occurredAt(), event.processorId(),
                        processors.get(event.processorId())))
                .toList();
    }

    public InvitationAssignmentResponse getInvitationAssignment(final Long invitationId) {
        final Invitation invitation = getValidateExistInvitation(invitationId);
        if (!invitation.isAccepted()) {
            throw new InvitationException(NOT_ACCEPTED_INVITATION);
        }
        final Contest contest = contestConvenience.getValidateExistContest(invitation.getContestId());
        final Member member = memberConvenience.findByIdIncludingDeleted(invitation.getAcceptedMemberId())
                .orElseThrow(() -> new MemberException(NOT_FOUND_MEMBER));
        final ContestMember contestMember = contestMemberConvenience
                .findByContestIdAndMemberId(contest.getId(), invitation.getAcceptedMemberId())
                .orElse(null);

        return InvitationAssignmentResponse.of(invitation, member, contest, contestMember,
                getAssignedTeams(contestMember));
    }

    private String resolveStatus(final Invitation invitation, final InvitationToken invitationToken,
                                 final LocalDateTime now) {
        if (!invitation.isClosed() && !invitationConvenience.isLatestToken(invitationToken)) {
            return REPLACED_STATUS;
        }
        return InvitationDisplayStatus.of(invitation, invitationToken, now).name();
    }

    private Invitation getValidateExistInvitation(final Long invitationId) {
        return invitationRepository.findById(invitationId)
                .orElseThrow(() -> new InvitationException(NOT_FOUND_INVITATION));
    }

    private InvitationDisplayStatus parseDisplayStatus(final String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return InvitationDisplayStatus.valueOf(status);
        } catch (final IllegalArgumentException e) {
            throw new InvitationException(INVALID_INVITATION_STATUS);
        }
    }

    private InvitationStatus toInvitationStatus(final InvitationDisplayStatus displayStatus) {
        if (displayStatus == null) {
            return null;
        }
        return switch (displayStatus) {
            case PENDING, EXPIRED -> InvitationStatus.PENDING;
            case ACCEPTED -> InvitationStatus.ACCEPTED;
            case CANCELED -> InvitationStatus.CANCELED;
        };
    }

    private LocalDateTime aliveAt(final InvitationDisplayStatus displayStatus, final LocalDateTime now) {
        return displayStatus == InvitationDisplayStatus.PENDING ? now : null;
    }

    private LocalDateTime expiredAt(final InvitationDisplayStatus displayStatus, final LocalDateTime now) {
        return displayStatus == InvitationDisplayStatus.EXPIRED ? now : null;
    }

    private String escapeLikePattern(final String keyword) {
        return keyword.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private List<HistoryEvent> collectHistoryEvents(final Invitation invitation, final List<InvitationToken> tokens,
                                                    final LocalDateTime now) {
        final List<HistoryEvent> events = new ArrayList<>(collectTokenEvents(invitation, tokens, now));
        events.addAll(collectClosedEvents(invitation));
        Collections.reverse(events);
        return events;
    }

    private List<HistoryEvent> collectTokenEvents(final Invitation invitation, final List<InvitationToken> tokens,
                                                  final LocalDateTime now) {
        final LocalDateTime closedAt = invitation.getProcessedAt() == null ? now : invitation.getProcessedAt();
        final List<HistoryEvent> events = new ArrayList<>();
        for (int i = 0; i < tokens.size(); i++) {
            final InvitationToken token = tokens.get(i);
            final InvitationHistoryType issueType = i == 0
                    ? InvitationHistoryType.ISSUED
                    : InvitationHistoryType.REISSUED;
            events.add(new HistoryEvent(issueType, token.getCreatedAt(), token.getIssuedBy()));

            final LocalDateTime replacedAt = i + 1 < tokens.size() ? tokens.get(i + 1).getCreatedAt() : closedAt;
            if (token.isExpired(replacedAt)) {
                events.add(new HistoryEvent(InvitationHistoryType.EXPIRED, token.getExpiresAt(), null));
            }
        }
        return events;
    }

    private List<HistoryEvent> collectClosedEvents(final Invitation invitation) {
        if (invitation.isAccepted()) {
            return List.of(new HistoryEvent(InvitationHistoryType.ACCEPTED, invitation.getAcceptedAt(),
                    invitation.getAcceptedMemberId()));
        }
        if (invitation.isCanceled()) {
            return List.of(new HistoryEvent(InvitationHistoryType.CANCELED, invitation.getCanceledAt(),
                    invitation.getCanceledBy()));
        }
        return List.of();
    }

    private List<Team> getAssignedTeams(final ContestMember contestMember) {
        if (contestMember == null) {
            return List.of();
        }
        final List<Long> teamIds = List.copyOf(contestMember.getTeamIds());
        final Map<Long, Team> teams = teamConvenience.getTeamsByIds(teamIds);
        return teamIds.stream()
                .map(teams::get)
                .filter(Objects::nonNull)
                .toList();
    }

    private record HistoryEvent(InvitationHistoryType type, LocalDateTime occurredAt, Long processorId) {
    }
}
