package com.opus.opus.member.application;

import static com.opus.opus.member.MemberFixture.createMemberWithUniqueNum;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_관리자;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_교수;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_외부멘토;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_직원;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_학생;
import static com.opus.opus.modules.file.domain.FileImageType.PROFILE;
import static com.opus.opus.modules.file.domain.ReferenceDomainType.MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ADMIN_PERMISSION_UNCHANGED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ADMIN_ROLE_NOT_BASE_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ALREADY_WITHDRAWN_MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.BASE_ROLE_REQUIRED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.BASE_ROLES_REQUIRED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_MATCH_EMAIL_AUTH_CODE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_CHANGE_OWN_ADMIN_PERMISSION;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_CHANGE_OWN_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_WITHDRAW_SELF;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_EMAIL_OR_PASSWORD;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_ADMIN;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_FOUND_MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_FOUND_STAFF_INFO;
import static com.opus.opus.modules.member.exception.MemberExceptionType.EMAIL_AUTH_LIMIT_EXCEEDED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.FAKE_MEMBER_ADMIN_PERMISSION_NOT_MANAGEABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.FAKE_MEMBER_NOT_MANAGEABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ROLE_CHANGE_BLOCKED_BY_ASSIGNMENT;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ROLE_CHANGE_CONFLICT;
import static com.opus.opus.modules.member.exception.MemberExceptionType.SAME_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.WITHDRAWN_MEMBER_ADMIN_PERMISSION_NOT_MODIFIABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.WITHDRAWN_MEMBER_NOT_MODIFIABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.GENERAL_MEMBER_CANNOT_USE_SOCIAL_LOGIN;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_UPDATE_STUDENT_ID;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_PUSAN_UNIVERSITY_EMAIL;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_VERIFIED_EMAIL_AUTH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.opus.opus.contest.ContestFixture;
import com.opus.opus.contest.ContestMemberFixture;
import com.opus.opus.global.security.oauth2.GoogleOAuth2UserService;
import com.opus.opus.helper.IntegrationTest;
import com.opus.opus.member.MemberFixture;
import com.opus.opus.member.StaffInfoFixture;
import com.opus.opus.file.FileFixture;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.dao.ContestMemberRepository;
import com.opus.opus.modules.contest.domain.dao.ContestRepository;
import com.opus.opus.modules.file.domain.FileImage;
import com.opus.opus.modules.file.domain.dao.FileImageRepository;
import com.opus.opus.modules.member.application.MemberCommandService;
import com.opus.opus.modules.member.application.dto.request.AdminPermissionChangeRequest;
import com.opus.opus.modules.member.application.dto.request.EmailAuthConfirmRequest;
import com.opus.opus.modules.member.application.dto.request.EmailAuthRequest;
import com.opus.opus.modules.member.application.dto.request.ForceDeleteMemberRequest;
import com.opus.opus.modules.member.application.dto.request.MemberRolesChangeRequest;
import com.opus.opus.modules.member.application.dto.request.GithubUrlUpdateRequest;
import com.opus.opus.modules.member.application.dto.request.PasswordUpdateMyPageRequest;
import com.opus.opus.modules.member.application.dto.request.SignInRequest;
import com.opus.opus.modules.member.application.dto.request.SignUpRequest;
import com.opus.opus.modules.member.application.dto.request.ProfileVisibilityUpdateRequest;
import com.opus.opus.modules.member.application.dto.request.StudentIdUpdateRequest;
import com.opus.opus.modules.member.application.dto.response.SignInResponse;
import com.opus.opus.modules.member.domain.AdminActivityTargetType;
import com.opus.opus.modules.member.domain.AdminActivityType;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.MemberRoleType;
import com.opus.opus.modules.member.domain.MemberWithdrawalReason;
import com.opus.opus.modules.member.domain.dao.AdminActivityHistoryRepository;
import com.opus.opus.modules.member.domain.dao.MemberRepository;
import com.opus.opus.modules.member.domain.dao.MemberWithdrawalHistoryRepository;
import com.opus.opus.modules.member.domain.dao.StaffInfoRepository;
import com.opus.opus.modules.member.exception.MemberException;
import com.opus.opus.modules.team.domain.Team;
import com.opus.opus.modules.team.domain.TeamMember;
import com.opus.opus.modules.team.domain.TeamMemberRoleType;
import com.opus.opus.modules.team.domain.dao.TeamMemberRepository;
import com.opus.opus.modules.team.domain.dao.TeamRepository;
import com.opus.opus.team.TeamFixture;
import java.util.List;
import java.util.Set;
import org.springframework.mock.web.MockMultipartFile;
import jakarta.persistence.EntityManager;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

public class MemberCommandServiceTest extends IntegrationTest {

    @Autowired
    private MemberCommandService memberCommandService;
    @Autowired
    private GoogleOAuth2UserService googleOAuth2UserService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private StaffInfoRepository staffInfoRepository;

    @Autowired
    private FileImageRepository fileImageRepository;

    @Autowired
    private MemberWithdrawalHistoryRepository memberWithdrawalHistoryRepository;

    @Autowired
    private AdminActivityHistoryRepository adminActivityHistoryRepository;

    @Autowired
    private ContestRepository contestRepository;

    @Autowired
    private ContestMemberRepository contestMemberRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @Autowired
    private EntityManager entityManager;

    private Member teamLeader;
    private EmailAuthRequest emailAuthRequest;

    @BeforeEach
    void setUp() {
        teamLeader = memberRepository.save(MemberFixture.createMember());
        emailAuthRequest = new EmailAuthRequest("qwer1234@pusan.ac.kr");

        authRedisUtil.delete("email:auth:count:" + emailAuthRequest.email());
        authRedisUtil.delete("signup:email:auth:" + emailAuthRequest.email());
        authRedisUtil.delete("signup:email:verified:" + emailAuthRequest.email());
        authRedisUtil.delete("signin:email:auth:" + emailAuthRequest.email());
        authRedisUtil.delete("signin:email:verified:" + emailAuthRequest.email());
    }

    private void verifySignUpEmail() {
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        final EmailAuthConfirmRequest emailAuthConfirmRequest = new EmailAuthConfirmRequest(emailAuthRequest.email(),
                authRedisUtil.get("signup:email:auth:" + emailAuthRequest.email()));
        memberCommandService.confirmSignUpEmailAuth(emailAuthConfirmRequest);
    }

    private Member saveAdmin() {
        return memberRepository.save(MemberFixture.createMemberWithRole("관리자", 1, ROLE_관리자));
    }

    @Test
    @DisplayName("[성공] 회원가입 시 이메일 인증 코드가 정상 발급된다.")
    void 회원가입_시_이메일_인증_코드가_정상_발급된다() {
        memberCommandService.signUpEmailAuth(emailAuthRequest);

        assertTrue(authRedisUtil.exists("signup:email:auth:" + emailAuthRequest.email()));
    }

    @Test
    @DisplayName("[실패] 회원가입 이메일 인증 코드 요청 시 부산대 이메일이 아니면 요청 불가하다.")
    void 회원가입_이메일_인증_코드_요청_시_부산대_이메일이_아니면_요청_불가하다() {
        final EmailAuthRequest notPusanEmailRequest = new EmailAuthRequest("qwer123@gmail.com");

        assertThatThrownBy(() -> {
            memberCommandService.signUpEmailAuth(notPusanEmailRequest);
        }).isInstanceOf(MemberException.class).hasMessage(NOT_PUSAN_UNIVERSITY_EMAIL.errorMessage());
    }

