package com.opus.opus.member.application;

import static com.opus.opus.modules.file.exception.FileExceptionType.NOT_EXISTS_MATCHING_IMAGE_ID;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ADMIN_ROLE_NOT_BASE_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.BASE_ROLES_REQUIRED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_DATE_ORDER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_DATE_RANGE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_MEMBER_STATUS;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_ROLE_TYPE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_FOUND_MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_WITHDRAWN_MEMBER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;

import com.opus.opus.contest.ContestCategoryFixture;
import com.opus.opus.contest.ContestFixture;
import com.opus.opus.contest.ContestMemberFixture;
import com.opus.opus.contest.ContestTrackFixture;
import com.opus.opus.file.FileFixture;
import com.opus.opus.helper.IntegrationTest;
import com.opus.opus.member.MemberFixture;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestAward;
import com.opus.opus.modules.contest.domain.ContestCategory;
import com.opus.opus.modules.contest.domain.ContestTrack;
import com.opus.opus.modules.contest.domain.dao.ContestAwardRepository;
import com.opus.opus.modules.contest.domain.dao.ContestCategoryRepository;
import com.opus.opus.modules.contest.domain.dao.ContestMemberRepository;
import com.opus.opus.modules.contest.domain.dao.ContestRepository;
import com.opus.opus.modules.contest.domain.dao.ContestTrackRepository;
import com.opus.opus.modules.file.application.FileQueryService;
import com.opus.opus.modules.file.application.dto.FileResource;
import com.opus.opus.modules.file.domain.FileImage;
import com.opus.opus.modules.file.domain.dao.FileImageRepository;
import com.opus.opus.modules.file.exception.FileException;
import com.opus.opus.modules.member.application.MemberQueryService;
import com.opus.opus.modules.member.application.dto.response.AdminRecentActivityResponse;
import com.opus.opus.modules.member.application.dto.response.AccountInfoResponse;
import com.opus.opus.modules.member.application.dto.response.AdminMemberResponse;
import com.opus.opus.modules.member.application.dto.response.AdminMemberSummaryResponse;
import com.opus.opus.modules.member.application.dto.response.EmailFindResponse;
import com.opus.opus.modules.member.application.dto.response.MyCommentResponse;
import com.opus.opus.modules.member.application.dto.response.MyLikePreviewResponse;
import com.opus.opus.modules.member.application.dto.response.MyLikedProjectResponse;
import com.opus.opus.modules.member.application.dto.response.MemberSearchResponse;
import com.opus.opus.modules.member.application.dto.response.MemberWithdrawalResponse;
import com.opus.opus.modules.member.application.dto.response.MyProjectResponse;
import com.opus.opus.modules.member.application.dto.response.RoleChangeBlockersResponse;
import com.opus.opus.modules.member.domain.AdminActivityHistory;
import com.opus.opus.modules.member.domain.AdminActivityType;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.MemberRoleType;
import com.opus.opus.modules.member.application.MemberStatus;
import com.opus.opus.modules.member.domain.MemberWithdrawalHistory;
import com.opus.opus.modules.member.domain.MemberWithdrawalReason;
import com.opus.opus.modules.member.domain.dao.AdminActivityHistoryRepository;
import com.opus.opus.modules.member.domain.dao.MemberRepository;
import com.opus.opus.modules.member.domain.dao.MemberWithdrawalHistoryRepository;
import com.opus.opus.modules.member.domain.dao.MyVoteResponse;
import com.opus.opus.modules.member.exception.MemberException;
import com.opus.opus.modules.team.application.dto.ImageResponse;
import com.opus.opus.modules.team.domain.Team;
import com.opus.opus.modules.team.domain.TeamContestAward;
import com.opus.opus.modules.team.domain.TeamMember;
import com.opus.opus.modules.team.domain.TeamMemberRoleType;
import com.opus.opus.modules.team.domain.dao.TeamContestAwardRepository;
import com.opus.opus.modules.team.domain.dao.TeamCommentRepository;
import com.opus.opus.modules.team.domain.dao.TeamLikeRepository;
import com.opus.opus.modules.team.domain.dao.TeamMemberRepository;
import com.opus.opus.modules.team.domain.dao.TeamRepository;
import com.opus.opus.modules.team.domain.dao.TeamVoteRepository;
import com.opus.opus.team.TeamCommentFixture;
import com.opus.opus.team.TeamFixture;
import com.opus.opus.team.TeamLikeFixture;
import com.opus.opus.team.TeamVoteFixture;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;

public class MemberQueryServiceTest extends IntegrationTest {

    @Autowired
    private MemberQueryService memberQueryService;

    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private MemberWithdrawalHistoryRepository memberWithdrawalHistoryRepository;
    @Autowired
    private ContestRepository contestRepository;
    @Autowired
    private ContestTrackRepository contestTrackRepository;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private TeamMemberRepository teamMemberRepository;
    @Autowired
    private ContestAwardRepository contestAwardRepository;
    @Autowired
    private TeamContestAwardRepository teamContestAwardRepository;
    @Autowired
    private TeamVoteRepository teamVoteRepository;
    @Autowired
    private FileImageRepository fileImageRepository;
    @Autowired
    private ContestCategoryRepository contestCategoryRepository;
    @Autowired
    private TeamCommentRepository teamCommentRepository;
    @Autowired
    private TeamLikeRepository teamLikeRepository;
    @Autowired
    private ContestMemberRepository contestMemberRepository;

    @Autowired
    private FileQueryService fileQueryService;

    @Autowired
    private AdminActivityHistoryRepository adminActivityHistoryRepository;

    @Autowired
    private EntityManager entityManager;

    private Member member;
    private Team team;

    @BeforeEach
    void setUp() {
        member = memberRepository.save(MemberFixture.createMember());

        final ContestCategory category = contestCategoryRepository.save(ContestCategoryFixture.createContestCategory());
        final Contest contest = contestRepository.save(ContestFixture.createContestWithCategoryId(category.getId()));
        final ContestTrack track = contestTrackRepository.save(ContestTrackFixture.createTrack(contest));
        team = teamRepository.save(TeamFixture.createTeamWithContestId(contest.getId()));
    }

