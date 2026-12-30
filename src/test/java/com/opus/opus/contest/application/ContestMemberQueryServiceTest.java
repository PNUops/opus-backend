package com.opus.opus.contest.application;

import static com.opus.opus.contest.ContestMemberFixture.createContestMember;
import static com.opus.opus.contest.ContestSubmissionFeedbackFixture.createFeedback;
import static com.opus.opus.contest.ContestSubmissionFixture.createSubmission;
import static com.opus.opus.member.MemberFixture.createMemberWithRole;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_FOUND_CONTEST;
import static com.opus.opus.modules.contest.exception.ContestMemberExceptionType.INVALID_MEMBER_TYPE;
import static com.opus.opus.modules.contest.exception.ContestMemberExceptionType.NOT_ASSIGNED_TEAM;
import static com.opus.opus.modules.contest.exception.ContestMemberExceptionType.NOT_FOUND_CONTEST_MEMBER;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_교수;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_외부멘토;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.opus.opus.contest.ContestCategoryFixture;
import com.opus.opus.contest.ContestFixture;
import com.opus.opus.contest.ContestTrackFixture;
import com.opus.opus.helper.IntegrationTest;
import com.opus.opus.modules.contest.application.ContestMemberQueryService;
import com.opus.opus.modules.contest.application.dto.response.ContestStaffResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestStaffResponse.TeamInfo;
import com.opus.opus.modules.contest.application.dto.response.ContestSubmissionFileResponse;
import com.opus.opus.modules.contest.application.dto.response.MentorContestResponse;
import com.opus.opus.modules.contest.application.dto.response.MentorProjectResponse;
import com.opus.opus.modules.contest.application.dto.response.MentorSubmissionResponse;
import com.opus.opus.modules.contest.application.dto.response.MentorSubmissionResponse.FeedbackStatus;
import com.opus.opus.modules.contest.application.dto.response.TeamSubmissionsResponse;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestCategory;
import com.opus.opus.modules.contest.domain.ContestSubmission;
import com.opus.opus.modules.contest.domain.ContestSubmissionItem;
import com.opus.opus.modules.contest.domain.ContestTrack;
import com.opus.opus.modules.contest.domain.SubmissionFileFormat;
import com.opus.opus.modules.contest.domain.SubmissionVisibility;
import com.opus.opus.modules.contest.domain.dao.ContestCategoryRepository;
import com.opus.opus.modules.contest.domain.dao.ContestMemberRepository;
import com.opus.opus.modules.contest.domain.dao.ContestRepository;
import com.opus.opus.modules.contest.domain.dao.ContestSubmissionFeedbackRepository;
import com.opus.opus.modules.contest.domain.dao.ContestSubmissionItemRepository;
import com.opus.opus.modules.contest.domain.dao.ContestSubmissionRepository;
import com.opus.opus.modules.contest.domain.dao.ContestTrackRepository;
import com.opus.opus.modules.contest.exception.ContestException;
import com.opus.opus.modules.contest.exception.ContestMemberException;
import com.opus.opus.modules.file.domain.File;
import com.opus.opus.modules.file.domain.FileDocument;
import com.opus.opus.modules.file.domain.dao.FileDocumentRepository;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.dao.MemberRepository;
import com.opus.opus.modules.team.domain.Team;
import com.opus.opus.modules.team.domain.dao.TeamRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

public class ContestMemberQueryServiceTest extends IntegrationTest {

    @Autowired
    private ContestMemberQueryService contestMemberQueryService;
    @Autowired
    private ContestRepository contestRepository;
    @Autowired
    private ContestCategoryRepository contestCategoryRepository;
    @Autowired
    private ContestTrackRepository contestTrackRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private ContestMemberRepository contestMemberRepository;
    @Autowired
    private ContestSubmissionItemRepository contestSubmissionItemRepository;
    @Autowired
    private ContestSubmissionRepository contestSubmissionRepository;
    @Autowired
    private ContestSubmissionFeedbackRepository contestSubmissionFeedbackRepository;
    @Autowired
    private FileDocumentRepository fileDocumentRepository;

    private ContestCategory category;
    private Contest contest;
    private ContestTrack track;
    private Member professor;
    private Member mentor;
    private Team developTeam;
    private Team planningTeam;

