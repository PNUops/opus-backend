package com.opus.opus.modules.contest.application;


import static com.opus.opus.modules.contest.domain.SortType.CUSTOM;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.ALREADY_CURRENT_CONTEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.ALREADY_NOT_CURRENT_CONTEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.CANNOT_CHANGE_VOTES_DURING_VOTING_PERIOD;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.CURRENT_CONTEST_LIMIT_EXCEEDED;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.DUPLICATE_ITEM_ORDER_IN_SORT_REQUEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.DUPLICATE_TEAM_ID_IN_SORT_REQUEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.INVALID_CONTEST_SORT_CUSTOM_REQUEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.INVALID_ITEM_ORDER;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_EXIST_TEAM_IN_CONTEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.ONLY_CUSTOM_MODE_CAN_CHANGE;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.VOTE_END_PRECEDE_VOTE_START;
import static com.opus.opus.modules.file.domain.FileImageType.BANNER;
import static com.opus.opus.modules.file.domain.ReferenceDomainType.CONTEST;
import static com.opus.opus.modules.file.exception.FileExceptionType.NOT_WEBP_CONVERTED;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.FAILED_TO_VALIDATE_BULK_TEAMS;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.opus.opus.modules.file.application.FileImageCommandService;
import com.opus.opus.global.util.ExcelTeamParser;
import com.opus.opus.global.util.ExcelTeamValidator;
import com.opus.opus.modules.contest.application.convenience.ContestCategoryConvenience;
import com.opus.opus.modules.contest.application.convenience.ContestConvenience;
import com.opus.opus.modules.contest.application.convenience.ContestSortConvenience;
import com.opus.opus.modules.contest.application.convenience.ContestTemplateConvenience;
import com.opus.opus.modules.contest.application.dto.request.ContestRequest;
import com.opus.opus.modules.contest.application.dto.request.ContestSortCustomRequest;
import com.opus.opus.modules.contest.application.dto.request.ContestSortRequest;
import com.opus.opus.modules.contest.application.dto.request.ContestTemplateRequest;
import com.opus.opus.modules.contest.application.dto.request.TeamBulkRowDto;
import com.opus.opus.modules.contest.application.dto.request.VoteUpdateRequest;
import com.opus.opus.modules.contest.application.dto.response.ContestCurrentToggleResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestResponse;
import com.opus.opus.modules.contest.application.dto.response.TeamBulkErrorResponse.TeamBulkError;
import com.opus.opus.modules.contest.application.dto.response.TeamBulkUploadResponse;
import com.opus.opus.modules.contest.application.dto.response.TeamBulkUploadResponse.TeamBulkResult;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestCategory;
import com.opus.opus.modules.contest.domain.ContestSort;
import com.opus.opus.modules.contest.domain.ContestTemplate;
import com.opus.opus.modules.contest.domain.dao.ContestAwardRepository;
import com.opus.opus.modules.contest.domain.dao.ContestRepository;
import com.opus.opus.modules.contest.domain.dao.ContestSortRepository;
import com.opus.opus.modules.contest.domain.dao.ContestTemplateRepository;
import com.opus.opus.modules.contest.domain.dao.ContestTrackRepository;
import com.opus.opus.modules.contest.exception.ContestException;
import com.opus.opus.modules.file.application.convenience.FileImageConvenience;
import com.opus.opus.modules.file.domain.FileImage;
import com.opus.opus.modules.file.exception.FileException;
import com.opus.opus.modules.invitation.application.convenience.InvitationConvenience;
import com.opus.opus.modules.member.application.convenience.MemberConvenience;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.notice.domain.dao.NoticeRepository;
import com.opus.opus.modules.team.application.convenience.TeamConvenience;
import com.opus.opus.modules.team.application.convenience.TeamMemberConvenience;
import com.opus.opus.modules.team.domain.Team;
import com.opus.opus.modules.team.domain.TeamMemberRoleType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
@RequiredArgsConstructor
public class ContestCommandService {

    private static final int MAX_CURRENT_CONTEST_COUNT = 10;

    private final ContestRepository contestRepository;
    private final ContestSortRepository contestSortRepository;
    private final ContestAwardRepository contestAwardRepository;
    private final ContestTrackRepository contestTrackRepository;
    private final ContestTemplateRepository contestTemplateRepository;
    private final NoticeRepository noticeRepository;

    private final ContestConvenience contestConvenience;
    private final ContestCategoryConvenience contestCategoryConvenience;
    private final ContestSortConvenience contestSortConvenience;
    private final TeamConvenience teamConvenience;
    private final TeamMemberConvenience teamMemberConvenience;
    private final ContestTemplateConvenience contestTemplateConvenience;
    private final MemberConvenience memberConvenience;
    private final InvitationConvenience invitationConvenience;

