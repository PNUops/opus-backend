package com.opus.opus.restdocs.docs;

import static com.opus.opus.modules.file.exception.FileExceptionType.NOT_EXISTS_MATCHING_IMAGE_ID;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ALREADY_WITHDRAWN_MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ADMIN_ROLE_NOT_BASE_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ADMIN_PERMISSION_UNCHANGED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.BASE_ROLE_REQUIRED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.BASE_ROLES_REQUIRED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_CHANGE_SAME_PASSWORD;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_WITHDRAW_SELF;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_ADMIN;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_MATCH_EMAIL_AUTH_CODE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_MATCH_PASSWORD;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_UPDATE_STUDENT_ID;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_FOUND_MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ROLE_CHANGE_BLOCKED_BY_ASSIGNMENT;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ROLE_CHANGE_CONFLICT;
import static com.opus.opus.modules.member.exception.MemberExceptionType.SAME_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.WITHDRAWN_MEMBER_ADMIN_PERMISSION_NOT_MODIFIABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.WITHDRAWN_MEMBER_NOT_MODIFIABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.FAKE_MEMBER_ADMIN_PERMISSION_NOT_MANAGEABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.FAKE_MEMBER_NOT_MANAGEABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_CHANGE_OWN_ADMIN_PERMISSION;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_CHANGE_OWN_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_WITHDRAWN_MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_FOUND_STAFF_INFO;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_VERIFY_EXPIRED_EMAIL_AUTH_CODE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.EMAIL_AUTH_MAIL_BUSY;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_DATE_RANGE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_EMAIL_OR_PASSWORD;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_MEMBER_STATUS;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_ROLE_TYPE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_PUSAN_UNIVERSITY_EMAIL;
import static java.time.LocalDateTime.of;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.restdocs.headers.HeaderDocumentation.headerWithName;
import static org.springframework.restdocs.headers.HeaderDocumentation.requestHeaders;
import static org.springframework.data.domain.Sort.Direction.DESC;
import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.document;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.multipart;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.patch;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.PayloadDocumentation.requestFields;
import static org.springframework.restdocs.payload.PayloadDocumentation.responseFields;
import static org.springframework.restdocs.request.RequestDocumentation.parameterWithName;
import static org.springframework.restdocs.request.RequestDocumentation.partWithName;
import static org.springframework.restdocs.request.RequestDocumentation.pathParameters;
import static org.springframework.restdocs.request.RequestDocumentation.queryParameters;
import static org.springframework.restdocs.request.RequestDocumentation.requestParts;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.opus.opus.member.MemberFixture;
import com.opus.opus.modules.file.exception.FileException;
import com.opus.opus.modules.member.application.dto.request.AdminPermissionChangeRequest;
import com.opus.opus.modules.member.application.dto.request.EmailAuthConfirmRequest;
import com.opus.opus.modules.member.application.dto.request.EmailAuthRequest;
import com.opus.opus.modules.member.application.dto.request.ForceDeleteMemberRequest;
import com.opus.opus.modules.member.application.dto.request.MemberRolesChangeRequest;
import com.opus.opus.modules.member.application.dto.request.GithubUrlUpdateRequest;
import com.opus.opus.modules.member.application.dto.request.PasswordUpdateMyPageRequest;
import com.opus.opus.modules.member.application.dto.request.PasswordUpdateRequest;
import com.opus.opus.modules.member.application.dto.request.SignInRequest;
import com.opus.opus.modules.member.application.dto.request.SignUpRequest;
import com.opus.opus.modules.member.application.dto.request.ProfileVisibilityUpdateRequest;
import com.opus.opus.modules.member.application.dto.request.StudentIdUpdateRequest;
import com.opus.opus.modules.member.application.dto.response.AccountInfoResponse;
import com.opus.opus.modules.member.application.dto.response.AdminMemberResponse;
import com.opus.opus.modules.member.application.dto.response.AdminMemberSummaryResponse;
import com.opus.opus.modules.member.application.dto.response.AdminRecentActivityResponse;
import com.opus.opus.modules.member.application.dto.response.MemberWithdrawalResponse;
import com.opus.opus.modules.member.application.dto.response.EmailFindResponse;
import com.opus.opus.modules.member.application.dto.response.MyCommentResponse;
import com.opus.opus.modules.member.application.dto.response.MyCommentResponse.CommentInfo;
import com.opus.opus.modules.member.application.dto.response.MyCommentResponse.ProjectInfo;
import com.opus.opus.modules.member.application.dto.response.MemberSearchResponse;
import com.opus.opus.modules.member.application.dto.response.MyLikePreviewResponse;
import com.opus.opus.modules.member.application.dto.response.MyLikedProjectResponse;
import com.opus.opus.modules.member.application.dto.response.MyProjectResponse;
import com.opus.opus.modules.member.application.dto.response.RoleChangeBlockersResponse;
import com.opus.opus.modules.member.domain.AdminActivityTargetType;
import com.opus.opus.modules.member.domain.AdminActivityType;
import com.opus.opus.modules.member.domain.MemberRoleType;
import com.opus.opus.modules.member.application.MemberStatus;
import com.opus.opus.modules.member.domain.MemberWithdrawalReason;
import com.opus.opus.modules.member.domain.dao.MyVoteResponse;
import com.opus.opus.modules.member.application.dto.response.SignInResponse;
import com.opus.opus.modules.member.application.dto.response.StatisticsSummaryResponse;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.exception.MemberException;
import com.opus.opus.modules.member.exception.MemberExceptionType;
import com.opus.opus.modules.contest.application.dto.response.TeamSummaryResponse.AwardInfo;
import com.opus.opus.global.security.annotation.LoginMember;
import com.opus.opus.modules.team.application.dto.ImageResponse;
import com.opus.opus.restdocs.RestDocsTest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.mock.web.MockMultipartFile;

public class MemberApiDocsTest extends RestDocsTest {

    private static final String MEMBER_TOKEN = "Bearer member.access.token";

    private Member member;
    private String memberAccessToken;
    private String authorizationHeaderDescription;
    private byte[] testImage;