    @BeforeEach
    void setUp() {
        category = contestCategoryRepository.save(ContestCategoryFixture.createContestCategory());
        contest = contestRepository.save(ContestFixture.createContestWithCategoryId(category.getId()));
        track = contestTrackRepository.save(ContestTrackFixture.createTrack(contest));
        developTeam = teamRepository.save(buildTeam("개발 1팀"));
        planningTeam = teamRepository.save(buildTeam("운영 기획팀"));
        professor = memberRepository.save(createMemberWithRole("김교수", 1, ROLE_교수));
        mentor = memberRepository.save(createMemberWithRole("이멘토", 2, ROLE_외부멘토));

        contestMemberRepository.save(
                createContestMember(contest, professor.getId(), List.of(developTeam.getId(), planningTeam.getId())));
        contestMemberRepository.save(createContestMember(contest, mentor.getId(), List.of(developTeam.getId())));

        final ContestSubmissionItem midItem = saveItem("중간발표 자료", SubmissionVisibility.MEMBER);
        final ContestSubmissionItem finalItem = saveItem("최종발표 자료", SubmissionVisibility.MEMBER);
        final ContestSubmissionItem staffItem = saveItem("심사용 자료", SubmissionVisibility.STAFF);
        final ContestSubmissionItem memberItem = saveItem("회원 공개 자료", SubmissionVisibility.MEMBER);
        final ContestSubmissionItem teamItem = saveItem("팀 내부 자료", SubmissionVisibility.TEAM);

        final ContestSubmission reviewedSubmission =
                contestSubmissionRepository.save(createSubmission(developTeam.getId(), midItem));
        final ContestSubmission pendingSubmission =
                contestSubmissionRepository.save(createSubmission(developTeam.getId(), finalItem));
        contestSubmissionRepository.save(createSubmission(developTeam.getId(), staffItem));
        contestSubmissionRepository.save(createSubmission(developTeam.getId(), memberItem));
        contestSubmissionRepository.save(createSubmission(developTeam.getId(), teamItem));

        contestSubmissionFeedbackRepository.save(createFeedback(reviewedSubmission.getSubmissionItem(),
                reviewedSubmission.getTeamId(), professor.getId()));
        saveFile(reviewedSubmission.getId(), "중간발표.pdf", 13002342L);
        saveFile(pendingSubmission.getId(), "최종발표.pdf", 20480L);
    }

    @Test
    @DisplayName("[성공] 배정된 회원과 담당 팀 정보를 함께 조회한다.")
    void 배정된_회원과_담당_팀_정보를_함께_조회한다() {
        final List<ContestStaffResponse> responses = contestMemberQueryService.getAssignedStaff(contest.getId(), null,
                null);

        final ContestStaffResponse professorStaff = findByMemberId(responses, professor.getId());
        assertThat(responses).hasSize(2);
        assertThat(professorStaff.name()).isEqualTo("김교수");
        assertThat(professorStaff.email()).isEqualTo(professor.getEmail());
        assertThat(professorStaff.roleType()).isEqualTo(ROLE_교수.name());
        assertThat(professorStaff.teams())
                .extracting(TeamInfo::teamName)
                .containsExactlyInAnyOrder("개발 1팀", "운영 기획팀");
    }