    @Test
    @DisplayName("[실패] 회원가입 이메일 인증 코드 발송을 5회 이상 요청하면 24시간 동안 인증 불가하다.")
    void 회원가입_이메일_인증_코드_발송을_5회_이상_요청하면_24시간_동안_인증_불가하다() {
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        memberCommandService.signUpEmailAuth(emailAuthRequest);

        assertThatThrownBy(() -> {
            memberCommandService.signUpEmailAuth(emailAuthRequest);
        }).isInstanceOf(MemberException.class).hasMessage(EMAIL_AUTH_LIMIT_EXCEEDED.errorMessage());
    }

    @Test
    @DisplayName("[실패] 회원가입과 비밀번호 변경 이메일 인증 코드 발송 제한 count는 합계 계산된다.")
    void 회원가입과_비밀번호_변경_이메일_인증_코드_발송_제한_count는_합계_계산된다() {
        final String newMemberEmail = "example100@pusan.ac.kr";
        authRedisUtil.delete("email:auth:count:" + newMemberEmail);

        memberCommandService.signUpEmailAuth(new EmailAuthRequest(newMemberEmail));
        memberCommandService.signUpEmailAuth(new EmailAuthRequest(newMemberEmail));
        memberCommandService.signUpEmailAuth(new EmailAuthRequest(newMemberEmail));

        memberRepository.save(createMemberWithUniqueNum(100));

        memberCommandService.signInEmailAuth(new EmailAuthRequest(newMemberEmail));
        memberCommandService.signInEmailAuth(new EmailAuthRequest(newMemberEmail));

        assertThatThrownBy(() -> {
            memberCommandService.signInEmailAuth(new EmailAuthRequest(newMemberEmail));
        }).isInstanceOf(MemberException.class).hasMessage(EMAIL_AUTH_LIMIT_EXCEEDED.errorMessage());
    }

    @Test
    @DisplayName("[성공] 회원가입 이메일 인증이 완료되면 인증 코드는 삭제된다.")
    void 회원가입_이메일_인증이_완료되면_인증_코드는_삭제된다() {
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        final EmailAuthConfirmRequest emailAuthConfirmRequest = new EmailAuthConfirmRequest(emailAuthRequest.email(),
                authRedisUtil.get("signup:email:auth:" + emailAuthRequest.email()));

        memberCommandService.confirmSignUpEmailAuth(emailAuthConfirmRequest);

        assertThat(authRedisUtil.get("signup:email:auth:" + emailAuthRequest.email())).isNull();
    }

    @Test
    @DisplayName("[성공] 회원가입 이메일 인증이 완료되면 인증 완료 코드가 발급된다")
    void 회원가입_이메일_인증이_완료되면_인증_완료_코드가_발급된다() {
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        final EmailAuthConfirmRequest emailAuthConfirmRequest = new EmailAuthConfirmRequest(emailAuthRequest.email(),
                authRedisUtil.get("signup:email:auth:" + emailAuthRequest.email()));

        memberCommandService.confirmSignUpEmailAuth(emailAuthConfirmRequest);

        assertTrue(authRedisUtil.exists("signup:email:verified:" + emailAuthRequest.email()));
    }

    @Test
    @DisplayName("[실패] 인증 코드가 일치하지 않으면 인증 불가하다.")
    void 인증_코드가_일치하지_않으면_인증_불가하다() {
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        final EmailAuthConfirmRequest misMatchCodeRequest = new EmailAuthConfirmRequest(emailAuthRequest.email(),
                "misMatchCode");

        assertThatThrownBy(() -> {
            memberCommandService.confirmSignUpEmailAuth(misMatchCodeRequest);
        }).isInstanceOf(MemberException.class).hasMessage(CANNOT_MATCH_EMAIL_AUTH_CODE.errorMessage());
    }

    @Test
    @DisplayName("[성공] 인증 코드 TTL은 10분이다.")
    @Disabled
        // 테스트에 따라 9와 10이 랜덤. 필요 시 Disable 해제하고 테스트
    void 인증_코드_TTL은_10분이다() {
        memberCommandService.signUpEmailAuth(emailAuthRequest);

        // 인증 시간은 테스트 시작부터 줄어들기 때문에(내림 처리됨) 9분으로 설정 (실제는 10분)
        assertThat(authRedisUtil.ttl("signup:email:auth:" + emailAuthRequest.email(), TimeUnit.MINUTES)).isEqualTo(9);
    }

    @Test
    @DisplayName("[성공] 인증 완료 코드 TTL은 10분이다.")
    @Disabled
        // 테스트에 따라 9와 10이 랜덤. 필요 시 Disable 해제하고 테스트
    void 인증_완료_코드_TTL은_10분이다() {
        memberCommandService.signUpEmailAuth(emailAuthRequest);
        final EmailAuthConfirmRequest emailAuthConfirmRequest = new EmailAuthConfirmRequest(emailAuthRequest.email(),
                authRedisUtil.get("signup:email:auth:" + emailAuthRequest.email()));

        memberCommandService.confirmSignUpEmailAuth(emailAuthConfirmRequest);

        // 인증 시간은 테스트 시작부터 줄어들기 때문에(내림 처리됨) 9분으로 설정 (실제는 10분)
        assertThat(authRedisUtil.ttl("signup:email:verified:" + emailAuthRequest.email(), TimeUnit.MINUTES)).isEqualTo(
                9);
    }

    @Test
    @DisplayName("[성공] 학생 회원가입 시 인증 완료 코드가 있다면 학생 권한으로 가입된다.")
    void 학생_회원가입_시_인증_완료_코드가_있다면_학생_권한으로_가입된다() {
        verifySignUpEmail();
        final SignUpRequest request = new SignUpRequest("이름", "202512345", emailAuthRequest.email(), "qwer123!",
                "STUDENT");

        memberCommandService.signUp(request);

        final Member member = memberRepository.findByStudentId("202512345").orElseThrow();
        assertThat(member.getName()).isEqualTo("이름");
        assertThat(member.getRoles()).containsExactly(ROLE_학생);
    }

    @Test
    @DisplayName("[실패] 인증 완료 코드가 없다면 회원가입은 불가하다.")
    void 인증_완료_코드가_없다면_회원가입은_불가하다() {
        final SignUpRequest notExistAuthCodeRequest = new SignUpRequest("이름", "202512345", "qwer1234@pusan.ac.kr",
                "qwer123!", "STUDENT");

        assertThatThrownBy(() -> {
            memberCommandService.signUp(notExistAuthCodeRequest);
        }).isInstanceOf(MemberException.class).hasMessage(NOT_VERIFIED_EMAIL_AUTH.errorMessage());
    }

    @Test
    @DisplayName("[성공] 관리자가 권한을 등록한 회원은 가입 시 이메일과 비밀번호가 업데이트 된다. ")
    void 관리자가_권한을_등록한_회원은_가입_시_이메일과_비밀번호가_업데이트_된다() {
        verifySignUpEmail();
        final SignUpRequest teamLeaderRequest = new SignUpRequest(teamLeader.getName(), teamLeader.getStudentId(),
                emailAuthRequest.email(), "qwer123!", "STUDENT");

        memberCommandService.signUp(teamLeaderRequest);

        final Member member = memberRepository.findByStudentId(teamLeader.getStudentId()).orElseThrow();
        assertThat(memberRepository.count()).isEqualTo(1);
        assertThat(passwordEncoder.matches(teamLeaderRequest.password(), member.getPassword())).isTrue();
    }

    @Test
    @DisplayName("[성공] 회원가입이 완료되면 인증 완료 코드는 삭제된다.")
    void 회원가입이_완료되면_인증_완료_코드는_삭제된다() {
        verifySignUpEmail();
        final SignUpRequest teamLeaderRequest = new SignUpRequest(teamLeader.getName(), teamLeader.getStudentId(),
                emailAuthRequest.email(), "qwer123!", "STUDENT");

        memberCommandService.signUp(teamLeaderRequest);

        assertThat(authRedisUtil.get("signup:email:verified:" + emailAuthRequest.email())).isNull();
    }

