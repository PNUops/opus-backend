package com.opus.opus.modules.contest.application.convenience;

import static com.opus.opus.modules.contest.exception.ContestMemberExceptionType.NOT_ASSIGNED_TEAM;
import static com.opus.opus.modules.contest.exception.ContestMemberExceptionType.NOT_FOUND_CONTEST_MEMBER;

import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestMember;
import com.opus.opus.modules.contest.domain.dao.ContestMemberRepository;
import com.opus.opus.modules.contest.exception.ContestMemberException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContestMemberConvenience {

    private final ContestMemberRepository contestMemberRepository;

    public boolean isAssignedTeam(final Long contestId, final Long memberId, final Long teamId) {
        return contestMemberRepository.findByContestIdAndMemberId(contestId, memberId)
                .map(contestMember -> contestMember.getTeamIds().contains(teamId))
                .orElse(false);
    }

    public void validateAssignedTeam(final Long contestId, final Long memberId, final Long teamId) {
        if (!isAssignedTeam(contestId, memberId, teamId)) {
            throw new ContestMemberException(NOT_ASSIGNED_TEAM);
        }
    }

    public List<ContestMember> getAssignedContestMembers(final Long memberId) {
        return contestMemberRepository.findAllByMemberId(memberId);
    }

    public List<ContestMember> findAllByMemberIdInContests(final Long memberId, final List<Long> contestIds) {
        return contestMemberRepository.findAllByMemberIdAndContestIdIn(memberId, contestIds);
    }

    public void deleteAllByIds(final List<Long> contestMemberIds) {
        contestMemberRepository.deleteAllById(contestMemberIds);
    }

    public ContestMember getValidateExistContestMember(final Long contestId, final Long memberId) {
        return contestMemberRepository.findByContestIdAndMemberId(contestId, memberId)
                .orElseThrow(() -> new ContestMemberException(NOT_FOUND_CONTEST_MEMBER));
    }

    public Optional<ContestMember> findByContestIdAndMemberId(final Long contestId, final Long memberId) {
        return contestMemberRepository.findByContestIdAndMemberId(contestId, memberId);
    }

    @Transactional
    public void createIfAbsent(final Contest contest, final Long memberId) {
        if (contestMemberRepository.existsByContestIdAndMemberId(contest.getId(), memberId)) {
            return;
        }
        contestMemberRepository.save(ContestMember.builder()
                .contest(contest)
                .memberId(memberId)
                .build());
    }
}
