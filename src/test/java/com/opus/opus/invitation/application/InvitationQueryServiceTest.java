package com.opus.opus.invitation.application;

import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_FOUND_CONTEST;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.INVALID_INVITATION_STATUS;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.NOT_ACCEPTED_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.NOT_FOUND_INVITATION;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_관리자;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_외부멘토;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.util.ReflectionTestUtils.setField;

import com.opus.opus.contest.ContestCategoryFixture;
import com.opus.opus.contest.ContestFixture;
import com.opus.opus.contest.ContestMemberFixture;
import com.opus.opus.helper.IntegrationTest;
import com.opus.opus.invitation.InvitationFixture;
import com.opus.opus.member.MemberFixture;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestCategory;
import com.opus.opus.modules.contest.domain.ContestMember;
import com.opus.opus.modules.contest.domain.dao.ContestCategoryRepository;
import com.opus.opus.modules.contest.domain.dao.ContestMemberRepository;
import com.opus.opus.modules.contest.exception.ContestException;
import com.opus.opus.modules.contest.domain.dao.ContestRepository;
import com.opus.opus.modules.invitation.application.InvitationDisplayStatus;
import com.opus.opus.modules.invitation.application.InvitationHistoryType;
import com.opus.opus.modules.invitation.application.InvitationQueryService;
import com.opus.opus.modules.invitation.application.InvitationTokenProvider;
import com.opus.opus.modules.invitation.application.dto.response.AdminInvitationResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationAssignmentResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationHistoryResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationSummaryResponse;
import com.opus.opus.modules.invitation.domain.Invitation;
import com.opus.opus.modules.invitation.domain.InvitationStatus;
import com.opus.opus.modules.invitation.domain.InvitationToken;
import com.opus.opus.modules.invitation.domain.dao.InvitationRepository;
import com.opus.opus.modules.invitation.domain.dao.InvitationTokenRepository;
import com.opus.opus.modules.invitation.exception.InvitationException;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.dao.MemberRepository;
import com.opus.opus.modules.team.domain.Team;
import com.opus.opus.modules.team.domain.dao.TeamRepository;
import com.opus.opus.team.TeamFixture;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

public class InvitationQueryServiceTest extends IntegrationTest {

    private static final String INVITED_EMAIL = "mentor@example.com";
    private static final String TOKEN = "invitation-token";

    @Autowired
    private InvitationQueryService invitationQueryService;

    @Autowired
    private InvitationTokenProvider invitationTokenProvider;

    @Autowired
    private InvitationRepository invitationRepository;
    @Autowired
    private InvitationTokenRepository invitationTokenRepository;
    @Autowired
    private ContestRepository contestRepository;
    @Autowired
    private ContestCategoryRepository contestCategoryRepository;
    @Autowired
    private ContestMemberRepository contestMemberRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private TeamRepository teamRepository;

    private ContestCategory contestCategory;
    private Contest contest;

    @BeforeEach
    void setUp() {
        contestCategory = contestCategoryRepository.save(ContestCategoryFixture.createContestCategory());
        contest = contestRepository.save(ContestFixture.createContestWithCategoryId(contestCategory.getId()));
    }

    @Test
    @DisplayName("[성공] 유효한 토큰으로 초대 정보를 조회할 수 있다.")
    void 유효한_토큰으로_초대_정보를_조회할_수_있다() {
        saveInvitationWithToken(TOKEN, LocalDateTime.now().plusHours(1));

        final InvitationResponse response = invitationQueryService.getInvitation(TOKEN);

        assertThat(response.contestName()).isEqualTo(contest.getContestName());
        assertThat(response.email()).isEqualTo(INVITED_EMAIL);
        assertThat(response.status()).isEqualTo("PENDING");
        assertThat(response.serverTime()).isNotNull();
    }

