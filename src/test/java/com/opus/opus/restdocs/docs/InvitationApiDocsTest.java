package com.opus.opus.restdocs.docs;

import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_FOUND_CONTEST;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.ALREADY_ACCEPTED_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.ALREADY_INVITED;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.CANCELED_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.CANNOT_ACCEPT_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.CANNOT_CANCEL_EXPIRED_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.EXPIRED_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.INVALID_INVITATION_ROLE;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.INVALID_INVITATION_STATUS;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.INVITATION_EMAIL_MISMATCH;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.NOT_ACCEPTED_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.NOT_FOUND_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.REPLACED_INVITATION;
import static com.opus.opus.modules.invitation.exception.InvitationExceptionType.TOO_FREQUENT_REISSUE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.restdocs.headers.HeaderDocumentation.headerWithName;
import static org.springframework.restdocs.headers.HeaderDocumentation.requestHeaders;
import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.document;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.patch;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.PayloadDocumentation.requestFields;
import static org.springframework.restdocs.payload.PayloadDocumentation.responseFields;
import static org.springframework.restdocs.request.RequestDocumentation.parameterWithName;
import static org.springframework.restdocs.request.RequestDocumentation.pathParameters;
import static org.springframework.restdocs.request.RequestDocumentation.queryParameters;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.opus.opus.member.MemberFixture;
import com.opus.opus.modules.contest.exception.ContestException;
import com.opus.opus.modules.invitation.application.InvitationDisplayStatus;
import com.opus.opus.modules.invitation.application.InvitationHistoryType;
import com.opus.opus.modules.invitation.application.dto.request.InvitationCreateRequest;
import com.opus.opus.modules.invitation.application.dto.response.AdminInvitationResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationAssignmentResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationAssignmentResponse.AssignedTeamResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationCreateResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationHistoryResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationSummaryResponse;
import com.opus.opus.modules.invitation.exception.InvitationException;
import com.opus.opus.modules.member.application.dto.response.SignInResponse;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.MemberRoleType;
import com.opus.opus.restdocs.RestDocsTest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

public class InvitationApiDocsTest extends RestDocsTest {

    private static final String ADMIN_TOKEN = "Bearer admin.access.token";
    private static final String INVITATION_TOKEN = "Qw3rTy-invitation-token";
    private static final String MEMBER_TOKEN = "Bearer member.access.token";

    @BeforeEach
    void setUp() {
        final Member member = MemberFixture.createMember();
        setField(member, "id", 1L);

        when(memberArgumentResolver.supportsParameter(any())).thenReturn(true);
        when(memberArgumentResolver.resolveArgument(any(), any(), any(), any())).thenReturn(member);
    }

