package com.opus.opus.restdocs.docs;

import static com.opus.opus.modules.contest.domain.SortType.ASC;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.EMPTY_TEAM_DATA;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.CONTEST_NAME_ALREADY_EXIST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.DUPLICATE_ITEM_ORDER_IN_SORT_REQUEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.DUPLICATE_TEAM_ID_IN_SORT_REQUEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.INVALID_CONTEST_SORT_CUSTOM_REQUEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.INVALID_ITEM_ORDER;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_ALLOWED_DURING_VOTING_PERIOD;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.INVALID_FILE_FORMAT;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_FOUND_CONTEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.ONLY_CUSTOM_MODE_CAN_CHANGE;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.VOTE_NOT_ENDED;
import static java.time.LocalDateTime.now;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.data.domain.Sort.Direction.DESC;
import static org.springframework.restdocs.headers.HeaderDocumentation.headerWithName;
import static org.springframework.restdocs.headers.HeaderDocumentation.requestHeaders;
import static org.springframework.restdocs.headers.HeaderDocumentation.responseHeaders;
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
import static com.opus.opus.modules.contest.exception.ContestExceptionType.FAILED_TO_VALIDATE_BULK_TEAMS;

import com.opus.opus.modules.contest.application.dto.request.ContestRequest;
import com.opus.opus.modules.contest.application.dto.request.ContestSortCustomRequest;
import com.opus.opus.modules.contest.application.dto.request.ContestSortRequest;
import com.opus.opus.modules.contest.application.dto.request.ContestTemplateRequest;
import com.opus.opus.modules.contest.application.dto.request.ContestVotesLimitRequest;
import com.opus.opus.modules.contest.application.dto.request.VoteUpdateRequest;
import com.opus.opus.modules.contest.application.dto.response.ContestRankingResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestResponse;
import com.opus.opus.modules.contest.application.dto.response.TeamBulkErrorResponse.TeamBulkError;
import com.opus.opus.modules.contest.application.dto.response.TeamBulkUploadResponse;
import com.opus.opus.modules.contest.application.dto.response.TeamBulkUploadResponse.TeamBulkResult;
import com.opus.opus.modules.contest.application.dto.response.ContestSortResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestSubmissionDetailResponse;
import com.opus.opus.modules.contest.application.dto.response.FileResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestSubmissionFileResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestSubmissionResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestTemplateResponse;
import com.opus.opus.modules.contest.application.dto.response.SubmissionCreateResponse;
import com.opus.opus.modules.contest.application.SubmissionStatus;
import com.opus.opus.modules.contest.application.dto.response.ContestVoteLogResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestVoteReportResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestVoteStatisticsResponse;
import com.opus.opus.modules.contest.application.dto.response.ContestVotesLimitResponse;
import com.opus.opus.modules.contest.application.dto.response.TeamDashboardSummaryResponse;
import com.opus.opus.modules.contest.application.dto.response.TeamSubmissionItemResponse;
import com.opus.opus.modules.contest.application.dto.response.UpcomingSubmissionResponse;
import com.opus.opus.modules.contest.application.dto.response.TeamSummaryResponse;
import com.opus.opus.modules.contest.application.dto.response.VotePeriodResponse;
import com.opus.opus.modules.contest.application.dto.response.AdmissionYearResponse;
import com.opus.opus.modules.contest.application.dto.response.DailyVoteResponse;
import com.opus.opus.modules.contest.application.dto.response.HourlyVoteResponse;
import com.opus.opus.modules.contest.application.dto.response.TrackRankingResponse;
import com.opus.opus.modules.contest.application.dto.response.TrackVoteResponse;
import com.opus.opus.modules.contest.application.dto.response.VoteUsageResponse;
import com.opus.opus.modules.contest.application.dto.response.VoterRoleResponse;
import com.opus.opus.modules.contest.exception.ContestException;
import com.opus.opus.modules.contest.exception.ContestExceptionType;
import com.opus.opus.modules.file.application.dto.FileDownload;
import com.opus.opus.modules.file.exception.FileException;
import com.opus.opus.modules.file.exception.FileExceptionType;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.team.application.dto.ImageResponse;
import com.opus.opus.modules.team.exception.TeamException;
import com.opus.opus.modules.team.exception.TeamExceptionType;
import com.opus.opus.modules.team.exception.TeamMemberException;
import com.opus.opus.modules.team.exception.TeamMemberExceptionType;
import com.opus.opus.restdocs.RestDocsTest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

public class ContestApiDocsTest extends RestDocsTest {

    private static final String ADMIN_TOKEN = "Bearer admin.access.token";
    private static final String MEMBER_TOKEN = "Bearer member.access.token";
    private String authorizationHeaderDescription;
    private byte[] testImage;
    private Member member;