    private final FileImageCommandService fileImageCommandService;
    private final FileImageConvenience fileImageConvenience;
    private final ExcelTeamParser excelTeamParser;
    private final ExcelTeamValidator excelTeamValidator;

    public void saveBannerImage(final Long contestId, final MultipartFile image) {
        contestConvenience.getValidateExistContest(contestId);

        fileImageConvenience
                .findOptionalByReferenceIdAndReferenceTypeAndImageType(contestId, CONTEST, BANNER)
                .ifPresent(this::checkWebpConverted);

        fileImageCommandService.replaceImageFile(image, contestId, CONTEST, BANNER);
    }

    public void deleteBannerImage(final Long contestId) {
        contestConvenience.getValidateExistContest(contestId);
        fileImageCommandService.deleteIfExists(contestId, CONTEST, BANNER);
    }

    public ContestResponse createContest(final ContestRequest request) {
        contestConvenience.validateDuplicateContestName(request.contestName());
        ContestCategory contestCategory = contestCategoryConvenience.getValidateExistCategory(request.categoryId());
        final int itemOrder = contestRepository.findMaxItemOrderByCategoryId(request.categoryId()) + 1;
        final Contest contest = Contest.builder()
                .contestName(request.contestName())
                .categoryId(request.categoryId())
                .itemOrder(itemOrder)
                .build();
        contestRepository.save(contest);

        contestSortRepository.save(ContestSort.builder()
                .contest(contest)
                .build());

        // 템플릿 자동 생성
        createTemplate(contest, contestCategory.getCategoryName());

        return ContestResponse.from(contest, contestCategory.getCategoryName());
    }

    public void updateContest(final Long contestId, final ContestRequest request) {
        final Contest contest = contestConvenience.getValidateExistContest(contestId);
        contestCategoryConvenience.getValidateExistCategory(request.categoryId());

        if (!contest.getContestName().equals(request.contestName())) {
            contestConvenience.validateDuplicateContestName(request.contestName());
        }

        final boolean categoryChanged = !contest.getCategoryId().equals(request.categoryId());
        final Long oldCategoryId = contest.getCategoryId();
        final int oldItemOrder = contest.getItemOrder();
        final int newItemOrder = categoryChanged
                ? contestRepository.findMaxItemOrderByCategoryId(request.categoryId()) + 1
                : contest.getItemOrder();

        contest.updateContest(request.categoryId(), request.contestName());

        if (categoryChanged) {
            contest.updateItemOrder(newItemOrder);
            contestRepository.updateItemOrderAfterDeletion(oldCategoryId, oldItemOrder);
        }
    }

    public void deleteContest(final Long contestId, final Long adminId) {
        final Contest contest = contestConvenience.getValidateExistContest(contestId);
        teamConvenience.validateAllTeamsDeletedInContest(contestId);
        final Long categoryId = contest.getCategoryId();
        final int deletedOrder = contest.getItemOrder();

        // 연관 데이터 삭제
        fileImageCommandService.deleteIfExists(contestId, CONTEST, BANNER);

        noticeRepository.deleteAll(noticeRepository.findAllByContestIdOrderByCreatedAtDesc(contestId));
        contestAwardRepository.deleteAll(contestAwardRepository.findByContestId(contestId));
        contestTrackRepository.deleteAll(contestTrackRepository.findAllByContestId(contestId));
        contestSortRepository.findByContestId(contestId).ifPresent(contestSortRepository::delete);
        contestTemplateRepository.findByContestId(contestId).ifPresent(contestTemplateRepository::delete);
        invitationConvenience.cancelPendingInvitations(contestId, adminId);

        contestRepository.delete(contest);
        contestRepository.updateItemOrderAfterDeletion(categoryId, deletedOrder);
    }

    public ContestCurrentToggleResponse toggleCurrent(final Long contestId, final Boolean isCurrent) {
        Contest contest = contestConvenience.getValidateExistContest(contestId);
        // 기존과 동일한 값 요청이면 예외
        validateSameCurrentRequest(contest.getIsCurrent(), isCurrent);
        // 현재 대회로 등록하는 경우, 현재 진행 중인 대회 최대 개수 검사
        if (isCurrent) {
            long currentCount = contestConvenience.countCurrentContests();
            validateCurrentContestLimit(currentCount);
        }
        // 변경
        contest.updateIsCurrent(isCurrent);
        return ContestCurrentToggleResponse.of(contest.getId(), isCurrent);
    }

    public void updateVotePeriod(final Long contestId, final VoteUpdateRequest voteRequest) {
        final Contest contest = contestConvenience.getValidateExistContest(contestId);
        checkVoteRange(voteRequest);
        contest.updateVotePeriod(voteRequest.voteStartAt(), voteRequest.voteEndAt());
    }