    @Test
    @DisplayName("[성공] 가입된 회원은 이메일 찾기를 할 수 있다.")
    void 가입된_회원은_이메일_찾기를_할_수_있다() {
        final EmailFindResponse response = memberQueryService.getMyEmail(member.getStudentId());

        assertThat(response.email()).isEqualTo("exa****@pusan.ac.kr");
    }

    @Test
    @DisplayName("[실패] 미가입 회원은 이메일 찾기가 불가하다.")
    void 미가입_회원은_이메일_찾기가_불가하다() {
        final String notExistMemberEmail = "qwqw@pusan.ac.kr";

        assertThatThrownBy(() -> {
            memberQueryService.getMyEmail(notExistMemberEmail);
        }).isInstanceOf(MemberException.class).hasMessage(NOT_FOUND_MEMBER.errorMessage());
    }

    @Test
    @DisplayName("[성공] 프로필 이미지가 있으면 이미지 응답이 반환된다.")
    void 프로필_이미지가_있으면_이미지_응답이_반환된다() {
        // given
        final FileImage savedFileImage = fileImageRepository.save(FileFixture.createMemberProfileFileImage(member.getId()));

        final Resource resource = new ByteArrayResource("content".getBytes());
        given(fileQueryService.findFileAndType(savedFileImage.getFile().getId()))
                .willReturn(new FileResource(resource, "image/webp"));

        // when
        final ImageResponse response = memberQueryService.getProfileImage(member);

        // then
        assertThat(response).isNotNull();
        assertThat(response.contentType()).isEqualTo("image/webp");
    }

    @Test
    @DisplayName("[실패] 프로필 이미지가 없으면 예외가 발생한다.")
    void 프로필_이미지가_없으면_예외가_발생한다() {
        // when & then
        assertThatThrownBy(() -> memberQueryService.getProfileImage(member))
                .isInstanceOf(FileException.class)
                .hasMessage(NOT_EXISTS_MATCHING_IMAGE_ID.errorMessage());
    }

    @Test
    @DisplayName("[성공] 참여한 프로젝트가 없으면 빈 리스트를 반환한다.")
    void 참여한_프로젝트가_없으면_빈_리스트를_반환한다() {
        final List<MyProjectResponse> responses = memberQueryService.getMyProjects(member.getId());

        assertThat(responses).isEmpty();
    }

    @Test
    @DisplayName("[성공] 참여한 프로젝트 목록을 조회할 수 있다.")
    void 참여한_프로젝트_목록을_조회할_수_있다() {
        final Contest contest = contestRepository.save(ContestFixture.createContest());
        final ContestTrack track = contestTrackRepository.save(ContestTrackFixture.createTrack(contest));
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestIdAndTrackId(contest.getId(), track.getId()));
        saveTeamMember(team);