    @Test
    @DisplayName("[성공] 교직원 회원가입 시 일치하는 교직원 정보의 권한으로 가입된다.")
    void 교직원_회원가입_시_일치하는_교직원_정보의_권한으로_가입된다() {
        staffInfoRepository.save(
                StaffInfoFixture.createStaffInfo("교수님", emailAuthRequest.email(), MemberRoleType.ROLE_교수));
        verifySignUpEmail();
        final SignUpRequest request = new SignUpRequest("교수님", "S202512345", emailAuthRequest.email(), "qwer123!",
                "STAFF");

        memberCommandService.signUp(request);

        final Member member = memberRepository.findByEmail(emailAuthRequest.email()).orElseThrow();
        assertThat(member.getName()).isEqualTo("교수님");
        assertThat(member.getRoles()).containsExactly(MemberRoleType.ROLE_교수);
    }

    @Test
    @DisplayName("[실패] 교직원 회원가입 시 일치하는 교직원 정보가 없으면 가입이 불가하다.")
    void 교직원_회원가입_시_일치하는_교직원_정보가_없으면_가입이_불가하다() {
        staffInfoRepository.save(
                StaffInfoFixture.createStaffInfo("다른교수", emailAuthRequest.email(), MemberRoleType.ROLE_교수));
        verifySignUpEmail();
        final SignUpRequest request = new SignUpRequest("없는교직원", "S202512345", emailAuthRequest.email(), "qwer123!",
                "STAFF");

        assertThatThrownBy(() -> memberCommandService.signUp(request))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_FOUND_STAFF_INFO.errorMessage());
    }

    @Test
    @DisplayName("[성공] 가입된 회원은 로그인 할 수 있다.")
    void 가입된_회원은_로그인_할_수_있다() {
        final SignInRequest request = new SignInRequest(teamLeader.getEmail(), "123456789");

        final SignInResponse response = memberCommandService.signIn(request);

        assertThat(response.memberId()).isEqualTo(teamLeader.getId());
        assertThat(response.token()).isNotEmpty();
    }

    @Test
    @DisplayName("[실패] 가입되지 않은 이메일이면 로그인할 수 없다.")
    void 가입되지_않은_이메일이면_로그인할_수_없다() {
        final SignInRequest request = new SignInRequest("notfound@pusan.ac.kr", "123456789");

        assertThatThrownBy(() -> memberCommandService.signIn(request))
                .isInstanceOf(MemberException.class)
                .hasMessage(INVALID_EMAIL_OR_PASSWORD.errorMessage());
    }

    @Test
    @DisplayName("[실패] 비밀번호가 일치하지 않으면 로그인할 수 없다.")
    void 비밀번호가_일치하지_않으면_로그인할_수_없다() {
        final SignInRequest request = new SignInRequest(teamLeader.getEmail(), "wrongPassword!");

        assertThatThrownBy(() -> memberCommandService.signIn(request))
                .isInstanceOf(MemberException.class)
                .hasMessage(INVALID_EMAIL_OR_PASSWORD.errorMessage());
    }

    @Test
    @DisplayName("[실패] 탈퇴한 회원은 로그인할 수 없다.")
    void 탈퇴한_회원은_로그인할_수_없다() {
        memberRepository.delete(teamLeader);
        memberRepository.flush();
        final SignInRequest request = new SignInRequest(teamLeader.getEmail(), "123456789");

        assertThatThrownBy(() -> memberCommandService.signIn(request))
                .isInstanceOf(MemberException.class)
                .hasMessage(INVALID_EMAIL_OR_PASSWORD.errorMessage());
    }

    @Test
    @DisplayName("[실패] 일반 회원이 소셜 로그인 시도 시 예외가 발생한다.")
    void 일반_회원이_소셜_로그인_시도_시_예외가_발생한다() {
        GoogleOAuth2UserService target = AopTestUtils.getTargetObject(googleOAuth2UserService);

        assertThatThrownBy(() ->
                ReflectionTestUtils.invokeMethod(target, "validateSocialMember", teamLeader, "some-social-id")
        ).isInstanceOf(OAuth2AuthenticationException.class)
                .satisfies(e -> {
                    OAuth2AuthenticationException ex = (OAuth2AuthenticationException) e;
                    assertThat(ex.getError().getErrorCode()).isEqualTo(GENERAL_MEMBER_CANNOT_USE_SOCIAL_LOGIN.name());
                });
    }

    @Test
    @DisplayName("[성공] 신규 소셜 회원은 자동 가입된다.")
    void 신규_소셜_회원은_자동_가입된다() {
        ReflectionTestUtils.invokeMethod(googleOAuth2UserService, "registerNewSocialMember", "김태윤", "pykido@gmail.com",
                "google-sub-999");

        final Member savedMember = memberRepository.findByEmail("pykido@gmail.com").orElseThrow();
        assertThat(savedMember.isSocialMember()).isTrue();
        assertThat(savedMember.getName()).isEqualTo("김태윤");
    }

    @Test
    @DisplayName("[성공] 학번 수정이 정상적으로 이루어진다.")
    void 학번_수정이_정상적으로_이루어진다() {
        final Member socialMember = memberRepository.save(
                MemberFixture.createSocialMember("cscs@pusan.ac.kr", "google-123456789"));
        final StudentIdUpdateRequest request = new StudentIdUpdateRequest("202512345");
        assertThat(socialMember.getStudentId()).isNull();

        memberCommandService.updateStudentId(socialMember.getId(), request);

        final Member updated = memberRepository.findById(socialMember.getId()).orElseThrow();
        assertThat(updated.getStudentId()).isEqualTo("202512345");
    }

    @Test
    @DisplayName("[실패] 소셜 회원이 아니면 학번 수정이 불가하다.")
    void 소셜_회원이_아니면_학번_수정이_불가하다() {
        final StudentIdUpdateRequest request = new StudentIdUpdateRequest("202512345");

        assertThatThrownBy(() ->
                memberCommandService.updateStudentId(teamLeader.getId(), request)
        ).isInstanceOf(MemberException.class)
                .hasMessage(CANNOT_UPDATE_STUDENT_ID.errorMessage());
    }

    @Test
    @DisplayName("[실패] 부산대 메일이 아닌 소셜 회원은 학번 수정이 불가하다.")
    void 부산대_메일이_아닌_소셜_회원은_학번_수정이_불가하다() {
        final Member socialMember = memberRepository.save(
                MemberFixture.createSocialMember("cscs@gmail.com", "google-999"));
        final StudentIdUpdateRequest request = new StudentIdUpdateRequest("202512345");

        assertThatThrownBy(() ->
                memberCommandService.updateStudentId(socialMember.getId(), request)
        ).isInstanceOf(MemberException.class)
                .hasMessage(CANNOT_UPDATE_STUDENT_ID.errorMessage());
    }

    @Test
    @DisplayName("[실패] 이미 학번이 있는 소셜 회원은 학번 수정이 불가하다.")
    void 이미_학번이_있는_소셜_회원은_학번_수정이_불가하다() {
        final Member socialMember = memberRepository.save(
                MemberFixture.createSocialMember("already@pusan.ac.kr", "google-999"));
        socialMember.updateStudentId("202011111");
        memberRepository.save(socialMember);
        final StudentIdUpdateRequest request = new StudentIdUpdateRequest("202512345");

        assertThatThrownBy(() ->
                memberCommandService.updateStudentId(socialMember.getId(), request)
        ).isInstanceOf(MemberException.class)
                .hasMessage(CANNOT_UPDATE_STUDENT_ID.errorMessage());
    }

    @Test
    @DisplayName("[실패] 중복된 학번으로는 수정이 불가하다.")
    void 중복된_학번으로는_수정이_불가하다() {
        final Member socialMember = memberRepository.save(
                MemberFixture.createSocialMember("cscs@pusan.ac.kr", "google-123456789"));
        final StudentIdUpdateRequest request = new StudentIdUpdateRequest(teamLeader.getStudentId());

        assertThatThrownBy(() ->
                memberCommandService.updateStudentId(socialMember.getId(), request)
        ).isInstanceOf(MemberException.class);
    }

    @Test
    @DisplayName("[성공] 기존 프로필 이미지가 없어도 새 이미지 저장이 호출된다.")
    void 기존_프로필_이미지가_없어도_새_이미지_저장이_호출된다() {
        // given
        final MockMultipartFile image = new MockMultipartFile("image", "profile.jpg", "image/jpeg",
                "content".getBytes());

        // when
        memberCommandService.modifyProfileImage(teamLeader, image);

        // then
        verify(fileImageCommandService, times(1)).replaceImageFile(any(), eq(teamLeader.getId()), eq(MEMBER),
                eq(PROFILE));
    }

    @Test
    @DisplayName("[성공] 기존 프로필 이미지가 있으면 새 이미지 저장 후 기존 이미지 삭제가 호출된다.")
    void 기존_프로필_이미지가_있으면_새_이미지_저장_후_기존_이미지_삭제가_호출된다() {
        // given
        fileImageRepository.save(FileFixture.createMemberProfileFileImage(teamLeader.getId()));
        final MockMultipartFile image = new MockMultipartFile("image", "new_profile.jpg", "image/jpeg",
                "content".getBytes());

        // when
        memberCommandService.modifyProfileImage(teamLeader, image);

        // then
        verify(fileImageCommandService, times(1)).replaceImageFile(any(), eq(teamLeader.getId()), eq(MEMBER),
                eq(PROFILE));
    }

    @Test
    @DisplayName("[성공] 기존 프로필 이미지가 없으면 이미지 변경 시 삭제가 호출되지 않는다.")
    void 기존_프로필_이미지가_없으면_이미지_변경_시_삭제가_호출되지_않는다() {
        // given
        final MockMultipartFile image = new MockMultipartFile("image", "profile.jpg", "image/jpeg",
                "content".getBytes());

        // when
        memberCommandService.modifyProfileImage(teamLeader, image);

        // then
        verify(fileImageCommandService, never()).deleteImageFile(any());
    }

    @Test
    @DisplayName("[성공] 프로필 이미지가 있으면 삭제가 호출된다.")
    void 프로필_이미지가_있으면_삭제가_호출된다() {
        // when
        memberCommandService.deleteProfileImage(teamLeader);

        // then
        verify(fileImageCommandService, times(1)).deleteIfExists(teamLeader.getId(), MEMBER, PROFILE);
    }

    @Test
    @DisplayName("[성공] 프로필 이미지가 없으면 삭제가 호출되지 않는다.")
    void 프로필_이미지가_없으면_삭제가_호출되지_않는다() {
        // when
        memberCommandService.deleteProfileImage(teamLeader);

        // then
        verify(fileImageCommandService, never()).deleteImageFile(any());
    }

    @Test
    @DisplayName("[성공] 일반 회원 탈퇴 시 DB에서 조회되지 않는다.")
    void 일반_회원_탈퇴_시_DB에서_조회되지_않는다() {
        // when
        memberCommandService.withdraw(teamLeader);

        // then
        assertThat(memberRepository.findById(teamLeader.getId())).isEmpty();
    }

    @Test
    @DisplayName("[성공] 소셜 회원 탈퇴 시 DB에서 조회되지 않는다.")
    void 소셜_회원_탈퇴_시_DB에서_조회되지_않는다() {
        // given
        final Member socialMember = memberRepository.save(
                MemberFixture.createSocialMember("social@pusan.ac.kr", "google-abc123"));
        when(googleTokenManager.get(socialMember.getId())).thenReturn(java.util.Optional.empty());

        // when
        memberCommandService.withdraw(socialMember);

        // then
        assertThat(memberRepository.findById(socialMember.getId())).isEmpty();
    }

    @Test
    @DisplayName("[성공] 일반 회원 탈퇴 시 Google 토큰 해제를 시도하지 않는다.")
    void 일반_회원_탈퇴_시_Google_토큰_해제를_시도하지_않는다() {
        // when
        memberCommandService.withdraw(teamLeader);

        // then
        verify(googleTokenManager, never()).get(any());
    }

    @Test
    @DisplayName("[성공] 소셜 회원 탈퇴 시 Google 토큰 해제를 시도한다.")
    void 소셜_회원_탈퇴_시_Google_토큰_해제를_시도한다() {
        // given
        final Member socialMember = memberRepository.save(
                MemberFixture.createSocialMember("social2@pusan.ac.kr", "google-def456"));
        when(googleTokenManager.get(socialMember.getId())).thenReturn(java.util.Optional.empty());

        // when
        memberCommandService.withdraw(socialMember);

        // then
        verify(googleTokenManager, times(1)).get(socialMember.getId());
    }

    @Test
    @DisplayName("[성공] 본인 탈퇴 시 사용자 요청 사유로 탈퇴 이력이 저장된다.")
    void 본인_탈퇴_시_사용자_요청_사유로_탈퇴_이력이_저장된다() {
        // when
        memberCommandService.withdraw(teamLeader);

        // then
        assertThat(memberWithdrawalHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getMemberId()).isEqualTo(teamLeader.getId());
                    assertThat(history.getReason()).isEqualTo(MemberWithdrawalReason.USER_REQUEST);
                    assertThat(history.getDetail()).isNull();
                    assertThat(history.getAdminId()).isNull();
                });
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 관리자는 회원 탈퇴 API로 본인 탈퇴할 수 없다.")
    void 관리자는_회원_탈퇴_API로_본인_탈퇴할_수_없다() {
        // given
        final Member admin = saveAdmin();

        // when & then
        assertThatThrownBy(() -> memberCommandService.withdraw(admin))
                .isInstanceOf(MemberException.class)
                .hasMessage(CANNOT_WITHDRAW_SELF.errorMessage());

        assertThat(memberRepository.findById(admin.getId())).isPresent();
        assertThat(memberWithdrawalHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[성공] 관리자 강제 탈퇴 시 해당 회원은 DB에서 조회되지 않는다.")
    void 관리자_강제_탈퇴_시_해당_회원은_DB에서_조회되지_않는다() {
        // given
        final Member admin = saveAdmin();
        final ForceDeleteMemberRequest request =
                new ForceDeleteMemberRequest(MemberWithdrawalReason.FRAUDULENT_USE, "테스트 사유");

        // when
        memberCommandService.withdrawByAdmin(admin.getId(), teamLeader.getId(), request);

        // then
        assertThat(memberRepository.findById(teamLeader.getId())).isEmpty();
    }

    @Test
    @DisplayName("[성공] 관리자 강제 탈퇴 시 탈퇴 사유와 수행 관리자가 저장된다.")
    void 관리자_강제_탈퇴_시_탈퇴_사유와_수행_관리자가_저장된다() {
        // given
        final Member admin = saveAdmin();
        final ForceDeleteMemberRequest request =
                new ForceDeleteMemberRequest(MemberWithdrawalReason.DUPLICATE_ACCOUNT, "동일 학번 중복 가입");

        // when
        memberCommandService.withdrawByAdmin(admin.getId(), teamLeader.getId(), request);

        // then
        assertThat(memberWithdrawalHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getMemberId()).isEqualTo(teamLeader.getId());
                    assertThat(history.getReason()).isEqualTo(MemberWithdrawalReason.DUPLICATE_ACCOUNT);
                    assertThat(history.getDetail()).isEqualTo("동일 학번 중복 가입");
                    assertThat(history.getAdminId()).isEqualTo(admin.getId());
                });
        assertThat(adminActivityHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getType()).isEqualTo(AdminActivityType.MEMBER_WITHDRAWN_BY_ADMIN);
                    assertThat(history.getActorId()).isEqualTo(admin.getId());
                    assertThat(history.getTargetId()).isEqualTo(teamLeader.getId());
                    assertThat(history.getSummary())
                            .isEqualTo("%s님의 계정이 탈퇴 처리됨".formatted(teamLeader.getName()));
                });
    }

    @ParameterizedTest
    @EnumSource(value = MemberWithdrawalReason.class, names = {"USER_REQUEST", "OPERATIONAL_CLEANUP"})
    @DisplayName("[성공] 관리자 강제 탈퇴 시 사용자 요청·운영상 정리 사유도 저장된다.")
    void 관리자_강제_탈퇴_시_사용자_요청_운영상_정리_사유도_저장된다(final MemberWithdrawalReason reason) {
        // given
        final Member admin = saveAdmin();
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(reason, null);

        // when
        memberCommandService.withdrawByAdmin(admin.getId(), teamLeader.getId(), request);

        // then
        assertThat(memberWithdrawalHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> assertThat(history.getReason()).isEqualTo(reason));
    }

    @Test
    @DisplayName("[성공] 관리자 강제 탈퇴 시 ETC 사유도 저장된다.")
    void 관리자_강제_탈퇴_시_ETC_사유도_저장된다() {
        // given
        final Member admin = saveAdmin();
        final ForceDeleteMemberRequest request =
                new ForceDeleteMemberRequest(MemberWithdrawalReason.ETC, "기타 사유");

        // when
        memberCommandService.withdrawByAdmin(admin.getId(), teamLeader.getId(), request);

        // then
        assertThat(memberWithdrawalHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getMemberId()).isEqualTo(teamLeader.getId());
                    assertThat(history.getReason()).isEqualTo(MemberWithdrawalReason.ETC);
                    assertThat(history.getDetail()).isEqualTo("기타 사유");
                });
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원을 강제 탈퇴하면 예외가 발생한다.")
    void 존재하지_않는_회원을_강제_탈퇴하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();
        final Long nonExistentId = 999999L;
        final ForceDeleteMemberRequest request =
                new ForceDeleteMemberRequest(MemberWithdrawalReason.FRAUDULENT_USE, "테스트 사유");

        // when & then
        assertThatThrownBy(() -> memberCommandService.withdrawByAdmin(admin.getId(), nonExistentId, request))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_FOUND_MEMBER.errorMessage());
        assertThat(memberWithdrawalHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[성공] 활성 관리자가 2명 이상이면 다른 관리자를 강제 탈퇴시킬 수 있다.")
    void 활성_관리자가_2명_이상이면_다른_관리자를_강제_탈퇴시킬_수_있다() {
        // given
        final Member admin = saveAdmin();
        final Member otherAdmin = memberRepository.save(MemberFixture.createMemberWithRole("관리자2", 2, ROLE_관리자));
        final ForceDeleteMemberRequest request =
                new ForceDeleteMemberRequest(MemberWithdrawalReason.OPERATIONAL_CLEANUP, null);

        // when
        memberCommandService.withdrawByAdmin(admin.getId(), otherAdmin.getId(), request);

        // then
        assertThat(memberRepository.findById(otherAdmin.getId())).isEmpty();
    }

    @Test
    @DisplayName("[실패] 관리자가 본인을 강제 탈퇴하면 예외가 발생한다.")
    void 관리자가_본인을_강제_탈퇴하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();
        memberRepository.save(MemberFixture.createMemberWithRole("관리자2", 2, ROLE_관리자));
        final ForceDeleteMemberRequest request =
                new ForceDeleteMemberRequest(MemberWithdrawalReason.USER_REQUEST, null);

        // when & then
        assertThatThrownBy(() -> memberCommandService.withdrawByAdmin(admin.getId(), admin.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(CANNOT_WITHDRAW_SELF.errorMessage());
        assertThat(memberRepository.findById(admin.getId())).isPresent();
        assertThat(memberWithdrawalHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 요청자가 활성 관리자가 아니면 마지막 관리자를 강제 탈퇴할 수 없다.")
    void 요청자가_활성_관리자가_아니면_마지막_관리자를_강제_탈퇴할_수_없다() {
        // given
        // 다른 관리자가 먼저 탈퇴 처리되어 요청자가 더 이상 활성 관리자가 아닌 동시 처리 상황을 가정한다.
        final Member lastAdmin = saveAdmin();
        final ForceDeleteMemberRequest request =
                new ForceDeleteMemberRequest(MemberWithdrawalReason.OPERATIONAL_CLEANUP, null);

        // when & then
        assertThatThrownBy(() -> memberCommandService.withdrawByAdmin(teamLeader.getId(), lastAdmin.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_ADMIN.errorMessage());
        assertThat(memberRepository.findById(lastAdmin.getId())).isPresent();
        assertThat(memberWithdrawalHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 이미 탈퇴한 회원을 강제 탈퇴하면 예외가 발생하고 이력이 추가되지 않는다.")
    void 이미_탈퇴한_회원을_강제_탈퇴하면_예외가_발생하고_이력이_추가되지_않는다() {
        // given
        final Member admin = saveAdmin();
        final ForceDeleteMemberRequest request =
                new ForceDeleteMemberRequest(MemberWithdrawalReason.DUPLICATE_ACCOUNT, null);
        memberCommandService.withdrawByAdmin(admin.getId(), teamLeader.getId(), request);

        // when & then
        assertThatThrownBy(() -> memberCommandService.withdrawByAdmin(admin.getId(), teamLeader.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(ALREADY_WITHDRAWN_MEMBER.errorMessage());
        assertThat(memberWithdrawalHistoryRepository.count()).isEqualTo(1);
        assertThat(adminActivityHistoryRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("[성공] GitHub 링크가 정상적으로 수정된다.")
    void GitHub_링크가_정상적으로_수정된다() {
        final GithubUrlUpdateRequest request = new GithubUrlUpdateRequest("https://github.com/hongjiyeon");

        memberCommandService.updateGithubUrl(teamLeader.getId(), request);

        final Member updatedMember = memberRepository.findById(teamLeader.getId()).orElseThrow();
        assertThat(updatedMember.getGithubUrl()).isEqualTo("https://github.com/hongjiyeon");
    }

    @Test
    @DisplayName("[성공] GitHub 링크를 null로 수정할 수 있다.")
    void GitHub_링크를_null로_수정할_수_있다() {
        memberCommandService.updateGithubUrl(teamLeader.getId(), new GithubUrlUpdateRequest("https://github.com/test"));
        memberCommandService.updateGithubUrl(teamLeader.getId(), new GithubUrlUpdateRequest(null));

        final Member updatedMember = memberRepository.findById(teamLeader.getId()).orElseThrow();
        assertThat(updatedMember.getGithubUrl()).isNull();
    }

    @Test
    @DisplayName("[성공] 프로필 공개 여부가 정상적으로 변경된다.")
    void 프로필_공개_여부가_정상적으로_변경된다() {
        final ProfileVisibilityUpdateRequest request = new ProfileVisibilityUpdateRequest(false);

        memberCommandService.updateProfileVisibility(teamLeader.getId(), request);

        final Member updatedMember = memberRepository.findById(teamLeader.getId()).orElseThrow();
        assertThat(updatedMember.getIsProfilePublic()).isFalse();
    }

    @Test
    @DisplayName("[성공] 프로필 비공개에서 공개로 변경할 수 있다.")
    void 프로필_비공개에서_공개로_변경할_수_있다() {
        memberCommandService.updateProfileVisibility(teamLeader.getId(), new ProfileVisibilityUpdateRequest(false));
        memberCommandService.updateProfileVisibility(teamLeader.getId(), new ProfileVisibilityUpdateRequest(true));

        final Member updatedMember = memberRepository.findById(teamLeader.getId()).orElseThrow();
        assertThat(updatedMember.getIsProfilePublic()).isTrue();
    }

    @Test
    @DisplayName("[성공] 마이페이지에서 비밀번호 변경 시 새 비밀번호가 인코딩되어 저장된다.")
    void 마이페이지에서_비밀번호_변경_시_새_비밀번호가_인코딩되어_저장된다() {
        final PasswordUpdateMyPageRequest request = new PasswordUpdateMyPageRequest("123456789", "qwer123!");

        memberCommandService.updatePasswordInMyPage(teamLeader, request);

        final Member updatedMember = memberRepository.findById(teamLeader.getId()).orElseThrow();
        assertThat(updatedMember.getPassword()).isNotEqualTo(request.newPassword());
        assertThat(passwordEncoder.matches(request.newPassword(), updatedMember.getPassword())).isTrue();
    }

    @Test
    @DisplayName("[성공] 마이페이지에서 비밀번호 변경 후 새 비밀번호로 로그인 할 수 있다.")
    void 마이페이지에서_비밀번호_변경_후_새_비밀번호로_로그인_할_수_있다() {
        final PasswordUpdateMyPageRequest request = new PasswordUpdateMyPageRequest("123456789", "qwer123!");

        memberCommandService.updatePasswordInMyPage(teamLeader, request);

        final SignInResponse response = memberCommandService.signIn(
                new SignInRequest(teamLeader.getEmail(), request.newPassword()));
        assertThat(response.memberId()).isEqualTo(teamLeader.getId());
    }

    private Member reloadMember(final Long memberId) {
        entityManager.flush();
        entityManager.clear();
        return memberRepository.findById(memberId).orElseThrow();
    }

    @Test
    @DisplayName("[성공] 역할을 추가할 때는 진행 중 대회 배정을 해제하지 않고 전체 역할 스냅샷을 기록한다.")
    void 역할을_추가할_때는_진행_중_대회_배정을_해제하지_않고_전체_역할_스냅샷을_기록한다() {
        final Member admin = saveAdmin();
        final Contest contest = saveContest("진행 중 대회", true);
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestId(contest.getId()));
        saveTeamMember(teamLeader, team);
        final MemberRolesChangeRequest request = new MemberRolesChangeRequest(
                Set.of(ROLE_학생), Set.of(ROLE_학생, ROLE_교수), false);

        memberCommandService.changeRoles(admin.getId(), teamLeader.getId(), request);

        assertThat(reloadMember(teamLeader.getId()).getRoles()).containsExactlyInAnyOrder(ROLE_학생, ROLE_교수);
        assertThat(teamMemberRepository.existsByTeamIdAndMemberId(team.getId(), teamLeader.getId())).isTrue();
        assertThat(adminActivityHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getType()).isEqualTo(AdminActivityType.MEMBER_ROLES_CHANGED);
                    assertThat(history.getActorId()).isEqualTo(admin.getId());
                    assertThat(history.getActorName()).isEqualTo(admin.getName());
                    assertThat(history.getTargetType()).isEqualTo(AdminActivityTargetType.MEMBER);
                    assertThat(history.getTargetId()).isEqualTo(teamLeader.getId());
                    assertThat(history.getTargetName()).isEqualTo(teamLeader.getName());
                    assertThat(history.getContestId()).isNull();
                    assertThat(history.getSummary())
                            .isEqualTo("%s님의 역할이 학생에서 학생, 교수로 변경됨".formatted(teamLeader.getName()));
                    assertThat(history.getCreatedAt()).isNotNull();
                });
    }

    @Test
    @DisplayName("[성공] 학생 역할만 제거하면 현재 대회 팀 소속만 해제하고 직원 배정은 유지한다.")
    void 학생_역할만_제거하면_현재_대회_팀_소속만_해제하고_직원_배정은_유지한다() {
        final Member admin = saveAdmin();
        final Member member = memberRepository.save(
                MemberFixture.createMemberWithEmailAndRoles("studentstaff@pusan.ac.kr", ROLE_학생, ROLE_교수));
        final Contest contest = saveContest("진행 중 대회", true);
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestId(contest.getId()));
        saveTeamMember(member, team);
        contestMemberRepository.save(
                ContestMemberFixture.createContestMember(contest, member.getId(), List.of(team.getId())));

        memberCommandService.changeRoles(admin.getId(), member.getId(),
                new MemberRolesChangeRequest(Set.of(ROLE_학생, ROLE_교수), Set.of(ROLE_교수), true));

        assertThat(reloadMember(member.getId()).getRoles()).containsExactly(ROLE_교수);
        assertThat(teamMemberRepository.existsByTeamIdAndMemberId(team.getId(), member.getId())).isFalse();
        assertThat(contestMemberRepository.existsByContestIdAndMemberId(contest.getId(), member.getId())).isTrue();
    }

    @Test
    @DisplayName("[성공] 마지막 직원 역할만 제거하면 현재 대회 담당 배정만 해제하고 팀 소속은 유지한다.")
    void 마지막_직원_역할만_제거하면_현재_대회_담당_배정만_해제하고_팀_소속은_유지한다() {
        final Member admin = saveAdmin();
        final Member member = memberRepository.save(
                MemberFixture.createMemberWithEmailAndRoles("staffstudent@pusan.ac.kr", ROLE_학생, ROLE_외부멘토));
        final Contest contest = saveContest("진행 중 대회", true);
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestId(contest.getId()));
        saveTeamMember(member, team);
        contestMemberRepository.save(
                ContestMemberFixture.createContestMember(contest, member.getId(), List.of(team.getId())));

        memberCommandService.changeRoles(admin.getId(), member.getId(),
                new MemberRolesChangeRequest(Set.of(ROLE_학생, ROLE_외부멘토), Set.of(ROLE_학생), true));

        assertThat(reloadMember(member.getId()).getRoles()).containsExactly(ROLE_학생);
        assertThat(teamMemberRepository.existsByTeamIdAndMemberId(team.getId(), member.getId())).isTrue();
        assertThat(contestMemberRepository.existsByContestIdAndMemberId(contest.getId(), member.getId())).isFalse();
    }

    @Test
    @DisplayName("[성공] 학생과 마지막 직원 역량을 모두 제거하면 현재 대회의 두 배정만 해제한다.")
    void 학생과_마지막_직원_역량을_모두_제거하면_현재_대회의_두_배정만_해제한다() {
        final Member admin = saveAdmin();
        final Member member = memberRepository.save(
                MemberFixture.createMemberWithEmailAndRoles("bothcapabilities@pusan.ac.kr", ROLE_학생, ROLE_교수));
        final Contest currentContest = saveContest("진행 중 대회", true);
        final Contest pastContest = saveContest("지난 대회", false);
        final Team currentTeam = teamRepository.save(TeamFixture.createTeamWithContestId(currentContest.getId()));
        final Team pastTeam = teamRepository.save(TeamFixture.createTeamWithContestId(pastContest.getId()));
        saveTeamMember(member, currentTeam);
        saveTeamMember(member, pastTeam);
        contestMemberRepository.save(ContestMemberFixture.createContestMember(
                currentContest, member.getId(), List.of(currentTeam.getId())));
        contestMemberRepository.save(ContestMemberFixture.createContestMember(
                pastContest, member.getId(), List.of(pastTeam.getId())));

        memberCommandService.changeRoles(admin.getId(), member.getId(),
                new MemberRolesChangeRequest(Set.of(ROLE_학생, ROLE_교수), Set.of(ROLE_직원), true));

        assertThat(reloadMember(member.getId()).getRoles()).containsExactly(ROLE_직원);
        assertThat(teamMemberRepository.existsByTeamIdAndMemberId(currentTeam.getId(), member.getId())).isFalse();
        assertThat(teamMemberRepository.existsByTeamIdAndMemberId(pastTeam.getId(), member.getId())).isTrue();
        assertThat(contestMemberRepository.findAllByMemberId(member.getId()))
                .extracting(contestMember -> contestMember.getContest().getId())
                .containsExactly(pastContest.getId());
    }

    @Test
    @DisplayName("[실패] 제거되는 두 역량에 배정이 있으면 해제 요청 없이는 역할 집합을 변경하지 않는다.")
    void 제거되는_두_역량에_배정이_있으면_해제_요청_없이는_역할_집합을_변경하지_않는다() {
        final Member admin = saveAdmin();
        final Member member = memberRepository.save(
                MemberFixture.createMemberWithEmailAndRoles("blockedboth@pusan.ac.kr", ROLE_학생, ROLE_교수));
        final Contest contest = saveContest("진행 중 대회", true);
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestId(contest.getId()));
        saveTeamMember(member, team);
        contestMemberRepository.save(
                ContestMemberFixture.createContestMember(contest, member.getId(), List.of(team.getId())));
        final MemberRolesChangeRequest request = new MemberRolesChangeRequest(
                Set.of(ROLE_학생, ROLE_교수), Set.of(ROLE_직원), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), member.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(ROLE_CHANGE_BLOCKED_BY_ASSIGNMENT.errorMessage());
        assertThat(reloadMember(member.getId()).getRoles()).containsExactlyInAnyOrder(ROLE_학생, ROLE_교수);
        assertThat(adminActivityHistoryRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("[성공] 관리자 전용 계정에 기본 역할 집합을 지정해도 관리 권한을 유지한다.")
    void 관리자_전용_계정에_기본_역할_집합을_지정해도_관리_권한을_유지한다() {
        final Member admin = saveAdmin();
        final Member otherAdmin = memberRepository.save(MemberFixture.createMemberWithRole("관리자2", 2, ROLE_관리자));

        memberCommandService.changeRoles(admin.getId(), otherAdmin.getId(),
                new MemberRolesChangeRequest(Set.of(), Set.of(ROLE_학생, ROLE_직원), false));

        assertThat(reloadMember(otherAdmin.getId()).getRoles())
                .containsExactlyInAnyOrder(ROLE_학생, ROLE_직원, ROLE_관리자);
        assertThat(adminActivityHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> assertThat(history.getSummary())
                        .isEqualTo("%s님의 역할이 없음에서 학생, 직원으로 변경됨".formatted(otherAdmin.getName())));
    }

    @Test
    @DisplayName("[성공] 직원 역할은 다른 기본 역할과 자유롭게 조합할 수 있다.")
    void 직원_역할은_다른_기본_역할과_자유롭게_조합할_수_있다() {
        final Member admin = saveAdmin();
        final Member employee = memberRepository.save(
                MemberFixture.createMemberWithEmailAndRole("employee@pusan.ac.kr", ROLE_직원));

        memberCommandService.changeRoles(admin.getId(), employee.getId(),
                new MemberRolesChangeRequest(
                        Set.of(ROLE_직원), Set.of(ROLE_직원, ROLE_학생, ROLE_교수, ROLE_외부멘토), false));

        assertThat(reloadMember(employee.getId()).getRoles())
                .containsExactlyInAnyOrder(ROLE_직원, ROLE_학생, ROLE_교수, ROLE_외부멘토);
    }

    @Test
    @DisplayName("[실패] 요청한 현재 역할 집합이 실제 전체 기본 역할 집합과 다르면 충돌한다.")
    void 요청한_현재_역할_집합이_실제_전체_기본_역할_집합과_다르면_충돌한다() {
        final Member admin = saveAdmin();
        final Member member = memberRepository.save(
                MemberFixture.createMemberWithEmailAndRoles("conflict@pusan.ac.kr", ROLE_학생, ROLE_교수));
        final MemberRolesChangeRequest request = new MemberRolesChangeRequest(
                Set.of(ROLE_학생), Set.of(ROLE_학생, ROLE_외부멘토), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), member.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(ROLE_CHANGE_CONFLICT.errorMessage());
        assertThat(reloadMember(member.getId()).getRoles()).containsExactlyInAnyOrder(ROLE_학생, ROLE_교수);
    }

    @Test
    @DisplayName("[실패] 순서와 무관하게 같은 역할 집합으로 변경하면 예외가 발생한다.")
    void 순서와_무관하게_같은_역할_집합으로_변경하면_예외가_발생한다() {
        final Member admin = saveAdmin();
        final Member member = memberRepository.save(
                MemberFixture.createMemberWithEmailAndRoles("sameset@pusan.ac.kr", ROLE_학생, ROLE_교수));
        final MemberRolesChangeRequest request = new MemberRolesChangeRequest(
                Set.of(ROLE_학생, ROLE_교수), Set.of(ROLE_교수, ROLE_학생), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), member.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(SAME_ROLE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 빈 대상 역할 집합은 허용하지 않는다.")
    void 빈_대상_역할_집합은_허용하지_않는다() {
        final Member admin = saveAdmin();
        final MemberRolesChangeRequest request =
                new MemberRolesChangeRequest(Set.of(ROLE_학생), Set.of(), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), teamLeader.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(BASE_ROLES_REQUIRED.errorMessage());
    }

    @Test
    @DisplayName("[실패] 관리자 권한은 기본 역할 집합에 포함할 수 없다.")
    void 관리자_권한은_기본_역할_집합에_포함할_수_없다() {
        final Member admin = saveAdmin();
        final MemberRolesChangeRequest request =
                new MemberRolesChangeRequest(Set.of(ROLE_학생), Set.of(ROLE_학생, ROLE_관리자), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), teamLeader.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(ADMIN_ROLE_NOT_BASE_ROLE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 관리자가 본인의 역할 집합을 변경하면 예외가 발생한다.")
    void 관리자가_본인의_역할_집합을_변경하면_예외가_발생한다() {
        final Member admin = saveAdmin();
        memberRepository.save(MemberFixture.createMemberWithRole("관리자2", 2, ROLE_관리자));
        final MemberRolesChangeRequest request =
                new MemberRolesChangeRequest(Set.of(), Set.of(ROLE_학생), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), admin.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(CANNOT_CHANGE_OWN_ROLE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 요청자가 활성 관리자가 아니면 역할 집합을 변경할 수 없다.")
    void 요청자가_활성_관리자가_아니면_역할_집합을_변경할_수_없다() {
        final Member targetAdmin = saveAdmin();
        final MemberRolesChangeRequest request =
                new MemberRolesChangeRequest(Set.of(), Set.of(ROLE_교수), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(teamLeader.getId(), targetAdmin.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_ADMIN.errorMessage());
    }

    @Test
    @DisplayName("[실패] 탈퇴한 회원의 역할 집합을 변경하면 예외가 발생한다.")
    void 탈퇴한_회원의_역할_집합을_변경하면_예외가_발생한다() {
        final Member admin = saveAdmin();
        memberCommandService.withdraw(teamLeader);
        final MemberRolesChangeRequest request =
                new MemberRolesChangeRequest(Set.of(ROLE_학생), Set.of(ROLE_교수), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), teamLeader.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(WITHDRAWN_MEMBER_NOT_MODIFIABLE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 임시 계정의 역할 집합을 변경하면 예외가 발생한다.")
    void 임시_계정의_역할_집합을_변경하면_예외가_발생한다() {
        final Member admin = saveAdmin();
        final Member fakeMember = MemberFixture.createMemberWithEmailAndRole("fakerole@pusan.ac.kr", ROLE_학생);
        fakeMember.markAsFakeMember();
        memberRepository.save(fakeMember);
        final MemberRolesChangeRequest request =
                new MemberRolesChangeRequest(Set.of(ROLE_학생), Set.of(ROLE_교수), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), fakeMember.getId(), request))
                .isInstanceOf(MemberException.class)
                .hasMessage(FAKE_MEMBER_NOT_MANAGEABLE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 역할 집합을 변경하면 예외가 발생한다.")
    void 존재하지_않는_회원의_역할_집합을_변경하면_예외가_발생한다() {
        final Member admin = saveAdmin();
        final MemberRolesChangeRequest request =
                new MemberRolesChangeRequest(Set.of(ROLE_학생), Set.of(ROLE_교수), false);

        assertThatThrownBy(() -> memberCommandService.changeRoles(admin.getId(), 999999L, request))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_FOUND_MEMBER.errorMessage());
    }

    private Contest saveContest(final String contestName, final boolean isCurrent) {
        final Contest contest = ContestFixture.createContestWithCategoryIdAndName(1L, contestName);
        contest.updateIsCurrent(isCurrent);
        return contestRepository.save(contest);
    }

    private void saveTeamMember(final Member member, final Team team) {
        teamMemberRepository.save(TeamMember.builder()
                .memberId(member.getId())
                .team(team)
                .roles(Set.of(TeamMemberRoleType.ROLE_팀원))
                .build());
    }

    @Test
    @DisplayName("[성공] 관리자가 회원에게 관리 권한을 부여하면 기본 역할이 유지되고 이력이 저장된다.")
    void 관리자가_회원에게_관리_권한을_부여하면_기본_역할이_유지되고_이력이_저장된다() {
        // given
        final Member admin = saveAdmin();

        // when
        memberCommandService.changeAdminPermission(admin.getId(), teamLeader.getId(),
                new AdminPermissionChangeRequest(true));

        // then
        assertThat(reloadMember(teamLeader.getId()).getRoles()).containsExactlyInAnyOrder(ROLE_학생, ROLE_관리자);
        assertThat(adminActivityHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getType()).isEqualTo(AdminActivityType.ADMIN_PERMISSION_GRANTED);
                    assertThat(history.getActorId()).isEqualTo(admin.getId());
                    assertThat(history.getTargetId()).isEqualTo(teamLeader.getId());
                    assertThat(history.getSummary())
                            .isEqualTo("%s님에게 관리자 권한이 부여됨".formatted(teamLeader.getName()));
                    assertThat(history.getCreatedAt()).isNotNull();
                });
    }

    @Test
    @DisplayName("[성공] 관리자가 회원의 관리 권한을 회수하면 기본 역할이 유지되고 이력이 저장된다.")
    void 관리자가_회원의_관리_권한을_회수하면_기본_역할이_유지되고_이력이_저장된다() {
        // given
        final Member admin = saveAdmin();
        final Member professorAdmin = memberRepository.save(
                MemberFixture.createMemberWithEmailAndRoles("professoradmin@pusan.ac.kr", ROLE_교수, ROLE_관리자));

        // when
        memberCommandService.changeAdminPermission(admin.getId(), professorAdmin.getId(),
                new AdminPermissionChangeRequest(false));

        // then
        assertThat(reloadMember(professorAdmin.getId()).getRoles()).containsExactly(ROLE_교수);
        assertThat(adminActivityHistoryRepository.findAll())
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getType()).isEqualTo(AdminActivityType.ADMIN_PERMISSION_REVOKED);
                    assertThat(history.getSummary())
                            .isEqualTo("%s님의 관리자 권한이 회수됨".formatted(professorAdmin.getName()));
                });
    }

    @Test
    @DisplayName("[실패] 이미 관리 권한이 있는 회원에게 부여하면 예외가 발생한다.")
    void 이미_관리_권한이_있는_회원에게_부여하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();
        final Member otherAdmin = memberRepository.save(MemberFixture.createMemberWithRole("관리자2", 2, ROLE_관리자));

        // when & then
        assertThatThrownBy(() -> memberCommandService.changeAdminPermission(admin.getId(), otherAdmin.getId(),
                new AdminPermissionChangeRequest(true)))
                .isInstanceOf(MemberException.class)
                .hasMessage(ADMIN_PERMISSION_UNCHANGED.errorMessage());
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 관리 권한이 없는 회원에게서 회수하면 예외가 발생한다.")
    void 관리_권한이_없는_회원에게서_회수하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();

        // when & then
        assertThatThrownBy(() -> memberCommandService.changeAdminPermission(admin.getId(), teamLeader.getId(),
                new AdminPermissionChangeRequest(false)))
                .isInstanceOf(MemberException.class)
                .hasMessage(ADMIN_PERMISSION_UNCHANGED.errorMessage());
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 기본 역할이 없는 회원의 관리 권한을 회수하면 예외가 발생한다.")
    void 기본_역할이_없는_회원의_관리_권한을_회수하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();
        final Member otherAdmin = memberRepository.save(MemberFixture.createMemberWithRole("관리자2", 2, ROLE_관리자));

        // when & then
        assertThatThrownBy(() -> memberCommandService.changeAdminPermission(admin.getId(), otherAdmin.getId(),
                new AdminPermissionChangeRequest(false)))
                .isInstanceOf(MemberException.class)
                .hasMessage(BASE_ROLE_REQUIRED.errorMessage());
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 관리자가 본인의 관리 권한을 변경하면 예외가 발생한다.")
    void 관리자가_본인의_관리_권한을_변경하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();

        // when & then
        assertThatThrownBy(() -> memberCommandService.changeAdminPermission(admin.getId(), admin.getId(),
                new AdminPermissionChangeRequest(false)))
                .isInstanceOf(MemberException.class)
                .hasMessage(CANNOT_CHANGE_OWN_ADMIN_PERMISSION.errorMessage());
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 요청자가 활성 관리자가 아니면 관리 권한을 변경할 수 없다.")
    void 요청자가_활성_관리자가_아니면_관리_권한을_변경할_수_없다() {
        // given
        final Member target = saveAdmin();

        // when & then
        assertThatThrownBy(() -> memberCommandService.changeAdminPermission(teamLeader.getId(), target.getId(),
                new AdminPermissionChangeRequest(false)))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_ADMIN.errorMessage());
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 탈퇴한 회원의 관리 권한을 변경하면 예외가 발생한다.")
    void 탈퇴한_회원의_관리_권한을_변경하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();
        memberCommandService.withdraw(teamLeader);

        // when & then
        assertThatThrownBy(() -> memberCommandService.changeAdminPermission(admin.getId(), teamLeader.getId(),
                new AdminPermissionChangeRequest(true)))
                .isInstanceOf(MemberException.class)
                .hasMessage(WITHDRAWN_MEMBER_ADMIN_PERMISSION_NOT_MODIFIABLE.errorMessage());
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 임시 계정의 관리 권한을 변경하면 예외가 발생한다.")
    void 임시_계정의_관리_권한을_변경하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();
        final Member fakeMember = MemberFixture.createMemberWithEmailAndRole("fakeadmin@pusan.ac.kr", ROLE_학생);
        fakeMember.markAsFakeMember();
        memberRepository.save(fakeMember);

        // when & then
        assertThatThrownBy(() -> memberCommandService.changeAdminPermission(admin.getId(), fakeMember.getId(),
                new AdminPermissionChangeRequest(true)))
                .isInstanceOf(MemberException.class)
                .hasMessage(FAKE_MEMBER_ADMIN_PERMISSION_NOT_MANAGEABLE.errorMessage());
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 관리 권한을 변경하면 예외가 발생한다.")
    void 존재하지_않는_회원의_관리_권한을_변경하면_예외가_발생한다() {
        // given
        final Member admin = saveAdmin();

        // when & then
        assertThatThrownBy(() -> memberCommandService.changeAdminPermission(admin.getId(), 999999L,
                new AdminPermissionChangeRequest(true)))
                .isInstanceOf(MemberException.class)
                .hasMessage(NOT_FOUND_MEMBER.errorMessage());
        assertThat(adminActivityHistoryRepository.count()).isZero();
    }
}