    private void checkVoteRange(final VoteUpdateRequest voteRequest) {
        final int compare = voteRequest.voteStartAt().compareTo(voteRequest.voteEndAt());
        if (compare > 0) {
            throw new ContestException(VOTE_END_PRECEDE_VOTE_START);
        }
    }

    public void updateMaxVotesLimit(final Long contestId, final Integer maxVotesLimit) {
        final Contest contest = contestConvenience.getValidateExistContest(contestId);

        contestConvenience.validateNotInVotingPeriod(contest);

        contest.updateMaxVotesLimit(maxVotesLimit);
    }

    public void updateContestSort(final Long contestId, final ContestSortRequest request) {
        contestConvenience.validateExistContest(contestId);
        final ContestSort contestSort = contestSortConvenience.getValidateExistContestSort(contestId);

        contestSort.updateMode(request.mode());
    }

    //todo: 팀 생성 시 itemOrder 추가
    public void updateContestSortCustom(final Long contestId, final List<ContestSortCustomRequest> requests) {
        final Contest contest = contestConvenience.getValidateExistContestForUpdate(contestId);
        final ContestSort contestSort = contestSortConvenience.getValidateExistContestSort(contest.getId());
        checkCustomSort(contestSort);
        validateDuplicateTeamIds(requests);
        validateDuplicateItemOrders(requests);

        final List<Team> teams = teamConvenience.getTeamsOfContest(contestId);
        validateRequestSizeMatchesTeams(requests, teams);
        validateItemOrderRange(requests, teams.size());

        applyCustomSortToTeams(requests, teams);
    }

    private void validateNotInVotingPeriod(final Contest contest) {
        if (contest.isVotingPeriod()) {
            throw new ContestException(CANNOT_CHANGE_VOTES_DURING_VOTING_PERIOD);
        }
    }

    private void checkWebpConverted(final FileImage existingFileImage) {
        if (!existingFileImage.getIsWebpConverted()) {
            throw new FileException(NOT_WEBP_CONVERTED);
        }
    }

    private void validateSameCurrentRequest(final Boolean currentValue, final Boolean requestValue) {
        if (currentValue.equals(requestValue)) {
            throw new ContestException(currentValue ? ALREADY_CURRENT_CONTEST : ALREADY_NOT_CURRENT_CONTEST);
        }
    }

    private void validateCurrentContestLimit(final long currentCount) {
        if (currentCount >= MAX_CURRENT_CONTEST_COUNT) {
            throw new ContestException(CURRENT_CONTEST_LIMIT_EXCEEDED);
        }
    }

    private void validateItemOrderRange(final List<ContestSortCustomRequest> requests, final int teamCount) {
        for (ContestSortCustomRequest r : requests) {
            final int order = r.itemOrder();
            if (order < 1 || order > teamCount) {
                throw new ContestException(INVALID_ITEM_ORDER);
            }
        }
    }

    private void checkCustomSort(final ContestSort contestSort) {
        if (contestSort.getMode() != CUSTOM) {
            throw new ContestException(ONLY_CUSTOM_MODE_CAN_CHANGE);
        }
    }

    private void validateRequestSizeMatchesTeams(final List<ContestSortCustomRequest> requests,
                                                 final List<Team> teams) {
        if (requests.size() != teams.size()) {
            throw new ContestException(INVALID_CONTEST_SORT_CUSTOM_REQUEST);
        }
    }

    private void validateDuplicateTeamIds(final List<ContestSortCustomRequest> requests) {
        if (requests.stream().map(ContestSortCustomRequest::teamId).distinct().count() != requests.size()) {
            throw new ContestException(DUPLICATE_TEAM_ID_IN_SORT_REQUEST);
        }
    }

    private void validateDuplicateItemOrders(final List<ContestSortCustomRequest> requests) {
        if (requests.stream().map(ContestSortCustomRequest::itemOrder).distinct().count() != requests.size()) {
            throw new ContestException(DUPLICATE_ITEM_ORDER_IN_SORT_REQUEST);
        }
    }

    private void applyCustomSortToTeams(final List<ContestSortCustomRequest> requests, final List<Team> teams) {
        final Map<Long, Team> teamMap = teams.stream()
                .collect(toMap(Team::getId, identity()));

        for (ContestSortCustomRequest r : requests) {
            final Team team = teamMap.get(r.teamId());
            if (team == null) {
                throw new ContestException(NOT_EXIST_TEAM_IN_CONTEST);
            }
            team.updateItemOrder(r.itemOrder());
        }
    }