    @Test
    @DisplayName("[성공] memberType으로 회원 유형을 필터링한다.")
    void memberType으로_회원_유형을_필터링한다() {
        final List<ContestStaffResponse> responses = contestMemberQueryService.getAssignedStaff(contest.getId(),
                ROLE_외부멘토.name(), null);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).memberId()).isEqualTo(mentor.getId());
        assertThat(responses.get(0).roleType()).isEqualTo(ROLE_외부멘토.name());
    }

    @Test
    @DisplayName("[성공] 이름으로 검색한다.")
    void 이름으로_검색한다() {
        final List<ContestStaffResponse> responses = contestMemberQueryService.getAssignedStaff(contest.getId(), null,
                "이멘토");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).memberId()).isEqualTo(mentor.getId());
    }

    @Test
    @DisplayName("[성공] 담당 팀 이름으로 검색한다.")
    void 담당_팀_이름으로_검색한다() {
        final List<ContestStaffResponse> responses = contestMemberQueryService.getAssignedStaff(contest.getId(), null,
                "기획");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).memberId()).isEqualTo(professor.getId());
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 배정 목록은 조회할 수 없다.")
    void 존재하지_않는_대회의_배정_목록은_조회할_수_없다() {
        final Long invalidContestId = 999L;

        assertThatThrownBy(() -> contestMemberQueryService.getAssignedStaff(invalidContestId, null, null))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_CONTEST.errorMessage());
    }

    @Test
    @DisplayName("[실패] 유효하지 않은 memberType이면 예외가 발생한다.")
    void 유효하지_않은_memberType이면_예외가_발생한다() {
        assertThatThrownBy(() -> contestMemberQueryService.getAssignedStaff(contest.getId(), "ROLE_INVALID", null))
                .isInstanceOf(ContestMemberException.class)
                .hasMessage(INVALID_MEMBER_TYPE.errorMessage());
    }

    @Test
    @DisplayName("[성공] 담당 대회 목록을 조회한다.")
    void 담당_대회_목록을_조회한다() {
        final List<MentorContestResponse> contests = contestMemberQueryService.getMentorContests(professor);

        assertThat(contests).hasSize(1);

        final MentorContestResponse response = contests.get(0);
        assertThat(response.contestId()).isEqualTo(contest.getId());
        assertThat(response.contestName()).isEqualTo(contest.getContestName());
        assertThat(response.categoryName()).isEqualTo(category.getCategoryName());
        assertThat(response.assignedTrackNames()).containsExactly(track.getTrackName());
        assertThat(response.totalPendingFeedbackCount()).isEqualTo(3);
        assertThat(response.totalAssignedTeamCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("[성공] 외부멘토도 담당 대회 목록을 조회한다.")
    void 외부멘토도_담당_대회_목록을_조회한다() {
        final List<MentorContestResponse> contests = contestMemberQueryService.getMentorContests(mentor);

        assertThat(contests).hasSize(1);

        final MentorContestResponse response = contests.get(0);
        assertThat(response.contestId()).isEqualTo(contest.getId());
        assertThat(response.categoryName()).isEqualTo(category.getCategoryName());
        assertThat(response.assignedTrackNames()).containsExactly(track.getTrackName());
        assertThat(response.totalPendingFeedbackCount()).isEqualTo(4);
        assertThat(response.totalAssignedTeamCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("[성공] 배정되지 않은 멘토는 빈 대회 목록을 반환한다.")
    void 배정되지_않은_멘토는_빈_대회_목록을_반환한다() {
        final Member unassigned = memberRepository.save(createMemberWithRole("박멘토", 3, ROLE_외부멘토));

        assertThat(contestMemberQueryService.getMentorContests(unassigned)).isEmpty();
    }

    @Test
    @DisplayName("[성공] 여러 대회에 배정된 멘토는 대회별로 집계된 목록을 조회한다.")
    void 여러_대회에_배정된_멘토는_대회별로_집계된_목록을_조회한다() {
        final Contest contest2 = contestRepository.save(ContestFixture.createContestWithCategoryId(category.getId()));
        final ContestTrack track2 = contestTrackRepository.save(ContestTrackFixture.createTrack(contest2));
        final Team team2 = teamRepository.save(Team.builder()
                .teamName("2대회팀")
                .projectName("두번째 프로젝트")
                .contestId(contest2.getId())
                .trackId(track2.getId())
                .itemOrder(1)
                .build());
        contestMemberRepository.save(createContestMember(contest2, professor.getId(), List.of(team2.getId())));

        final List<MentorContestResponse> contests = contestMemberQueryService.getMentorContests(professor);

        assertThat(contests).extracting(MentorContestResponse::contestId)
                .containsExactlyInAnyOrder(contest.getId(), contest2.getId());

        final MentorContestResponse response2 = findContest(contests, contest2.getId());
        assertThat(response2.assignedTrackNames()).containsExactly(track2.getTrackName());
        assertThat(response2.totalPendingFeedbackCount()).isEqualTo(0);
        assertThat(response2.totalAssignedTeamCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("[성공] 선택한 대회의 담당 팀 목록을 조회한다.")
    void 선택한_대회의_담당_팀_목록을_조회한다() {
        final List<MentorProjectResponse> teams =
                contestMemberQueryService.getMentorContestTeams(contest.getId(), professor);

        assertThat(teams).hasSize(2);

        final MentorProjectResponse develop = findProject(teams, developTeam.getId());
        assertThat(develop.projectName()).isEqualTo("옵스 프로젝트");
        assertThat(develop.trackName()).isEqualTo(track.getTrackName());
        assertThat(develop.roleType()).isEqualTo(ROLE_교수.name());
        assertThat(develop.pendingFeedbackCount()).isEqualTo(3);

        final MentorProjectResponse planning = findProject(teams, planningTeam.getId());
        assertThat(planning.pendingFeedbackCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("[성공] 외부멘토가 조회하면 담당 팀의 roleType이 외부멘토로 내려간다.")
    void 외부멘토가_조회하면_담당_팀의_roleType이_외부멘토로_내려간다() {
        final List<MentorProjectResponse> teams =
                contestMemberQueryService.getMentorContestTeams(contest.getId(), mentor);

        assertThat(teams).hasSize(1);

        final MentorProjectResponse develop = findProject(teams, developTeam.getId());
        assertThat(develop.trackName()).isEqualTo(track.getTrackName());
        assertThat(develop.roleType()).isEqualTo(ROLE_외부멘토.name());
        assertThat(develop.pendingFeedbackCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 담당 팀 목록은 조회할 수 없다.")
    void 존재하지_않는_대회의_담당_팀_목록은_조회할_수_없다() {
        assertThatThrownBy(() -> contestMemberQueryService.getMentorContestTeams(-1L, professor))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_CONTEST.errorMessage());
    }

    @Test
    @DisplayName("[실패] 배정되지 않은 대회의 담당 팀 목록은 조회할 수 없다.")
    void 배정되지_않은_대회의_담당_팀_목록은_조회할_수_없다() {
        final Member unassigned = memberRepository.save(createMemberWithRole("박멘토", 3, ROLE_외부멘토));

        assertThatThrownBy(() -> contestMemberQueryService.getMentorContestTeams(contest.getId(), unassigned))
                .isInstanceOf(ContestMemberException.class)
                .hasMessage(NOT_FOUND_CONTEST_MEMBER.errorMessage());
    }

    @Test
    @DisplayName("[성공] 담당 팀의 열람 가능한 제출물과 피드백 상태를 조회한다.")
    void 담당_팀의_열람_가능한_제출물과_피드백_상태를_조회한다() {
        final TeamSubmissionsResponse response =
                contestMemberQueryService.getTeamSubmissions(contest.getId(), developTeam.getId(), professor);

        assertThat(response.teamId()).isEqualTo(developTeam.getId());
        assertThat(response.trackName()).isEqualTo(track.getTrackName());
        assertThat(response.pendingFeedbackCount()).isEqualTo(3);
        assertThat(response.submissions())
                .extracting(MentorSubmissionResponse::feedbackStatus)
                .containsExactly(FeedbackStatus.COMPLETED, FeedbackStatus.PENDING,
                        FeedbackStatus.PENDING, FeedbackStatus.PENDING);

        final MentorSubmissionResponse reviewed = response.submissions().get(0);
        assertThat(reviewed.submissionItemName()).isEqualTo("중간발표 자료");
        assertThat(reviewed.files())
                .extracting(ContestSubmissionFileResponse::fileName, ContestSubmissionFileResponse::fileSize)
                .containsExactly(tuple("중간발표.pdf", 13002342L));
    }

    @Test
    @DisplayName("[성공] 외부멘토는 본인이 남긴 피드백을 기준으로 검토 상태를 조회한다.")
    void 외부멘토는_본인이_남긴_피드백을_기준으로_검토_상태를_조회한다() {
        final TeamSubmissionsResponse response =
                contestMemberQueryService.getTeamSubmissions(contest.getId(), developTeam.getId(), mentor);

        assertThat(response.teamId()).isEqualTo(developTeam.getId());
        assertThat(response.trackName()).isEqualTo(track.getTrackName());
        assertThat(response.pendingFeedbackCount()).isEqualTo(4);
        assertThat(response.submissions())
                .extracting(MentorSubmissionResponse::feedbackStatus)
                .containsExactly(FeedbackStatus.PENDING, FeedbackStatus.PENDING,
                        FeedbackStatus.PENDING, FeedbackStatus.PENDING);
    }

    @Test
    @DisplayName("[성공] 관계자 조회 목록은 MEMBER·STAFF 제출물을 포함하고 TEAM 제출물은 제외한다.")
    void 관계자_조회_목록은_MEMBER_STAFF_제출물을_포함하고_TEAM_제출물은_제외한다() {
        final TeamSubmissionsResponse response =
                contestMemberQueryService.getTeamSubmissions(contest.getId(), developTeam.getId(), professor);

        assertThat(response.submissions())
                .extracting(MentorSubmissionResponse::submissionItemName)
                .containsExactly("중간발표 자료", "최종발표 자료", "심사용 자료", "회원 공개 자료")
                .doesNotContain("팀 내부 자료");
    }

    @Test
    @DisplayName("[성공] 제출물을 삭제하고 다시 제출해도 같은 제출 항목에 남긴 피드백이 있으면 작성 완료로 조회한다.")
    void 제출물을_삭제하고_다시_제출해도_같은_제출_항목에_남긴_피드백이_있으면_작성_완료로_조회한다() {
        final ContestSubmissionItem demoItem = saveItem("시연 영상", SubmissionVisibility.MEMBER);
        final ContestSubmission deletedSubmission =
                contestSubmissionRepository.save(createSubmission(developTeam.getId(), demoItem));
        contestSubmissionFeedbackRepository.save(createFeedback(demoItem, developTeam.getId(), mentor.getId()));
        contestSubmissionRepository.delete(deletedSubmission);
        contestSubmissionRepository.save(createSubmission(developTeam.getId(), demoItem));

        final TeamSubmissionsResponse response =
                contestMemberQueryService.getTeamSubmissions(contest.getId(), developTeam.getId(), mentor);

        final MentorSubmissionResponse resubmitted = response.submissions().stream()
                .filter(submission -> submission.submissionItemName().equals("시연 영상"))
                .findFirst()
                .orElseThrow();
        assertThat(resubmitted.feedbackStatus()).isEqualTo(FeedbackStatus.COMPLETED);
        assertThat(response.pendingFeedbackCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("[성공] 제출물을 삭제하고 다시 제출해도 같은 제출 항목에 남긴 피드백은 담당 팀의 미작성 피드백 수에서 빠진다.")
    void 제출물을_삭제하고_다시_제출해도_같은_제출_항목에_남긴_피드백은_담당_팀의_미작성_피드백_수에서_빠진다() {
        final ContestSubmissionItem demoItem = saveItem("시연 영상", SubmissionVisibility.MEMBER);
        final ContestSubmission deletedSubmission =
                contestSubmissionRepository.save(createSubmission(developTeam.getId(), demoItem));
        contestSubmissionFeedbackRepository.save(createFeedback(demoItem, developTeam.getId(), mentor.getId()));
        contestSubmissionRepository.delete(deletedSubmission);
        contestSubmissionRepository.save(createSubmission(developTeam.getId(), demoItem));

        final List<MentorProjectResponse> teams =
                contestMemberQueryService.getMentorContestTeams(contest.getId(), mentor);

        final MentorProjectResponse develop = findProject(teams, developTeam.getId());
        assertThat(develop.pendingFeedbackCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("[실패] 본인 담당 팀이 아니면 조회할 수 없다.")
    void 본인_담당_팀이_아니면_조회할_수_없다() {
        final Member otherMentor = memberRepository.save(createMemberWithRole("박멘토", 3, ROLE_외부멘토));
        final Team otherTeam = teamRepository.save(buildTeam("보안 2팀"));
        contestMemberRepository.save(createContestMember(contest, otherMentor.getId(), List.of(otherTeam.getId())));

        assertThatThrownBy(() ->
                contestMemberQueryService.getTeamSubmissions(contest.getId(), developTeam.getId(), otherMentor))
                .isInstanceOf(ContestMemberException.class)
                .hasMessage(NOT_ASSIGNED_TEAM.errorMessage());
    }

    private ContestStaffResponse findByMemberId(final List<ContestStaffResponse> responses, final Long memberId) {
        return responses.stream()
                .filter(response -> response.memberId().equals(memberId))
                .findFirst()
                .orElseThrow();
    }

    private MentorContestResponse findContest(final List<MentorContestResponse> contests, final Long contestId) {
        return contests.stream()
                .filter(response -> response.contestId().equals(contestId))
                .findFirst()
                .orElseThrow();
    }

    private MentorProjectResponse findProject(final List<MentorProjectResponse> projects, final Long teamId) {
        return projects.stream()
                .filter(project -> project.teamId().equals(teamId))
                .findFirst()
                .orElseThrow();
    }

    private Team buildTeam(final String teamName) {
        return Team.builder()
                .teamName(teamName)
                .projectName("옵스 프로젝트")
                .contestId(contest.getId())
                .trackId(track.getId())
                .itemOrder(1)
                .build();
    }

    private ContestSubmissionItem saveItem(final String name, final SubmissionVisibility visibility) {
        return contestSubmissionItemRepository.save(ContestSubmissionItem.builder()
                .name(name)
                .maxFileSizeMb(10)
                .maxFileCount(5)
                .startAt(LocalDateTime.now().minusDays(1))
                .endAt(LocalDateTime.now().plusDays(7))
                .allowLateSubmission(false)
                .visibility(visibility)
                .allowedFileFormats(Set.of(SubmissionFileFormat.PDF))
                .contest(contest)
                .build());
    }

    private void saveFile(final Long submissionId, final String name, final Long size) {
        fileDocumentRepository.save(FileDocument.builder()
                .file(File.create(name, "files/" + submissionId + "-" + name, "application/pdf", size))
                .submissionId(submissionId)
                .fileOrder(0)
                .build());
    }
}
