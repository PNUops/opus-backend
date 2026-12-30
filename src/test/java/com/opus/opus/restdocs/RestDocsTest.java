package com.opus.opus.restdocs;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.documentationConfiguration;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.restdocs.payload.PayloadDocumentation.subsectionWithPath;

import com.opus.opus.global.config.JacksonConfig;
import com.opus.opus.global.security.JwtProvider;
import com.opus.opus.global.security.annotation.MemberArgumentResolver;
import com.opus.opus.helper.ApiTestHelper;
import com.opus.opus.modules.contest.api.ContestCategoryController;
import com.opus.opus.modules.contest.api.ContestController;
import com.opus.opus.modules.contest.api.ContestMemberController;
import com.opus.opus.modules.contest.api.ContestSubmissionFeedbackController;
import com.opus.opus.modules.contest.api.ContestSubmissionFileController;
import com.opus.opus.modules.contest.api.ContestSubmissionItemController;
import com.opus.opus.modules.contest.api.ContestSubmissionMemoController;
import com.opus.opus.modules.contest.api.ContestTeamSubmissionController;
import com.opus.opus.modules.contest.api.ContestTrackController;
import com.opus.opus.modules.contest.application.ContestCategoryCommandService;
import com.opus.opus.modules.contest.application.ContestSubmissionFeedbackCommandService;
import com.opus.opus.modules.contest.application.ContestSubmissionFeedbackQueryService;
import com.opus.opus.modules.contest.application.ContestCategoryQueryService;
import com.opus.opus.modules.contest.application.ContestCommandService;
import com.opus.opus.modules.contest.application.ContestMemberCommandService;
import com.opus.opus.modules.contest.application.ContestMemberQueryService;
import com.opus.opus.modules.contest.application.ContestQueryService;
import com.opus.opus.modules.contest.application.ContestSubmissionMemoCommandService;
import com.opus.opus.modules.contest.application.ContestSubmissionMemoQueryService;
import com.opus.opus.modules.contest.application.ContestSubmissionCommandService;
import com.opus.opus.modules.contest.application.ContestSubmissionFileQueryService;
import com.opus.opus.modules.contest.application.ContestSubmissionQueryService;
import com.opus.opus.modules.contest.application.ContestVoteQueryService;
import com.opus.opus.modules.contest.application.ContestVoteReportFileQueryService;
import com.opus.opus.modules.contest.application.ContestSubmissionItemCommandService;
import com.opus.opus.modules.contest.application.ContestSubmissionItemQueryService;
import com.opus.opus.modules.contest.application.ContestTrackCommandService;
import com.opus.opus.modules.contest.application.ContestTrackQueryService;
import com.opus.opus.modules.invitation.api.InvitationController;
import com.opus.opus.modules.invitation.application.InvitationCommandService;
import com.opus.opus.modules.invitation.application.InvitationQueryService;
import com.opus.opus.modules.member.api.MemberController;
import com.opus.opus.modules.member.application.MemberCommandService;
import com.opus.opus.modules.member.application.MemberQueryService;
import com.opus.opus.modules.member.application.StatisticsQueryService;
import com.opus.opus.modules.member.domain.dao.MemberRepository;
import com.opus.opus.modules.notice.api.NoticeController;
import com.opus.opus.modules.notice.application.NoticeCommandService;
import com.opus.opus.modules.notice.application.NoticeQueryService;
import com.opus.opus.modules.notification.api.NotificationController;
import com.opus.opus.modules.notification.application.NotificationCommandService;
import com.opus.opus.modules.notification.application.NotificationQueryService;
import com.opus.opus.modules.team.api.TeamCommentController;
import com.opus.opus.modules.team.api.TeamController;
import com.opus.opus.modules.team.api.TeamMemberController;
import com.opus.opus.modules.team.application.TeamCommandService;
import com.opus.opus.modules.team.application.TeamCommentCommandService;
import com.opus.opus.modules.team.application.TeamCommentQueryService;
import com.opus.opus.modules.team.application.TeamMemberCommandService;
import com.opus.opus.modules.team.application.TeamQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.restdocs.RestDocumentationContextProvider;
import org.springframework.restdocs.RestDocumentationExtension;
import org.springframework.restdocs.payload.FieldDescriptor;
import org.springframework.restdocs.payload.JsonFieldType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.CharacterEncodingFilter;

@WebMvcTest({
        MemberController.class,
        NoticeController.class,
        NotificationController.class,
        TeamController.class,
        TeamMemberController.class,
        ContestController.class,
        TeamCommentController.class,
        ContestCategoryController.class,
        ContestTrackController.class,
        ContestMemberController.class,
        ContestSubmissionFeedbackController.class,
        ContestSubmissionFileController.class,
        ContestSubmissionItemController.class,
        ContestSubmissionMemoController.class,
        ContestTeamSubmissionController.class,
        InvitationController.class,
})
@Import({RestDocsConfig.class, JacksonConfig.class})
@ExtendWith(RestDocumentationExtension.class)
public abstract class RestDocsTest extends ApiTestHelper {