    public void createTemplate(final Contest contest, final String categoryName) {
        final ContestTemplateRequest request = getDefaultTemplateRequest(categoryName);

        final ContestTemplate template = ContestTemplate.builder()
                .contest(contest)
                .request(request)
                .build();

        contestTemplateRepository.save(template);
    }

    public void updateContestTemplate(final Long contestId, final ContestTemplateRequest request) {
        contestConvenience.validateExistContest(contestId);
        final ContestTemplate template = contestTemplateConvenience.getValidateExistTemplate(contestId);
        template.updateTemplate(request);
    }

    private ContestTemplateRequest getDefaultTemplateRequest(final String categoryName) {
        if (categoryName != null && categoryName.contains("창의융합")) {
            return new ContestTemplateRequest(
                    true,
                    true,
                    true,
                    true,
                    true,
                    false,
                    true,
                    false,
                    false,
                    true,
                    true,
                    true
            );
        }

        if (categoryName != null && categoryName.contains("캡스톤")) {
            return new ContestTemplateRequest(
                    true,
                    true,
                    true,
                    true,
                    true,
                    true,
                    true,
                    true,
                    false,
                    true,
                    false,
                    true
            );
        }

        return new ContestTemplateRequest(
                false, false, false, false, false, false, false, false, false, false, false, false
        );
    }

    public TeamBulkUploadResponse bulkUploadTeams(final Long contestId, final MultipartFile file) {
        contestConvenience.validateExistContest(contestId);
        excelTeamValidator.validateFile(file);

        final List<TeamBulkRowDto> rows = excelTeamParser.parse(file);

        excelTeamValidator.validateNotEmpty(rows);
        final Set<Integer> skippedRowNums = new HashSet<>();
        final List<TeamBulkError> errors = excelTeamValidator.validateRows(rows, contestId, skippedRowNums);
        if (!errors.isEmpty()) {
            throw new ContestException(FAILED_TO_VALIDATE_BULK_TEAMS, errors);
        }

        final List<TeamBulkRowDto> rowsToSave = rows.stream()
                .filter(row -> !skippedRowNums.contains(row.rowNumber()))
                .toList();

        return saveTeams(rowsToSave, contestId);
    }

    private TeamBulkUploadResponse saveTeams(final List<TeamBulkRowDto> rows, final Long contestId) {
        final int existingTeamCount = teamConvenience.getTeamsOfContest(contestId).size();

        final Map<String, Member> membersByEmail = prefetchMembersByEmail(rows);
        final List<TeamBulkResult> results = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            final TeamBulkRowDto row = rows.get(i);

            final Team team = createTeam(row, contestId, existingTeamCount + i + 1);
            registerTeamMembers(row, team, membersByEmail);

            results.add(new TeamBulkResult(row.rowNumber(), row.teamName(), team.getId()));
        }

        return new TeamBulkUploadResponse(results.size(), results);
    }

    private Map<String, Member> prefetchMembersByEmail(final List<TeamBulkRowDto> rows) {
        final Set<String> allEmails = new HashSet<>();
        for (final TeamBulkRowDto row : rows) {
            allEmails.add(row.leaderEmail());
            allEmails.addAll(row.memberEmails());
        }
        return memberConvenience.findAllByEmailIn(new ArrayList<>(allEmails));
    }

    private Team createTeam(final TeamBulkRowDto row, final Long contestId, final int itemOrder) {
        final Team team = Team.builder()
                .teamName(row.teamName())
                .projectName(row.projectName())
                .contestId(contestId)
                .itemOrder(itemOrder)
                .build();
        teamConvenience.save(team);
        return team;
    }

    private void registerTeamMembers(final TeamBulkRowDto row, final Team team, final Map<String, Member> membersByEmail) {
        final Member leader = getOrCreateMember(row.leaderEmail(), row.leaderStudentId(), row.leaderName(), membersByEmail);
        teamMemberConvenience.saveTeamMember(leader.getId(), team, TeamMemberRoleType.ROLE_팀장);

        for (int j = 0; j < row.memberNames().size(); j++) {
            final Member member = getOrCreateMember(
                    row.memberEmails().get(j),
                    row.memberStudentIds().get(j),
                    row.memberNames().get(j),
                    membersByEmail);
            teamMemberConvenience.saveTeamMember(member.getId(), team, TeamMemberRoleType.ROLE_팀원);
        }
    }

    private Member getOrCreateMember(final String email, final String studentId, final String name,
                                      final Map<String, Member> membersByEmail) {
        final Member existing = membersByEmail.get(email);
        if (existing != null) {
            if (existing.getStudentId() == null && studentId != null) {
                existing.updateStudentId(studentId);
            }
            return existing;
        }

        final Member created = memberConvenience.getOrCreateFakeMember(email, studentId, name);
        membersByEmail.put(email, created);
        return created;
    }

}