    @Test
    @DisplayName("[성공] 만료된 토큰으로 조회하면 만료 상태를 반환한다.")
    void 만료된_토큰으로_조회하면_만료_상태를_반환한다() {
        saveInvitationWithToken(TOKEN, LocalDateTime.now().minusMinutes(1));

        final InvitationResponse response = invitationQueryService.getInvitation(TOKEN);

        assertThat(response.status()).isEqualTo("EXPIRED");
    }

    @Test
    @DisplayName("[성공] 재발급으로 교체된 토큰으로 조회하면 교체 상태를 반환한다.")
    void 재발급으로_교체된_토큰으로_조회하면_교체_상태를_반환한다() {
        final Invitation invitation = saveInvitationWithToken(TOKEN, LocalDateTime.now().plusHours(1));
        invitationTokenRepository.save(InvitationFixture.createInvitationToken(
                invitation, invitationTokenProvider.hash("new-token"), LocalDateTime.now().plusHours(1)));

        final InvitationResponse response = invitationQueryService.getInvitation(TOKEN);

        assertThat(response.status()).isEqualTo("REPLACED");
    }

    @Test
    @DisplayName("[성공] 취소된 초대는 토큰이 만료되었어도 취소 상태를 반환한다.")
    void 취소된_초대는_토큰이_만료되었어도_취소_상태를_반환한다() {
        final Invitation invitation = saveInvitationWithToken(TOKEN, LocalDateTime.now().minusMinutes(1));
        setField(invitation, "status", InvitationStatus.CANCELED);
        invitationRepository.save(invitation);

        final InvitationResponse response = invitationQueryService.getInvitation(TOKEN);

        assertThat(response.status()).isEqualTo("CANCELED");
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 토큰으로는 초대 정보를 조회할 수 없다.")
    void 존재하지_않는_토큰으로는_초대_정보를_조회할_수_없다() {
        assertThatThrownBy(() -> invitationQueryService.getInvitation("unknown-token"))
                .isInstanceOf(InvitationException.class)
                .hasMessage(NOT_FOUND_INVITATION.errorMessage());
    }

    @Test
    @DisplayName("[성공] 초대 목록은 마지막 발급이 최근인 순서로 조회된다.")
    void 초대_목록은_마지막_발급이_최근인_순서로_조회된다() {
        final Invitation first = saveInvitationWithToken("first@example.com", "first",
                LocalDateTime.now().plusHours(1));
        final Invitation second = saveInvitationWithToken("second@example.com", "second",
                LocalDateTime.now().plusHours(1));
        saveToken(first, "first-reissued", LocalDateTime.now().plusHours(2));

        final Page<AdminInvitationResponse> response = invitationQueryService.getAdminInvitations(null, null, null,
                0, 20);

        assertThat(response.getContent())
                .extracting(AdminInvitationResponse::invitationId)
                .containsExactly(first.getId(), second.getId());
        assertThat(response.getContent().get(0).contestName()).isEqualTo(contest.getContestName());
    }

    @Test
    @DisplayName("[성공] 기한이 지나지 않은 초대만 대기 상태로 조회된다.")
    void 기한이_지나지_않은_초대만_대기_상태로_조회된다() {
        final Invitation pending = saveInvitationWithToken("pending@example.com", "pending",
                LocalDateTime.now().plusHours(1));
        saveInvitationWithToken("expired@example.com", "expired", LocalDateTime.now().minusMinutes(1));

        final Page<AdminInvitationResponse> response = invitationQueryService.getAdminInvitations(null, "PENDING",
                null, 0, 20);

        assertThat(response.getContent())
                .extracting(AdminInvitationResponse::invitationId)
                .containsExactly(pending.getId());
        assertThat(response.getContent().get(0).status()).isEqualTo(InvitationDisplayStatus.PENDING);
        assertThat(response.getContent().get(0).expiresAt()).isNotNull();
    }

    @Test
    @DisplayName("[성공] 기한이 지난 대기 초대는 만료 상태로 조회된다.")
    void 기한이_지난_대기_초대는_만료_상태로_조회된다() {
        saveInvitationWithToken("pending@example.com", "pending", LocalDateTime.now().plusHours(1));
        final Invitation expired = saveInvitationWithToken("expired@example.com", "expired",
                LocalDateTime.now().minusMinutes(1));

        final Page<AdminInvitationResponse> response = invitationQueryService.getAdminInvitations(null, "EXPIRED",
                null, 0, 20);

        assertThat(response.getContent())
                .extracting(AdminInvitationResponse::invitationId, AdminInvitationResponse::status)
                .containsExactly(tuple(expired.getId(), InvitationDisplayStatus.EXPIRED));
    }

    @Test
    @DisplayName("[성공] 수락된 초대는 처리 일시와 함께 조회되고 수락 기한은 비어 있다.")
    void 수락된_초대는_처리_일시와_함께_조회되고_수락_기한은_비어_있다() {
        final Invitation accepted = saveInvitationWithToken("accepted@example.com", "accepted",
                LocalDateTime.now().plusHours(1));
        accepted.accept(1L, LocalDateTime.now());

        final Page<AdminInvitationResponse> response = invitationQueryService.getAdminInvitations(null, "ACCEPTED",
                null, 0, 20);

        final AdminInvitationResponse acceptedResponse = response.getContent().get(0);
        assertThat(acceptedResponse.status()).isEqualTo(InvitationDisplayStatus.ACCEPTED);
        assertThat(acceptedResponse.processedAt()).isEqualTo(accepted.getAcceptedAt());
        assertThat(acceptedResponse.expiresAt()).isNull();
    }

    @Test
    @DisplayName("[성공] 이름 또는 이메일 일부로 초대를 검색할 수 있다.")
    void 이름_또는_이메일_일부로_초대를_검색할_수_있다() {
        final Invitation byEmail = saveInvitationWithToken("mentor-kim@example.com", "kim",
                LocalDateTime.now().plusHours(1));
        saveInvitationWithToken("other@example.com", "other", LocalDateTime.now().plusHours(1));

        final Page<AdminInvitationResponse> response = invitationQueryService.getAdminInvitations("MENTOR-K", null,
                null, 0, 20);

        assertThat(response.getContent())
                .extracting(AdminInvitationResponse::invitationId)
                .containsExactly(byEmail.getId());
    }

    @Test
    @DisplayName("[성공] 대회 필터로 해당 대회의 초대만 조회할 수 있다.")
    void 대회_필터로_해당_대회의_초대만_조회할_수_있다() {
        final Contest otherContest = contestRepository.save(
                ContestFixture.createContestWithCategoryId(contestCategory.getId()));
        final Invitation invitation = saveInvitationWithToken("mentor@example.com", "mine",
                LocalDateTime.now().plusHours(1));
        saveInvitation(otherContest.getId(), "mentor@example.com", "others", LocalDateTime.now().plusHours(1));

        final Page<AdminInvitationResponse> response = invitationQueryService.getAdminInvitations(null, null,
                contest.getId(), 0, 20);

        assertThat(response.getContent())
                .extracting(AdminInvitationResponse::invitationId)
                .containsExactly(invitation.getId());
    }

    @Test
    @DisplayName("[실패] 잘못된 상태 필터 값으로는 초대 목록을 조회할 수 없다.")
    void 잘못된_상태_필터_값으로는_초대_목록을_조회할_수_없다() {
        assertThatThrownBy(() -> invitationQueryService.getAdminInvitations(null, "REPLACED", null, 0, 20))
                .isInstanceOf(InvitationException.class)
                .hasMessage(INVALID_INVITATION_STATUS.errorMessage());
    }

    @Test
    @DisplayName("[성공] 초대 요약은 대회 필터를 적용해 상태별 초대 수를 반환한다.")
    void 초대_요약은_대회_필터를_적용해_상태별_초대_수를_반환한다() {
        saveInvitationWithToken("pending@example.com", "pending", LocalDateTime.now().plusHours(1));
        saveInvitationWithToken("expired@example.com", "expired", LocalDateTime.now().minusMinutes(1));
        saveInvitationWithToken("accepted@example.com", "accepted", LocalDateTime.now().plusHours(1))
                .accept(1L, LocalDateTime.now());
        saveInvitationWithToken("canceled@example.com", "canceled", LocalDateTime.now().plusHours(1))
                .cancel(1L, LocalDateTime.now());
        final Contest otherContest = contestRepository.save(
                ContestFixture.createContestWithCategoryId(contestCategory.getId()));
        saveInvitation(otherContest.getId(), "other@example.com", "other", LocalDateTime.now().plusHours(1));

        final InvitationSummaryResponse response = invitationQueryService.getInvitationSummary(contest.getId());

        assertThat(response).isEqualTo(new InvitationSummaryResponse(4, 1, 1, 1, 1));
    }

    @Test
    @DisplayName("[성공] 재발급 전에 기한이 지난 링크는 이력에 만료로 표시된다.")
    void 재발급_전에_기한이_지난_링크는_이력에_만료로_표시된다() {
        final Member admin = memberRepository.save(MemberFixture.createMemberWithEmailAndRole("admin@example.com",
                ROLE_관리자));
        final LocalDateTime issuedAt = LocalDateTime.now().minusHours(50);
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, issuedAt.plusHours(48));
        final InvitationToken firstToken = invitationTokenRepository.findAllByInvitationIdOrderByIdAsc(
                invitation.getId()).get(0);
        setField(firstToken, "createdAt", issuedAt);
        setField(firstToken, "issuedBy", admin.getId());
        final InvitationToken reissuedToken = saveToken(invitation, "reissued", LocalDateTime.now().plusHours(48));
        setField(reissuedToken, "issuedBy", admin.getId());

        final List<InvitationHistoryResponse> response = invitationQueryService.getInvitationHistories(
                invitation.getId());

        assertThat(response)
                .extracting(InvitationHistoryResponse::type)
                .containsExactly(InvitationHistoryType.REISSUED, InvitationHistoryType.EXPIRED,
                        InvitationHistoryType.ISSUED);
        assertThat(response.get(1).occurredAt()).isEqualTo(issuedAt.plusHours(48));
        assertThat(response.get(1).processorId()).isNull();
    }