    @Test
    @DisplayName("[성공] 관리자가 외부멘토 초대 링크를 발급하면 201을 반환한다.")
    void 관리자가_외부멘토_초대_링크를_발급하면_201을_반환한다() throws Exception {
        final InvitationCreateRequest request = createRequest(MemberRoleType.ROLE_외부멘토);
        final InvitationCreateResponse response = new InvitationCreateResponse(
                1L, INVITATION_TOKEN, LocalDateTime.of(2026, 11, 21, 18, 0));

        when(invitationCommandService.createInvitation(any(), any())).thenReturn(response);

        mockMvc.perform(post("/admin/invitations")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andDo(document("create-invitation",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        ),
                        requestFields(
                                numberFieldWithPath("contestId", "초대할 대회 ID"),
                                stringFieldWithPath("name", "초대받는 사람 이름"),
                                stringFieldWithPath("email", "초대받는 사람 이메일"),
                                stringFieldWithPath("role", "초대 역할 (MemberRoleType: ROLE_외부멘토만 가능)")
                        ),
                        responseFields(
                                numberFieldWithPath("invitationId", "초대 ID"),
                                stringFieldWithPath("token", "초대 링크 토큰 (발급 응답에서만 원문 제공)"),
                                dateTimeFieldWithPath("expiresAt", "토큰 만료 시각 (발급 후 48시간)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 외부멘토가 아닌 역할로 초대 링크를 발급하면 400 에러를 반환한다.")
    void 외부멘토가_아닌_역할로_초대_링크를_발급하면_400_에러를_반환한다() throws Exception {
        final InvitationCreateRequest request = createRequest(MemberRoleType.ROLE_교수);

        when(invitationCommandService.createInvitation(any(), any()))
                .thenThrow(new InvitationException(INVALID_INVITATION_ROLE));

        mockMvc.perform(post("/admin/invitations")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("create-invitation-fail-invalid-role",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 같은 대회에 취소되지 않은 초대가 있으면 409 에러를 반환한다.")
    void 같은_대회에_취소되지_않은_초대가_있으면_409_에러를_반환한다() throws Exception {
        final InvitationCreateRequest request = createRequest(MemberRoleType.ROLE_외부멘토);

        when(invitationCommandService.createInvitation(any(), any()))
                .thenThrow(new InvitationException(ALREADY_INVITED));

        mockMvc.perform(post("/admin/invitations")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andDo(document("create-invitation-fail-already-invited",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회로 초대 링크를 발급하면 404 에러를 반환한다.")
    void 존재하지_않는_대회로_초대_링크를_발급하면_404_에러를_반환한다() throws Exception {
        final InvitationCreateRequest request = createRequest(MemberRoleType.ROLE_외부멘토);

        when(invitationCommandService.createInvitation(any(), any()))
                .thenThrow(new ContestException(NOT_FOUND_CONTEST));

        mockMvc.perform(post("/admin/invitations")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andDo(document("create-invitation-fail-contest-not-found",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 이메일 형식이 올바르지 않으면 400 에러를 반환한다.")
    void 이메일_형식이_올바르지_않으면_400_에러를_반환한다() throws Exception {
        final InvitationCreateRequest request = new InvitationCreateRequest(
                1L, "김멘토", "invalid-email", MemberRoleType.ROLE_외부멘토);

        mockMvc.perform(post("/admin/invitations")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("create-invitation-fail-invalid-email",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 초대 토큰으로 초대 정보를 조회하면 200을 반환한다.")
    void 초대_토큰으로_초대_정보를_조회하면_200을_반환한다() throws Exception {
        final InvitationResponse response = new InvitationResponse(
                "2026 SW 프로젝트 경진대회",
                MemberRoleType.ROLE_외부멘토,
                "mentor@example.com",
                "PENDING",
                LocalDateTime.of(2026, 11, 21, 18, 0),
                LocalDateTime.of(2026, 11, 19, 18, 0));

        when(invitationQueryService.getInvitation(any())).thenReturn(response);

        mockMvc.perform(get("/invitations/{token}", INVITATION_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-invitation",
                        pathParameters(
                                parameterWithName("token").description("초대 링크 토큰")
                        ),
                        responseFields(
                                stringFieldWithPath("contestName", "대회 이름"),
                                stringFieldWithPath("role", "초대 역할 (MemberRoleType)"),
                                stringFieldWithPath("email", "초대받은 이메일"),
                                stringFieldWithPath("status",
                                        "초대 상태 (PENDING: 수락 가능, ACCEPTED: 수락 완료, CANCELED: 취소, "
                                                + "EXPIRED: 만료, REPLACED: 재발급으로 교체)"),
                                dateTimeFieldWithPath("expiresAt", "토큰 만료 시각"),
                                dateTimeFieldWithPath("serverTime", "서버 현재 시각")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 초대 토큰으로 조회하면 404 에러를 반환한다.")
    void 존재하지_않는_초대_토큰으로_조회하면_404_에러를_반환한다() throws Exception {
        when(invitationQueryService.getInvitation(any()))
                .thenThrow(new InvitationException(NOT_FOUND_INVITATION));

        mockMvc.perform(get("/invitations/{token}", "unknown-token"))
                .andExpect(status().isNotFound())
                .andDo(document("get-invitation-fail-not-found",
                        pathParameters(
                                parameterWithName("token").description("존재하지 않는 초대 링크 토큰")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 로그인한 회원이 초대를 수락하면 200을 반환한다.")
    void 로그인한_회원이_초대를_수락하면_200을_반환한다() throws Exception {
        final SignInResponse response = new SignInResponse(
                1L, "김멘토", "new.access.token", Set.of(MemberRoleType.ROLE_외부멘토));

        when(invitationCommandService.acceptInvitation(any(), any())).thenReturn(response);

        mockMvc.perform(post("/invitations/{token}/accept", INVITATION_TOKEN)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("accept-invitation",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken}")
                        ),
                        pathParameters(
                                parameterWithName("token").description("초대 링크 토큰")
                        ),
                        responseFields(
                                numberFieldWithPath("memberId", "회원 ID"),
                                stringFieldWithPath("name", "회원 이름"),
                                stringFieldWithPath("token", "새 accessToken (외부멘토 역할 포함)"),
                                arrayFieldWithPath("types", "회원 역할 목록 (MemberRoleType)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 초대 토큰으로 수락하면 404 에러를 반환한다.")
    void 존재하지_않는_초대_토큰으로_수락하면_404_에러를_반환한다() throws Exception {
        when(invitationCommandService.acceptInvitation(any(), any()))
                .thenThrow(new InvitationException(NOT_FOUND_INVITATION));

        mockMvc.perform(post("/invitations/{token}/accept", "unknown-token")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("accept-invitation-fail-not-found",
                        pathParameters(
                                parameterWithName("token").description("존재하지 않는 초대 링크 토큰")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 재발급으로 교체된 링크로 수락하면 409 에러를 반환한다.")
    void 재발급으로_교체된_링크로_수락하면_409_에러를_반환한다() throws Exception {
        when(invitationCommandService.acceptInvitation(any(), any()))
                .thenThrow(new InvitationException(REPLACED_INVITATION));

        mockMvc.perform(post("/invitations/{token}/accept", INVITATION_TOKEN)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("accept-invitation-fail-replaced",
                        pathParameters(
                                parameterWithName("token").description("재발급으로 교체된 초대 링크 토큰")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 만료된 링크로 수락하면 409 에러를 반환한다.")
    void 만료된_링크로_수락하면_409_에러를_반환한다() throws Exception {
        when(invitationCommandService.acceptInvitation(any(), any()))
                .thenThrow(new InvitationException(EXPIRED_INVITATION));

        mockMvc.perform(post("/invitations/{token}/accept", INVITATION_TOKEN)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("accept-invitation-fail-expired",
                        pathParameters(
                                parameterWithName("token").description("만료된 초대 링크 토큰")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 초대받은 이메일과 다른 계정으로 수락하면 403 에러를 반환한다.")
    void 초대받은_이메일과_다른_계정으로_수락하면_403_에러를_반환한다() throws Exception {
        when(invitationCommandService.acceptInvitation(any(), any()))
                .thenThrow(new InvitationException(INVITATION_EMAIL_MISMATCH));

        mockMvc.perform(post("/invitations/{token}/accept", INVITATION_TOKEN)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isForbidden())
                .andDo(document("accept-invitation-fail-email-mismatch",
                        pathParameters(
                                parameterWithName("token").description("초대 링크 토큰")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 취소된 초대를 수락하면 409 에러를 반환한다.")
    void 취소된_초대를_수락하면_409_에러를_반환한다() throws Exception {
        when(invitationCommandService.acceptInvitation(any(), any()))
                .thenThrow(new InvitationException(CANCELED_INVITATION));

        mockMvc.perform(post("/invitations/{token}/accept", INVITATION_TOKEN)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("accept-invitation-fail-canceled",
                        pathParameters(
                                parameterWithName("token").description("취소된 초대의 링크 토큰")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 다른 회원이 수락한 초대를 수락하면 409 에러를 반환한다.")
    void 다른_회원이_수락한_초대를_수락하면_409_에러를_반환한다() throws Exception {
        when(invitationCommandService.acceptInvitation(any(), any()))
                .thenThrow(new InvitationException(ALREADY_ACCEPTED_INVITATION));

        mockMvc.perform(post("/invitations/{token}/accept", INVITATION_TOKEN)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("accept-invitation-fail-already-accepted",
                        pathParameters(
                                parameterWithName("token").description("다른 회원이 수락한 초대의 링크 토큰")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 직원 계정으로 수락하면 409 에러를 반환한다.")
    void 직원_계정으로_수락하면_409_에러를_반환한다() throws Exception {
        when(invitationCommandService.acceptInvitation(any(), any()))
                .thenThrow(new InvitationException(CANNOT_ACCEPT_INVITATION));

        mockMvc.perform(post("/invitations/{token}/accept", INVITATION_TOKEN)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("accept-invitation-fail-staff",
                        pathParameters(
                                parameterWithName("token").description("초대 링크 토큰")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 초대 링크를 재발급하면 201을 반환한다.")
    void 관리자가_초대_링크를_재발급하면_201을_반환한다() throws Exception {
        final InvitationCreateResponse response = new InvitationCreateResponse(
                1L, INVITATION_TOKEN, LocalDateTime.of(2026, 11, 29, 18, 0));

        when(invitationCommandService.reissueInvitation(any(), any())).thenReturn(response);

        mockMvc.perform(post("/admin/invitations/{invitationId}/reissue", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isCreated())
                .andDo(document("reissue-invitation",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        ),
                        pathParameters(
                                parameterWithName("invitationId").description("재발급할 초대 ID")
                        ),
                        responseFields(
                                numberFieldWithPath("invitationId", "초대 ID"),
                                stringFieldWithPath("token", "새 초대 링크 토큰 (재발급 응답에서만 원문 제공)"),
                                dateTimeFieldWithPath("expiresAt", "새 토큰 만료 시각 (재발급 후 48시간)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 초대의 링크를 재발급하면 404 에러를 반환한다.")
    void 존재하지_않는_초대의_링크를_재발급하면_404_에러를_반환한다() throws Exception {
        when(invitationCommandService.reissueInvitation(any(), any()))
                .thenThrow(new InvitationException(NOT_FOUND_INVITATION));

        mockMvc.perform(post("/admin/invitations/{invitationId}/reissue", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("reissue-invitation-fail-not-found",
                        pathParameters(
                                parameterWithName("invitationId").description("존재하지 않는 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 수락된 초대의 링크를 재발급하면 409 에러를 반환한다.")
    void 수락된_초대의_링크를_재발급하면_409_에러를_반환한다() throws Exception {
        when(invitationCommandService.reissueInvitation(any(), any()))
                .thenThrow(new InvitationException(ALREADY_ACCEPTED_INVITATION));

        mockMvc.perform(post("/admin/invitations/{invitationId}/reissue", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("reissue-invitation-fail-already-accepted",
                        pathParameters(
                                parameterWithName("invitationId").description("수락된 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 취소된 초대의 링크를 재발급하면 409 에러를 반환한다.")
    void 취소된_초대의_링크를_재발급하면_409_에러를_반환한다() throws Exception {
        when(invitationCommandService.reissueInvitation(any(), any()))
                .thenThrow(new InvitationException(CANCELED_INVITATION));

        mockMvc.perform(post("/admin/invitations/{invitationId}/reissue", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("reissue-invitation-fail-canceled",
                        pathParameters(
                                parameterWithName("invitationId").description("취소된 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 마지막 발급 직후 링크를 재발급하면 429 에러를 반환한다.")
    void 마지막_발급_직후_링크를_재발급하면_429_에러를_반환한다() throws Exception {
        when(invitationCommandService.reissueInvitation(any(), any()))
                .thenThrow(new InvitationException(TOO_FREQUENT_REISSUE));

        mockMvc.perform(post("/admin/invitations/{invitationId}/reissue", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isTooManyRequests())
                .andDo(document("reissue-invitation-fail-too-frequent",
                        pathParameters(
                                parameterWithName("invitationId").description("초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 대기 중인 초대를 취소하면 204를 반환한다.")
    void 관리자가_대기_중인_초대를_취소하면_204를_반환한다() throws Exception {
        doNothing().when(invitationCommandService).cancelInvitation(any(), any());

        mockMvc.perform(patch("/admin/invitations/{invitationId}/cancel", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNoContent())
                .andDo(document("cancel-invitation",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        ),
                        pathParameters(
                                parameterWithName("invitationId").description("취소할 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 초대를 취소하면 404 에러를 반환한다.")
    void 존재하지_않는_초대를_취소하면_404_에러를_반환한다() throws Exception {
        doThrow(new InvitationException(NOT_FOUND_INVITATION))
                .when(invitationCommandService).cancelInvitation(any(), any());

        mockMvc.perform(patch("/admin/invitations/{invitationId}/cancel", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("cancel-invitation-fail-not-found",
                        pathParameters(
                                parameterWithName("invitationId").description("존재하지 않는 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 만료된 초대를 취소하면 409 에러를 반환한다.")
    void 만료된_초대를_취소하면_409_에러를_반환한다() throws Exception {
        doThrow(new InvitationException(CANNOT_CANCEL_EXPIRED_INVITATION))
                .when(invitationCommandService).cancelInvitation(any(), any());

        mockMvc.perform(patch("/admin/invitations/{invitationId}/cancel", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("cancel-invitation-fail-expired",
                        pathParameters(
                                parameterWithName("invitationId").description("만료된 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 수락된 초대를 취소하면 409 에러를 반환한다.")
    void 수락된_초대를_취소하면_409_에러를_반환한다() throws Exception {
        doThrow(new InvitationException(ALREADY_ACCEPTED_INVITATION))
                .when(invitationCommandService).cancelInvitation(any(), any());

        mockMvc.perform(patch("/admin/invitations/{invitationId}/cancel", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("cancel-invitation-fail-already-accepted",
                        pathParameters(
                                parameterWithName("invitationId").description("수락된 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 이미 취소된 초대를 취소하면 409 에러를 반환한다.")
    void 이미_취소된_초대를_취소하면_409_에러를_반환한다() throws Exception {
        doThrow(new InvitationException(CANCELED_INVITATION))
                .when(invitationCommandService).cancelInvitation(any(), any());

        mockMvc.perform(patch("/admin/invitations/{invitationId}/cancel", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("cancel-invitation-fail-canceled",
                        pathParameters(
                                parameterWithName("invitationId").description("이미 취소된 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 초대 목록을 조회하면 200을 반환한다.")
    void 관리자가_초대_목록을_조회하면_200을_반환한다() throws Exception {
        final LocalDateTime serverTime = LocalDateTime.of(2026, 12, 7, 15, 0);
        final List<AdminInvitationResponse> content = List.of(
                new AdminInvitationResponse(2L, 1L, "2026 부산대 해커톤", "김멘토", "mentor@example.com",
                        MemberRoleType.ROLE_외부멘토, InvitationDisplayStatus.PENDING,
                        LocalDateTime.of(2026, 12, 6, 10, 0),
                        LocalDateTime.of(2026, 12, 8, 10, 0), null, serverTime),
                new AdminInvitationResponse(1L, 1L, "2026 부산대 해커톤", "이멘토", "lee@example.com",
                        MemberRoleType.ROLE_외부멘토, InvitationDisplayStatus.ACCEPTED,
                        LocalDateTime.of(2026, 12, 1, 9, 0),
                        null, LocalDateTime.of(2026, 12, 1, 12, 0), serverTime)
        );
        when(invitationQueryService.getAdminInvitations(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(content, PageRequest.of(0, 20), 2));

        mockMvc.perform(get("/admin/invitations")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .param("keyword", "멘토")
                        .param("contestId", "1")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andDo(document("get-admin-invitations",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        ),
                        queryParameters(
                                parameterWithName("keyword").description("이름·이메일 부분 일치 검색어 (대소문자 무시). 미지정 시 전체")
                                        .optional(),
                                parameterWithName("status").description(
                                        "초대 상태 필터 (PENDING, EXPIRED, ACCEPTED, CANCELED). 미지정 시 전체").optional(),
                                parameterWithName("contestId").description("대회 ID 필터. 미지정 시 전체").optional(),
                                parameterWithName("page").description("페이지 번호 (0 이상, 기본값 0)").optional(),
                                parameterWithName("size").description("페이지 크기 (1~100, 기본값 20)").optional()
                        ),
                        responseFields(
                                arrayFieldWithPath("content[]", "초대 목록 (마지막 발급이 최근인 순)"),
                                numberFieldWithPath("content[].invitationId", "초대 ID"),
                                numberFieldWithPath("content[].contestId", "대회 ID"),
                                stringFieldWithPath("content[].contestName", "대회 이름"),
                                stringFieldWithPath("content[].name", "초대받은 사람 이름"),
                                stringFieldWithPath("content[].email", "초대받은 사람 이메일"),
                                stringFieldWithPath("content[].role", "참여 역할 (MemberRoleType)"),
                                stringFieldWithPath("content[].status",
                                        "초대 상태 (PENDING: 대기, EXPIRED: 만료, ACCEPTED: 수락, CANCELED: 취소)"),
                                dateTimeFieldWithPath("content[].issuedAt", "발급 일시 (재발급된 초대는 마지막 재발급 일시)"),
                                dateTimeFieldWithPath("content[].expiresAt",
                                        "수락 기한 (PENDING, EXPIRED일 때만, 그 외 null)").optional(),
                                dateTimeFieldWithPath("content[].processedAt",
                                        "수락 또는 취소 일시 (ACCEPTED, CANCELED일 때만, 그 외 null)").optional(),
                                dateTimeFieldWithPath("content[].serverTime", "서버 현재 시각"),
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
    @DisplayName("[실패] 잘못된 상태 필터로 초대 목록을 조회하면 400 에러를 반환한다.")
    void 잘못된_상태_필터로_초대_목록을_조회하면_400_에러를_반환한다() throws Exception {
        when(invitationQueryService.getAdminInvitations(any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new InvitationException(INVALID_INVITATION_STATUS));

        mockMvc.perform(get("/admin/invitations")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .param("status", "REPLACED"))
                .andExpect(status().isBadRequest())
                .andDo(document("get-admin-invitations-fail-invalid-status",
                        queryParameters(
                                parameterWithName("status").description("유효하지 않은 초대 상태 값")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 초대 요약을 조회하면 200을 반환한다.")
    void 관리자가_초대_요약을_조회하면_200을_반환한다() throws Exception {
        when(invitationQueryService.getInvitationSummary(any()))
                .thenReturn(new InvitationSummaryResponse(13, 4, 7, 1, 1));

        mockMvc.perform(get("/admin/invitations/summary")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .param("contestId", "1"))
                .andExpect(status().isOk())
                .andDo(document("get-invitation-summary",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        ),
                        queryParameters(
                                parameterWithName("contestId").description("대회 ID 필터. 미지정 시 전체").optional()
                        ),
                        responseFields(
                                numberFieldWithPath("total", "전체 초대 수 (취소 포함)"),
                                numberFieldWithPath("pending", "대기 초대 수"),
                                numberFieldWithPath("accepted", "수락 초대 수"),
                                numberFieldWithPath("expired", "만료 초대 수"),
                                numberFieldWithPath("canceled", "취소 초대 수")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 초대 이력을 조회하면 200을 반환한다.")
    void 관리자가_초대_이력을_조회하면_200을_반환한다() throws Exception {
        final List<InvitationHistoryResponse> response = List.of(
                new InvitationHistoryResponse(InvitationHistoryType.CANCELED, LocalDateTime.of(2026, 12, 5, 11, 0),
                        1L, "관리자"),
                new InvitationHistoryResponse(InvitationHistoryType.REISSUED, LocalDateTime.of(2026, 12, 4, 10, 0),
                        1L, "관리자"),
                new InvitationHistoryResponse(InvitationHistoryType.EXPIRED, LocalDateTime.of(2026, 12, 3, 9, 0),
                        null, null),
                new InvitationHistoryResponse(InvitationHistoryType.ISSUED, LocalDateTime.of(2026, 12, 1, 9, 0),
                        1L, "관리자")
        );
        when(invitationQueryService.getInvitationHistories(any())).thenReturn(response);

        mockMvc.perform(get("/admin/invitations/{invitationId}/histories", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-invitation-histories",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        ),
                        pathParameters(
                                parameterWithName("invitationId").description("초대 ID")
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "초대 이력 (최신순)"),
                                stringFieldWithPath("[].type",
                                        "이벤트 종류 (ISSUED: 발급, REISSUED: 재발급, EXPIRED: 만료, ACCEPTED: 수락, CANCELED: 취소)"),
                                dateTimeFieldWithPath("[].occurredAt", "이벤트 일시 (만료는 링크의 수락 기한)"),
                                numberFieldWithPath("[].processorId", "처리자 회원 ID (만료는 null)").optional(),
                                stringFieldWithPath("[].processorName", "처리자 이름 (탈퇴 회원 포함, 만료는 null)").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 초대의 이력을 조회하면 404 에러를 반환한다.")
    void 존재하지_않는_초대의_이력을_조회하면_404_에러를_반환한다() throws Exception {
        when(invitationQueryService.getInvitationHistories(any()))
                .thenThrow(new InvitationException(NOT_FOUND_INVITATION));

        mockMvc.perform(get("/admin/invitations/{invitationId}/histories", 999L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-invitation-histories-fail-not-found",
                        pathParameters(
                                parameterWithName("invitationId").description("존재하지 않는 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자가 수락된 초대의 배정 상세를 조회하면 200을 반환한다.")
    void 관리자가_수락된_초대의_배정_상세를_조회하면_200을_반환한다() throws Exception {
        final InvitationAssignmentResponse response = new InvitationAssignmentResponse(1L, 10L, "김멘토",
                "mentor@example.com", MemberRoleType.ROLE_외부멘토, 1L, "2026 부산대 해커톤", 5L,
                List.of(new AssignedTeamResponse(3L, "Data Mate", "진로 추천 서비스"),
                        new AssignedTeamResponse(4L, "Smart Campus", "스마트 캠퍼스 관리")));
        when(invitationQueryService.getInvitationAssignment(any())).thenReturn(response);

        mockMvc.perform(get("/admin/invitations/{invitationId}/assignment", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-invitation-assignment",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        ),
                        pathParameters(
                                parameterWithName("invitationId").description("수락된 초대 ID")
                        ),
                        responseFields(
                                numberFieldWithPath("invitationId", "초대 ID"),
                                numberFieldWithPath("memberId", "수락한 회원 ID"),
                                stringFieldWithPath("name", "수락한 회원 이름"),
                                stringFieldWithPath("email", "수락한 회원 이메일"),
                                stringFieldWithPath("role", "참여 역할 (MemberRoleType)"),
                                numberFieldWithPath("contestId", "대회 ID (배정 관리 화면 이동에 사용)"),
                                stringFieldWithPath("contestName", "대회 이름"),
                                numberFieldWithPath("contestMemberId", "대회 배정 ID (배정이 해제되었으면 null)").optional(),
                                arrayFieldWithPath("teams[]", "담당 팀 목록 (없거나 배정이 해제되었으면 빈 배열)"),
                                numberFieldWithPath("teams[].teamId", "팀 ID"),
                                stringFieldWithPath("teams[].teamName", "팀 이름"),
                                stringFieldWithPath("teams[].projectName", "프로젝트 이름")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 수락되지 않은 초대의 배정을 조회하면 409 에러를 반환한다.")
    void 수락되지_않은_초대의_배정을_조회하면_409_에러를_반환한다() throws Exception {
        when(invitationQueryService.getInvitationAssignment(any()))
                .thenThrow(new InvitationException(NOT_ACCEPTED_INVITATION));

        mockMvc.perform(get("/admin/invitations/{invitationId}/assignment", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isConflict())
                .andDo(document("get-invitation-assignment-fail-not-accepted",
                        pathParameters(
                                parameterWithName("invitationId").description("수락되지 않은 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 초대의 배정을 조회하면 404 에러를 반환한다.")
    void 존재하지_않는_초대의_배정을_조회하면_404_에러를_반환한다() throws Exception {
        when(invitationQueryService.getInvitationAssignment(any()))
                .thenThrow(new InvitationException(NOT_FOUND_INVITATION));

        mockMvc.perform(get("/admin/invitations/{invitationId}/assignment", 999L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-invitation-assignment-fail-not-found",
                        pathParameters(
                                parameterWithName("invitationId").description("존재하지 않는 초대 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 삭제된 대회의 초대 배정을 조회하면 404 에러를 반환한다.")
    void 삭제된_대회의_초대_배정을_조회하면_404_에러를_반환한다() throws Exception {
        when(invitationQueryService.getInvitationAssignment(any()))
                .thenThrow(new ContestException(NOT_FOUND_CONTEST));

        mockMvc.perform(get("/admin/invitations/{invitationId}/assignment", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-invitation-assignment-fail-contest-not-found",
                        pathParameters(
                                parameterWithName("invitationId").description("삭제된 대회의 초대 ID")
                        )
                ));
    }

    private InvitationCreateRequest createRequest(final MemberRoleType role) {
        return new InvitationCreateRequest(1L, "김멘토", "mentor@example.com", role);
    }
}