        final List<MyProjectResponse> responses = memberQueryService.getMyProjects(member.getId());

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).contestId()).isEqualTo(contest.getId());
        assertThat(responses.get(0).contestName()).isEqualTo(contest.getContestName());
        assertThat(responses.get(0).teamId()).isEqualTo(team.getId());
        assertThat(responses.get(0).teamName()).isEqualTo(team.getTeamName());
        assertThat(responses.get(0).projectName()).isEqualTo(team.getProjectName());
        assertThat(responses.get(0).trackName()).isEqualTo(track.getTrackName());
    }

    @Test
    @DisplayName("[성공] 수상 정보가 포함된 프로젝트를 조회할 수 있다.")
    void 수상_정보가_포함된_프로젝트를_조회할_수_있다() {
        final Contest contest = contestRepository.save(ContestFixture.createContest());
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestIdAndTrackId(contest.getId(), null));
        saveTeamMember(team);
        final ContestAward award = contestAwardRepository.save(ContestAward.builder().contest(contest).awardName("대상").awardColor("#FF0000").build());
        teamContestAwardRepository.save(TeamContestAward.builder().team(team).contestAwardId(award.getId()).build());

        final List<MyProjectResponse> responses = memberQueryService.getMyProjects(member.getId());

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).awards()).hasSize(1);
        assertThat(responses.get(0).awards().get(0).awardName()).isEqualTo("대상");
        assertThat(responses.get(0).awards().get(0).awardColor()).isEqualTo("#FF0000");
    }

    @Test
    @DisplayName("[성공] 여러 대회에 참여한 경우 모든 프로젝트를 조회할 수 있다.")
    void 여러_대회에_참여한_경우_모든_프로젝트를_조회할_수_있다() {
        final Contest contest1 = contestRepository.save(ContestFixture.createContest());
        final Contest contest2 = contestRepository.save(ContestFixture.createContestWithCategoryId(2L));
        final Team team1 = teamRepository.save(TeamFixture.createTeamWithContestIdAndTrackId(contest1.getId(), null));
        final Team team2 = teamRepository.save(TeamFixture.createTeamWithContestIdAndTrackId(contest2.getId(), null));
        saveTeamMember(team1);
        saveTeamMember(team2);

        final List<MyProjectResponse> responses = memberQueryService.getMyProjects(member.getId());

        assertThat(responses).hasSize(2);
    }

    @Test
    @DisplayName("[성공] 투표 기간인 대회에서 투표한 프로젝트를 조회할 수 있다.")
    void 투표_기간인_대회에서_투표한_프로젝트를_조회할_수_있다() {
        final Contest contest = contestRepository.save(ContestFixture.createContest());
        contest.updateVotePeriod(LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(1));
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestIdAndTrackId(contest.getId(), null));
        teamVoteRepository.save(TeamVoteFixture.createTeamVote(team, member.getId()));

        final List<MyVoteResponse> responses = memberQueryService.getMyVotes(member.getId());

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).contestId()).isEqualTo(contest.getId());
        assertThat(responses.get(0).contestName()).isEqualTo(contest.getContestName());
        assertThat(responses.get(0).teamId()).isEqualTo(team.getId());
        assertThat(responses.get(0).teamName()).isEqualTo(team.getTeamName());
        assertThat(responses.get(0).projectName()).isEqualTo(team.getProjectName());
    }

    @Test
    @DisplayName("[성공] 투표 기간이 아닌 대회의 투표는 조회되지 않는다.")
    void 투표_기간이_아닌_대회의_투표는_조회되지_않는다() {
        final Contest contest = contestRepository.save(ContestFixture.createContest());
        contest.updateVotePeriod(LocalDateTime.now().minusDays(7), LocalDateTime.now().minusDays(1));
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestIdAndTrackId(contest.getId(), null));
        teamVoteRepository.save(TeamVoteFixture.createTeamVote(team, member.getId()));

        final List<MyVoteResponse> responses = memberQueryService.getMyVotes(member.getId());

        assertThat(responses).isEmpty();
    }

    private void saveTeamMember(final Team team) {
        teamMemberRepository.save(TeamMember.builder()
                .memberId(member.getId())
                .team(team)
                .roles(Set.of(TeamMemberRoleType.ROLE_팀원))
                .build());
    }

    @Test
    @DisplayName("[성공] 로그인한 회원은 계정 정보를 조회할 수 있다.")
    void 로그인한_회원은_계정_정보를_조회할_수_있다() {
        final AccountInfoResponse response = memberQueryService.getAccountInfo(member.getId());

        assertThat(response.name()).isEqualTo(member.getName());
        assertThat(response.email()).isEqualTo(member.getEmail());
        assertThat(response.githubUrl()).isNull();
        assertThat(response.isProfilePublic()).isTrue();
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 계정 정보는 조회할 수 없다.")
    void 존재하지_않는_회원의_계정_정보는_조회할_수_없다() {
        assertThatThrownBy(() -> {
            memberQueryService.getAccountInfo(999L);
        }).isInstanceOf(MemberException.class).hasMessage(NOT_FOUND_MEMBER.errorMessage());
    }

    @Test
    @DisplayName("[성공] 나의 댓글 목록을 조회할 수 있다.")
    void 나의_댓글_목록을_조회할_수_있다() {
        teamCommentRepository.save(TeamCommentFixture.createTeamComment(team, member.getId()));
        teamCommentRepository.save(TeamCommentFixture.createTeamComment(team, member.getId()));

        final Page<MyCommentResponse> result = memberQueryService.getMyComments(member.getId(),
                "latest", null, null, 0, 10);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent().get(0).comment().memberName()).isEqualTo(member.getName());
    }

    @Test
    @DisplayName("[성공] 나의 댓글 목록을 날짜 필터로 조회할 수 있다.")
    void 나의_댓글_목록을_날짜_필터로_조회할_수_있다() {
        teamCommentRepository.save(TeamCommentFixture.createTeamComment(team, member.getId()));

        final Page<MyCommentResponse> result = memberQueryService.getMyComments(member.getId(),
                "latest", LocalDate.now().minusDays(1), LocalDate.now(), 0, 10);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("[성공] 나의 댓글 목록을 오래된 순으로 정렬할 수 있다.")
    void 나의_댓글_목록을_오래된_순으로_정렬할_수_있다() {
        teamCommentRepository.save(TeamCommentFixture.createTeamComment(team, member.getId()));
        teamCommentRepository.save(TeamCommentFixture.createTeamComment(team, member.getId()));

        final Page<MyCommentResponse> result = memberQueryService.getMyComments(member.getId(),
                "oldest", null, null, 0, 10);

        assertThat(result.getContent().get(0).comment().createdAt())
                .isBeforeOrEqualTo(result.getContent().get(1).comment().createdAt());
    }

    @Test
    @DisplayName("[실패] 날짜 범위가 불완전하면 예외가 발생한다.")
    void 날짜_범위가_불완전하면_예외가_발생한다() {
        assertThatThrownBy(() -> {
            memberQueryService.getMyComments(member.getId(), "latest", LocalDate.now(), null, 0, 10);
        }).isInstanceOf(MemberException.class).hasMessage(INVALID_DATE_RANGE.errorMessage());
    }

    @Test
    @DisplayName("[실패] startDate가 endDate보다 뒤에 있으면 예외가 발생한다.")
    void startDate가_endDate보다_뒤에_있으면_예외가_발생한다() {
        assertThatThrownBy(() -> {
            memberQueryService.getMyComments(member.getId(), "latest",
                    LocalDate.now(), LocalDate.now().minusDays(1), 0, 10);
        }).isInstanceOf(MemberException.class).hasMessage(INVALID_DATE_ORDER.errorMessage());
    }

    @Test
    @DisplayName("[성공] 최근 좋아요한 프로젝트 미리보기를 조회할 수 있다.")
    void 최근_좋아요한_프로젝트_미리보기를_조회할_수_있다() {
        teamLikeRepository.save(TeamLikeFixture.createTeamLike(team, member.getId()));

        final List<MyLikePreviewResponse> result = memberQueryService.getMyLikePreview(member.getId());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).teamId()).isEqualTo(team.getId());
    }

    @Test
    @DisplayName("[성공] 좋아요 미리보기는 최대 3개까지 반환된다.")
    void 좋아요_미리보기는_최대_3개까지_반환된다() {
        for (int i = 0; i < 5; i++) {
            final Team newTeam = teamRepository.save(TeamFixture.createTeamWithContestId(team.getContestId()));
            teamLikeRepository.save(TeamLikeFixture.createTeamLike(newTeam, member.getId()));
        }

        final List<MyLikePreviewResponse> result = memberQueryService.getMyLikePreview(member.getId());

        assertThat(result).hasSize(3);
    }

    @Test
    @DisplayName("[성공] 좋아요한 적 없는 회원은 빈 미리보기를 받는다.")
    void 좋아요한_적_없는_회원은_빈_미리보기를_받는다() {
        final List<MyLikePreviewResponse> result = memberQueryService.getMyLikePreview(member.getId());

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("[성공] 나의 좋아요 전체 목록을 조회할 수 있다.")
    void 나의_좋아요_전체_목록을_조회할_수_있다() {
        teamLikeRepository.save(TeamLikeFixture.createTeamLike(team, member.getId()));

        final Page<MyLikedProjectResponse> result = memberQueryService.getMyLikedProjects(member.getId(),
                "latest", null, null, null, null, 0, 12);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).teamName()).isEqualTo(team.getTeamName());
    }

    @Test
    @DisplayName("[성공] 나의 좋아요 목록을 대회 필터로 조회할 수 있다.")
    void 나의_좋아요_목록을_대회_필터로_조회할_수_있다() {
        teamLikeRepository.save(TeamLikeFixture.createTeamLike(team, member.getId()));

        final Page<MyLikedProjectResponse> result = memberQueryService.getMyLikedProjects(member.getId(),
                "latest", null, null, null, team.getContestId(), 0, 12);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("[성공] 이메일 앞부분이 일치하는 회원을 검색할 수 있다.")
    void 이메일_앞부분이_일치하는_회원을_검색할_수_있다() {
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("kim1@pusan.ac.kr", MemberRoleType.ROLE_학생));
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("kim2@pusan.ac.kr", MemberRoleType.ROLE_교수));
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("lee@pusan.ac.kr", MemberRoleType.ROLE_학생));

        final List<MemberSearchResponse> responses = memberQueryService.getMembersByKeyword("kim", null);

        assertThat(responses).hasSize(2);
        assertThat(responses).extracting(MemberSearchResponse::email)
                .containsExactly("kim1@pusan.ac.kr", "kim2@pusan.ac.kr");
    }

    @Test
    @DisplayName("[성공] 이메일 검색은 대소문자를 구분하지 않는다.")
    void 이메일_검색은_대소문자를_구분하지_않는다() {
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("kim@pusan.ac.kr", MemberRoleType.ROLE_학생));

        final List<MemberSearchResponse> responses = memberQueryService.getMembersByKeyword("KIM", null);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).email()).isEqualTo("kim@pusan.ac.kr");
    }

    @Test
    @DisplayName("[성공] 역할 필터를 지정하면 해당 역할의 회원만 검색된다.")
    void 역할_필터를_지정하면_해당_역할의_회원만_검색된다() {
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("kim1@pusan.ac.kr", MemberRoleType.ROLE_학생));
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("kim2@pusan.ac.kr", MemberRoleType.ROLE_교수));

        final List<MemberSearchResponse> responses = memberQueryService.getMembersByKeyword("kim", "ROLE_교수");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).email()).isEqualTo("kim2@pusan.ac.kr");
        assertThat(responses.get(0).roles()).containsExactly(MemberRoleType.ROLE_교수);
    }

    @Test
    @DisplayName("[성공] 검색 결과는 최대 20건으로 제한된다.")
    void 검색_결과는_최대_20건으로_제한된다() {
        for (int i = 0; i < 25; i++) {
            memberRepository.save(MemberFixture.createMemberWithEmailAndRole(
                    String.format("search%02d@pusan.ac.kr", i), MemberRoleType.ROLE_학생));
        }

        final List<MemberSearchResponse> responses = memberQueryService.getMembersByKeyword("search", null);

        assertThat(responses).hasSize(20);
    }

    @Test
    @DisplayName("[성공] 키워드가 비어있으면 빈 목록을 반환한다.")
    void 키워드가_비어있으면_빈_목록을_반환한다() {
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("kim@pusan.ac.kr", MemberRoleType.ROLE_학생));

        assertThat(memberQueryService.getMembersByKeyword(null, null)).isEmpty();
        assertThat(memberQueryService.getMembersByKeyword("   ", null)).isEmpty();
    }

    @Test
    @DisplayName("[실패] 유효하지 않은 역할 값으로 검색하면 예외가 발생한다.")
    void 유효하지_않은_역할_값으로_검색하면_예외가_발생한다() {
        assertThatThrownBy(() -> memberQueryService.getMembersByKeyword("kim", "ROLE_없음"))
                .isInstanceOf(MemberException.class)
                .hasMessage(INVALID_ROLE_TYPE.errorMessage());
    }

    @Test
    @DisplayName("[성공] keyword의 LIKE 와일드카드(_, %)는 리터럴로 취급된다.")
    void keyword의_LIKE_와일드카드는_리터럴로_취급된다() {
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("a_b@pusan.ac.kr", MemberRoleType.ROLE_학생));
        memberRepository.save(MemberFixture.createMemberWithEmailAndRole("axb@pusan.ac.kr", MemberRoleType.ROLE_학생));

        final List<MemberSearchResponse> responses = memberQueryService.getMembersByKeyword("a_b", null);

        assertThat(responses).extracting(MemberSearchResponse::email)
                .containsExactly("a_b@pusan.ac.kr");
    }

    @Test
    @DisplayName("[성공] 복수 역할 회원 검색 결과는 전체 역할을 id 순서로 반환한다.")
    void 복수_역할_회원_검색_결과는_전체_역할을_id_순서로_반환한다() {
        memberRepository.save(MemberFixture.createMemberWithEmailAndRoles(
                "kim@pusan.ac.kr", MemberRoleType.ROLE_교수, MemberRoleType.ROLE_학생));

        final List<MemberSearchResponse> responses = memberQueryService.getMembersByKeyword("kim", null);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).roles())
                .containsExactly(MemberRoleType.ROLE_학생, MemberRoleType.ROLE_교수);
    }

    private Member saveMember(final String email, final MemberRoleType role) {
        return memberRepository.save(MemberFixture.createMemberWithEmailAndRole(email, role));
    }

    private Member saveWithdrawnMember(final String email) {
        final Member withdrawn = saveMember(email, MemberRoleType.ROLE_학생);
        memberRepository.flush();
        memberRepository.delete(withdrawn);
        memberRepository.flush();
        return withdrawn;
    }

    private Member saveFakeMember(final String email) {
        final Member fake = MemberFixture.createMemberWithEmailAndRole(email, MemberRoleType.ROLE_학생);
        fake.markAsFakeMember();
        return memberRepository.save(fake);
    }

    @Test
    @DisplayName("[성공] 관리자 회원 목록은 탈퇴 회원을 포함하고 임시 계정을 제외하며 최신 가입순으로 반환된다.")
    void 관리자_회원_목록은_탈퇴_회원을_포함하고_임시_계정을_제외하며_최신_가입순으로_반환된다() {
        final Member active = saveMember("acctall1@pusan.ac.kr", MemberRoleType.ROLE_교수);
        final Member withdrawn = saveWithdrawnMember("acctall2@pusan.ac.kr");
        saveFakeMember("acctall3@pusan.ac.kr");

        final Page<AdminMemberResponse> result = memberQueryService.getAdminMembers("acctall", null, null, 0, 20);

        // 탈퇴(soft delete) 시 Hibernate가 member_roles 행을 삭제하므로 탈퇴 회원의 역할은 빈 목록이다.
        assertThat(result.getContent())
                .extracting(AdminMemberResponse::memberId, AdminMemberResponse::status, AdminMemberResponse::roles)
                .containsExactly(
                        tuple(withdrawn.getId(), MemberStatus.WITHDRAWN, List.of()),
                        tuple(active.getId(), MemberStatus.ACTIVE, List.of(MemberRoleType.ROLE_교수))
                );
        assertThat(result.getContent().get(1))
                .satisfies(response -> {
                    assertThat(response.name()).isEqualTo(active.getName());
                    assertThat(response.studentId()).isEqualTo(active.getStudentId());
                    assertThat(response.email()).isEqualTo(active.getEmail());
                    assertThat(response.createdAt()).isNotNull();
                });
    }

    @Test
    @DisplayName("[성공] 계정 상태 필터를 지정하면 해당 상태의 회원만 조회된다.")
    void 계정_상태_필터를_지정하면_해당_상태의_회원만_조회된다() {
        final Member active = saveMember("acctstatus1@pusan.ac.kr", MemberRoleType.ROLE_학생);
        final Member withdrawn = saveWithdrawnMember("acctstatus2@pusan.ac.kr");

        assertThat(memberQueryService.getAdminMembers("acctstatus", null, "ACTIVE", 0, 20).getContent())
                .extracting(AdminMemberResponse::memberId)
                .containsExactly(active.getId());
        assertThat(memberQueryService.getAdminMembers("acctstatus", null, "WITHDRAWN", 0, 20).getContent())
                .extracting(AdminMemberResponse::memberId)
                .containsExactly(withdrawn.getId());
    }

    @Test
    @DisplayName("[성공] 관리자 회원 목록에서 역할 필터를 지정하면 해당 역할의 회원만 조회된다.")
    void 관리자_회원_목록에서_역할_필터를_지정하면_해당_역할의_회원만_조회된다() {
        saveMember("acctrole1@pusan.ac.kr", MemberRoleType.ROLE_학생);
        final Member professor = saveMember("acctrole2@pusan.ac.kr", MemberRoleType.ROLE_교수);

        final Page<AdminMemberResponse> result = memberQueryService.getAdminMembers("acctrole", "ROLE_교수", null, 0, 20);

        assertThat(result.getContent())
                .extracting(AdminMemberResponse::memberId)
                .containsExactly(professor.getId());
    }

    @Test
    @DisplayName("[성공] 관리자 회원 목록은 회원의 역할을 모두 id 순서로 반환한다.")
    void 관리자_회원_목록은_회원의_역할을_모두_id_순서로_반환한다() {
        memberRepository.save(MemberFixture.createMemberWithEmailAndRoles(
                "acctroles@pusan.ac.kr", MemberRoleType.ROLE_교수, MemberRoleType.ROLE_관리자));

        final Page<AdminMemberResponse> result = memberQueryService.getAdminMembers("acctroles", null, null, 0, 20);

        assertThat(result.getContent()).singleElement()
                .extracting(AdminMemberResponse::roles)
                .isEqualTo(List.of(MemberRoleType.ROLE_관리자, MemberRoleType.ROLE_교수));
    }

    @Test
    @DisplayName("[성공] 키워드는 이름·학번·이메일 중 하나에 부분 일치하면 조회되며 대소문자를 구분하지 않는다.")
    void 키워드는_이름_학번_이메일_중_하나에_부분_일치하면_조회되며_대소문자를_구분하지_않는다() {
        final Member byName = memberRepository.save(
                MemberFixture.createMemberWithRole("계정관리목록홍길동", 71, MemberRoleType.ROLE_학생));
        final Member byEmail = saveMember("acctkeyword@pusan.ac.kr", MemberRoleType.ROLE_학생);

        assertThat(memberQueryService.getAdminMembers("목록홍길", null, null, 0, 20).getContent())
                .extracting(AdminMemberResponse::memberId)
                .containsExactly(byName.getId());
        assertThat(memberQueryService.getAdminMembers(byName.getStudentId(), null, null, 0, 20).getContent())
                .extracting(AdminMemberResponse::memberId)
                .containsExactly(byName.getId());
        assertThat(memberQueryService.getAdminMembers("CTKEYWORD@PUSAN", null, null, 0, 20).getContent())
                .extracting(AdminMemberResponse::memberId)
                .containsExactly(byEmail.getId());
    }

    @Test
    @DisplayName("[성공] 관리자 회원 목록 키워드의 LIKE 와일드카드(_, %)는 리터럴로 취급된다.")
    void 관리자_회원_목록_키워드의_LIKE_와일드카드는_리터럴로_취급된다() {
        saveMember("acctwild@pusan.ac.kr", MemberRoleType.ROLE_학생);
        final Member underscore = saveMember("acct_wild@pusan.ac.kr", MemberRoleType.ROLE_학생);

        assertThat(memberQueryService.getAdminMembers("acct%wild", null, null, 0, 20).getContent()).isEmpty();
        assertThat(memberQueryService.getAdminMembers("acct_wild", null, null, 0, 20).getContent())
                .extracting(AdminMemberResponse::memberId)
                .containsExactly(underscore.getId());
    }

    @Test
    @DisplayName("[성공] 관리자 회원 목록은 페이지 단위로 조회된다.")
    void 관리자_회원_목록은_페이지_단위로_조회된다() {
        final Member oldest = saveMember("acctpage1@pusan.ac.kr", MemberRoleType.ROLE_학생);
        saveMember("acctpage2@pusan.ac.kr", MemberRoleType.ROLE_학생);
        saveMember("acctpage3@pusan.ac.kr", MemberRoleType.ROLE_학생);

        final Page<AdminMemberResponse> firstPage = memberQueryService.getAdminMembers("acctpage", null, null, 0, 2);
        final Page<AdminMemberResponse> secondPage = memberQueryService.getAdminMembers("acctpage", null, null, 1, 2);

        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);
        assertThat(secondPage.getContent())
                .extracting(AdminMemberResponse::memberId)
                .containsExactly(oldest.getId());
    }

    @Test
    @DisplayName("[실패] 유효하지 않은 역할 또는 계정 상태로 관리자 회원 목록을 조회하면 예외가 발생한다.")
    void 유효하지_않은_역할_또는_계정_상태로_관리자_회원_목록을_조회하면_예외가_발생한다() {
        assertThatThrownBy(() -> memberQueryService.getAdminMembers(null, "ROLE_없음", null, 0, 20))
                .isInstanceOf(MemberException.class)
                .hasMessage(INVALID_ROLE_TYPE.errorMessage());
        assertThatThrownBy(() -> memberQueryService.getAdminMembers(null, null, "DELETED", 0, 20))
                .isInstanceOf(MemberException.class)
                .hasMessage(INVALID_MEMBER_STATUS.errorMessage());
    }

    @Test
    @DisplayName("[성공] 회원 요약은 임시 계정을 제외한 활동·탈퇴 회원 수를 반환한다.")
    void 회원_요약은_임시_계정을_제외한_활동_탈퇴_회원_수를_반환한다() {
        final AdminMemberSummaryResponse before = memberQueryService.getAdminMemberSummary();

        saveMember("acctsummary1@pusan.ac.kr", MemberRoleType.ROLE_학생);
        saveMember("acctsummary2@pusan.ac.kr", MemberRoleType.ROLE_교수);
        saveWithdrawnMember("acctsummary3@pusan.ac.kr");
        saveFakeMember("acctsummary4@pusan.ac.kr");

        final AdminMemberSummaryResponse after = memberQueryService.getAdminMemberSummary();

        assertThat(after.activeCount() - before.activeCount()).isEqualTo(2);
        assertThat(after.withdrawnCount() - before.withdrawnCount()).isEqualTo(1);
    }

    private void saveWithdrawalHistory(final Member member, final MemberWithdrawalReason reason, final String detail,
                                       final Long adminId) {
        memberWithdrawalHistoryRepository.save(MemberWithdrawalHistory.builder()
                .memberId(member.getId())
                .reason(reason)
                .detail(detail)
                .adminId(adminId)
                .build());
    }

    @Test
    @DisplayName("[성공] 관리자가 탈퇴시킨 회원의 탈퇴 내역을 조회하면 사유·메모·처리 시각·수행 관리자가 반환된다.")
    void 관리자가_탈퇴시킨_회원의_탈퇴_내역을_조회하면_사유_메모_처리_시각_수행_관리자가_반환된다() {
        final Member admin = saveMember("acctwdadmin@pusan.ac.kr", MemberRoleType.ROLE_관리자);
        final Member withdrawn = saveWithdrawnMember("acctwd1@pusan.ac.kr");
        saveWithdrawalHistory(withdrawn, MemberWithdrawalReason.DUPLICATE_ACCOUNT, "동일 학번 중복 가입", admin.getId());

        final MemberWithdrawalResponse response = memberQueryService.getWithdrawal(withdrawn.getId());

        assertThat(response.memberId()).isEqualTo(withdrawn.getId());
        assertThat(response.name()).isEqualTo(withdrawn.getName());
        assertThat(response.studentId()).isEqualTo(withdrawn.getStudentId());
        assertThat(response.email()).isEqualTo(withdrawn.getEmail());
        assertThat(response.reason()).isEqualTo(MemberWithdrawalReason.DUPLICATE_ACCOUNT);
        assertThat(response.detail()).isEqualTo("동일 학번 중복 가입");
        assertThat(response.withdrawnAt()).isNotNull();
        assertThat(response.processedBy())
                .isEqualTo(new MemberWithdrawalResponse.ProcessedAdmin(admin.getId(), admin.getName()));
    }

    @Test
    @DisplayName("[성공] 본인 탈퇴 회원의 탈퇴 내역은 수행 관리자 없이 반환된다.")
    void 본인_탈퇴_회원의_탈퇴_내역은_수행_관리자_없이_반환된다() {
        final Member withdrawn = saveWithdrawnMember("acctwd2@pusan.ac.kr");
        saveWithdrawalHistory(withdrawn, MemberWithdrawalReason.USER_REQUEST, null, null);

        final MemberWithdrawalResponse response = memberQueryService.getWithdrawal(withdrawn.getId());

        assertThat(response.reason()).isEqualTo(MemberWithdrawalReason.USER_REQUEST);
        assertThat(response.withdrawnAt()).isNotNull();
        assertThat(response.processedBy()).isNull();
    }

    @Test
    @DisplayName("[성공] 탈퇴 이력이 없는 탈퇴 회원은 회원 정보만 반환되고 사유·시각·수행 관리자는 null이다.")
    void 탈퇴_이력이_없는_탈퇴_회원은_회원_정보만_반환되고_사유_시각_수행_관리자는_null이다() {
        final Member withdrawn = saveWithdrawnMember("acctwd3@pusan.ac.kr");

        final MemberWithdrawalResponse response = memberQueryService.getWithdrawal(withdrawn.getId());

        assertThat(response.memberId()).isEqualTo(withdrawn.getId());
        assertThat(response.email()).isEqualTo(withdrawn.getEmail());
        assertThat(response.reason()).isNull();
        assertThat(response.detail()).isNull();
        assertThat(response.withdrawnAt()).isNull();
        assertThat(response.processedBy()).isNull();
    }

    @Test
    @DisplayName("[성공] 수행 관리자가 이후 탈퇴했어도 탈퇴 내역에 수행 관리자 이름이 반환된다.")
    void 수행_관리자가_이후_탈퇴했어도_탈퇴_내역에_수행_관리자_이름이_반환된다() {
        final Member admin = saveWithdrawnMember("acctwdadmin2@pusan.ac.kr");
        final Member withdrawn = saveWithdrawnMember("acctwd4@pusan.ac.kr");
        saveWithdrawalHistory(withdrawn, MemberWithdrawalReason.FRAUDULENT_USE, "부정 이용", admin.getId());

        final MemberWithdrawalResponse response = memberQueryService.getWithdrawal(withdrawn.getId());

        assertThat(response.processedBy())
                .isEqualTo(new MemberWithdrawalResponse.ProcessedAdmin(admin.getId(), admin.getName()));
    }

    @Test
    @DisplayName("[실패] 탈퇴하지 않은 회원의 탈퇴 내역을 조회하면 예외가 발생한다.")
    void 탈퇴하지_않은_회원의_탈퇴_내역을_조회하면_예외가_발생한다() {
        final Member active = saveMember("acctwd5@pusan.ac.kr", MemberRoleType.ROLE_학생);

        assertThatThrownBy(() -> memberQueryService.getWithdrawal(active.getId()))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_WITHDRAWN_MEMBER.errorMessage());
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 탈퇴 내역을 조회하면 예외가 발생한다.")
    void 존재하지_않는_회원의_탈퇴_내역을_조회하면_예외가_발생한다() {
        assertThatThrownBy(() -> memberQueryService.getWithdrawal(999999L))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_FOUND_MEMBER.errorMessage());
    }

    @Test
    @DisplayName("[성공] 교수로 변경하려는 학생은 진행 중 대회의 팀 소속만 역할 변경을 막는다.")
    void 교수로_변경하려는_학생은_진행_중_대회의_팀_소속만_역할_변경을_막는다() {
        final Member student = saveMember("blockstudent@pusan.ac.kr", MemberRoleType.ROLE_학생);
        final Contest currentContest = saveContest("진행 중 대회", true);
        final Contest pastContest = saveContest("지난 대회", false);
        final Team currentTeam = teamRepository.save(
                TeamFixture.createTeamWithContestIdAndTeamName(currentContest.getId(), "진행팀"));
        final Team pastTeam = teamRepository.save(
                TeamFixture.createTeamWithContestIdAndTeamName(pastContest.getId(), "지난팀"));
        saveTeamMember(student, currentTeam, TeamMemberRoleType.ROLE_팀장);
        saveTeamMember(student, pastTeam, TeamMemberRoleType.ROLE_팀원);

        final RoleChangeBlockersResponse response =
                memberQueryService.getRoleChangeBlockers(student.getId(), Set.of("ROLE_교수"));

        assertThat(response.teams())
                .extracting(RoleChangeBlockersResponse.TeamMembership::contestId,
                        RoleChangeBlockersResponse.TeamMembership::contestName,
                        RoleChangeBlockersResponse.TeamMembership::teamId,
                        RoleChangeBlockersResponse.TeamMembership::isLeader)
                .containsExactly(tuple(currentContest.getId(), "진행 중 대회", currentTeam.getId(), true));
        assertThat(response.staffAssignments()).isEmpty();
    }

    @Test
    @DisplayName("[성공] 학생으로 변경하려는 교수는 진행 중 대회의 담당 배정만 역할 변경을 막는다.")
    void 학생으로_변경하려는_교수는_진행_중_대회의_담당_배정만_역할_변경을_막는다() {
        final Member professor = saveMember("blockprofessor@pusan.ac.kr", MemberRoleType.ROLE_교수);
        final Contest currentContest = saveContest("진행 중 대회", true);
        final Contest pastContest = saveContest("지난 대회", false);
        final Team firstTeam = teamRepository.save(
                TeamFixture.createTeamWithContestIdAndTeamName(currentContest.getId(), "담당혀1"));
        final Team secondTeam = teamRepository.save(
                TeamFixture.createTeamWithContestIdAndTeamName(currentContest.getId(), "담당혀2"));
        final Team pastTeam = teamRepository.save(
                TeamFixture.createTeamWithContestIdAndTeamName(pastContest.getId(), "지난팀"));
        contestMemberRepository.save(ContestMemberFixture.createContestMember(
                currentContest, professor.getId(), List.of(firstTeam.getId(), secondTeam.getId())));
        contestMemberRepository.save(ContestMemberFixture.createContestMember(
                pastContest, professor.getId(), List.of(pastTeam.getId())));

        final RoleChangeBlockersResponse response =
                memberQueryService.getRoleChangeBlockers(professor.getId(), Set.of("ROLE_학생"));

        assertThat(response.teams()).isEmpty();
        assertThat(response.staffAssignments()).hasSize(1);
        final RoleChangeBlockersResponse.StaffAssignment assignment = response.staffAssignments().get(0);
        assertThat(assignment.contestId()).isEqualTo(currentContest.getId());
        assertThat(assignment.contestName()).isEqualTo("진행 중 대회");
        assertThat(assignment.teams())
                .extracting(RoleChangeBlockersResponse.AssignedTeam::teamId,
                        RoleChangeBlockersResponse.AssignedTeam::teamName)
                .containsExactlyInAnyOrder(
                        tuple(firstTeam.getId(), "담당혀1"),
                        tuple(secondTeam.getId(), "담당혀2"));
    }

    @Test
    @DisplayName("[성공] 학생과 마지막 직원 역할을 모두 제거하면 팀 소속과 담당 배정을 함께 반환한다.")
    void 학생과_마지막_직원_역할을_모두_제거하면_팀_소속과_담당_배정을_함께_반환한다() {
        final Member studentStaff = memberRepository.save(MemberFixture.createMemberWithEmailAndRoles(
                "blockboth@pusan.ac.kr", MemberRoleType.ROLE_학생, MemberRoleType.ROLE_교수));
        final Contest currentContest = saveContest("진행 중 대회", true);
        final Team team = teamRepository.save(
                TeamFixture.createTeamWithContestIdAndTeamName(currentContest.getId(), "겸임팀"));
        saveTeamMember(studentStaff, team, TeamMemberRoleType.ROLE_팀원);
        contestMemberRepository.save(ContestMemberFixture.createContestMember(
                currentContest, studentStaff.getId(), List.of(team.getId())));

        final RoleChangeBlockersResponse response =
                memberQueryService.getRoleChangeBlockers(studentStaff.getId(), Set.of("ROLE_직원"));

        assertThat(response.teams()).hasSize(1);
        assertThat(response.staffAssignments()).hasSize(1);
    }

    @Test
    @DisplayName("[성공] 교수가 외부멘토로 변경할 때는 담당 배정이 역할 변경을 막지 않는다.")
    void 교수가_외부멘토로_변경할_때는_담당_배정이_역할_변경을_막지_않는다() {
        final Member professor = saveMember("blockmentor@pusan.ac.kr", MemberRoleType.ROLE_교수);
        final Contest currentContest = saveContest("진행 중 대회", true);
        final Team assignedTeam = teamRepository.save(
                TeamFixture.createTeamWithContestIdAndTeamName(currentContest.getId(), "담당팀"));
        contestMemberRepository.save(ContestMemberFixture.createContestMember(
                currentContest, professor.getId(), List.of(assignedTeam.getId())));

        final RoleChangeBlockersResponse response =
                memberQueryService.getRoleChangeBlockers(professor.getId(), Set.of("ROLE_외부멘토"));

        assertThat(response.teams()).isEmpty();
        assertThat(response.staffAssignments()).isEmpty();
    }

    @Test
    @DisplayName("[실패] 관리자 권한을 기본 역할 집합에 포함하면 예외가 발생한다.")
    void 관리자_권한을_기본_역할_집합에_포함하면_예외가_발생한다() {
        assertThatThrownBy(() -> memberQueryService.getRoleChangeBlockers(
                member.getId(), Set.of("ROLE_학생", "ROLE_관리자")))
                .isInstanceOf(MemberException.class)
                .hasMessage(ADMIN_ROLE_NOT_BASE_ROLE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 변경 후 기본 역할 집합이 비어 있으면 예외가 발생한다.")
    void 변경_후_기본_역할_집합이_비어_있으면_예외가_발생한다() {
        assertThatThrownBy(() -> memberQueryService.getRoleChangeBlockers(member.getId(), Set.of()))
                .isInstanceOf(MemberException.class)
                .hasMessage(BASE_ROLES_REQUIRED.errorMessage());
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 역할 값으로 조회하면 예외가 발생한다.")
    void 존재하지_않는_역할_값으로_조회하면_예외가_발생한다() {
        assertThatThrownBy(() -> memberQueryService.getRoleChangeBlockers(
                member.getId(), Set.of("ROLE_없는역할")))
                .isInstanceOf(MemberException.class)
                .hasMessage(INVALID_ROLE_TYPE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 역할 변경 차단 배정을 조회하면 예외가 발생한다.")
    void 존재하지_않는_회원의_역할_변경_차단_배정을_조회하면_예외가_발생한다() {
        assertThatThrownBy(() -> memberQueryService.getRoleChangeBlockers(
                999999L, Set.of("ROLE_교수")))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_FOUND_MEMBER.errorMessage());
    }

    @Test
    @DisplayName("[성공] 최근 관리 이력은 최신순으로 최대 4건 조회된다.")
    void 최근_관리_이력은_최신순으로_최대_4건_조회된다() {
        final LocalDateTime base = LocalDateTime.of(2026, 11, 1, 10, 0);
        final List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            ids.add(saveAdminActivityAt(base.plusMinutes(i), null));
        }

        final List<AdminRecentActivityResponse> responses = memberQueryService.getRecentAdminActivities();

        assertThat(responses).extracting(AdminRecentActivityResponse::id)
                .containsExactly(ids.get(4), ids.get(3), ids.get(2), ids.get(1));
    }

    @Test
    @DisplayName("[성공] 처리 시각이 같은 최근 관리 이력은 나중에 저장된 순으로 조회된다.")
    void 처리_시각이_같은_최근_관리_이력은_나중에_저장된_순으로_조회된다() {
        final LocalDateTime sameTime = LocalDateTime.of(2026, 11, 1, 10, 0);
        final Long firstId = saveAdminActivityAt(sameTime, null);
        final Long secondId = saveAdminActivityAt(sameTime, null);

        final List<AdminRecentActivityResponse> responses = memberQueryService.getRecentAdminActivities();

        assertThat(responses).extracting(AdminRecentActivityResponse::id)
                .containsExactly(secondId, firstId);
    }

    @Test
    @DisplayName("[성공] 대회 이력은 대회명을 함께 반환하고, 삭제된 대회나 전역 작업은 대회명이 null이다.")
    void 대회_이력은_대회명을_함께_반환하고_삭제된_대회나_전역_작업은_대회명이_null이다() {
        final Contest activeContest = saveContest("진행 중 대회", true);
        final Contest deletedContest = saveContest("삭제된 대회", false);
        contestRepository.delete(deletedContest);
        final LocalDateTime base = LocalDateTime.of(2026, 11, 1, 10, 0);
        final Long globalId = saveAdminActivityAt(base, null);
        final Long deletedContestId = saveAdminActivityAt(base.plusMinutes(1), deletedContest.getId());
        final Long activeContestId = saveAdminActivityAt(base.plusMinutes(2), activeContest.getId());

        final List<AdminRecentActivityResponse> responses = memberQueryService.getRecentAdminActivities();

        assertThat(responses)
                .extracting(AdminRecentActivityResponse::id, AdminRecentActivityResponse::contestId,
                        AdminRecentActivityResponse::contestName)
                .containsExactly(
                        tuple(activeContestId, activeContest.getId(), "진행 중 대회"),
                        tuple(deletedContestId, deletedContest.getId(), null),
                        tuple(globalId, null, null));
    }

    @Test
    @DisplayName("[성공] 관리 이력이 없으면 빈 목록을 반환한다.")
    void 관리_이력이_없으면_빈_목록을_반환한다() {
        assertThat(memberQueryService.getRecentAdminActivities()).isEmpty();
    }

    // 대회 이벤트가 아직 없어 빌더로 contest_id를 지정할 수 없으므로, 처리 시각과 함께 직접 갱신한다.
    private Long saveAdminActivityAt(final LocalDateTime createdAt, final Long contestId) {
        final AdminActivityHistory history = adminActivityHistoryRepository.save(
                AdminActivityHistory.builder()
                        .type(AdminActivityType.ADMIN_PERMISSION_GRANTED)
                        .actor(member)
                        .target(member)
                        .summary("%s님에게 관리자 권한이 부여됨".formatted(member.getName()))
                        .build());
        entityManager.flush();

        entityManager.createNativeQuery(
                        "UPDATE admin_activity_history SET created_at = :createdAt, contest_id = :contestId WHERE id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("contestId", contestId)
                .setParameter("id", history.getId())
                .executeUpdate();
        entityManager.clear();
        return history.getId();
    }

    private Contest saveContest(final String contestName, final boolean isCurrent) {
        final Contest contest = ContestFixture.createContestWithCategoryIdAndName(1L, contestName);
        contest.updateIsCurrent(isCurrent);
        return contestRepository.save(contest);
    }

    private void saveTeamMember(final Member teamMember, final Team team, final TeamMemberRoleType role) {
        teamMemberRepository.save(TeamMember.builder()
                .memberId(teamMember.getId())
                .team(team)
                .roles(Set.of(role))
                .build());
    }
}