    @Test
    @DisplayName("[성공] 기한 전에 재발급한 링크는 이력에 만료로 표시되지 않는다.")
    void 기한_전에_재발급한_링크는_이력에_만료로_표시되지_않는다() {
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, LocalDateTime.now().plusHours(1));
        saveToken(invitation, "reissued", LocalDateTime.now().plusHours(48));
        invitation.cancel(1L, LocalDateTime.now());

        final List<InvitationHistoryResponse> response = invitationQueryService.getInvitationHistories(
                invitation.getId());

        assertThat(response)
                .extracting(InvitationHistoryResponse::type)
                .containsExactly(InvitationHistoryType.CANCELED, InvitationHistoryType.REISSUED,
                        InvitationHistoryType.ISSUED);
    }

    @Test
    @DisplayName("[성공] 탈퇴한 관리자도 이력에 처리자 이름이 표시된다.")
    void 탈퇴한_관리자도_이력에_처리자_이름이_표시된다() {
        final Member admin = memberRepository.save(MemberFixture.createMemberWithEmailAndRole("admin@example.com",
                ROLE_관리자));
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, LocalDateTime.now().plusHours(1));
        invitation.cancel(admin.getId(), LocalDateTime.now());
        memberRepository.delete(admin);

        final List<InvitationHistoryResponse> response = invitationQueryService.getInvitationHistories(
                invitation.getId());

        final InvitationHistoryResponse canceled = response.get(0);
        assertThat(canceled.type()).isEqualTo(InvitationHistoryType.CANCELED);
        assertThat(canceled.processorId()).isEqualTo(admin.getId());
        assertThat(canceled.processorName()).isEqualTo(admin.getName());
    }

    @Test
    @DisplayName("[성공] 수락된 초대는 이력에 수락한 회원과 함께 표시된다.")
    void 수락된_초대는_이력에_수락한_회원과_함께_표시된다() {
        final Member mentor = memberRepository.save(MemberFixture.createMemberWithEmailAndRole(INVITED_EMAIL,
                ROLE_외부멘토));
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, LocalDateTime.now().plusHours(1));
        invitation.accept(mentor.getId(), LocalDateTime.now());

        final List<InvitationHistoryResponse> response = invitationQueryService.getInvitationHistories(
                invitation.getId());

        assertThat(response)
                .extracting(InvitationHistoryResponse::type, InvitationHistoryResponse::processorId)
                .containsExactly(tuple(InvitationHistoryType.ACCEPTED, mentor.getId()),
                        tuple(InvitationHistoryType.ISSUED, 1L));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 초대의 이력은 조회할 수 없다.")
    void 존재하지_않는_초대의_이력은_조회할_수_없다() {
        assertThatThrownBy(() -> invitationQueryService.getInvitationHistories(Long.MAX_VALUE))
                .isInstanceOf(InvitationException.class)
                .hasMessage(NOT_FOUND_INVITATION.errorMessage());
    }

    @Test
    @DisplayName("[성공] 수락된 초대의 배정 상세를 담당 팀과 함께 조회할 수 있다.")
    void 수락된_초대의_배정_상세를_담당_팀과_함께_조회할_수_있다() {
        final Member mentor = memberRepository.save(MemberFixture.createMemberWithEmailAndRole(INVITED_EMAIL,
                ROLE_외부멘토));
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestIdAndTeamName(contest.getId(), "팀A"));
        final ContestMember contestMember = contestMemberRepository.save(
                ContestMemberFixture.createContestMember(contest, mentor.getId(), List.of(team.getId())));
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, LocalDateTime.now().plusHours(1));
        invitation.accept(mentor.getId(), LocalDateTime.now());

        final InvitationAssignmentResponse response = invitationQueryService.getInvitationAssignment(
                invitation.getId());

        assertThat(response.memberId()).isEqualTo(mentor.getId());
        assertThat(response.email()).isEqualTo(INVITED_EMAIL);
        assertThat(response.contestId()).isEqualTo(contest.getId());
        assertThat(response.contestMemberId()).isEqualTo(contestMember.getId());
        assertThat(response.role()).isEqualTo(ROLE_외부멘토);
        assertThat(response.teams())
                .extracting(InvitationAssignmentResponse.AssignedTeamResponse::teamName,
                        InvitationAssignmentResponse.AssignedTeamResponse::projectName)
                .containsExactly(tuple("팀A", team.getProjectName()));
    }

    @Test
    @DisplayName("[성공] 배정이 해제된 초대는 배정 ID 없이 조회된다.")
    void 배정이_해제된_초대는_배정_ID_없이_조회된다() {
        final Member mentor = memberRepository.save(MemberFixture.createMemberWithEmailAndRole(INVITED_EMAIL,
                ROLE_외부멘토));
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, LocalDateTime.now().plusHours(1));
        invitation.accept(mentor.getId(), LocalDateTime.now());

        final InvitationAssignmentResponse response = invitationQueryService.getInvitationAssignment(
                invitation.getId());

        assertThat(response.contestMemberId()).isNull();
        assertThat(response.teams()).isEmpty();
    }

    @Test
    @DisplayName("[실패] 수락되지 않은 초대의 배정은 조회할 수 없다.")
    void 수락되지_않은_초대의_배정은_조회할_수_없다() {
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, LocalDateTime.now().plusHours(1));

        assertThatThrownBy(() -> invitationQueryService.getInvitationAssignment(invitation.getId()))
                .isInstanceOf(InvitationException.class)
                .hasMessage(NOT_ACCEPTED_INVITATION.errorMessage());
    }

    @Test
    @DisplayName("[실패] 삭제된 대회의 초대는 배정을 조회할 수 없다.")
    void 삭제된_대회의_초대는_배정을_조회할_수_없다() {
        final Member mentor = memberRepository.save(MemberFixture.createMemberWithEmailAndRole(INVITED_EMAIL,
                ROLE_외부멘토));
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, LocalDateTime.now().plusHours(1));
        invitation.accept(mentor.getId(), LocalDateTime.now());
        contestRepository.delete(contest);

        assertThatThrownBy(() -> invitationQueryService.getInvitationAssignment(invitation.getId()))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_CONTEST.errorMessage());
    }

    @Test
    @DisplayName("[성공] 취소 상태 필터로 취소된 초대만 조회할 수 있다.")
    void 취소_상태_필터로_취소된_초대만_조회할_수_있다() {
        saveInvitationWithToken("pending@example.com", "pending", LocalDateTime.now().plusHours(1));
        final Invitation canceled = saveInvitationWithToken("canceled@example.com", "canceled",
                LocalDateTime.now().plusHours(1));
        canceled.cancel(1L, LocalDateTime.now());

        final Page<AdminInvitationResponse> response = invitationQueryService.getAdminInvitations(null, "CANCELED",
                null, 0, 20);

        assertThat(response.getContent())
                .extracting(AdminInvitationResponse::invitationId, AdminInvitationResponse::status)
                .containsExactly(tuple(canceled.getId(), InvitationDisplayStatus.CANCELED));
    }

    @Test
    @DisplayName("[성공] 검색어의 와일드카드 문자는 글자 그대로 검색된다.")
    void 검색어의_와일드카드_문자는_글자_그대로_검색된다() {
        saveInvitationWithToken("mentor@example.com", "mentor", LocalDateTime.now().plusHours(1));
        final Invitation underscore = saveInvitationWithToken("mentor_kim@example.com", "underscore",
                LocalDateTime.now().plusHours(1));

        final Page<AdminInvitationResponse> percent = invitationQueryService.getAdminInvitations("%", null, null,
                0, 20);
        final Page<AdminInvitationResponse> underscored = invitationQueryService.getAdminInvitations("r_k", null,
                null, 0, 20);

        assertThat(percent.getContent()).isEmpty();
        assertThat(underscored.getContent())
                .extracting(AdminInvitationResponse::invitationId)
                .containsExactly(underscore.getId());
    }

    @Test
    @DisplayName("[성공] 여러 번 재발급한 초대도 요약에서는 한 건으로 센다.")
    void 여러_번_재발급한_초대도_요약에서는_한_건으로_센다() {
        final Invitation invitation = saveInvitationWithToken("mentor@example.com", "first",
                LocalDateTime.now().minusMinutes(1));
        saveToken(invitation, "second", LocalDateTime.now().minusMinutes(1));
        saveToken(invitation, "third", LocalDateTime.now().plusHours(1));
        saveInvitationWithToken("expired@example.com", "expired", LocalDateTime.now().minusMinutes(1));

        final InvitationSummaryResponse response = invitationQueryService.getInvitationSummary(null);

        assertThat(response).isEqualTo(new InvitationSummaryResponse(2, 1, 0, 1, 0));
        assertThat(response.pending() + response.expired() + response.accepted() + response.canceled())
                .isEqualTo(response.total());
    }

    @Test
    @DisplayName("[성공] 기한이 지난 뒤 취소된 초대는 이력에 만료 후 취소로 표시된다.")
    void 기한이_지난_뒤_취소된_초대는_이력에_만료_후_취소로_표시된다() {
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN,
                LocalDateTime.now().minusMinutes(1));
        invitation.cancel(1L, LocalDateTime.now());

        final List<InvitationHistoryResponse> response = invitationQueryService.getInvitationHistories(
                invitation.getId());

        assertThat(response)
                .extracting(InvitationHistoryResponse::type)
                .containsExactly(InvitationHistoryType.CANCELED, InvitationHistoryType.EXPIRED,
                        InvitationHistoryType.ISSUED);
    }

    @Test
    @DisplayName("[성공] 삭제된 팀은 배정 상세의 담당 팀에서 제외된다.")
    void 삭제된_팀은_배정_상세의_담당_팀에서_제외된다() {
        final Member mentor = memberRepository.save(MemberFixture.createMemberWithEmailAndRole(INVITED_EMAIL,
                ROLE_외부멘토));
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestIdAndTeamName(contest.getId(), "팀A"));
        final Team deletedTeam = teamRepository.save(
                TeamFixture.createTeamWithContestIdAndTeamName(contest.getId(), "팀B"));
        contestMemberRepository.save(ContestMemberFixture.createContestMember(contest, mentor.getId(),
                List.of(team.getId(), deletedTeam.getId())));
        teamRepository.delete(deletedTeam);
        final Invitation invitation = saveInvitationWithToken(INVITED_EMAIL, TOKEN, LocalDateTime.now().plusHours(1));
        invitation.accept(mentor.getId(), LocalDateTime.now());

        final InvitationAssignmentResponse response = invitationQueryService.getInvitationAssignment(
                invitation.getId());

        assertThat(response.teams())
                .extracting(InvitationAssignmentResponse.AssignedTeamResponse::teamId)
                .containsExactly(team.getId());
    }

    @Test
    @DisplayName("[성공] 삭제된 대회의 초대는 목록과 요약에서 제외된다.")
    void 삭제된_대회의_초대는_목록과_요약에서_제외된다() {
        final Contest deletedContest = contestRepository.save(
                ContestFixture.createContestWithCategoryId(contestCategory.getId()));
        final Invitation invitation = saveInvitationWithToken("mentor@example.com", "mine",
                LocalDateTime.now().plusHours(1));
        saveInvitation(deletedContest.getId(), "other@example.com", "deleted", LocalDateTime.now().plusHours(1))
                .accept(1L, LocalDateTime.now());
        contestRepository.delete(deletedContest);

        final Page<AdminInvitationResponse> list = invitationQueryService.getAdminInvitations(null, null, null,
                0, 20);
        final InvitationSummaryResponse summary = invitationQueryService.getInvitationSummary(null);

        assertThat(list.getContent())
                .extracting(AdminInvitationResponse::invitationId)
                .containsExactly(invitation.getId());
        assertThat(summary).isEqualTo(new InvitationSummaryResponse(1, 1, 0, 0, 0));
    }

    private Invitation saveInvitationWithToken(final String email, final String token,
                                               final LocalDateTime expiresAt) {
        return saveInvitation(contest.getId(), email, token, expiresAt);
    }

    private Invitation saveInvitation(final Long contestId, final String email, final String token,
                                      final LocalDateTime expiresAt) {
        final Invitation invitation = invitationRepository.save(InvitationFixture.createInvitation(contestId, email));
        saveToken(invitation, token, expiresAt);
        return invitation;
    }

    private InvitationToken saveToken(final Invitation invitation, final String token,
                                      final LocalDateTime expiresAt) {
        return invitationTokenRepository.save(InvitationFixture.createInvitationToken(
                invitation, invitationTokenProvider.hash(token), expiresAt));
    }

    private Invitation saveInvitationWithToken(final String token, final LocalDateTime expiresAt) {
        final Invitation invitation = invitationRepository.save(
                InvitationFixture.createInvitation(contest.getId(), INVITED_EMAIL));
        invitationTokenRepository.save(InvitationFixture.createInvitationToken(
                invitation, invitationTokenProvider.hash(token), expiresAt));
        return invitation;
    }
}
