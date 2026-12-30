package com.opus.opus.contest.application;

import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_관리자;
import static org.assertj.core.api.Assertions.assertThat;

import com.opus.opus.contest.ContestFixture;
import com.opus.opus.contest.ContestSubmissionFixture;
import com.opus.opus.helper.FileModuleIntegrationTest;
import com.opus.opus.member.MemberFixture;
import com.opus.opus.modules.contest.application.ContestSubmissionCommandService;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestSubmission;
import com.opus.opus.modules.contest.domain.ContestSubmissionItem;
import com.opus.opus.modules.contest.domain.dao.ContestRepository;
import com.opus.opus.modules.contest.domain.dao.ContestSubmissionItemRepository;
import com.opus.opus.modules.contest.domain.dao.ContestSubmissionRepository;
import com.opus.opus.modules.file.application.FileDocumentCommandService;
import com.opus.opus.modules.file.domain.FileDocument;
import com.opus.opus.modules.file.domain.dao.FileDocumentRepository;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.dao.MemberRepository;
import com.opus.opus.modules.team.domain.Team;
import com.opus.opus.modules.team.domain.dao.TeamRepository;
import com.opus.opus.team.TeamFixture;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

// IntegrationTest는 FileDocumentCommandService가 mock이라 파일 삭제가 DB에 반영되는지 확인할 수 없어 분리한다.
public class ContestSubmissionFileDeletionTest extends FileModuleIntegrationTest {

    @Autowired
    private ContestSubmissionCommandService contestSubmissionCommandService;
    @Autowired
    private FileDocumentCommandService fileDocumentCommandService;

    @Autowired
    private ContestRepository contestRepository;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private ContestSubmissionItemRepository contestSubmissionItemRepository;
    @Autowired
    private ContestSubmissionRepository contestSubmissionRepository;
    @Autowired
    private FileDocumentRepository fileDocumentRepository;
    @Autowired
    private MemberRepository memberRepository;

    private MockMultipartFile pdf(final String filename) {
        return new MockMultipartFile("files", filename, "application/pdf", "content".getBytes());
    }

    @Test
    @DisplayName("[성공] 파일이 여러 개일 때 한 건을 삭제하면 DB에 나머지 파일만 남는다.")
    void 파일이_여러_개일_때_한_건을_삭제하면_DB에_나머지_파일만_남는다() {
        final Contest contest = contestRepository.save(ContestFixture.createContest());
        final Team team = teamRepository.save(TeamFixture.createTeamWithContestId(contest.getId()));
        final Member admin = memberRepository.save(MemberFixture.createMemberWithRole("관리자", 1, ROLE_관리자));
        final ContestSubmissionItem submissionItem = contestSubmissionItemRepository.save(
                ContestSubmissionFixture.createSubmissionItem(contest));
        final ContestSubmission submission = contestSubmissionRepository.save(
                ContestSubmissionFixture.createSubmission(team.getId(), submissionItem));
        fileDocumentCommandService.storeDocumentFiles(submission.getId(), List.of(pdf("삭제대상.pdf"), pdf("유지.pdf")));

        final List<FileDocument> filesBefore =
                fileDocumentRepository.findAllBySubmissionIdOrderByFileOrder(submission.getId());
        assertThat(filesBefore).extracting(FileDocument::getName).containsExactly("삭제대상.pdf", "유지.pdf");

        contestSubmissionCommandService.deleteSubmissionFile(contest.getId(), submission.getId(),
                filesBefore.get(0).getId(), admin);

        assertThat(fileDocumentRepository.findAllBySubmissionIdOrderByFileOrder(submission.getId()))
                .extracting(FileDocument::getName)
                .containsExactly("유지.pdf");
        assertThat(contestSubmissionRepository.findById(submission.getId())).isPresent();
    }
}