    @BeforeEach
    void setUp() {
        authorizationHeaderDescription = "Bearer %s.access.token";
        testImage = "test-image-content".getBytes();
        member = MemberFixture.createMember();
        setField(member, "id", 1L);
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 배너 이미지를 조회하면 실패한다.")
    void 대회의_배너_이미지_조회_실패_대회없음() throws Exception {
        // Given
        final Long contestId = 999L;

        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestQueryService)
                .getContestBanner(any());

        // When & Then
        mockMvc.perform(get("/contests/{contestId}/image/banner", contestId))
                .andExpect(status().isNotFound())
                .andDo(document("get-contest-banner-fail-contest-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 등록되지 않은 대회의 배너 이미지를 조회하면 실패한다.")
    void 대회의_배너_이미지_조회_실패_이미지없음() throws Exception {
        // Given
        final Long contestId = 1L;

        willThrow(new FileException(FileExceptionType.NOT_EXISTS_MATCHING_IMAGE_ID))
                .given(contestQueryService)
                .getContestBanner(any());

        // When & Then
        mockMvc.perform(get("/contests/{contestId}/image/banner", contestId))
                .andExpect(status().isNotFound())
                .andDo(document("get-contest-banner-fail-image-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 변환 중인 대회의 배너 이미지를 조회하면 실패한다.")
    void 대회의_배너_이미지_조회_실패_변환중() throws Exception {
        // Given
        final Long contestId = 1L;

        willThrow(new FileException(FileExceptionType.NOT_WEBP_CONVERTED))
                .given(contestQueryService)
                .getContestBanner(any());

        // When & Then
        mockMvc.perform(get("/contests/{contestId}/image/banner", contestId))
                .andExpect(status().isAccepted())
                .andDo(document("get-contest-banner-fail-converting",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 투표 기간을 조회하면 시작일과 종료일을 반환한다.")
    void 투표_기간을_조회하면_시작일과_종료일을_반환한다() throws Exception {
        VotePeriodResponse response = new VotePeriodResponse(
                LocalDateTime.of(2026, 1, 1, 0, 0, 0),
                LocalDateTime.of(2026, 1, 2, 0, 0, 0)
        );

        given(contestQueryService.getVotePeriod(any())).willReturn(response);

        mockMvc.perform(get("/contests/{contestId}/vote", 1L))
                .andExpect(status().isOk())
                .andDo(document("get-vote-period",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        responseFields(
                                dateTimeFieldWithPath("voteStartAt", "투표 시작일"),
                                dateTimeFieldWithPath("voteEndAt", "투표 종료일")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 최대 투표 개수가 정상적으로 설정된다.")
    void 유효한_요청이면_최대_투표_개수가_정상적으로_설정된다() throws Exception {
        final ContestVotesLimitRequest request = new ContestVotesLimitRequest(2);

        doNothing().when(contestCommandService).updateMaxVotesLimit(any(), any());

        mockMvc.perform(patch("/contests/{contestId}/votes", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-max-votes-limit",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestFields(
                                numberFieldWithPath("maxVotesLimit", "최대 투표 개수")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 관리자는 투표 기간을 수정할 수 있다.")
    void 관리자는_투표_기간을_수정할_수_있다() throws Exception {
        VoteUpdateRequest request = new VoteUpdateRequest(
                LocalDateTime.of(2026, 2, 1, 0, 0, 0),
                LocalDateTime.of(2026, 2, 10, 0, 0, 0)
        );

        doNothing().when(contestCommandService).updateVotePeriod(any(), any());

        mockMvc.perform(put("/contests/{contestId}/vote", 1L)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-vote-period",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestFields(
                                dateTimeFieldWithPath("voteStartAt", "투표 시작일"),
                                dateTimeFieldWithPath("voteEndAt", "투표 종료일")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 최대 투표 개수 설정 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_최대_투표_개수_설정_시_에러를_반환한다() throws Exception {
        final ContestVotesLimitRequest request = new ContestVotesLimitRequest(2);

        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestCommandService)
                .updateMaxVotesLimit(any(), any());

        mockMvc.perform(patch("/contests/{contestId}/votes", 999)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andDo(document("update-max-votes-limit-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestFields(
                                numberFieldWithPath("maxVotesLimit", "최대 투표 개수")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 투표 진행 중 최대 투표 개수 변경 시 400 에러를 반환한다.")
    void 투표_진행_중_최대_투표_개수_변경_시_에러를_반환한다() throws Exception {
        final ContestVotesLimitRequest request = new ContestVotesLimitRequest(2);

        willThrow(new ContestException(NOT_ALLOWED_DURING_VOTING_PERIOD))
                .given(contestCommandService)
                .updateMaxVotesLimit(any(), any());

        mockMvc.perform(patch("/contests/{contestId}/votes", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andDo(document("update-max-votes-limit-fail-voting-period",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestFields(
                                numberFieldWithPath("maxVotesLimit", "최대 투표 개수")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 최대 투표 개수를 정상적으로 조회할 수 있다.")
    void 최대_투표_개수를_정상적으로_조회할_수_있다() throws Exception {
        final ContestVotesLimitResponse response = new ContestVotesLimitResponse(2);

        when(contestQueryService.getMaxVotesLimit(any())).thenReturn(response);

        mockMvc.perform(get("/contests/{contestId}/votes", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-max-votes-limit",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseFields(
                                numberFieldWithPath("maxVotesLimit", "최대 투표 개수")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 최대 투표 개수 조회 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_최대_투표_개수_조회_시_에러를_반환한다() throws Exception {
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestQueryService)
                .getMaxVotesLimit(any());

        mockMvc.perform(get("/contests/{contestId}/votes", 999)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-max-votes-limit-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 대회의 배너 이미지를 조회한다.")
    void 대회의_배너_이미지를_조회한다() throws Exception {
        // Given
        final Long contestId = 1L;
        final ImageResponse response = new ImageResponse(new ByteArrayResource(testImage), "image/png");

        when(contestQueryService.getContestBanner(any())).thenReturn(response);

        // When & Then
        mockMvc.perform(get("/contests/{contestId}/image/banner", contestId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andDo(document("get-contest-banner",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 대회의 배너 이미지를 등록한다.")
    void 대회의_배너_이미지를_등록한다() throws Exception {
        // Given
        final Long contestId = 1L;
        final MockMultipartFile image = new MockMultipartFile(
                "image",
                "banner.png",
                MediaType.IMAGE_PNG_VALUE,
                testImage
        );

        doNothing().when(contestCommandService).saveBannerImage(any(), any());

        // When & Then
        mockMvc.perform(multipart("/contests/{contestId}/image/banner", contestId)
                        .file(image)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andDo(document("save-contest-banner",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestParts(
                                partWithName("image").description("등록할 배너 이미지 (모든 이미지 형식 지원)")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 대회의 배너 이미지를 삭제한다.")
    void 대회의_배너_이미지를_삭제한다() throws Exception {
        // Given
        final Long contestId = 1L;
        doNothing().when(contestCommandService).deleteBannerImage(any());

        // When & Then
        mockMvc.perform(delete("/contests/{contestId}/image/banner", contestId)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNoContent())
                .andDo(document("delete-contest-banner",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 대회 생성은 성공한다.")
    void 유효한_요청이면_대회_카테고리_생성은_성공한다() throws Exception {
        final ContestRequest request = new ContestRequest("제6회 해커톤", 1L);
        final ContestResponse response = new ContestResponse(1L, request.contestName(), request.categoryId(), "해커톤",
                true, now());

        when(contestCommandService.createContest(any())).thenReturn(response);

        mockMvc.perform(post("/contests")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andDo(document("create-contest",
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestFields(
                                stringFieldWithPath("contestName", "대회 이름"),
                                numberFieldWithPath("categoryId", "카테고리 ID")
                        ),
                        responseFields(
                                numberFieldWithPath("contestId", "대회 ID"),
                                stringFieldWithPath("contestName", "대회 이름"),
                                numberFieldWithPath("categoryId", "카테고리 ID"),
                                stringFieldWithPath("categoryName", "카테고리 이름"),
                                booleanFieldWithPath("isCurrent", "현재 진행 대회 여부"),
                                dateTimeFieldWithPath("updatedAt", "수정 일시")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 이미 대회 이름이 존재한다면 에러를 반환한다.")
    void 이미_대회_이름이_존재한다면_에러를_반환한다() throws Exception {
        final ContestRequest request = new ContestRequest("제6회 해커톤", 1L);

        willThrow(new ContestException(CONTEST_NAME_ALREADY_EXIST)).given(contestCommandService).createContest(any());

        mockMvc.perform(post("/contests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJsonString(request)))
                .andExpect(status().isConflict())
                .andDo(document("create-contest-fail",
                        requestFields(
                                stringFieldWithPath("contestName", "이미 존재하는 대회 이름"),
                                numberFieldWithPath("categoryId", "카테고리 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 대회 수정은 성공한다.")
    void 유효한_요청이면_대회_수정은_성공한다() throws Exception {
        final ContestRequest request = new ContestRequest("제6회 해커톤", 1L);

        doNothing().when(contestCommandService).updateContest(any(), any());

        mockMvc.perform(patch("/contests/{contestId}", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-contest",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestFields(
                                stringFieldWithPath("contestName", "대회 이름"),
                                numberFieldWithPath("categoryId", "카테고리 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 대회 삭제는 성공한다.")
    void 유효한_요청이면_대회_삭제는_성공한다() throws Exception {
        doNothing().when(contestCommandService).deleteContest(any(), any());

        mockMvc.perform(delete("/contests/{contestId}", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNoContent())
                .andDo(document("delete-contest",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 대회 전체 조회는 성공한다.")
    void 유효한_요청이면_대회_전체_조회는_성공한다() throws Exception {
        final List<ContestResponse> responses = List.of(
                new ContestResponse(1L, "제6회 해커톤", 1L, "해커톤", true, now()),
                new ContestResponse(2L, "CSE 캡스톤", 2L, "캡스톤", false, now())
        );

        when(contestQueryService.getAllContests()).thenReturn(responses);

        mockMvc.perform(get("/contests"))
                .andExpect(status().isOk())
                .andDo(document("get-all-contest",
                        responseFields(
                                arrayFieldWithPath("[]", "대회 목록"),
                                numberFieldWithPath("[].contestId", "대회 ID"),
                                stringFieldWithPath("[].contestName", "대회 이름"),
                                numberFieldWithPath("[].categoryId", "카테고리 ID"),
                                stringFieldWithPath("[].categoryName", "카테고리 이름"),
                                booleanFieldWithPath("[].isCurrent", "현재 진행 대회 여부"),
                                dateTimeFieldWithPath("[].updatedAt", "수정 일시")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 대회 정렬 설정 변경은 성공한다.")
    void 유효한_요청이면_대회의_정렬_설정_변경은_성공한다() throws Exception {
        final ContestSortRequest request = new ContestSortRequest(ASC);

        doNothing().when(contestCommandService).updateContestSort(any(), any());

        mockMvc.perform(put("/contests/{contestId}/sort", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-contest-sort",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestFields(
                                stringFieldWithPath("mode", "수정할 대회 정렬 모드")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 대회 정렬 설정 조회는 성공한다.")
    void 유효한_요청이면_대회의_정렬_설정_조회는_성공한다() throws Exception {
        final ContestSortResponse response = new ContestSortResponse(ASC);
        when(contestQueryService.getContestSort(any())).thenReturn(response);

        mockMvc.perform(get("/contests/{contestId}/sort", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-contest-sort",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseFields(
                                stringFieldWithPath("currentMode", "현재 적용되어 있는 모드 정보")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 유효한 요청이면 대회 수동 정렬 설정 순서 저장은 성공한다.")
    void 유효한_요청이면_대회_수동_정렬_순서_저장은_성공한다() throws Exception {
        final List<ContestSortCustomRequest> requests = List.of(new ContestSortCustomRequest(1L, 1),
                new ContestSortCustomRequest(2L, 3), new ContestSortCustomRequest(3L, 2));

        doNothing().when(contestCommandService).updateContestSortCustom(any(), any());

        mockMvc.perform(put("/contests/{contestId}/sort/custom", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requests)))
                .andExpect(status().isNoContent())
                .andDo(document("update-contest-sort-custom",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description("Bearer {accessToken} (관리자)")
                        ),
                        requestFields(
                                arrayFieldWithPath("[]", "정렬 순서를 담은 팀 배열(모든 팀 다 보내주세요)"),
                                numberFieldWithPath("[].teamId", "정렬 순서를 변경할 팀 ID"),
                                numberFieldWithPath("[].itemOrder", "팀의 정렬 순서 (1부터 팀 개수까지)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] CUSTOM모드가 아니라면 수동 정렬 저장은 실패한다.")
    void CUSTOM모드가_아니라면_수동_정렬_저장은_실패한다() throws Exception {
        final List<ContestSortCustomRequest> requests = List.of(new ContestSortCustomRequest(1L, 1),
                new ContestSortCustomRequest(2L, 3), new ContestSortCustomRequest(3L, 2));

        willThrow(new ContestException(ONLY_CUSTOM_MODE_CAN_CHANGE)).given(contestCommandService)
                .updateContestSortCustom(any(), any());

        mockMvc.perform(put("/contests/{contestId}/sort/custom", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requests)))
                .andExpect(status().isForbidden())
                .andDo(document("update-contest-sort-custom-fail-mode"));
    }

    @Test
    @DisplayName("[실패] request에 중복 teamId가 있으면 수동 정렬 저장은 실패한다.")
    void request에_중복_teamId가_있으면_수동_정렬_저장은_실패한다() throws Exception {
        final List<ContestSortCustomRequest> requests = List.of(new ContestSortCustomRequest(1L, 1),
                new ContestSortCustomRequest(2L, 3), new ContestSortCustomRequest(1L, 2));

        willThrow(new ContestException(DUPLICATE_TEAM_ID_IN_SORT_REQUEST)).given(contestCommandService)
                .updateContestSortCustom(any(), any());

        mockMvc.perform(put("/contests/{contestId}/sort/custom", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requests)))
                .andExpect(status().isBadRequest())
                .andDo(document("update-contest-sort-custom-fail-duplicate-teamId",
                        requestFields(
                                arrayFieldWithPath("[]", "정렬 순서를 담은 팀 배열"),
                                numberFieldWithPath("[].teamId", "팀 ID(중복 존재)"),
                                numberFieldWithPath("[].itemOrder", "팀의 정렬 순서")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] request에 중복 itemOrder가 있으면 수동 정렬 저장은 실패한다.")
    void request에_중복_itemOrder가_있으면_수동_정렬_저장은_실패한다() throws Exception {
        final List<ContestSortCustomRequest> requests = List.of(new ContestSortCustomRequest(1L, 1),
                new ContestSortCustomRequest(2L, 3), new ContestSortCustomRequest(3L, 1));

        willThrow(new ContestException(DUPLICATE_ITEM_ORDER_IN_SORT_REQUEST)).given(contestCommandService)
                .updateContestSortCustom(any(), any());

        mockMvc.perform(put("/contests/{contestId}/sort/custom", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requests)))
                .andExpect(status().isBadRequest())
                .andDo(document("update-contest-sort-custom-fail-duplicate-itemOrder",
                        requestFields(
                                arrayFieldWithPath("[]", "정렬 순서를 담은 팀 배열"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                numberFieldWithPath("[].itemOrder", "팀의 정렬 순서(중복 존재)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 요청 팀 개수와 저장된 팀 개수가 다르면 수동 정렬 저장은 실패한다.")
    void 요청_팀_개수와_저장된_팀_개수가_다르면_수동_정렬_저장은_실패한다() throws Exception {
        final List<ContestSortCustomRequest> requests = List.of(new ContestSortCustomRequest(1L, 1),
                new ContestSortCustomRequest(2L, 3), new ContestSortCustomRequest(3L, 2));

        willThrow(new ContestException(INVALID_CONTEST_SORT_CUSTOM_REQUEST)).given(contestCommandService)
                .updateContestSortCustom(any(), any());

        mockMvc.perform(put("/contests/{contestId}/sort/custom", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requests)))
                .andExpect(status().isBadRequest())
                .andDo(document("update-contest-sort-custom-fail-different-size"));
    }

    @Test
    @DisplayName("[실패] 저장된 팀 개수보다 itemOrder가 크면 수동 정렬 저장은 실패한다.")
    void 저장된_팀_개수보다_itemOrder가_크면_수동_정렬_저장은_실패한다() throws Exception {
        final List<ContestSortCustomRequest> requests = List.of(new ContestSortCustomRequest(1L, 1),
                new ContestSortCustomRequest(2L, 3), new ContestSortCustomRequest(3L, 2));

        willThrow(new ContestException(INVALID_ITEM_ORDER)).given(contestCommandService)
                .updateContestSortCustom(any(), any());

        mockMvc.perform(put("/contests/{contestId}/sort/custom", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requests)))
                .andExpect(status().isBadRequest())
                .andDo(document("update-contest-sort-custom-fail-over-itemOrder"));
    }

    @Test
    @DisplayName("[성공] 정상적인 요청이면 투표_로그가_최신순으로_조회된다.")
    void 정상적인_요청이면_투표_로그가_최신순으로_조회된다() throws Exception {
        final List<ContestVoteLogResponse> content = List.of(
                new ContestVoteLogResponse("이옵스", "lee@pusan.ac.kr", "teamA", now()),
                new ContestVoteLogResponse("김옵스", "kim@pusan.ac.kr", "teamB", now().minusSeconds(1)));

        final Page<ContestVoteLogResponse> page = new PageImpl<>(content,
                PageRequest.of(0, 20, Sort.by(DESC, "votedAt")), 2);

        when(contestVoteQueryService.getContestVoteLog(any(), anyInt(), anyInt())).thenReturn(page);

        mockMvc.perform(get("/contests/{contestId}/vote-log", 1)
                        .param("page", "0")
                        .param("size", "20")
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-contest-vote-log",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("page").description("페이지 번호 (0부터 시작)").optional(),
                                parameterWithName("size").description("페이지 크기").optional()
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseFields(
                                arrayFieldWithPath("content[]", "투표 로그 목록 (최신순)"),
                                stringFieldWithPath("content[].voterName", "투표자 이름 (탈퇴한 투표자는 null)").optional(),
                                stringFieldWithPath("content[].voterEmail", "투표자 이메일 (탈퇴한 투표자는 null)").optional(),
                                stringFieldWithPath("content[].teamName", "투표한 팀 이름"),
                                dateTimeFieldWithPath("content[].votedAt", "투표 시점"),

                                subsectionFieldWithPath("pageable", "페이지 정보"),
                                booleanFieldWithPath("last", "마지막 페이지 여부"),
                                numberFieldWithPath("totalPages", "전체 페이지 수"),
                                numberFieldWithPath("totalElements", "전체 요소 수"),
                                booleanFieldWithPath("first", "첫 페이지 여부"),
                                numberFieldWithPath("size", "페이지 크기"),
                                numberFieldWithPath("number", "현재 페이지 번호"),
                                subsectionFieldWithPath("sort", "정렬 정보"),
                                numberFieldWithPath("numberOfElements", "현재 페이지 요소 수"),
                                booleanFieldWithPath("empty", "비어있는 페이지 여부"))));
    }

    @Test
    @DisplayName("[성공] 대회의 투표 랭킹을 조회할 수 있다.")
    void 대회의_투표_랭킹을_조회할_수_있다() throws Exception {
        final List<ContestRankingResponse> responses = List.of(
                new ContestRankingResponse(1, 10L, "팀 A", "AI 번역기", "AI 트랙", 150L),
                new ContestRankingResponse(2, 11L, "팀 B", "헬스 분석기", "헬스케어 트랙", 120L),
                new ContestRankingResponse(2, 12L, "팀 C", "노인 케어봇", "AI 트랙", 120L),
                new ContestRankingResponse(4, 13L, "팀 D", "감정 분석기", "AI 트랙", 85L)  // 3 → 4
        );

        when(contestVoteQueryService.getTeamRanking(any())).thenReturn(responses);

        mockMvc.perform(get("/contests/{contestId}/ranking", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-team-ranking",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "팀 랭킹 목록"),
                                numberFieldWithPath("[].rank", "투표 기준 순위 (Ranking) 예: 1-2-2-4"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                stringFieldWithPath("[].teamName", "팀명"),
                                stringFieldWithPath("[].projectName", "프로젝트명"),
                                stringFieldWithPath("[].trackName", "트랙/분과명"),
                                numberFieldWithPath("[].voteCount", "투표 수")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 투표 랭킹 조회 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_투표_랭킹_조회_시_에러를_반환한다() throws Exception {
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestVoteQueryService)
                .getTeamRanking(any());

        mockMvc.perform(get("/contests/{contestId}/ranking", 999)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-team-ranking-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 대회의 투표 집계를 조회할 수 있다.")
    void 대회의_투표_집계를_조회할_수_있다() throws Exception {
        final ContestVoteStatisticsResponse response = new ContestVoteStatisticsResponse(366L, 249L, 1.5);

        when(contestVoteQueryService.getVoteStatistics(any())).thenReturn(response);

        mockMvc.perform(get("/contests/{contestId}/votes/statistics", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-vote-statistics",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseFields(
                                numberFieldWithPath("totalVotes", "총 투표 수"),
                                numberFieldWithPath("totalVoters", "투표한 사람 수"),
                                numberFieldWithPath("averageVotesPerVoter", "1인당 평균 투표 수")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 투표 집계 조회 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_투표_집계_조회_시_에러를_반환한다() throws Exception {
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestVoteQueryService)
                .getVoteStatistics(any());

        mockMvc.perform(get("/contests/{contestId}/votes/statistics", 999)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-vote-statistics-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 대회의 투표 리포트를 조회할 수 있다.")
    void 대회의_투표_리포트를_조회할_수_있다() throws Exception {
        final ContestVoteReportResponse response = new ContestVoteReportResponse(
                "CSE 캡스톤디자인 2026",
                LocalDateTime.of(2026, 9, 30, 0, 0),
                LocalDateTime.of(2026, 10, 1, 13, 0),
                true,
                LocalDateTime.of(2026, 10, 1, 13, 0),
                2,
                339L,
                477L,
                1.4,
                46,
                10.4,
                0,
                List.of(
                        new DailyVoteResponse(LocalDate.of(2026, 9, 30), 131L, 166L),
                        new DailyVoteResponse(LocalDate.of(2026, 10, 1), 220L, 311L)
                ),
                List.of(
                        new VoteUsageResponse(1L, 201L, 59.3),
                        new VoteUsageResponse(2L, 138L, 40.7)
                ),
                List.of(
                        new HourlyVoteResponse(LocalDateTime.of(2026, 9, 30, 0, 0), 7L, 5L),
                        new HourlyVoteResponse(LocalDateTime.of(2026, 9, 30, 1, 0), 13L, 14L)
                ),
                List.of(
                        new VoterRoleResponse("ROLE_학생", 320L, 94.4),
                        new VoterRoleResponse("ROLE_교수", 17L, 5.0),
                        new VoterRoleResponse(null, 2L, 0.6)
                ),
                List.of(
                        new AdmissionYearResponse(2021, 120L, 35.4),
                        new AdmissionYearResponse(2022, 200L, 59.0),
                        new AdmissionYearResponse(null, 19L, 5.6)
                ),
                List.of(
                        new TrackVoteResponse("AI 트랙", 20, 250L, 12.5),
                        new TrackVoteResponse("웹 트랙", 26, 227L, 8.7)
                ),
                List.of(
                        new TrackRankingResponse("AI 트랙", List.of(
                                new ContestRankingResponse(1, 11L, "팀 A", "스마트 화분", "AI 트랙", 42L),
                                new ContestRankingResponse(2, 13L, "팀 C", "노인 케어봇", "AI 트랙", 30L),
                                new ContestRankingResponse(3, 15L, "팀 E", "감정 분석기", "AI 트랙", 21L)
                        )),
                        new TrackRankingResponse("웹 트랙", List.of(
                                new ContestRankingResponse(1, 12L, "팀 B", "캠퍼스 지도", "웹 트랙", 38L),
                                new ContestRankingResponse(2, 14L, "팀 D", "스터디 매칭", "웹 트랙", 25L),
                                new ContestRankingResponse(2, 16L, "팀 F", "중고 거래", "웹 트랙", 25L)
                        ))
                ),
                List.of(
                        new ContestRankingResponse(1, 11L, "팀 A", "스마트 화분", "AI 트랙", 42L),
                        new ContestRankingResponse(2, 12L, "팀 B", "캠퍼스 지도", "웹 트랙", 38L)
                )
        );

        when(contestVoteQueryService.getVoteReport(any(Long.class))).thenReturn(response);

        mockMvc.perform(get("/contests/{contestId}/votes/report", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-vote-report",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseFields(
                                stringFieldWithPath("contestName", "대회 이름"),
                                dateTimeFieldWithPath("voteStartAt", "투표 시작 일시"),
                                dateTimeFieldWithPath("voteEndAt", "투표 종료 일시"),
                                booleanFieldWithPath("isVoteEnded", "투표 마감 여부 (false면 현재 시각 기준 중간 집계)"),
                                dateTimeFieldWithPath("aggregatedAt", "집계 기준 시각 (마감 후에는 투표 종료 일시, 마감 전에는 현재 시각)"),
                                numberFieldWithPath("maxVotesLimit", "1인 최대 투표 수"),
                                numberFieldWithPath("totalVoters", "투표한 사람 수"),
                                numberFieldWithPath("totalVotes", "총 투표 수"),
                                numberFieldWithPath("averageVotesPerVoter", "1인당 평균 투표 수"),
                                numberFieldWithPath("teamCount", "참여 팀 수"),
                                numberFieldWithPath("averageVotesPerTeam", "팀당 평균 득표 수"),
                                numberFieldWithPath("zeroVoteTeamCount", "득표가 없는 팀 수"),
                                arrayFieldWithPath("dailyVotes", "일자별 투표 (hourlyVotes와 같은 기간의 모든 날짜, 날짜 오름차순, 표가 없는 날은 0)"),
                                stringFieldWithPath("dailyVotes[].date", "투표 날짜 (yyyy-MM-dd)"),
                                numberFieldWithPath("dailyVotes[].voterCount", "해당 날짜에 투표한 사람 수"),
                                numberFieldWithPath("dailyVotes[].voteCount", "해당 날짜의 투표 수"),
                                arrayFieldWithPath("voteUsages", "사용한 투표 수별 투표자 분포 (1표 ~ 1인 최대 투표 수, 한도가 줄어 한도보다 많이 투표한 투표자가 있으면 그 투표 수까지)"),
                                numberFieldWithPath("voteUsages[].usedVotes", "사용한 투표 수"),
                                numberFieldWithPath("voteUsages[].voterCount", "투표자 수"),
                                numberFieldWithPath("voteUsages[].ratio", "전체 투표자 대비 비율 (%)"),
                                arrayFieldWithPath("hourlyVotes", "투표 시작 ~ 집계 시점까지 1시간 단위 투표 추이 (투표 기간이 바뀌어 기간 밖에 남은 표가 있으면 그 시간대까지 넓힘)"),
                                dateTimeFieldWithPath("hourlyVotes[].hour", "시간대 시작 시각"),
                                numberFieldWithPath("hourlyVotes[].voteCount", "해당 시간대의 투표 수"),
                                numberFieldWithPath("hourlyVotes[].cumulativeVoterCount", "해당 시간대까지의 누적 투표자 수"),
                                arrayFieldWithPath("voterRoles", "대표 역할별 투표자 구성"),
                                stringFieldWithPath("voterRoles[].role", "대표 역할 (탈퇴 등으로 역할을 알 수 없으면 null)").optional(),
                                numberFieldWithPath("voterRoles[].voterCount", "투표자 수"),
                                numberFieldWithPath("voterRoles[].ratio", "전체 투표자 대비 비율 (%)"),
                                arrayFieldWithPath("admissionYears", "입학연도(학번 앞 4자리)별 투표자 구성 (연도 오름차순)"),
                                numberFieldWithPath("admissionYears[].admissionYear", "입학연도 (학생이 아니거나 학번이 없거나 탈퇴한 투표자는 null)").optional(),
                                numberFieldWithPath("admissionYears[].voterCount", "투표자 수"),
                                numberFieldWithPath("admissionYears[].ratio", "전체 투표자 대비 비율 (%)"),
                                arrayFieldWithPath("trackVotes", "분과별 득표 (득표 수 내림차순)"),
                                stringFieldWithPath("trackVotes[].trackName", "분과명 (분과가 없는 팀은 null)").optional(),
                                numberFieldWithPath("trackVotes[].teamCount", "분과 팀 수"),
                                numberFieldWithPath("trackVotes[].voteCount", "분과 득표 수"),
                                numberFieldWithPath("trackVotes[].averageVotesPerTeam", "분과 팀당 평균 득표 수"),
                                arrayFieldWithPath("trackTopRankings", "분과별 1~3위 (분과 순서는 trackVotes와 동일)"),
                                stringFieldWithPath("trackTopRankings[].trackName", "분과명 (분과가 없는 팀은 null)").optional(),
                                arrayFieldWithPath("trackTopRankings[].rankings", "분과 안 3위까지의 팀 (동점 포함, 득표 없는 팀 제외)"),
                                numberFieldWithPath("trackTopRankings[].rankings[].rank", "분과 안 순위 (동점은 같은 순위)"),
                                numberFieldWithPath("trackTopRankings[].rankings[].teamId", "팀 ID"),
                                stringFieldWithPath("trackTopRankings[].rankings[].teamName", "팀명"),
                                stringFieldWithPath("trackTopRankings[].rankings[].projectName", "프로젝트명"),
                                stringFieldWithPath("trackTopRankings[].rankings[].trackName", "분과명 (분과가 없는 팀은 null)").optional(),
                                numberFieldWithPath("trackTopRankings[].rankings[].voteCount", "투표 수"),
                                arrayFieldWithPath("rankings", "팀 순위 목록"),
                                numberFieldWithPath("rankings[].rank", "투표 기준 순위 (Ranking) 예: 1-2-2-4"),
                                numberFieldWithPath("rankings[].teamId", "팀 ID"),
                                stringFieldWithPath("rankings[].teamName", "팀명"),
                                stringFieldWithPath("rankings[].projectName", "프로젝트명"),
                                stringFieldWithPath("rankings[].trackName", "트랙/분과명 (분과가 없는 팀은 null)").optional(),
                                numberFieldWithPath("rankings[].voteCount", "투표 수")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 투표 리포트 조회 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_투표_리포트_조회_시_404_에러를_반환한다() throws Exception {
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestVoteQueryService)
                .getVoteReport(any(Long.class));

        mockMvc.perform(get("/contests/{contestId}/votes/report", 999)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-vote-report-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 투표가 마감된 대회의 투표 결과 PDF를 다운로드할 수 있다.")
    void 투표가_마감된_대회의_투표_결과_PDF를_다운로드할_수_있다() throws Exception {
        final FileDownload download = new FileDownload(
                new ByteArrayResource("pdf-binary".getBytes()), "CSE캡스톤디자인2026_투표결과_20261001.pdf",
                MediaType.APPLICATION_PDF_VALUE);

        when(contestVoteReportFileQueryService.generateVoteReportPdf(any())).thenReturn(download);

        mockMvc.perform(get("/contests/{contestId}/votes/report/download", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("download-vote-report-pdf",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseHeaders(
                                headerWithName(HttpHeaders.CONTENT_TYPE).description("application/pdf"),
                                headerWithName(HttpHeaders.CONTENT_DISPOSITION).description("attachment; filename=\"...pdf\"")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 투표가 마감되지 않은 대회의 투표 결과 PDF 다운로드 시 400 에러를 반환한다.")
    void 투표가_마감되지_않은_대회의_투표_결과_PDF_다운로드_시_400_에러를_반환한다() throws Exception {
        willThrow(new ContestException(VOTE_NOT_ENDED))
                .given(contestVoteReportFileQueryService)
                .generateVoteReportPdf(any());

        mockMvc.perform(get("/contests/{contestId}/votes/report/download", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isBadRequest())
                .andDo(document("download-vote-report-pdf-fail-vote-not-ended",
                        pathParameters(
                                parameterWithName("contestId").description("투표가 마감되지 않은 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 투표 결과 PDF 다운로드 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_투표_결과_PDF_다운로드_시_404_에러를_반환한다() throws Exception {
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestVoteReportFileQueryService)
                .generateVoteReportPdf(any());

        mockMvc.perform(get("/contests/{contestId}/votes/report/download", 999)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("download-vote-report-pdf-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 대회의 팀별 프로젝트 등록 현황을 조회할 수 있다.")
    void 대회의_팀별_프로젝트_등록_현황을_조회할_수_있다() throws Exception {
        final List<ContestSubmissionResponse> responses = List.of(
                new ContestSubmissionResponse(1L, "딥러닝 드리머즈", "AI 음성 번역기", "소프트웨어/인공지능", true),
                new ContestSubmissionResponse(2L, "패킷 마스터즈", "실시간 트래픽 분석기", "네트워크/통신", true),
                new ContestSubmissionResponse(3L, "시큐리티 가디언즈", "IoT 취약점 스캐너", "하드웨어/보안", false)
        );

        when(contestQueryService.getTeamSubmissions(any())).thenReturn(responses);

        mockMvc.perform(get("/contests/{contestId}/team-detail-submissions", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-team-submissions",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "팀별 프로젝트 등록 현황 목록"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                stringFieldWithPath("[].teamName", "팀명"),
                                stringFieldWithPath("[].projectName", "프로젝트명"),
                                stringFieldWithPath("[].trackName", "트랙/분과명"),
                                booleanFieldWithPath("[].isSubmitted", "프로젝트 제출 여부")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 프로젝트 등록 현황 조회 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_프로젝트_등록_현황_조회_시_에러를_반환한다() throws Exception {
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestQueryService)
                .getTeamSubmissions(any());

        mockMvc.perform(get("/contests/{contestId}/team-detail-submissions", 999)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-team-submissions-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        )
                ));
    }

    private void loginMember() {
        when(memberArgumentResolver.supportsParameter(any())).thenReturn(true);
        when(memberArgumentResolver.resolveArgument(any(), any(), any(), any())).thenReturn(member);
    }

    @Test
    @DisplayName("[성공] 제출물 상세를 조회한다.")
    void 제출물_상세를_조회한다() throws Exception {
        loginMember();
        final ContestSubmissionDetailResponse response = new ContestSubmissionDetailResponse(
                12L, 3L, "오퍼스", "교내 성과 관리 플랫폼", "AI/데이터", "최종 발표 자료",
                SubmissionStatus.SUBMITTED,
                LocalDateTime.of(2026, 6, 5, 23, 59, 59),
                LocalDateTime.of(2026, 6, 1, 10, 12, 33),
                LocalDateTime.of(2026, 6, 3, 22, 1, 0),
                List.of(
                        new ContestSubmissionFileResponse(101L, "발표자료.pdf", 1048576L),
                        new ContestSubmissionFileResponse(102L, "데모영상.mp4", 20971520L)
                ),
                2
        );

        when(contestSubmissionQueryService.getSubmissionDetail(any(), any(), any())).thenReturn(response);

        mockMvc.perform(get("/contests/{contestId}/submissions/{submissionId}", 1L, 12L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-submission-detail",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("submissionId").description("제출 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        ),
                        responseFields(
                                numberFieldWithPath("submissionId", "제출 ID"),
                                numberFieldWithPath("teamId", "팀 ID"),
                                stringFieldWithPath("teamName", "팀 이름"),
                                stringFieldWithPath("projectOverview", "프로젝트 설명"),
                                stringFieldWithPath("trackName", "분과명 (분과 미지정 시 null)"),
                                stringFieldWithPath("submissionItemName", "제출 항목명"),
                                stringFieldWithPath("status", "제출 상태(계산값) - 단건 조회에서는 SUBMITTED / LATE"),
                                dateTimeFieldWithPath("deadlineAt", "제출 마감일시"),
                                dateTimeFieldWithPath("firstSubmittedAt", "최초 제출일시"),
                                dateTimeFieldWithPath("lastModifiedAt", "마지막 수정일시"),
                                arrayFieldWithPath("files[]", "업로드된 파일 목록"),
                                numberFieldWithPath("files[].fileId", "파일 ID"),
                                stringFieldWithPath("files[].fileName", "파일명"),
                                numberFieldWithPath("files[].fileSize", "파일 용량 (byte)"),
                                numberFieldWithPath("feedbackCount", "피드백 개수 (이 제출물의 팀·제출 항목에 달린 피드백 기준, 파일을 모두 삭제했다가 다시 제출하기 전의 피드백도 포함)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 제출물 상세 조회 시 404 에러를 반환한다.")
    void 존재하지_않는_제출물_상세_조회_시_에러를_반환한다() throws Exception {
        loginMember();

        willThrow(new ContestException(ContestExceptionType.NOT_FOUND_SUBMISSION))
                .given(contestSubmissionQueryService)
                .getSubmissionDetail(any(), any(), any());

        mockMvc.perform(get("/contests/{contestId}/submissions/{submissionId}", 1L, 999L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-submission-detail-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("submissionId").description("존재하지 않는 제출 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 공개 범위에 따른 열람 권한이 없으면 403 에러를 반환한다.")
    void 공개_범위_열람_권한이_없으면_에러를_반환한다() throws Exception {
        loginMember();

        willThrow(new ContestException(ContestExceptionType.NOT_ALLOWED_TO_VIEW_SUBMISSION))
                .given(contestSubmissionQueryService)
                .getSubmissionDetail(any(), any(), any());

        mockMvc.perform(get("/contests/{contestId}/submissions/{submissionId}", 1L, 12L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isForbidden())
                .andDo(document("get-submission-detail-fail-forbidden",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("submissionId").description("제출 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 팀의 제출물 항목별 현황을 조회한다.")
    void 팀_제출물_현황을_조회한다() throws Exception {
        loginMember();
        final List<TeamSubmissionItemResponse> responses = List.of(
                new TeamSubmissionItemResponse(10L, 12L, "최종 발표 자료", "발표 자료를 제출하세요",
                        LocalDateTime.of(2026, 6, 5, 23, 59, 59), SubmissionStatus.SUBMITTED,
                        List.of(new FileResponse(101L, "발표자료.pdf", 1048576L))),
                new TeamSubmissionItemResponse(11L, null, "포스터", "포스터를 제출하세요",
                        LocalDateTime.of(2026, 6, 10, 23, 59, 59), SubmissionStatus.NOT_SUBMITTED, List.of()));

        when(contestSubmissionQueryService.getTeamSubmissionStatuses(any(), any(), any(), any()))
                .thenReturn(responses);

        mockMvc.perform(get("/contests/{contestId}/submissions", 1L)
                        .param("teamId", "3")
                        .param("status", "SUBMITTED")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-team-submissions",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        queryParameters(
                                parameterWithName("teamId").description("조회할 팀 ID"),
                                parameterWithName("status").description(
                                        "제출 상태 필터 (SUBMITTED / LATE / NOT_SUBMITTED / NOT_SUBMITTED_AFTER_DEADLINE)")
                                        .optional()
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "팀 제출물 항목별 현황 목록"),
                                numberFieldWithPath("[].submissionItemId", "제출 항목 ID"),
                                numberFieldWithPath("[].submissionId", "제출 ID (미제출이면 null)").optional(),
                                stringFieldWithPath("[].submissionItemName", "제출 항목명"),
                                stringFieldWithPath("[].description", "제출 항목 설명"),
                                dateTimeFieldWithPath("[].deadlineAt", "제출 마감일시"),
                                stringFieldWithPath("[].status", "제출 상태 (계산값)"),
                                arrayFieldWithPath("[].files", "업로드된 파일 목록 (미제출이면 빈 배열)"),
                                numberFieldWithPath("[].files[].fileId", "파일 ID"),
                                stringFieldWithPath("[].files[].fileName", "파일명"),
                                numberFieldWithPath("[].files[].fileSize", "파일 용량 (byte)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 팀 제출물 현황을 조회하면 404 에러를 반환한다.")
    void 존재하지_않는_대회의_팀_제출물_현황_조회_시_에러를_반환한다() throws Exception {
        loginMember();

        willThrow(new ContestException(ContestExceptionType.NOT_FOUND_CONTEST))
                .given(contestSubmissionQueryService)
                .getTeamSubmissionStatuses(any(), any(), any(), any());

        mockMvc.perform(get("/contests/{contestId}/submissions", 999L)
                        .param("teamId", "3")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-team-submissions-fail-contest-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        queryParameters(
                                parameterWithName("teamId").description("조회할 팀 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 팀의 마감 예정 제출 항목을 조회한다.")
    void 팀_마감_예정_제출_항목을_조회한다() throws Exception {
        loginMember();
        final List<UpcomingSubmissionResponse> responses = List.of(
                new UpcomingSubmissionResponse(201L, "중간 발표 자료",
                        LocalDateTime.of(2026, 6, 5, 23, 59, 0), LocalDateTime.of(2026, 6, 1, 10, 0, 0),
                        SubmissionStatus.SUBMITTED),
                new UpcomingSubmissionResponse(202L, "최종 보고서",
                        LocalDateTime.of(2026, 6, 18, 23, 59, 0), null, SubmissionStatus.NOT_SUBMITTED));

        when(contestSubmissionQueryService.getUpcomingTeamSubmissions(any(), any(), any()))
                .thenReturn(responses);

        mockMvc.perform(get("/contests/{contestId}/submissions/upcoming", 1L)
                        .param("teamId", "3")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-upcoming-submissions",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        queryParameters(
                                parameterWithName("teamId").description("조회할 팀 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "마감 예정 제출 항목 목록 (마감일 오름차순)"),
                                numberFieldWithPath("[].submissionItemId", "제출 항목 ID"),
                                stringFieldWithPath("[].submissionItemName", "제출 항목명"),
                                dateTimeFieldWithPath("[].deadlineAt", "제출 마감일시"),
                                dateTimeFieldWithPath("[].lastModifiedAt", "최종 수정일시 (미제출이면 null)").optional(),
                                stringFieldWithPath("[].status",
                                        "제출 상태 (계산값: SUBMITTED / LATE / NOT_SUBMITTED)")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 마감 예정 제출 항목을 조회하면 404 에러를 반환한다.")
    void 존재하지_않는_대회의_마감_예정_제출_항목_조회_시_에러를_반환한다() throws Exception {
        loginMember();

        willThrow(new ContestException(ContestExceptionType.NOT_FOUND_CONTEST))
                .given(contestSubmissionQueryService)
                .getUpcomingTeamSubmissions(any(), any(), any());

        mockMvc.perform(get("/contests/{contestId}/submissions/upcoming", 999L)
                        .param("teamId", "3")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-upcoming-submissions-fail-contest-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        queryParameters(
                                parameterWithName("teamId").description("조회할 팀 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 제출 항목에 파일을 제출한다.")
    void 제출_항목에_파일을_제출한다() throws Exception {
        loginMember();
        final MockMultipartFile file = new MockMultipartFile(
                "files", "발표자료.pdf", "application/pdf", "file-content".getBytes());

        when(contestSubmissionCommandService.createSubmission(any(), any(), any(), any(), any()))
                .thenReturn(new SubmissionCreateResponse(12L));

        mockMvc.perform(multipart("/contests/{contestId}/submission-items/{submissionItemId}/submissions", 1L, 10L)
                        .file(file)
                        .queryParam("teamId", "3")
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andDo(document("create-submission",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("submissionItemId").description("제출 항목 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        ),
                        queryParameters(
                                parameterWithName("teamId").description("제출하는 팀 ID")
                        ),
                        requestParts(
                                partWithName("files").description("업로드할 파일 목록 (여러 개 가능)")
                        ),
                        responseFields(
                                numberFieldWithPath("submissionId", "생성된 제출 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 기존 제출물에 파일을 추가한다.")
    void 기존_제출물에_파일을_추가한다() throws Exception {
        loginMember();
        final MockMultipartFile file = new MockMultipartFile(
                "files", "추가자료.pdf", "application/pdf", "file-content".getBytes());

        doNothing().when(contestSubmissionCommandService).addSubmissionFiles(any(), any(), any(), any());

        mockMvc.perform(multipart("/contests/{contestId}/submissions/{submissionId}/files", 1L, 12L)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andDo(document("add-submission-files",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("submissionId").description("제출 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        ),
                        requestParts(
                                partWithName("files").description("추가할 파일 목록 (기존 파일 포함 maxFileCount 이내)")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 제출물의 파일 한 건을 삭제한다.")
    void 제출물의_파일_한_건을_삭제한다() throws Exception {
        loginMember();

        doNothing().when(contestSubmissionCommandService).deleteSubmissionFile(any(), any(), any(), any());

        mockMvc.perform(delete("/contests/{contestId}/submissions/{submissionId}/files/{fileId}", 1L, 12L, 101L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNoContent())
                .andDo(document("delete-submission-file",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("submissionId").description("제출 ID"),
                                parameterWithName("fileId").description("삭제할 파일 ID (FileDocument ID)")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 대회의 템플릿을 조회한다.")
    void 대회의_템플릿_설정을_조회한다() throws Exception {
        final ContestTemplateResponse response = new ContestTemplateResponse(
                true, true, true, true, true, true,
                true, true, true, true, true, true
        );

        when(contestQueryService.getContestTemplate(any())).thenReturn(response);

        mockMvc.perform(get("/contests/{contestId}/template", 1))
                .andExpect(status().isOk())
                .andDo(document("get-contest-template",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        responseFields(
                                booleanFieldWithPath("trackRequired", "트랙/분과 필수 여부"),
                                booleanFieldWithPath("projectNameRequired", "프로젝트명 필수 여부"),
                                booleanFieldWithPath("teamNameRequired", "팀명 필수 여부"),
                                booleanFieldWithPath("leaderRequired", "팀장 필수 여부"),
                                booleanFieldWithPath("teamMembersRequired", "팀원 필수 여부"),
                                booleanFieldWithPath("professorRequired", "지도교수 필수 여부"),
                                booleanFieldWithPath("githubPathRequired", "GitHub 링크 필수 여부"),
                                booleanFieldWithPath("youTubePathRequired", "YouTube 링크 필수 여부"),
                                booleanFieldWithPath("productionPathRequired", "배포 링크 필수 여부"),
                                booleanFieldWithPath("overviewRequired", "프로젝트 개요 필수 여부"),
                                booleanFieldWithPath("posterRequired", "포스터 필수 여부"),
                                booleanFieldWithPath("imagesRequired", "이미지 필수 여부")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 템플릿 조회 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_템플릿_조회_시_에러를_반환한다() throws Exception {
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestQueryService)
                .getContestTemplate(any());

        mockMvc.perform(get("/contests/{contestId}/template", 999))
                .andExpect(status().isNotFound())
                .andDo(document("get-contest-template-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 대회의 템플릿을 수정한다.")
    void 대회의_템플릿_설정을_수정한다() throws Exception {
        final ContestTemplateRequest request = new ContestTemplateRequest(
                false, false, false, false, false, false,
                false, false, false, false, false, false
        );

        doNothing().when(contestCommandService).updateContestTemplate(any(), any());

        mockMvc.perform(put("/contests/{contestId}/template", 1)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andDo(document("update-contest-template",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestFields(
                                booleanFieldWithPath("trackRequired", "트랙/분과 필수 여부"),
                                booleanFieldWithPath("projectNameRequired", "프로젝트명 필수 여부"),
                                booleanFieldWithPath("teamNameRequired", "팀명 필수 여부"),
                                booleanFieldWithPath("leaderRequired", "팀장 필수 여부"),
                                booleanFieldWithPath("teamMembersRequired", "팀원 필수 여부"),
                                booleanFieldWithPath("professorRequired", "지도교수 필수 여부"),
                                booleanFieldWithPath("githubPathRequired", "GitHub 링크 필수 여부"),
                                booleanFieldWithPath("youTubePathRequired", "YouTube 링크 필수 여부"),
                                booleanFieldWithPath("productionPathRequired", "배포 링크 필수 여부"),
                                booleanFieldWithPath("overviewRequired", "프로젝트 개요 필수 여부"),
                                booleanFieldWithPath("posterRequired", "포스터 필수 여부"),
                                booleanFieldWithPath("imagesRequired", "이미지 필수 여부")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 템플릿 수정 시 404 에러를 반환한다.")
    void 존재하지_않는_대회의_템플릿_수정_시_에러를_반환한다() throws Exception {
        final ContestTemplateRequest request = new ContestTemplateRequest(
                false, false, false, false, false, false,
                false, false, false, false, false, false
        );

        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestCommandService)
                .updateContestTemplate(any(), any());

        mockMvc.perform(put("/contests/{contestId}/template", 999)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andDo(document("update-contest-template-fail-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 비회원용 메인 페이지 API로 대회의 팀 목록을 조회한다.")
    void 비회원용_대회의_팀_목록을_조회한다() throws Exception {
        final List<TeamSummaryResponse.AwardInfo> awards = List.of(
                new TeamSummaryResponse.AwardInfo("대상", "#FF0000"),
                new TeamSummaryResponse.AwardInfo("우수상", "#00A3FF")
        );

        final List<TeamSummaryResponse> responses = List.of(
                new TeamSummaryResponse(1L, "team1", "team1 Project", false, false, awards),
                new TeamSummaryResponse(2L, "team2", "team2 Project", false, false, List.of())
        );

        when(contestQueryService.getContestTeamSummariesPublic(anyLong())).thenReturn(responses);

        mockMvc.perform(get("/contests/{contestId}/teams/public", 1L))
                .andExpect(status().isOk())
                .andDo(document("get-contest-team-summaries-public",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "팀 목록"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                stringFieldWithPath("[].teamName", "팀명"),
                                stringFieldWithPath("[].projectName", "프로젝트명"),
                                booleanFieldWithPath("[].isLiked", "좋아요 여부 (항상 false)"),
                                booleanFieldWithPath("[].isVoted", "투표 여부 (항상 false)"),
                                arrayFieldWithPath("[].awards", "수상 목록"),
                                stringFieldWithPath("[].awards[].awardName", "수상명"),
                                stringFieldWithPath("[].awards[].awardColor", "수상 색상")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 회원 전용 메인 페이지 API로 팀 목록을 조회한다. (미투표 기간)")
    void 회원이_대회의_팀_목록을_조회한다_미투표_기간() throws Exception {
        final List<TeamSummaryResponse.AwardInfo> awards = List.of(
                new TeamSummaryResponse.AwardInfo("대상", "#FF0000")
        );
        final List<TeamSummaryResponse> responses = List.of(
                new TeamSummaryResponse(1L, "team1", "team1 Project", true, false, awards),
                new TeamSummaryResponse(2L, "team2", "team2 Project", false, false, List.of())
        );

        when(contestQueryService.getContestTeamSummaries(anyLong(), any())).thenReturn(responses);

        mockMvc.perform(get("/contests/{contestId}/teams", 1L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-contest-team-summaries-member-non-voting",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "팀 목록"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                stringFieldWithPath("[].teamName", "팀명"),
                                stringFieldWithPath("[].projectName", "프로젝트명"),
                                booleanFieldWithPath("[].isLiked",
                                        "좋아요 여부 (투표 기간인 경우 false, 회원은 로그인한 사용자의 좋아요 여부에 따라)"),
                                booleanFieldWithPath("[].isVoted",
                                        "투표 여부 (투표 기간이 아닌 경우 false, 회원은 로그인한 사용자의 투표 여부에 따라)"),
                                arrayFieldWithPath("[].awards", "수상 목록"),
                                stringFieldWithPath("[].awards[].awardName", "수상명"),
                                stringFieldWithPath("[].awards[].awardColor", "수상 색상")
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 회원 전용 메인 페이지 API로 팀 목록을 조회한다. (투표 기간)")
    void 회원이_대회의_팀_목록을_조회한다_투표_기간() throws Exception {
        final List<TeamSummaryResponse.AwardInfo> awards = List.of(
                new TeamSummaryResponse.AwardInfo("대상", "#FF0000")
        );
        final List<TeamSummaryResponse> responses = List.of(
                new TeamSummaryResponse(1L, "team1", "team1 Project", false, true, awards),
                new TeamSummaryResponse(2L, "team2", "team2 Project", false, false, List.of())
        );

        when(contestQueryService.getContestTeamSummaries(anyLong(), any())).thenReturn(responses);

        mockMvc.perform(get("/contests/{contestId}/teams", 1L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-contest-team-summaries-member-voting",
                        pathParameters(
                                parameterWithName("contestId").description("대회의 고유 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        ),
                        responseFields(
                                arrayFieldWithPath("[]", "팀 목록"),
                                numberFieldWithPath("[].teamId", "팀 ID"),
                                stringFieldWithPath("[].teamName", "팀명"),
                                stringFieldWithPath("[].projectName", "프로젝트명"),
                                booleanFieldWithPath("[].isLiked",
                                        "좋아요 여부 (투표 기간인 경우 false, 회원은 로그인한 사용자의 좋아요 여부에 따라)"),
                                booleanFieldWithPath("[].isVoted",
                                        "투표 여부 (투표 기간이 아닌 경우 false, 회원은 로그인한 사용자의 투표 여부에 따라)"),
                                arrayFieldWithPath("[].awards", "수상 목록"),
                                stringFieldWithPath("[].awards[].awardName", "수상명"),
                                stringFieldWithPath("[].awards[].awardColor", "수상 색상")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회 ID로 조회 시 404 에러를 반환한다.")
    void 존재하지_않는_대회_ID로_조회_시_에러를_반환한다() throws Exception {
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestQueryService)
                .getContestTeamSummaries(anyLong(), any());

        mockMvc.perform(get("/contests/{contestId}/teams", 999L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-contest-team-summaries-fail-contest-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 엑셀 파일로 팀을 일괄 등록한다.")
    void 엑셀_파일로_팀을_일괄_등록한다() throws Exception {
        final Long contestId = 1L;
        final MockMultipartFile file = new MockMultipartFile(
                "file",
                "teams.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "test-excel-content".getBytes()
        );

        final TeamBulkUploadResponse response = new TeamBulkUploadResponse(2, List.of(
                new TeamBulkResult(5, "알파팀", 1L),
                new TeamBulkResult(6, "베타팀", 2L)
        ));

        given(contestCommandService.bulkUploadTeams(anyLong(), any())).willReturn(response);

        mockMvc.perform(multipart("/contests/{contestId}/teams/bulk", contestId)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andDo(document("bulk-upload-teams",
                        pathParameters(
                                parameterWithName("contestId").description("팀을 등록할 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        requestParts(
                                partWithName("file").description("팀 정보가 담긴 엑셀 파일 (.xlsx)")
                        ),
                        responseFields(
                                numberFieldWithPath("teamCount", "등록된 팀 수"),
                                arrayFieldWithPath("teams", "등록된 팀 목록"),
                                numberFieldWithPath("teams[].rowNumber", "엑셀 행 번호"),
                                stringFieldWithPath("teams[].teamName", "팀 이름"),
                                numberFieldWithPath("teams[].teamId", "생성된 팀 ID")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 잘못된 파일 형식으로 팀 일괄 등록 시 실패한다.")
    void 잘못된_파일_형식으로_팀_일괄_등록_실패() throws Exception {
        final Long contestId = 1L;
        final MockMultipartFile file = new MockMultipartFile(
                "file",
                "teams.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "test-content".getBytes()
        );

        willThrow(new ContestException(INVALID_FILE_FORMAT))
                .given(contestCommandService).bulkUploadTeams(anyLong(), any());

        mockMvc.perform(multipart("/contests/{contestId}/teams/bulk", contestId)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest())
                .andDo(document("bulk-upload-teams-fail-invalid-format",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 빈 엑셀 파일로 팀 일괄 등록 시 실패한다.")
    void 빈_엑셀_파일로_팀_일괄_등록_실패() throws Exception {
        final Long contestId = 1L;
        final MockMultipartFile file = new MockMultipartFile(
                "file",
                "teams.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "empty-excel".getBytes()
        );

        willThrow(new ContestException(EMPTY_TEAM_DATA))
                .given(contestCommandService).bulkUploadTeams(anyLong(), any());

        mockMvc.perform(multipart("/contests/{contestId}/teams/bulk", contestId)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest())
                .andDo(document("bulk-upload-teams-fail-empty",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 유효성 검사 실패 시 에러 목록을 반환한다.")
    void 유효성_검사_실패_시_에러_목록을_반환한다() throws Exception {
        final Long contestId = 1L;
        final MockMultipartFile file = new MockMultipartFile(
                "file",
                "teams.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "test-excel".getBytes()
        );

        final List<TeamBulkError> errors = List.of(
                new TeamBulkError(5, "5번째 행: 팀 이름은 필수입니다."),
                new TeamBulkError(7, "7번째 행: 팀원 이름, 학번, 이메일의 개수가 일치하지 않습니다.")
        );

        willThrow(new ContestException(FAILED_TO_VALIDATE_BULK_TEAMS, errors))
                .given(contestCommandService).bulkUploadTeams(anyLong(), any());

        mockMvc.perform(multipart("/contests/{contestId}/teams/bulk", contestId)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest())
                .andDo(document("bulk-upload-teams-fail-validation",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        ),
                        responseFields(
                                arrayFieldWithPath("errors", "유효성 검사 에러 목록"),
                                numberFieldWithPath("errors[].rowNumber", "에러가 발생한 엑셀 행 번호"),
                                stringFieldWithPath("errors[].message", "에러 메시지")
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회에 팀 일괄 등록 시 실패한다.")
    void 존재하지_않는_대회에_팀_일괄_등록_실패() throws Exception {
        final Long contestId = 999L;
        final MockMultipartFile file = new MockMultipartFile(
                "file",
                "teams.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "test-excel".getBytes()
        );

        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestCommandService).bulkUploadTeams(anyLong(), any());

        mockMvc.perform(multipart("/contests/{contestId}/teams/bulk", contestId)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, ADMIN_TOKEN)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isNotFound())
                .andDo(document("bulk-upload-teams-fail-contest-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "admin"))
                        )
                ));
    }

    @Test
    @DisplayName("[성공] 팀 대시보드 요약을 조회한다.")
    void 팀_대시보드_요약을_조회한다() throws Exception {
        loginMember();
        final TeamDashboardSummaryResponse response = new TeamDashboardSummaryResponse(
                3L,
                LocalDateTime.of(2026, 7, 10, 23, 59, 59),
                2L,
                "발표 자료 형식을 통일해주세요."
        );

        when(contestQueryService.getTeamDashboardSummary(any(), any(), any())).thenReturn(response);

        mockMvc.perform(get("/contests/{contestId}/teams/{teamId}/summary", 1L, 1L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isOk())
                .andDo(document("get-team-dashboard-summary",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("teamId").description("팀 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        ),
                        responseFields(
                                numberFieldWithPath("pendingSubmissionCount", "아직 제출하지 않은 미제출 항목 수"),
                                dateTimeFieldWithPath("nearestDeadline", "가장 가까운 마감 일시 (미제출 항목 없으면 null)").optional(),
                                numberFieldWithPath("unreadFeedbackCount", "읽지 않은 피드백 수 (팀의 제출 항목별 피드백 기준, 제출물이 삭제돼도 포함, 삭제된 제출 항목의 피드백은 제외)"),
                                stringFieldWithPath("latestFeedbackPreview", "가장 최근 피드백 미리보기 (unreadFeedbackCount와 같은 기준, 없으면 null)").optional()
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회로 팀 대시보드 요약을 조회하면 404를 반환한다.")
    void 존재하지_않는_대회로_팀_대시보드_요약_조회_실패() throws Exception {
        loginMember();
        willThrow(new ContestException(NOT_FOUND_CONTEST))
                .given(contestQueryService)
                .getTeamDashboardSummary(any(), any(), any());

        mockMvc.perform(get("/contests/{contestId}/teams/{teamId}/summary", 999L, 1L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-team-dashboard-summary-fail-contest-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("존재하지 않는 대회 ID"),
                                parameterWithName("teamId").description("팀 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 팀으로 팀 대시보드 요약을 조회하면 404를 반환한다.")
    void 존재하지_않는_팀으로_팀_대시보드_요약_조회_실패() throws Exception {
        loginMember();
        willThrow(new TeamException(TeamExceptionType.NOT_FOUND_TEAM))
                .given(contestQueryService)
                .getTeamDashboardSummary(any(), any(), any());

        mockMvc.perform(get("/contests/{contestId}/teams/{teamId}/summary", 1L, 999L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-team-dashboard-summary-fail-team-not-found",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("teamId").description("존재하지 않는 팀 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }

    @Test
    @DisplayName("[실패] 소속되지 않은 팀의 대시보드 요약을 조회하면 404를 반환한다.")
    void 소속되지_않은_팀_대시보드_요약_조회_실패() throws Exception {
        loginMember();
        willThrow(new TeamMemberException(TeamMemberExceptionType.TEAM_MEMBER_NOT_FOUND_IN_TEAM))
                .given(contestQueryService)
                .getTeamDashboardSummary(any(), any(), any());

        mockMvc.perform(get("/contests/{contestId}/teams/{teamId}/summary", 1L, 2L)
                        .header(HttpHeaders.AUTHORIZATION, MEMBER_TOKEN))
                .andExpect(status().isNotFound())
                .andDo(document("get-team-dashboard-summary-fail-not-team-member",
                        pathParameters(
                                parameterWithName("contestId").description("대회 ID"),
                                parameterWithName("teamId").description("소속되지 않은 팀 ID")
                        ),
                        requestHeaders(
                                headerWithName(HttpHeaders.AUTHORIZATION).description(
                                        String.format(authorizationHeaderDescription, "member"))
                        )
                ));
    }
}