    @BeforeEach
    void setUp() {
        this.member = MemberFixture.createMember();
        setField(member, "id", 1L);
        this.memberAccessToken = "Bearer member.access.token";
        this.authorizationHeaderDescription = "Bearer %s.access.token";
        this.testImage = "test-image-content".getBytes();

        when(memberArgumentResolver.supportsParameter(
                argThat(param -> param != null && param.hasParameterAnnotation(LoginMember.class))))
                .thenReturn(true);
        when(memberArgumentResolver.resolveArgument(any(), any(), any(), any())).thenReturn(member);
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 회원가입 이메일 인증 코드는 발송된다.")
    void 유효한_요청이면_회원가입_이메일_인증_코드는_발송된다() throws Exception {
        final EmailAuthRequest request = new EmailAuthRequest(member.getEmail());

        doNothing().when(memberCommandService).signUpEmailAuth(any());

        mockMvc.perform(post("/sign-up/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andDo(document("signup-auth",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 부산대 도메인이 아닌 이메일로 인증 요청 시 400 에러를 반환한다.")
    void 부산대_도메인이_아닌_이메일로_인증_요청_시_에러를_반환한다() throws Exception {
        final EmailAuthRequest request = new EmailAuthRequest("test@gmail.com");

        willThrow(new MemberException(NOT_PUSAN_UNIVERSITY_EMAIL)).given(memberCommandService).signUpEmailAuth(any());

        mockMvc.perform(post("/sign-up/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("signup-auth-fail",
                        requestFields(
                                stringFieldWithPath("email", "잘못된 도메인의 이메일 (부산대 메일이 아님)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 인증 메일 발송 요청이 많으면 회원가입 이메일 인증 요청 시 503 에러를 반환한다.")
    void 인증_메일_발송_요청이_많으면_회원가입_이메일_인증_요청_시_에러를_반환한다() throws Exception {
        final EmailAuthRequest request = new EmailAuthRequest(member.getEmail());

        willThrow(new MemberException(EMAIL_AUTH_MAIL_BUSY)).given(memberCommandService).signUpEmailAuth(any());

        mockMvc.perform(post("/sign-up/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isServiceUnavailable())
                .andDo(document("signup-auth-mail-busy",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 정상적으로 회원가입 이메일 인증코드를 확인할 수 있다.")
    void 정상적으로_회원가입_이메일_인증코드를_확인할_수_있다() throws Exception {
        final EmailAuthConfirmRequest request = new EmailAuthConfirmRequest(member.getEmail(), "exampleCode");

        doNothing().when(memberCommandService).confirmSignUpEmailAuth(any());

        mockMvc.perform(patch("/sign-up/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("signup-auth-confirm",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일"),
                                stringFieldWithPath("authCode", "인증 코드")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 인증번호가 일치하지 않으면 400 에러를 반환한다.")
    void 인증번호가_일치하지_않으면_에러를_반환한다() throws Exception {
        final EmailAuthConfirmRequest request = new EmailAuthConfirmRequest(member.getEmail(), "wrong_code");

        willThrow(new MemberException(CANNOT_MATCH_EMAIL_AUTH_CODE)).given(memberCommandService)
                .confirmSignUpEmailAuth(any());

        mockMvc.perform(patch("/sign-up/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("signup-auth-confirm-fail",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일"),
                                stringFieldWithPath("authCode", "틀린 인증 코드")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 인증번호가 만료되면 400 에러를 반환한다.")
    void 인증번호가_만료되면_않으면_에러를_반환한다() throws Exception {
        final EmailAuthConfirmRequest request = new EmailAuthConfirmRequest(member.getEmail(), "expired_code");

        willThrow(new MemberException(CANNOT_VERIFY_EXPIRED_EMAIL_AUTH_CODE)).given(memberCommandService)
                .confirmSignUpEmailAuth(any());

        mockMvc.perform(patch("/sign-up/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("signup-auth-confirm-fail2",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일"),
                                stringFieldWithPath("authCode", "만료된 인증 코드")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 학생 회원가입은 정상적으로 이뤄진다.")
    void 학생_회원가입은_정상적으로_이뤄진다() throws Exception {
        final SignUpRequest request = new SignUpRequest(member.getName(), member.getStudentId(), member.getEmail(),
                "qwer123!", "STUDENT");

        doNothing().when(memberCommandService).signUp(any());

        mockMvc.perform(post("/sign-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andDo(document("signup",
                        requestFields(
                                stringFieldWithPath("name", "회원 이름"),
                                stringFieldWithPath("studentId", "회원의 학번"),
                                stringFieldWithPath("email", "회원의 이메일"),
                                stringFieldWithPath("password", "회원의 비밀번호"),
                                stringFieldWithPath("memberType", "회원 유형 (STUDENT, STAFF)")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 교직원 회원가입은 정상적으로 이뤄진다.")
    void 교직원_회원가입은_정상적으로_이뤄진다() throws Exception {
        final SignUpRequest request = new SignUpRequest(member.getName(), member.getStudentId(), member.getEmail(),
                "qwer123!", "STAFF");

        doNothing().when(memberCommandService).signUp(any());

        mockMvc.perform(post("/sign-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andDo(document("signup-staff",
                        requestFields(
                                stringFieldWithPath("name", "교직원 이름"),
                                stringFieldWithPath("studentId", "교직원의 교번"),
                                stringFieldWithPath("email", "교직원의 이메일"),
                                stringFieldWithPath("password", "교직원의 비밀번호"),
                                stringFieldWithPath("memberType", "회원 유형 (STUDENT, STAFF)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 교직원 회원가입 시 일치하는 교직원 정보가 없으면 400 에러를 반환한다.")
    void 교직원_회원가입_시_일치하는_교직원_정보가_없으면_에러를_반환한다() throws Exception {
        final SignUpRequest request = new SignUpRequest(member.getName(), member.getStudentId(), member.getEmail(),
                "qwer123!", "STAFF");

        willThrow(new MemberException(NOT_FOUND_STAFF_INFO)).given(memberCommandService).signUp(any());

        mockMvc.perform(post("/sign-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("signup-staff-fail",
                        requestFields(
                                stringFieldWithPath("name", "교직원 이름"),
                                stringFieldWithPath("studentId", "교직원의 교번"),
                                stringFieldWithPath("email", "교직원의 이메일"),
                                stringFieldWithPath("password", "교직원의 비밀번호"),
                                stringFieldWithPath("memberType", "회원 유형 (STUDENT, STAFF)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 회원 유형이 STUDENT, STAFF가 아니면 400 에러를 반환한다.")
    void 회원_유형이_STUDENT_STAFF가_아니면_에러를_반환한다() throws Exception {
        final SignUpRequest request = new SignUpRequest(member.getName(), member.getStudentId(), member.getEmail(),
                "qwer123!", "TEACHER");

        mockMvc.perform(post("/sign-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("signup-invalid-type",
                        requestFields(
                                stringFieldWithPath("name", "회원 이름"),
                                stringFieldWithPath("studentId", "회원의 학번"),
                                stringFieldWithPath("email", "회원의 이메일"),
                                stringFieldWithPath("password", "회원의 비밀번호"),
                                stringFieldWithPath("memberType", "잘못된 회원 유형 (STUDENT, STAFF 외의 값)")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 로그인은 정상적으로 이뤄진다.")
    void 유효한_요청이면_로그인은_정상적으로_이뤄진다() throws Exception {
        final SignInResponse response = new SignInResponse(member.getId(), member.getName(), "exampleToken",
                member.getRoles());
        final SignInRequest request = new SignInRequest(member.getEmail(), "qwer123!");

        when(memberCommandService.signIn(any())).thenReturn(response);

        mockMvc.perform(post("/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andDo(document("signin",
                        requestFields(
                                stringFieldWithPath("email", "로그인 이메일"),
                                stringFieldWithPath("password", "비밀번호 (영문+숫자+특수문자 조합)")
                        ),
                        responseFields(
                                numberFieldWithPath("memberId", "회원 고유 식별자"),
                                stringFieldWithPath("name", "회원 이름"),
                                stringFieldWithPath("token", "JWT 액세스 토큰"),
                                arrayFieldWithPath("types", "회원 권한 목록(회원, 관리자)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 가입되지 않은 이메일이거나 비밀번호가 일치하지 않으면 로그인할 수 없다.")
    void 가입되지_않은_이메일이거나_비밀번호가_일치하지_않으면_로그인할_수_없다() throws Exception {
        final SignInRequest request = new SignInRequest(member.getEmail(), "wrongPassword!");

        when(memberCommandService.signIn(any())).thenThrow(new MemberException(INVALID_EMAIL_OR_PASSWORD));

        mockMvc.perform(post("/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("signin-fail-invalid-email-or-password",
                        requestFields(
                                stringFieldWithPath("email", "로그인 이메일"),
                                stringFieldWithPath("password", "비밀번호")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 비밀번호 변경 이메일 인증 코드는 발송된다.")
    void 유효한_요청이면_비밀번호_변경_이메일_인증_코드는_발송된다() throws Exception {
        final EmailAuthRequest request = new EmailAuthRequest(member.getEmail());

        doNothing().when(memberCommandService).signInEmailAuth(any());

        mockMvc.perform(post("/sign-in/password-reset/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andDo(document("signin-auth",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 인증 메일 발송 요청이 많으면 비밀번호 변경 이메일 인증 요청 시 503 에러를 반환한다.")
    void 인증_메일_발송_요청이_많으면_비밀번호_변경_이메일_인증_요청_시_에러를_반환한다() throws Exception {
        final EmailAuthRequest request = new EmailAuthRequest(member.getEmail());

        willThrow(new MemberException(EMAIL_AUTH_MAIL_BUSY)).given(memberCommandService).signInEmailAuth(any());

        mockMvc.perform(post("/sign-in/password-reset/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isServiceUnavailable())
                .andDo(document("signin-auth-mail-busy",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 정상적으로 비밀번호 변경 이메일 인증코드를 확인할 수 있다.")
    void 정상적으로_비밀번호_변경_인증코드를_확인할_수_있다() throws Exception {
        final EmailAuthConfirmRequest request = new EmailAuthConfirmRequest(member.getEmail(), "exampleCode");

        doNothing().when(memberCommandService).confirmSignInEmailAuth(any());

        mockMvc.perform(patch("/sign-in/password-reset/email-auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("signin-auth-confirm",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일"),
                                stringFieldWithPath("authCode", "인증 코드")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 정상적으로 비밀번호는 변경된다.")
    void 유효한_요청이면_정상적으로_비밀번호는_변경된다() throws Exception {
        final PasswordUpdateRequest request = new PasswordUpdateRequest(member.getEmail(), "newPassword1!");

        doNothing().when(memberCommandService).updatePassword(request);

        mockMvc.perform(patch("/sign-in/password-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-password",
                        requestFields(
                                stringFieldWithPath("email", "가입 이메일"),
                                stringFieldWithPath("newPassword", "새로운 비밀번호")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 정상적으로 마이페이지에서 비밀번호는 변경된다.")
    void 유효한_요청이면_정상적으로_마이페이지에서_비밀번호는_변경된다() throws Exception {
        final PasswordUpdateMyPageRequest request = new PasswordUpdateMyPageRequest(member.getPassword(),
                "newPassword1!");

        doNothing().when(memberCommandService).updatePasswordInMyPage(member, request);

        mockMvc.perform(patch("/members/me/password-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-password-mypage",
                        requestFields(
                                stringFieldWithPath("password", "기존 비밀번호"),
                                stringFieldWithPath("newPassword", "새로운 비밀번호")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 입력한 기존 비밀번호가 저장된 비밀번호와 일치하지 않으면 비밀번호는 변경되지 않는다.")
    void 입력한_기존_비밀번호가_저장된_비밀번호와_일치하지_않으면_비밀번호는_변경되지_않는다() throws Exception {
        final PasswordUpdateMyPageRequest request = new PasswordUpdateMyPageRequest("wrongPassword!", "newPassword1!");

        willThrow(new MemberException(CANNOT_MATCH_PASSWORD)).given(memberCommandService)
                .updatePasswordInMyPage(any(), any());

        mockMvc.perform(patch("/members/me/password-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("update-password-mypage-fail",
                        requestFields(
                                stringFieldWithPath("password", "기존 비밀번호와 일치하지 않는 비밀번호"),
                                stringFieldWithPath("newPassword", "새로운 비밀번호")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 변경하려는 비밀번호가 기존 비밀번호와 일치하면 비밀번호는 변경되지 않는다.")
    void 변경하려는_비밀번호가_기존_비밀번호와_일치하면_비밀번호는_변경되지_않는다() throws Exception {
        final PasswordUpdateMyPageRequest request = new PasswordUpdateMyPageRequest(member.getPassword(),
                member.getPassword());

        willThrow(new MemberException(CANNOT_CHANGE_SAME_PASSWORD)).given(memberCommandService)
                .updatePasswordInMyPage(any(), any());

        mockMvc.perform(patch("/members/me/password-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("update-password-mypage-fail2",
                        requestFields(
                                stringFieldWithPath("password", "기존 비밀번호"),
                                stringFieldWithPath("newPassword", "기존 비밀번호와 동일한 비밀번호")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 회원이라면 정상적으로 가입 이메일을 찾을 수 있다.")
    void 회원이라면_정상적으로_가입_이메일을_찾을_수_있다() throws Exception {
        final EmailFindResponse response = new EmailFindResponse(member.getEmail());

        when(memberQueryService.getMyEmail(any())).thenReturn(response);

        mockMvc.perform(get("/sign-in/{studentId}/email-find", 1))
                .andExpect(status().isOk())
                .andDo(document("get-password",
                        pathParameters(
                                parameterWithName("studentId").description("가입 학번")
                        ),
                        responseFields(
                                stringFieldWithPath("email", "가입된 이메일")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 로컬 환경 리다이렉트 쿠키가 정상적으로 설정된다.")
    void 로컬_환경_리다이렉트_쿠키가_정상적으로_설정된다() throws Exception {
        mockMvc.perform(post("/oauth2/set-redirect"))
                .andExpect(status().isNoContent())
                .andDo(document("oauth2-set-redirect"));
    }

    @Test
    @DisplayName("[성공] 학번 수정이 정상적으로 이루어진다.")
    void 학번_수정이_정상적으로_이루어진다() throws Exception {
        final StudentIdUpdateRequest request = new StudentIdUpdateRequest("202512345");

        doNothing().when(memberCommandService).updateStudentId(any(), any());

        mockMvc.perform(patch("/members/me/student-id")
                        .header("Authorization", "Bearer exampleToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-student-id",
                        requestFields(
                                stringFieldWithPath("studentId", "변경할 학번")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 학번 수정이 불가능한 사용자면 400 에러를 반환한다.")
    void 학번_수정이_불가능한_사용자면_에러를_반환한다() throws Exception {
        final StudentIdUpdateRequest request = new StudentIdUpdateRequest("202512345");

        willThrow(new MemberException(CANNOT_UPDATE_STUDENT_ID))
                .given(memberCommandService).updateStudentId(any(), any());

        mockMvc.perform(patch("/members/me/student-id")
                        .header("Authorization", "Bearer exampleToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("update-student-id-fail",
                        requestFields(
                                stringFieldWithPath("studentId", "변경할 학번")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 메인 페이지 통계 요약을 정상적으로 조회할 수 있다.")
    void 메인_페이지_통계_요약을_정상적으로_조회할_수_있다() throws Exception {
        final StatisticsSummaryResponse response = new StatisticsSummaryResponse(100L, 42L, 128L, 5L);

        when(statisticsQueryService.getStatisticsSummary()).thenReturn(response);

        mockMvc.perform(get("/statistics/summary"))
                .andExpect(status().isOk())
                .andDo(document("statistics-summary",
                        responseFields(
                                numberFieldWithPath("totalMembers", "총 가입자 수"),
                                numberFieldWithPath("totalProjects", "등록된 프로젝트 수"),
                                numberFieldWithPath("totalLikes", "총 좋아요 수"),
                                numberFieldWithPath("totalContests", "진행된 대회 수")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 프로필 이미지를 조회한다.")
    void 프로필_이미지를_조회한다() throws Exception {
        // Given
        final ImageResponse response = new ImageResponse(new ByteArrayResource(testImage), "image/png");

        when(memberQueryService.getProfileImage(any())).thenReturn(response);

        // When & Then
        mockMvc.perform(get("/members/me/images/profile")
                        .header(HttpHeaders.AUTHORIZATION, memberAccessToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andDo(document("get-member-profile-image",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(회원)"))
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 프로필 이미지가 없으면 404를 반환한다.")
    void 프로필_이미지가_없으면_404를_반환한다() throws Exception {
        // Given
        when(memberQueryService.getProfileImage(any()))
                .thenThrow(new FileException(NOT_EXISTS_MATCHING_IMAGE_ID));

        // When & Then
        mockMvc.perform(get("/members/me/images/profile")
                        .header(HttpHeaders.AUTHORIZATION, memberAccessToken))
                .andExpect(status().isNotFound())
                .andDo(document("get-member-profile-image-fail-not-found",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(회원)"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 프로필 이미지를 변경한다.")
    void 프로필_이미지를_변경한다() throws Exception {
        // Given
        final MockMultipartFile image = new MockMultipartFile(
                "image",
                "profile.png",
                MediaType.IMAGE_PNG_VALUE,
                testImage
        );

        doNothing().when(memberCommandService).modifyProfileImage(any(), any());

        // When & Then
        mockMvc.perform(multipart("/members/me/images/profile")
                        .file(image)
                        .with(request -> {
                            request.setMethod("PATCH");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, memberAccessToken)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isNoContent())
                .andDo(document("modify-member-profile-image",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(회원)"))
                        ),
                        requestParts(
                                partWithName("image").description("변경할 프로필 이미지 (모든 이미지 형식 지원)")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 프로필 이미지를 삭제한다.")
    void 프로필_이미지를_삭제한다() throws Exception {
        // Given
        doNothing().when(memberCommandService).deleteProfileImage(any());

        // When & Then
        mockMvc.perform(delete("/members/me/images/profile")
                        .header(HttpHeaders.AUTHORIZATION, memberAccessToken))
                .andExpect(status().isNoContent())
                .andDo(document("delete-member-profile-image",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(회원)"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 회원 탈퇴가 정상적으로 이루어진다.")
    void 회원_탈퇴가_정상적으로_이루어진다() throws Exception {
        // Given
        doNothing().when(memberCommandService).withdraw(any());

        // When & Then
        mockMvc.perform(delete("/members/me")
                        .header(HttpHeaders.AUTHORIZATION, memberAccessToken))
                .andExpect(status().isNoContent())
                .andDo(document("withdraw-member",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(회원)"))
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 관리자가 회원 탈퇴 API로 본인 탈퇴하면 400을 반환한다.")
    void 관리자가_회원_탈퇴_API로_본인_탈퇴하면_400_에러를_반환한다() throws Exception {
        // Given
        willThrow(new MemberException(CANNOT_WITHDRAW_SELF))
                .given(memberCommandService).withdraw(any());

        // When & Then
        mockMvc.perform(delete("/members/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token"))
                .andExpect(status().isBadRequest())
                .andDo(document("withdraw-member-fail-admin",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 회원을 강제 탈퇴시킨다.")
    void 관리자가_회원을_강제_탈퇴시킨다() throws Exception {
        // Given
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(
                MemberWithdrawalReason.FRAUDULENT_USE, "동일 학번으로 다수 계정 생성 정황 확인");
        doNothing().when(memberCommandService).withdrawByAdmin(any(), any(), any());

        // When & Then
        mockMvc.perform(delete("/admin/members/{memberId}", 1L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("admin-withdraw-member",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("탈퇴시킬 회원 ID")
                        ),
                        requestFields(
                                stringFieldWithPath("reason", "탈퇴 사유 (USER_REQUEST: 사용자 요청, FRAUDULENT_USE: 부정 이용, DUPLICATE_ACCOUNT: 중복 계정, OPERATIONAL_CLEANUP: 운영상 정리, ETC: 기타)"),
                                stringFieldWithPath("detail", "상세 사유 (최대 500자, ETC 선택 시 필수)").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 기타 사유를 선택하고 상세 사유가 없으면 400을 반환한다.")
    void 기타_사유를_선택하고_상세_사유가_없으면_400_에러를_반환한다() throws Exception {
        // Given
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(MemberWithdrawalReason.ETC, " ");

        // When & Then
        mockMvc.perform(delete("/admin/members/{memberId}", 1L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-withdraw-member-fail-missing-etc-detail",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("탈퇴시킬 회원 ID")
                        ),
                        requestFields(
                                stringFieldWithPath("reason", "탈퇴 사유 (ETC)"),
                                stringFieldWithPath("detail", "상세 사유 (공백, 검증 실패 유도)").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원을 강제 탈퇴하면 404를 반환한다.")
    void 존재하지_않는_회원을_강제_탈퇴하면_에러를_반환한다() throws Exception {
        // Given
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(
                MemberWithdrawalReason.FRAUDULENT_USE, "동일 학번으로 다수 계정 생성 정황 확인");
        willThrow(new MemberException(NOT_FOUND_MEMBER))
                .given(memberCommandService).withdrawByAdmin(any(), any(), any());

        // When & Then
        mockMvc.perform(delete("/admin/members/{memberId}", 999L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andDo(document("admin-withdraw-member-fail-not-found",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("존재하지 않는 회원 ID")
                        ),
                        requestFields(
                                stringFieldWithPath("reason", "탈퇴 사유 (USER_REQUEST: 사용자 요청, FRAUDULENT_USE: 부정 이용, DUPLICATE_ACCOUNT: 중복 계정, OPERATIONAL_CLEANUP: 운영상 정리, ETC: 기타)"),
                                stringFieldWithPath("detail", "기타 사항").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 이미 탈퇴한 회원을 강제 탈퇴하면 409를 반환한다.")
    void 이미_탈퇴한_회원을_강제_탈퇴하면_409_에러를_반환한다() throws Exception {
        // Given
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(
                MemberWithdrawalReason.DUPLICATE_ACCOUNT, null);
        willThrow(new MemberException(ALREADY_WITHDRAWN_MEMBER))
                .given(memberCommandService).withdrawByAdmin(any(), any(), any());

        // When & Then
        mockMvc.perform(delete("/admin/members/{memberId}", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andDo(document("admin-withdraw-member-fail-already-withdrawn",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("이미 탈퇴한 회원 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 처리 중 관리자 권한이 해제되면 강제 탈퇴는 403을 반환한다.")
    void 처리_중_관리자_권한이_해제되면_강제_탈퇴는_403_에러를_반환한다() throws Exception {
        // Given
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(
                MemberWithdrawalReason.DUPLICATE_ACCOUNT, null);
        willThrow(new MemberException(NOT_ADMIN))
                .given(memberCommandService).withdrawByAdmin(any(), any(), any());

        // When & Then
        mockMvc.perform(delete("/admin/members/{memberId}", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andDo(document("admin-withdraw-member-fail-not-admin",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("탈퇴시킬 회원 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 관리자가 본인을 강제 탈퇴하면 400을 반환한다.")
    void 관리자가_본인을_강제_탈퇴하면_400_에러를_반환한다() throws Exception {
        // Given
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(
                MemberWithdrawalReason.USER_REQUEST, null);
        willThrow(new MemberException(CANNOT_WITHDRAW_SELF))
                .given(memberCommandService).withdrawByAdmin(any(), any(), any());

        // When & Then
        mockMvc.perform(delete("/admin/members/{memberId}", 1L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-withdraw-member-fail-self",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("요청한 관리자 본인의 회원 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 회원의 기본 역할 집합을 변경한다.")
    void 관리자가_회원의_기본_역할_집합을_변경한다() throws Exception {
        final MemberRolesChangeRequest request = new MemberRolesChangeRequest(
                Set.of(MemberRoleType.ROLE_학생),
                Set.of(MemberRoleType.ROLE_학생, MemberRoleType.ROLE_교수, MemberRoleType.ROLE_직원),
                false);
        doNothing().when(memberCommandService).changeRoles(any(), any(), any());

        mockMvc.perform(put("/admin/members/{memberId}/roles", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("admin-change-member-role",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("역할을 변경할 회원 ID")
                        ),
                        requestFields(
                                arrayFieldWithPath("currentRoles", "화면에 보이던 현재 기본 역할 전체. 관리자 전용 계정이면 빈 배열"),
                                arrayFieldWithPath("roles", "변경할 기본 역할 전체 (ROLE_학생, ROLE_교수, ROLE_직원, ROLE_외부멘토)"),
                                booleanFieldWithPath("releaseAssignments", "진행 중 대회에 역할 변경을 막는 배정이 있을 때 함께 해제할지 여부. 생략하면 false이며, false인데 막는 배정이 있으면 409").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 진행 중 대회 배정을 일괄 해제하며 회원의 역할을 변경한다.")
    void 관리자가_진행_중_대회_배정을_일괄_해제하며_회원의_역할을_변경한다() throws Exception {
        final MemberRolesChangeRequest request = new MemberRolesChangeRequest(
                Set.of(MemberRoleType.ROLE_학생, MemberRoleType.ROLE_교수),
                Set.of(MemberRoleType.ROLE_직원), true);
        doNothing().when(memberCommandService).changeRoles(any(), any(), any());

        mockMvc.perform(put("/admin/members/{memberId}/roles", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("admin-change-member-role-release-assignments"));
    }

    @Test
    @DisplayName("[실패] 회원의 현재 역할이 이미 변경되었으면 409를 반환한다.")
    void 회원의_현재_역할이_이미_변경되었으면_409_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-conflict", ROLE_CHANGE_CONFLICT,
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생),
                        Set.of(MemberRoleType.ROLE_학생, MemberRoleType.ROLE_교수), false),
                status().isConflict(), "현재 역할이 이미 변경된 회원 ID");
    }

    @Test
    @DisplayName("[실패] 관리자가 본인의 역할을 변경하면 400을 반환한다.")
    void 관리자가_본인의_역할을_변경하면_400_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-self", CANNOT_CHANGE_OWN_ROLE,
                new MemberRolesChangeRequest(Set.of(), Set.of(MemberRoleType.ROLE_학생), false),
                status().isBadRequest(), "요청한 관리자 본인의 회원 ID");
    }

    @Test
    @DisplayName("[실패] 관리자 권한을 기본 역할에 포함하면 400을 반환한다.")
    void 관리자_권한을_기본_역할에_포함하면_400_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-admin-role", ADMIN_ROLE_NOT_BASE_ROLE,
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생),
                        Set.of(MemberRoleType.ROLE_학생, MemberRoleType.ROLE_관리자), false),
                status().isBadRequest(), "직원 회원 ID");
    }

    @Test
    @DisplayName("[실패] 진행 중 대회에 새 역할로 유지할 수 없는 배정이 있으면 409를 반환한다.")
    void 진행_중_대회에_새_역할로_유지할_수_없는_배정이_있으면_409_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-blocked-by-assignment",
                ROLE_CHANGE_BLOCKED_BY_ASSIGNMENT,
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생, MemberRoleType.ROLE_교수),
                        Set.of(MemberRoleType.ROLE_직원), false),
                status().isConflict(), "진행 중 대회의 팀에 소속된 회원 ID");
    }

    @Test
    @DisplayName("[실패] 현재 역할과 같은 역할로 변경하면 400을 반환한다.")
    void 현재_역할과_같은_역할로_변경하면_400_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-same-role", SAME_ROLE,
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생),
                        Set.of(MemberRoleType.ROLE_학생), false),
                status().isBadRequest(), "역할을 변경할 회원 ID");
    }

    @Test
    @DisplayName("[실패] 처리 중 관리자 권한이 해제되면 역할 변경은 403을 반환한다.")
    void 처리_중_관리자_권한이_해제되면_역할_변경은_403_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-not-admin", NOT_ADMIN,
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생),
                        Set.of(MemberRoleType.ROLE_교수), false),
                status().isForbidden(), "역할을 변경할 회원 ID");
    }

    @Test
    @DisplayName("[실패] 탈퇴한 회원의 역할을 변경하면 409를 반환한다.")
    void 탈퇴한_회원의_역할을_변경하면_409_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-withdrawn", WITHDRAWN_MEMBER_NOT_MODIFIABLE,
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생),
                        Set.of(MemberRoleType.ROLE_교수), false),
                status().isConflict(), "탈퇴한 회원 ID");
    }

    @Test
    @DisplayName("[실패] 임시 계정의 역할을 변경하면 400을 반환한다.")
    void 임시_계정의_역할을_변경하면_400_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-fake-member", FAKE_MEMBER_NOT_MANAGEABLE,
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생),
                        Set.of(MemberRoleType.ROLE_교수), false),
                status().isBadRequest(), "임시 계정 회원 ID");
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 역할을 변경하면 404를 반환한다.")
    void 존재하지_않는_회원의_역할을_변경하면_404_에러를_반환한다() throws Exception {
        documentRoleChangeFailure("admin-change-member-role-fail-not-found", NOT_FOUND_MEMBER,
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생),
                        Set.of(MemberRoleType.ROLE_교수), false),
                status().isNotFound(), "존재하지 않는 회원 ID");
    }

    @Test
    @DisplayName("[실패] 변경할 역할 집합이 비어 있으면 400을 반환한다.")
    void 변경할_역할_집합이_비어_있으면_400_에러를_반환한다() throws Exception {
        final MemberRolesChangeRequest request =
                new MemberRolesChangeRequest(Set.of(MemberRoleType.ROLE_학생), Set.of(), false);

        mockMvc.perform(put("/admin/members/{memberId}/roles", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-change-member-role-fail-missing-new-role",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("역할을 변경할 회원 ID")
                        ),
                        requestFields(
                                arrayFieldWithPath("currentRoles", "회원의 현재 기본 역할 전체"),
                                arrayFieldWithPath("roles", "변경할 역할 (빈 배열, 검증 실패 유도)"),
                                booleanFieldWithPath("releaseAssignments", "막는 배정 일괄 해제 여부").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 회원의 관리 권한을 변경한다.")
    void 관리자가_회원의_관리_권한을_변경한다() throws Exception {
        // Given
        final AdminPermissionChangeRequest request = new AdminPermissionChangeRequest(true);
        doNothing().when(memberCommandService).changeAdminPermission(any(), any(), any());

        // When & Then
        mockMvc.perform(patch("/admin/members/{memberId}/admin-permission", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("admin-change-admin-permission",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("관리 권한을 변경할 회원 ID")
                        ),
                        requestFields(
                                booleanFieldWithPath("isAdmin", "true면 부여, false면 회수")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 요청한 관리 권한 상태와 같으면 409를 반환한다.")
    void 요청한_관리_권한_상태와_같으면_409_에러를_반환한다() throws Exception {
        documentAdminPermissionFailure("admin-change-admin-permission-fail-unchanged", ADMIN_PERMISSION_UNCHANGED,
                status().isConflict(), "이미 요청한 상태인 회원 ID");
    }

    @Test
    @DisplayName("[실패] 기본 역할이 없는 회원의 관리 권한을 회수하면 400을 반환한다.")
    void 기본_역할이_없는_회원의_관리_권한을_회수하면_400_에러를_반환한다() throws Exception {
        documentAdminPermissionFailure("admin-change-admin-permission-fail-base-role-required", BASE_ROLE_REQUIRED,
                status().isBadRequest(), "기본 역할이 없는 관리자 회원 ID");
    }

    @Test
    @DisplayName("[실패] 관리자가 본인의 관리 권한을 변경하면 400을 반환한다.")
    void 관리자가_본인의_관리_권한을_변경하면_400_에러를_반환한다() throws Exception {
        documentAdminPermissionFailure("admin-change-admin-permission-fail-self", CANNOT_CHANGE_OWN_ADMIN_PERMISSION,
                status().isBadRequest(), "요청한 관리자 본인의 회원 ID");
    }

    @Test
    @DisplayName("[실패] 처리 중 관리자 권한이 해제되면 관리 권한 변경은 403을 반환한다.")
    void 처리_중_관리자_권한이_해제되면_관리_권한_변경은_403_에러를_반환한다() throws Exception {
        documentAdminPermissionFailure("admin-change-admin-permission-fail-not-admin", NOT_ADMIN,
                status().isForbidden(), "관리 권한을 변경할 회원 ID");
    }

    @Test
    @DisplayName("[실패] 탈퇴한 회원의 관리 권한을 변경하면 409를 반환한다.")
    void 탈퇴한_회원의_관리_권한을_변경하면_409_에러를_반환한다() throws Exception {
        documentAdminPermissionFailure("admin-change-admin-permission-fail-withdrawn",
                WITHDRAWN_MEMBER_ADMIN_PERMISSION_NOT_MODIFIABLE,
                status().isConflict(), "탈퇴한 회원 ID");
    }

    @Test
    @DisplayName("[실패] 임시 계정의 관리 권한을 변경하면 400을 반환한다.")
    void 임시_계정의_관리_권한을_변경하면_400_에러를_반환한다() throws Exception {
        documentAdminPermissionFailure("admin-change-admin-permission-fail-fake-member",
                FAKE_MEMBER_ADMIN_PERMISSION_NOT_MANAGEABLE,
                status().isBadRequest(), "임시 계정 회원 ID");
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 관리 권한을 변경하면 404를 반환한다.")
    void 존재하지_않는_회원의_관리_권한을_변경하면_404_에러를_반환한다() throws Exception {
        documentAdminPermissionFailure("admin-change-admin-permission-fail-not-found", NOT_FOUND_MEMBER,
                status().isNotFound(), "존재하지 않는 회원 ID");
    }

    @Test
    @DisplayName("[실패] isAdmin이 없으면 관리 권한 변경은 400을 반환한다.")
    void isAdmin이_없으면_관리_권한_변경은_400_에러를_반환한다() throws Exception {
        mockMvc.perform(patch("/admin/members/{memberId}/admin-permission", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-change-admin-permission-fail-missing-is-admin",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("관리 권한을 변경할 회원 ID")
                        )
                ));
    }

    private void documentAdminPermissionFailure(final String identifier, final MemberExceptionType exceptionType,
                                                final ResultMatcher expectedStatus,
                                                final String memberIdDescription) throws Exception {
        willThrow(new MemberException(exceptionType))
                .given(memberCommandService).changeAdminPermission(any(), any(), any());

        mockMvc.perform(patch("/admin/members/{memberId}/admin-permission", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminPermissionChangeRequest(false))))
                .andExpect(expectedStatus)
                .andDo(document(identifier,
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description(memberIdDescription)
                        )
                ));
    }

    private void documentRoleChangeFailure(final String identifier, final MemberExceptionType exceptionType,
                                           final MemberRolesChangeRequest request, final ResultMatcher expectedStatus,
                                           final String memberIdDescription) throws Exception {
        willThrow(new MemberException(exceptionType))
                .given(memberCommandService).changeRoles(any(), any(), any());

        mockMvc.perform(put("/admin/members/{memberId}/roles", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(expectedStatus)
                .andDo(document(identifier,
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description(memberIdDescription)
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 기타 사항이 500자를 초과하면 400을 반환한다.")
    void 기타사항이_500자를_초과하면_400_에러를_반환한다() throws Exception {
        // Given
        final String tooLongDetail = "a".repeat(501);
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(
                MemberWithdrawalReason.FRAUDULENT_USE, tooLongDetail);

        // When & Then
        mockMvc.perform(delete("/admin/members/{memberId}", 1L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-withdraw-member-fail-invalid-detail",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("탈퇴시킬 회원 ID")
                        ),
                        requestFields(
                                stringFieldWithPath("reason", "탈퇴 사유 (USER_REQUEST: 사용자 요청, FRAUDULENT_USE: 부정 이용, DUPLICATE_ACCOUNT: 중복 계정, OPERATIONAL_CLEANUP: 운영상 정리, ETC: 기타)"),
                                stringFieldWithPath("detail", "기타 사항 (500자 초과)").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 탈퇴 사유가 없으면 400을 반환한다.")
    void 탈퇴_사유가_없으면_400_에러를_반환한다() throws Exception {
        // Given
        final ForceDeleteMemberRequest request = new ForceDeleteMemberRequest(null, "사유 누락 테스트");

        // When & Then
        mockMvc.perform(delete("/admin/members/{memberId}", 1L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-withdraw-member-fail-missing-reason",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("탈퇴시킬 회원 ID")
                        ),
                        requestFields(
                                stringFieldWithPath("reason", "탈퇴 사유 (누락, 검증 실패 유도)").optional(),
                                stringFieldWithPath("detail", "기타 사항").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 나의 프로젝트 목록을 조회할 수 있다.")
    void 나의_프로젝트_목록을_조회할_수_있다() throws Exception {
        final List<MyProjectResponse> responses = List.of(
                new MyProjectResponse(
                        1L, "제6회창의융합해커톤대회", 10L, "PNUops", "SW성과관리시스템", "AI/빅데이터",
                        List.of(new AwardInfo("대상", "#FF0000"))
                ),
                new MyProjectResponse(
                        2L, "제5회창의융합해커톤대회", 22L, "해커톤의신", "PNUDataKing", null,
                        List.of()
                )
        );

        when(memberQueryService.getMyProjects(any())).thenReturn(responses);

        mockMvc.perform(get("/members/me/projects")
                        .header("Authorization", "Bearer exampleToken"))
                .andExpect(status().isOk())
                .andDo(document("get-my-projects",
                        responseFields(
                                numberFieldWithPath("[].contestId", "대회 ID"),
                                stringFieldWithPath("[].contestName", "대회명"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                stringFieldWithPath("[].teamName", "팀명"),
                                stringFieldWithPath("[].projectName", "프로젝트명"),
                                stringFieldWithPath("[].trackName", "트랙(분과)명").optional(),
                                arrayFieldWithPath("[].awards", "수상 내역 리스트"),
                                stringFieldWithPath("[].awards[].awardName", "수상명"),
                                stringFieldWithPath("[].awards[].awardColor", "수상 색상")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 나의 투표 기록을 조회할 수 있다.")
    void 나의_투표_기록을_조회할_수_있다() throws Exception {
        final List<MyVoteResponse> responses = List.of(
                new MyVoteResponse(1L, "제6회창의융합해커톤대회", 5L, "Team Alpha", "알파 프로젝트"),
                new MyVoteResponse(1L, "제6회창의융합해커톤대회", 12L, "Team Beta", "베타 프로젝트")
        );

        when(memberQueryService.getMyVotes(any())).thenReturn(responses);

        mockMvc.perform(get("/members/me/votes")
                        .header("Authorization", "Bearer exampleToken"))
                .andExpect(status().isOk())
                .andDo(document("get-my-votes",
                        responseFields(
                                numberFieldWithPath("[].contestId", "대회 ID"),
                                stringFieldWithPath("[].contestName", "대회명"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                stringFieldWithPath("[].teamName", "팀명"),
                                stringFieldWithPath("[].projectName", "프로젝트명")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 로그인한 사용자의 계정 정보를 조회할 수 있다.")
    void 로그인한_사용자의_계정_정보를_조회할_수_있다() throws Exception {
        final AccountInfoResponse response = new AccountInfoResponse(member.getName(), member.getEmail(), null, true);

        when(memberQueryService.getAccountInfo(any())).thenReturn(response);

        mockMvc.perform(get("/members/me")
                        .header("Authorization", "Bearer exampleToken"))
                .andExpect(status().isOk())
                .andDo(document("get-account-info",
                        responseFields(
                                stringFieldWithPath("name", "이름"),
                                stringFieldWithPath("email", "이메일"),
                                stringFieldWithPath("githubUrl", "GitHub 링크").optional(),
                                booleanFieldWithPath("isProfilePublic", "프로필 공개 여부")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] GitHub 링크를 정상적으로 수정할 수 있다.")
    void GitHub_링크를_정상적으로_수정할_수_있다() throws Exception {
        final GithubUrlUpdateRequest request = new GithubUrlUpdateRequest("https://github.com/hongjiyeon");

        doNothing().when(memberCommandService).updateGithubUrl(any(), any());

        mockMvc.perform(patch("/members/me/github-url")
                        .header("Authorization", "Bearer exampleToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-github-url",
                        requestFields(
                                stringFieldWithPath("githubUrl", "GitHub URL").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 프로필 공개 여부를 정상적으로 변경할 수 있다.")
    void 프로필_공개_여부를_정상적으로_변경할_수_있다() throws Exception {
        final ProfileVisibilityUpdateRequest request = new ProfileVisibilityUpdateRequest(true);

        doNothing().when(memberCommandService).updateProfileVisibility(any(), any());

        mockMvc.perform(patch("/members/me/profile-visibility")
                        .header("Authorization", "Bearer exampleToken")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-profile-visibility",
                        requestFields(
                                booleanFieldWithPath("isProfilePublic", "프로필 공개 여부")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 나의 댓글 목록을 조회할 수 있다.")
    void 나의_댓글_목록을_조회할_수_있다() throws Exception {
        final List<MyCommentResponse> content = List.of(
                new MyCommentResponse(
                        new CommentInfo(1L, "인정합니다.", of(2026, 1, 1, 0, 0), "홍지연"),
                        new ProjectInfo(1L, "제6회창의융합해커톤대회", "해커톤", "창업트랙", 5L, "TeamName", "Project Name",
                                "Artify는 일상 속 모든 순간을 예술로 재해석하는 크리에이티브 플랫폼입니다.")
                )
        );
        final Page<MyCommentResponse> page = new PageImpl<>(content,
                PageRequest.of(0, 10, Sort.by(DESC, "createdAt")), 1);

        when(memberQueryService.getMyComments(any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(page);

        mockMvc.perform(get("/members/me/comments")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN)
                        .param("sort", "latest")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andDo(document("get-my-comments",
                        queryParameters(
                                parameterWithName("sort").description("정렬 기준 (latest, oldest)").optional(),
                                parameterWithName("startDate").description("조회 시작일 (yyyy-MM-dd)").optional(),
                                parameterWithName("endDate").description("조회 종료일 (yyyy-MM-dd)").optional(),
                                parameterWithName("page").description("페이지 번호 (0부터 시작)").optional(),
                                parameterWithName("size").description("페이지 크기").optional()
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken}")
                        ),
                        responseFields(
                                arrayFieldWithPath("content[]", "댓글 목록"),
                                numberFieldWithPath("content[].comment.commentId", "댓글 ID"),
                                stringFieldWithPath("content[].comment.content", "댓글 내용"),
                                dateTimeFieldWithPath("content[].comment.createdAt", "작성 일시"),
                                stringFieldWithPath("content[].comment.memberName", "작성자 이름"),
                                numberFieldWithPath("content[].project.contestId", "대회 ID"),
                                stringFieldWithPath("content[].project.contestName", "대회명"),
                                stringFieldWithPath("content[].project.categoryName", "카테고리명"),
                                stringFieldWithPath("content[].project.trackName", "트랙명"),
                                numberFieldWithPath("content[].project.teamId", "팀 ID"),
                                stringFieldWithPath("content[].project.teamName", "팀명"),
                                stringFieldWithPath("content[].project.projectName", "프로젝트명"),
                                stringFieldWithPath("content[].project.overview", "프로젝트 설명 (최대 100자)"),
                                subsectionFieldWithPath("pageable", "페이지 정보"),
                                booleanFieldWithPath("last", "마지막 페이지 여부"),
                                numberFieldWithPath("totalPages", "전체 페이지 수"),
                                numberFieldWithPath("totalElements", "전체 요소 수"),
                                booleanFieldWithPath("first", "첫 페이지 여부"),
                                numberFieldWithPath("size", "페이지 크기"),
                                numberFieldWithPath("number", "현재 페이지 번호"),
                                subsectionFieldWithPath("sort", "정렬 정보"),
                                numberFieldWithPath("numberOfElements", "현재 페이지 요소 수"),
                                booleanFieldWithPath("empty", "비어있는 페이지 여부")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 날짜 범위가 불완전하면 나의 댓글 조회 시 400 에러를 반환한다.")
    void 날짜_범위가_불완전하면_나의_댓글_조회_시_에러를_반환한다() throws Exception {
        willThrow(new MemberException(INVALID_DATE_RANGE))
                .given(memberQueryService).getMyComments(any(), any(), any(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/members/me/comments")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN)
                        .param("startDate", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andDo(document("get-my-comments-fail-date-range"));
    }

    @Test
    @DisplayName("[성공] 최근 좋아요한 프로젝트 미리보기를 조회할 수 있다.")
    void 최근_좋아요한_프로젝트_미리보기를_조회할_수_있다() throws Exception {
        final List<MyLikePreviewResponse> responses = List.of(
                new MyLikePreviewResponse(3L, "Team Gamma", 1L, "감마 프로젝트", "제6회창의융합해커톤대회"),
                new MyLikePreviewResponse(7L, "Team Delta", 2L, "델타 프로젝트", "제5회창의융합해커톤대회"),
                new MyLikePreviewResponse(15L, "Team Epsilon", 2L, "엡실론 프로젝트", "제5회창의융합해커톤대회")
        );

        when(memberQueryService.getMyLikePreview(any())).thenReturn(responses);

        mockMvc.perform(get("/members/me/likes/preview")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-my-like-preview",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken}")
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "좋아요 미리보기 목록 (최대 3개)"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                stringFieldWithPath("[].teamName", "팀명"),
                                numberFieldWithPath("[].contestId", "대회 ID"),
                                stringFieldWithPath("[].projectName", "프로젝트명"),
                                stringFieldWithPath("[].contestName", "대회명")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 이메일로 회원을 검색할 수 있다.")
    void 관리자가_이메일로_회원을_검색할_수_있다() throws Exception {
        final List<MemberSearchResponse> responses = List.of(
                new MemberSearchResponse(1L, "김철수", "kim1@pusan.ac.kr",
                        List.of(MemberRoleType.ROLE_학생, MemberRoleType.ROLE_교수)),
                new MemberSearchResponse(2L, "김영희", "kim2@pusan.ac.kr",
                        List.of(MemberRoleType.ROLE_교수))
        );

        when(memberQueryService.getMembersByKeyword(any(), any())).thenReturn(responses);

        mockMvc.perform(get("/admin/members/search")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("keyword", "kim")
                        .param("roleType", "ROLE_학생"))
                .andExpect(status().isOk())
                .andDo(document("admin-search-members",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        queryParameters(
                                parameterWithName("keyword").description("검색할 이메일 (앞부분 일치, 대소문자 무시). 누락/빈값이면 빈 배열 반환")
                                        .optional(),
                                parameterWithName("roleType").description(
                                        "역할 필터 (ROLE_학생, ROLE_관리자, ROLE_교수, ROLE_직원, ROLE_외부멘토). 미지정 시 전체").optional()
                        ),
                        responseFields(
                                numberFieldWithPath("[].memberId", "회원 ID"),
                                stringFieldWithPath("[].name", "회원 이름"),
                                stringFieldWithPath("[].email", "회원 이메일"),
                                arrayFieldWithPath("[].roles", "회원의 전체 역할 (ROLE_학생, ROLE_관리자, ROLE_교수, ROLE_직원, ROLE_외부멘토)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 유효하지 않은 역할 값으로 검색하면 400 에러를 반환한다.")
    void 유효하지_않은_역할_값으로_검색하면_에러를_반환한다() throws Exception {
        willThrow(new MemberException(INVALID_ROLE_TYPE))
                .given(memberQueryService).getMembersByKeyword(any(), any());

        mockMvc.perform(get("/admin/members/search")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("keyword", "kim")
                        .param("roleType", "ROLE_없음"))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-search-members-fail-invalid-role",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        queryParameters(
                                parameterWithName("keyword").description("검색할 이메일").optional(),
                                parameterWithName("roleType").description("유효하지 않은 역할 값").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 일반 회원 목록을 조회한다.")
    void 관리자가_일반_회원_목록을_조회한다() throws Exception {
        final List<AdminMemberResponse> content = List.of(
                new AdminMemberResponse(3L, "김철수", "202412345", "chulsoo@pusan.ac.kr",
                        List.of(MemberRoleType.ROLE_관리자, MemberRoleType.ROLE_학생), MemberStatus.ACTIVE,
                        LocalDateTime.of(2026, 4, 24, 10, 0)),
                new AdminMemberResponse(1L, "홍길동", null, "gildong@pusan.ac.kr",
                        List.of(), MemberStatus.WITHDRAWN, LocalDateTime.of(2026, 3, 9, 9, 30))
        );
        final Page<AdminMemberResponse> page = new PageImpl<>(content, PageRequest.of(0, 20), 2);
        when(memberQueryService.getAdminMembers(any(), any(), any(), anyInt(), anyInt())).thenReturn(page);

        mockMvc.perform(get("/admin/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("keyword", "pusan")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andDo(document("admin-get-members",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        queryParameters(
                                parameterWithName("keyword").description("이름·학번·이메일 부분 일치 검색어 (대소문자 무시). 미지정 시 전체").optional(),
                                parameterWithName("roleType").description("OPUS 역할 필터 (ROLE_학생, ROLE_관리자, ROLE_교수, ROLE_직원, ROLE_외부멘토). 미지정 시 전체").optional(),
                                parameterWithName("status").description("계정 상태 필터 (ACTIVE, WITHDRAWN). 미지정 시 전체").optional(),
                                parameterWithName("page").description("페이지 번호 (0 이상, 기본값 0)").optional(),
                                parameterWithName("size").description("페이지 크기 (1~100, 기본값 20)").optional()
                        ),
                        responseFields(
                                arrayFieldWithPath("content[]", "회원 목록 (가입일 최신순, 임시 계정 제외)"),
                                numberFieldWithPath("content[].memberId", "회원 ID"),
                                stringFieldWithPath("content[].name", "회원 이름"),
                                stringFieldWithPath("content[].studentId", "학번 (소셜 가입 후 미입력 시 null)").optional(),
                                stringFieldWithPath("content[].email", "회원 이메일"),
                                arrayFieldWithPath("content[].roles", "기본 역할과 관리 권한(ROLE_관리자) 목록, id 순서 (탈퇴 회원은 역할이 삭제되어 빈 배열)"),
                                stringFieldWithPath("content[].status", "계정 상태 (ACTIVE: 활성, WITHDRAWN: 탈퇴)"),
                                dateTimeFieldWithPath("content[].createdAt", "가입일시"),
                                subsectionFieldWithPath("pageable", "페이지 정보"),
                                booleanFieldWithPath("last", "마지막 페이지 여부"),
                                numberFieldWithPath("totalPages", "전체 페이지 수"),
                                numberFieldWithPath("totalElements", "전체 요소 수"),
                                booleanFieldWithPath("first", "첫 페이지 여부"),
                                numberFieldWithPath("size", "페이지 크기"),
                                numberFieldWithPath("number", "현재 페이지 번호"),
                                subsectionFieldWithPath("sort", "정렬 정보"),
                                numberFieldWithPath("numberOfElements", "현재 페이지 요소 수"),
                                booleanFieldWithPath("empty", "비어있는 페이지 여부")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 유효하지 않은 계정 상태로 회원 목록을 조회하면 400을 반환한다.")
    void 유효하지_않은_계정_상태로_회원_목록을_조회하면_400_에러를_반환한다() throws Exception {
        willThrow(new MemberException(INVALID_MEMBER_STATUS))
                .given(memberQueryService).getAdminMembers(any(), any(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/admin/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("status", "DELETED"))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-get-members-fail-invalid-status",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        queryParameters(
                                parameterWithName("status").description("유효하지 않은 계정 상태 값")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 유효하지 않은 역할로 회원 목록을 조회하면 400을 반환한다.")
    void 유효하지_않은_역할로_회원_목록을_조회하면_400_에러를_반환한다() throws Exception {
        willThrow(new MemberException(INVALID_ROLE_TYPE))
                .given(memberQueryService).getAdminMembers(any(), any(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/admin/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("roleType", "ROLE_없음"))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-get-members-fail-invalid-role",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        queryParameters(
                                parameterWithName("roleType").description("유효하지 않은 역할 값")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 범위를 벗어난 page 또는 size로 회원 목록을 조회하면 400을 반환한다.")
    void 범위를_벗어난_page_또는_size로_회원_목록을_조회하면_400_에러를_반환한다() throws Exception {
        mockMvc.perform(get("/admin/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("page", "-1")
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-get-members-fail-invalid-page",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        queryParameters(
                                parameterWithName("page").description("범위를 벗어난 페이지 번호"),
                                parameterWithName("size").description("범위를 벗어난 페이지 크기")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] size가 0이면 회원 목록 조회는 400을 반환한다.")
    void size가_0이면_회원_목록_조회는_400_에러를_반환한다() throws Exception {
        mockMvc.perform(get("/admin/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[성공] size가 100이면 회원 목록을 조회한다.")
    void size가_100이면_회원_목록을_조회한다() throws Exception {
        when(memberQueryService.getAdminMembers(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 100), 0));

        mockMvc.perform(get("/admin/members")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("size", "100"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("[성공] 관리자가 활동·탈퇴 회원 수를 조회한다.")
    void 관리자가_활동_탈퇴_회원_수를_조회한다() throws Exception {
        when(memberQueryService.getAdminMemberSummary()).thenReturn(new AdminMemberSummaryResponse(300L, 5L));

        mockMvc.perform(get("/admin/members/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token"))
                .andExpect(status().isOk())
                .andDo(document("admin-get-member-summary",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        responseFields(
                                numberFieldWithPath("activeCount", "활동 사용자 수 (임시 계정 제외)"),
                                numberFieldWithPath("withdrawnCount", "탈퇴 사용자 수 (임시 계정 제외)")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 최근 관리 이력을 조회한다.")
    void 관리자가_최근_관리_이력을_조회한다() throws Exception {
        final List<AdminRecentActivityResponse> response = List.of(
                new AdminRecentActivityResponse(12L, AdminActivityType.MEMBER_ROLES_CHANGED, "관리자",
                        AdminActivityTargetType.MEMBER, "홍길동", null, null,
                        "홍길동님의 역할이 학생에서 학생, 교수로 변경됨", LocalDateTime.of(2026, 11, 19, 14, 30)),
                new AdminRecentActivityResponse(11L, AdminActivityType.ADMIN_PERMISSION_GRANTED, "관리자",
                        AdminActivityTargetType.MEMBER, "김철수", null, null,
                        "김철수님에게 관리자 권한이 부여됨", LocalDateTime.of(2026, 11, 19, 13, 5)));
        when(memberQueryService.getRecentAdminActivities()).thenReturn(response);

        mockMvc.perform(get("/admin/dashboard/recent-activities")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token"))
                .andExpect(status().isOk())
                .andDo(document("admin-get-recent-activities",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        responseFields(
                                numberFieldWithPath("[].id", "관리 이력 ID"),
                                stringFieldWithPath("[].type", "작업 종류 (MEMBER_ROLES_CHANGED: 역할 변경, ADMIN_PERMISSION_GRANTED: 관리자 권한 부여, ADMIN_PERMISSION_REVOKED: 관리자 권한 회수, MEMBER_WITHDRAWN_BY_ADMIN: 관리자 탈퇴 처리)"),
                                stringFieldWithPath("[].actorName", "작업을 수행한 관리자 이름 (작업 시점 기준)"),
                                stringFieldWithPath("[].targetType", "작업 대상 종류 (MEMBER: 회원)"),
                                stringFieldWithPath("[].targetName", "작업 대상 이름 (작업 시점 기준)"),
                                numberFieldWithPath("[].contestId", "대회 ID. 서비스 전역 작업이면 null").optional(),
                                stringFieldWithPath("[].contestName", "대회명. 서비스 전역 작업이거나 대회가 삭제되었으면 null").optional(),
                                stringFieldWithPath("[].summary", "작업 요약 문구"),
                                dateTimeFieldWithPath("[].createdAt", "작업 처리 시각")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 탈퇴 회원의 탈퇴 내역을 조회한다.")
    void 관리자가_탈퇴_회원의_탈퇴_내역을_조회한다() throws Exception {
        final MemberWithdrawalResponse response = new MemberWithdrawalResponse(
                3L, "홍길동", null, "gildong@pusan.ac.kr",
                MemberWithdrawalReason.DUPLICATE_ACCOUNT, "동일인 중복 가입 확인",
                LocalDateTime.of(2026, 10, 10, 18, 8),
                new MemberWithdrawalResponse.ProcessedAdmin(1L, "관리자"));
        when(memberQueryService.getWithdrawal(any())).thenReturn(response);

        mockMvc.perform(get("/admin/members/{memberId}/withdrawal", 3L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token"))
                .andExpect(status().isOk())
                .andDo(document("admin-get-member-withdrawal",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("탈퇴 회원 ID")
                        ),
                        responseFields(
                                numberFieldWithPath("memberId", "회원 ID"),
                                stringFieldWithPath("name", "회원 이름"),
                                stringFieldWithPath("studentId", "학번 (미입력 시 null)").optional(),
                                stringFieldWithPath("email", "회원 이메일"),
                                stringFieldWithPath("reason", "탈퇴 사유 (USER_REQUEST: 사용자 요청, FRAUDULENT_USE: 부정 이용, DUPLICATE_ACCOUNT: 중복 계정, OPERATIONAL_CLEANUP: 운영상 정리, ETC: 기타). 탈퇴 이력이 없으면 null").optional(),
                                stringFieldWithPath("detail", "상세 사유 (내부 운영 메모)").optional(),
                                dateTimeFieldWithPath("withdrawnAt", "탈퇴 처리 시각. 탈퇴 이력이 없으면 null").optional(),
                                subsectionFieldWithPath("processedBy", "수행 관리자. 본인 탈퇴이거나 탈퇴 이력이 없으면 null").optional(),
                                numberFieldWithPath("processedBy.memberId", "수행 관리자 회원 ID").optional(),
                                stringFieldWithPath("processedBy.name", "수행 관리자 이름").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 탈퇴하지 않은 회원의 탈퇴 내역을 조회하면 400을 반환한다.")
    void 탈퇴하지_않은_회원의_탈퇴_내역을_조회하면_400_에러를_반환한다() throws Exception {
        willThrow(new MemberException(NOT_WITHDRAWN_MEMBER))
                .given(memberQueryService).getWithdrawal(any());

        mockMvc.perform(get("/admin/members/{memberId}/withdrawal", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token"))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-get-member-withdrawal-fail-not-withdrawn",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("탈퇴하지 않은 회원 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 탈퇴 내역을 조회하면 404를 반환한다.")
    void 존재하지_않는_회원의_탈퇴_내역을_조회하면_404_에러를_반환한다() throws Exception {
        willThrow(new MemberException(NOT_FOUND_MEMBER))
                .given(memberQueryService).getWithdrawal(any());

        mockMvc.perform(get("/admin/members/{memberId}/withdrawal", 999L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token"))
                .andExpect(status().isNotFound())
                .andDo(document("admin-get-member-withdrawal-fail-not-found",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("존재하지 않는 회원 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 역할 변경을 막는 진행 중 대회 배정을 조회한다.")
    void 관리자가_역할_변경을_막는_진행_중_대회_배정을_조회한다() throws Exception {
        final RoleChangeBlockersResponse response = new RoleChangeBlockersResponse(
                List.of(new RoleChangeBlockersResponse.TeamMembership(
                        1L, "2026 창의융합 해커톤", 10L, "팀 옵스", "옵스 프로젝트", true)),
                List.of(new RoleChangeBlockersResponse.StaffAssignment(1L, "2026 창의융합 해커톤", 5L,
                        List.of(new RoleChangeBlockersResponse.AssignedTeam(
                                10L, "팀 옵스", "옵스 프로젝트")))));
        when(memberQueryService.getRoleChangeBlockers(any(), any())).thenReturn(response);

        mockMvc.perform(get("/admin/members/{memberId}/role-change-blockers", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("roles", "ROLE_직원"))
                .andExpect(status().isOk())
                .andDo(document("admin-get-role-change-blockers",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "(관리자)"))
                        ),
                        pathParameters(
                                parameterWithName("memberId").description("역할을 변경할 회원 ID")
                        ),
                        queryParameters(
                                parameterWithName("roles").description(
                                        "변경 후 기본 역할 전체 (ROLE_학생, ROLE_교수, ROLE_직원, ROLE_외부멘토). 여러 값 전달 가능")
                        ),
                        responseFields(
                                arrayFieldWithPath("teams", "학생 역할 제거를 막는 진행 중 대회의 팀 소속"),
                                numberFieldWithPath("teams[].contestId", "대회 ID"),
                                stringFieldWithPath("teams[].contestName", "대회 이름"),
                                numberFieldWithPath("teams[].teamId", "팀 ID"),
                                stringFieldWithPath("teams[].teamName", "팀 이름").optional(),
                                stringFieldWithPath("teams[].projectName", "프로젝트 이름").optional(),
                                booleanFieldWithPath("teams[].isLeader", "팀장 여부. 해제하면 팀장이 없는 팀이 됩니다."),
                                arrayFieldWithPath("staffAssignments", "마지막 교수·외부멘토 역할 제거를 막는 진행 중 대회의 담당 배정"),
                                numberFieldWithPath("staffAssignments[].contestId", "대회 ID"),
                                stringFieldWithPath("staffAssignments[].contestName", "대회 이름"),
                                numberFieldWithPath("staffAssignments[].contestMemberId", "담당 배정 ID"),
                                arrayFieldWithPath("staffAssignments[].teams", "담당 팀 목록"),
                                numberFieldWithPath("staffAssignments[].teams[].teamId", "팀 ID"),
                                stringFieldWithPath("staffAssignments[].teams[].teamName", "팀 이름").optional(),
                                stringFieldWithPath("staffAssignments[].teams[].projectName", "프로젝트 이름").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 마지막 직원 역할을 제거할 때는 진행 중 대회의 담당 배정을 조회한다.")
    void 마지막_직원_역할을_제거할_때는_진행_중_대회의_담당_배정을_조회한다() throws Exception {
        final RoleChangeBlockersResponse response = new RoleChangeBlockersResponse(
                List.of(),
                List.of(new RoleChangeBlockersResponse.StaffAssignment(1L, "2026 캡스톤디자인", 5L,
                        List.of(new RoleChangeBlockersResponse.AssignedTeam(10L, "팀 옵스", "옵스 프로젝트")))));
        when(memberQueryService.getRoleChangeBlockers(any(), any())).thenReturn(response);

        mockMvc.perform(get("/admin/members/{memberId}/role-change-blockers", 3L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("roles", "ROLE_학생", "ROLE_직원"))
                .andExpect(status().isOk())
                .andDo(document("admin-get-role-change-blockers-staff",
                        responseFields(
                                arrayFieldWithPath("teams", "학생 역할을 유지하므로 빈 목록"),
                                arrayFieldWithPath("staffAssignments", "역할 변경을 막는 진행 중 대회의 담당 배정"),
                                numberFieldWithPath("staffAssignments[].contestId", "대회 ID"),
                                stringFieldWithPath("staffAssignments[].contestName", "대회 이름"),
                                numberFieldWithPath("staffAssignments[].contestMemberId", "담당 배정 ID (담당 배정 해제 API의 contestMemberId)"),
                                arrayFieldWithPath("staffAssignments[].teams", "담당 팀 목록"),
                                numberFieldWithPath("staffAssignments[].teams[].teamId", "팀 ID"),
                                stringFieldWithPath("staffAssignments[].teams[].teamName", "팀 이름").optional(),
                                stringFieldWithPath("staffAssignments[].teams[].projectName", "프로젝트 이름").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 관리자 권한을 기본 역할에 포함해 조회하면 400을 반환한다.")
    void 관리자_권한을_기본_역할에_포함해_변경_차단_배정을_조회하면_400_에러를_반환한다() throws Exception {
        willThrow(new MemberException(ADMIN_ROLE_NOT_BASE_ROLE))
                .given(memberQueryService).getRoleChangeBlockers(any(), any());

        mockMvc.perform(get("/admin/members/{memberId}/role-change-blockers", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("roles", "ROLE_학생", "ROLE_관리자"))
                .andExpect(status().isBadRequest())
                .andDo(document("admin-get-role-change-blockers-fail-admin-role"));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 회원의 역할 변경 차단 배정을 조회하면 404를 반환한다.")
    void 존재하지_않는_회원의_역할_변경_차단_배정을_조회하면_404_에러를_반환한다() throws Exception {
        willThrow(new MemberException(NOT_FOUND_MEMBER))
                .given(memberQueryService).getRoleChangeBlockers(any(), any());

        mockMvc.perform(get("/admin/members/{memberId}/role-change-blockers", 999L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin.access.token")
                        .param("roles", "ROLE_교수"))
                .andExpect(status().isNotFound())
                .andDo(document("admin-get-role-change-blockers-fail-not-found"));
    }

    @Test
    @DisplayName("[성공] 나의 좋아요 전체 목록을 조회할 수 있다.")
    void 나의_좋아요_전체_목록을_조회할_수_있다() throws Exception {
        final List<MyLikedProjectResponse> content = List.of(
                new MyLikedProjectResponse(3L, "Team Gamma", "감마 프로젝트", 1L, "제6회창의융합해커톤대회"),
                new MyLikedProjectResponse(7L, "Team Delta", "델타 프로젝트", 2L, "제5회창의융합해커톤대회")
        );
        final Page<MyLikedProjectResponse> page = new PageImpl<>(content,
                PageRequest.of(0, 12, Sort.by(DESC, "createdAt")), 2);

        when(memberQueryService.getMyLikedProjects(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(page);

        mockMvc.perform(get("/members/me/likes")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN)
                        .param("sort", "latest")
                        .param("page", "0")
                        .param("size", "12"))
                .andExpect(status().isOk())
                .andDo(document("get-my-liked-projects",
                        queryParameters(
                                parameterWithName("sort").description("정렬 기준 (latest, oldest)").optional(),
                                parameterWithName("startDate").description("조회 시작일 (yyyy-MM-dd)").optional(),
                                parameterWithName("endDate").description("조회 종료일 (yyyy-MM-dd)").optional(),
                                parameterWithName("categoryId").description("대회 카테고리 필터").optional(),
                                parameterWithName("contestId").description("특정 대회 필터").optional(),
                                parameterWithName("page").description("페이지 번호 (0부터 시작)").optional(),
                                parameterWithName("size").description("페이지 크기").optional()
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken}")
                        ),
                        responseFields(
                                arrayFieldWithPath("content[]", "좋아요 프로젝트 목록"),
                                numberFieldWithPath("content[].teamId", "팀 ID"),
                                stringFieldWithPath("content[].teamName", "팀명"),
                                stringFieldWithPath("content[].projectName", "프로젝트명"),
                                numberFieldWithPath("content[].contestId", "대회 ID"),
                                stringFieldWithPath("content[].contestName", "대회명"),
                                subsectionFieldWithPath("pageable", "페이지 정보"),
                                booleanFieldWithPath("last", "마지막 페이지 여부"),
                                numberFieldWithPath("totalPages", "전체 페이지 수"),
                                numberFieldWithPath("totalElements", "전체 요소 수"),
                                booleanFieldWithPath("first", "첫 페이지 여부"),
                                numberFieldWithPath("size", "페이지 크기"),
                                numberFieldWithPath("number", "현재 페이지 번호"),
                                subsectionFieldWithPath("sort", "정렬 정보"),
                                numberFieldWithPath("numberOfElements", "현재 페이지 요소 수"),
                                booleanFieldWithPath("empty", "비어있는 페이지 여부")
                        )
                ));
    }
}