    // Service
    @MockitoBean
    protected MemberCommandService memberCommandService;

    @MockitoBean
    protected MemberQueryService memberQueryService;

    @MockitoBean
    protected StatisticsQueryService statisticsQueryService;

    @MockitoBean
    protected TeamCommentCommandService teamCommentCommandService;

    @MockitoBean
    protected TeamCommentQueryService teamCommentQueryService;

    @MockitoBean
    protected TeamMemberCommandService teamMemberCommandService;

    @MockitoBean
    protected NoticeCommandService noticeCommandService;

    @MockitoBean
    protected NoticeQueryService noticeQueryService;

    @MockitoBean
    protected NotificationCommandService notificationCommandService;

    @MockitoBean
    protected NotificationQueryService notificationQueryService;

    @MockitoBean
    protected TeamCommandService teamCommandService;

    @MockitoBean
    protected TeamQueryService teamQueryService;

    @MockitoBean
    protected ContestCommandService contestCommandService;

    @MockitoBean
    protected ContestQueryService contestQueryService;

    @MockitoBean
    protected ContestSubmissionCommandService contestSubmissionCommandService;

    @MockitoBean
    protected ContestSubmissionQueryService contestSubmissionQueryService;

    @MockitoBean
    protected ContestVoteQueryService contestVoteQueryService;

    @MockitoBean
    protected ContestVoteReportFileQueryService contestVoteReportFileQueryService;

    @MockitoBean
    protected ContestCategoryCommandService contestCategoryCommandService;

    @MockitoBean
    protected ContestCategoryQueryService contestCategoryQueryService;

    @MockitoBean
    protected ContestTrackCommandService contestTrackCommandService;

    @MockitoBean
    protected ContestTrackQueryService contestTrackQueryService;

    @MockitoBean
    protected ContestSubmissionMemoCommandService contestSubmissionMemoCommandService;

    @MockitoBean
    protected ContestSubmissionMemoQueryService contestSubmissionMemoQueryService;

    @MockitoBean
    protected ContestMemberQueryService contestMemberQueryService;

    @MockitoBean
    protected ContestMemberCommandService contestMemberCommandService;

    @MockitoBean
    protected ContestSubmissionFeedbackCommandService contestSubmissionFeedbackCommandService;

    @MockitoBean
    protected ContestSubmissionFeedbackQueryService contestSubmissionFeedbackQueryService;

    @MockitoBean
    protected ContestSubmissionFileQueryService contestSubmissionFileQueryService;

    @MockitoBean
    protected ContestSubmissionItemCommandService contestSubmissionItemCommandService;

    @MockitoBean
    protected ContestSubmissionItemQueryService contestSubmissionItemQueryService;

    @MockitoBean
    protected InvitationCommandService invitationCommandService;

    @MockitoBean
    protected InvitationQueryService invitationQueryService;

    // Setting
    @Autowired
    protected WebApplicationContext context;

    @MockitoBean
    protected JwtProvider jwtProvider;

    @MockitoBean
    protected MemberRepository memberRepository;

    @MockitoBean
    protected MemberArgumentResolver memberArgumentResolver;

    @BeforeEach
    void setUp(final RestDocumentationContextProvider restDocumentation) {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(documentationConfiguration(restDocumentation)
                        .operationPreprocessors()
                        .withRequestDefaults(prettyPrint())
                        .withResponseDefaults(prettyPrint())
                )
                .addFilters(new CharacterEncodingFilter("UTF-8", true))
                .build();
    }

    protected FieldDescriptor stringFieldWithPath(final String path, final String description) {
        return fieldWithPath(path).type(JsonFieldType.STRING).description(description);
    }

    protected FieldDescriptor numberFieldWithPath(final String path, final String description) {
        return fieldWithPath(path).type(JsonFieldType.NUMBER).description(description);
    }

    protected FieldDescriptor booleanFieldWithPath(final String path, final String description) {
        return fieldWithPath(path).type(JsonFieldType.BOOLEAN).description(description);
    }

    protected FieldDescriptor arrayFieldWithPath(final String path, final String description) {
        return fieldWithPath(path).type(JsonFieldType.ARRAY).description(description);
    }

    protected FieldDescriptor dateTimeFieldWithPath(final String path, final String description) {
        return fieldWithPath(path).type(JsonFieldType.STRING).description(description + " (ISO-8601)");
    }

    protected FieldDescriptor subsectionFieldWithPath(final String path, final String description) {
        return subsectionWithPath(path).description(description);
    }
}
