package com.opus.opus.contest.application;

import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_ALLOWED_TO_DOWNLOAD_SUBMISSION_FILE;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_FOUND_CONTEST;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.NO_SUBMISSIONS_TO_DOWNLOAD;
import static com.opus.opus.modules.contest.exception.ContestExceptionType.NOT_FOUND_SUBMISSION;
import static com.opus.opus.modules.file.exception.FileExceptionType.NOT_FOUND;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_관리자;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_교수;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_외부멘토;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_학생;
import static com.opus.opus.modules.team.exception.TeamExceptionType.NOT_FOUND_TEAM;
import static com.opus.opus.modules.team.exception.TeamExceptionType.TEAM_NOT_IN_CONTEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.opus.opus.contest.ContestFixture;
import com.opus.opus.contest.ContestMemberFixture;
import com.opus.opus.contest.ContestSubmissionFixture;
import com.opus.opus.contest.ContestSubmissionItemFixture;
import com.opus.opus.contest.ContestTrackFixture;
import com.opus.opus.helper.IntegrationTest;
import com.opus.opus.member.MemberFixture;
import com.opus.opus.modules.contest.application.ContestSubmissionFileQueryService;
import com.opus.opus.modules.contest.application.dto.request.SubmissionDownloadRequest;
import com.opus.opus.modules.contest.application.dto.request.DownloadTargetRequest;
import com.opus.opus.modules.contest.application.dto.response.DownloadTargetResponse;
import com.opus.opus.modules.contest.application.dto.response.DownloadTargetsResponse;
import com.opus.opus.modules.contest.application.dto.response.SubmissionDownload;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestSubmission;
import com.opus.opus.modules.contest.domain.ContestSubmissionItem;
import com.opus.opus.modules.contest.domain.ContestTrack;
import com.opus.opus.modules.contest.domain.SubmissionVisibility;
import com.opus.opus.modules.contest.domain.dao.ContestMemberRepository;
import com.opus.opus.modules.contest.domain.dao.ContestRepository;
import com.opus.opus.modules.contest.domain.dao.ContestSubmissionItemRepository;
import com.opus.opus.modules.contest.domain.dao.ContestSubmissionRepository;
import com.opus.opus.modules.contest.domain.dao.ContestTrackRepository;
import com.opus.opus.modules.contest.exception.ContestException;
import com.opus.opus.modules.file.application.dto.DocumentFileDownload;
import com.opus.opus.modules.file.domain.File;
import com.opus.opus.modules.file.domain.FileDocument;
import com.opus.opus.modules.file.domain.dao.FileDocumentRepository;
import com.opus.opus.modules.file.exception.FileException;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.MemberRoleType;
import com.opus.opus.modules.member.domain.dao.MemberRepository;
import com.opus.opus.modules.team.domain.Team;
import com.opus.opus.modules.team.domain.TeamMember;
import com.opus.opus.modules.team.domain.TeamMemberRoleType;
import com.opus.opus.modules.team.domain.dao.TeamMemberRepository;
import com.opus.opus.modules.team.domain.dao.TeamRepository;
import com.opus.opus.modules.team.exception.TeamException;
import com.opus.opus.team.TeamFixture;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;

public class ContestSubmissionFileQueryServiceTest extends IntegrationTest {

    @Autowired
    private ContestSubmissionFileQueryService contestSubmissionFileQueryService;

    @Autowired
    private ContestRepository contestRepository;
    @Autowired
    private ContestTrackRepository trackRepository;
    @Autowired
    private ContestSubmissionItemRepository submissionItemRepository;
    @Autowired
    private ContestSubmissionRepository submissionRepository;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private TeamMemberRepository teamMemberRepository;
    @Autowired
    private ContestMemberRepository contestMemberRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private FileDocumentRepository fileDocumentRepository;

    private Contest contest;
    private ContestTrack trackAi;
    private ContestTrack trackWeb;
    private ContestSubmissionItem item;
    private ContestSubmission submissionAi1;
    private FileDocument fileAi1;
    private Member admin;

    @BeforeEach
    void setUp() {
        when(fileStorage.load(any())).thenReturn("doc".getBytes());
        when(fileStorage.loadAsStream(any())).thenAnswer(invocation -> new ByteArrayInputStream("data".getBytes()));

        admin = memberRepository.save(MemberFixture.createMemberWithRole("관리자", 9, ROLE_관리자));
        contest = contestRepository.save(ContestFixture.createContest());
        trackAi = trackRepository.save(ContestTrackFixture.createTrack(contest));
        trackWeb = trackRepository.save(ContestTrackFixture.createTrack(contest));
        item = submissionItemRepository.save(ContestSubmissionFixture.createSubmissionItem(contest));

        final Team teamAi1 = teamRepository.save(buildTeam(trackAi.getId(), "AI팀1"));
        final Team teamAi2 = teamRepository.save(buildTeam(trackAi.getId(), "AI팀2"));
        final Team teamWeb1 = teamRepository.save(buildTeam(trackWeb.getId(), "웹팀1"));

        submissionAi1 = saveSubmission(teamAi1.getId());
        fileAi1 = saveFile(submissionAi1.getId(), "발표자료.pdf", 100L, 0);
        saveFile(submissionAi1.getId(), "보고서.pdf", 200L, 1);

        final ContestSubmission submissionAi2 = saveSubmission(teamAi2.getId());
        saveFile(submissionAi2.getId(), "발표자료.pdf", 300L, 0);

        final ContestSubmission submissionWeb1 = saveSubmission(teamWeb1.getId());
        saveFile(submissionWeb1.getId(), "발표자료.pdf", 400L, 0);
    }

    @ParameterizedTest
    @EnumSource(SubmissionVisibility.class)
    @DisplayName("[성공] 관리자는 공개 범위와 상관없이 제출 파일을 다운로드할 수 있다.")
    void 관리자는_공개_범위와_상관없이_제출_파일을_다운로드할_수_있다(final SubmissionVisibility visibility) {
        final FileDocument file = saveFileWithVisibility(visibility);

        final DocumentFileDownload result = contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), file.getSubmissionId(), file.getId(), admin);

        assertThat(result.fileName()).isEqualTo("발표자료.pdf");
    }

    @Test
    @DisplayName("[실패] 파일이 해당 제출물에 속하지 않으면 예외가 발생한다.")
    void 파일이_해당_제출물에_속하지_않으면_예외가_발생한다() {
        final ContestSubmission other = saveSubmission(submissionAi1.getTeamId());

        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), other.getId(), fileAi1.getId(), admin))
                .isInstanceOf(FileException.class)
                .hasMessage(NOT_FOUND.errorMessage());
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 제출물의 파일은 다운로드할 수 없다.")
    void 존재하지_않는_제출물의_파일은_다운로드할_수_없다() {
        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), 99999L, fileAi1.getId(), admin))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_SUBMISSION.errorMessage());
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 파일은 다운로드할 수 없다.")
    void 존재하지_않는_대회의_파일은_다운로드할_수_없다() {
        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                99999L, submissionAi1.getId(), fileAi1.getId(), admin))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_CONTEST.errorMessage());
    }

    @Test
    @DisplayName("[실패] 다른 대회에 속한 제출물의 파일은 다운로드할 수 없다.")
    void 다른_대회에_속한_제출물의_파일은_다운로드할_수_없다() {
        final Contest otherContest = contestRepository.save(ContestFixture.createContest());
        final ContestSubmissionItem otherItem = submissionItemRepository.save(
                ContestSubmissionFixture.createSubmissionItem(otherContest));
        final ContestSubmission otherSubmission = saveSubmission(
                teamRepository.save(buildTeam(trackAi.getId(), "타대회팀")).getId(), otherItem);
        final FileDocument otherFile = saveFile(otherSubmission.getId(), "발표자료.pdf", 100L, 0);

        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), otherSubmission.getId(), otherFile.getId(), admin))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_SUBMISSION.errorMessage());
    }

    @ParameterizedTest
    @EnumSource(SubmissionVisibility.class)
    @DisplayName("[성공] 제출한 팀의 팀원은 공개 범위와 상관없이 제출 파일을 다운로드할 수 있다.")
    void 제출한_팀의_팀원은_공개_범위와_상관없이_제출_파일을_다운로드할_수_있다(final SubmissionVisibility visibility) {
        final Member student = saveMember(ROLE_학생);
        joinTeam(student, submissionAi1.getTeamId());
        final FileDocument file = saveFileWithVisibility(visibility);

        final DocumentFileDownload result = contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), file.getSubmissionId(), file.getId(), student);

        assertThat(result.fileName()).isEqualTo("발표자료.pdf");
    }

    @ParameterizedTest
    @EnumSource(value = SubmissionVisibility.class, names = {"STAFF", "MEMBER", "PUBLIC"})
    @DisplayName("[성공] 담당 교수는 공개 범위가 TEAM이 아니면 제출 파일을 다운로드할 수 있다.")
    void 담당_교수는_공개_범위가_TEAM이_아니면_제출_파일을_다운로드할_수_있다(final SubmissionVisibility visibility) {
        final Member professor = saveMember(ROLE_교수);
        assignTeam(professor, submissionAi1.getTeamId());
        final FileDocument file = saveFileWithVisibility(visibility);

        final DocumentFileDownload result = contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), file.getSubmissionId(), file.getId(), professor);

        assertThat(result.fileName()).isEqualTo("발표자료.pdf");
    }

    @Test
    @DisplayName("[성공] 담당 외부멘토는 제출 파일을 다운로드할 수 있다.")
    void 담당_외부멘토는_제출_파일을_다운로드할_수_있다() {
        final Member mentor = saveMember(ROLE_외부멘토);
        assignTeam(mentor, submissionAi1.getTeamId());
        final FileDocument file = saveFileWithVisibility(SubmissionVisibility.STAFF);

        final DocumentFileDownload result = contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), file.getSubmissionId(), file.getId(), mentor);

        assertThat(result.fileName()).isEqualTo("발표자료.pdf");
    }

    @Test
    @DisplayName("[실패] 공개 범위가 TEAM이면 담당 교수도 제출 파일을 다운로드할 수 없다.")
    void 공개_범위가_TEAM이면_담당_교수도_제출_파일을_다운로드할_수_없다() {
        final Member professor = saveMember(ROLE_교수);
        assignTeam(professor, submissionAi1.getTeamId());
        final FileDocument file = saveFileWithVisibility(SubmissionVisibility.TEAM);

        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), file.getSubmissionId(), file.getId(), professor))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_ALLOWED_TO_DOWNLOAD_SUBMISSION_FILE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 담당이 아닌 교수는 공개 범위가 PUBLIC이어도 제출 파일을 다운로드할 수 없다.")
    void 담당이_아닌_교수는_공개_범위가_PUBLIC이어도_제출_파일을_다운로드할_수_없다() {
        final Member professor = saveMember(ROLE_교수);
        final Team otherTeam = teamRepository.save(buildTeam(trackAi.getId(), "다른팀"));
        assignTeam(professor, otherTeam.getId());
        final FileDocument file = saveFileWithVisibility(SubmissionVisibility.PUBLIC);

        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), file.getSubmissionId(), file.getId(), professor))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_ALLOWED_TO_DOWNLOAD_SUBMISSION_FILE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 다른 팀의 학생은 공개 범위가 PUBLIC이어도 제출 파일을 다운로드할 수 없다.")
    void 다른_팀의_학생은_공개_범위가_PUBLIC이어도_제출_파일을_다운로드할_수_없다() {
        final Member student = saveMember(ROLE_학생);
        final Team otherTeam = teamRepository.save(buildTeam(trackAi.getId(), "다른팀"));
        joinTeam(student, otherTeam.getId());
        final FileDocument file = saveFileWithVisibility(SubmissionVisibility.PUBLIC);

        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), file.getSubmissionId(), file.getId(), student))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_ALLOWED_TO_DOWNLOAD_SUBMISSION_FILE.errorMessage());
    }

    @Test
    @DisplayName("[실패] 삭제된 팀의 제출 파일은 담당 교수도 다운로드할 수 없다.")
    void 삭제된_팀의_제출_파일은_담당_교수도_다운로드할_수_없다() {
        final Member professor = saveMember(ROLE_교수);
        assignTeam(professor, submissionAi1.getTeamId());
        teamRepository.deleteById(submissionAi1.getTeamId());

        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), submissionAi1.getId(), fileAi1.getId(), professor))
                .isInstanceOf(TeamException.class)
                .hasMessage(NOT_FOUND_TEAM.errorMessage());
    }

    @Test
    @DisplayName("[실패] 팀이 다른 대회로 옮겨지면 이전 대회의 제출 파일은 팀원도 다운로드할 수 없다.")
    void 팀이_다른_대회로_옮겨지면_이전_대회의_제출_파일은_팀원도_다운로드할_수_없다() {
        final Contest otherContest = contestRepository.save(ContestFixture.createContest());
        final Team movedTeam = teamRepository.save(TeamFixture.createTeamWithContestId(otherContest.getId()));
        final ContestSubmission submission = saveSubmission(movedTeam.getId());
        final FileDocument file = saveFile(submission.getId(), "발표자료.pdf", 100L, 0);
        final Member student = saveMember(ROLE_학생);
        joinTeam(student, movedTeam.getId());

        assertThatThrownBy(() -> contestSubmissionFileQueryService.downloadSubmissionFile(
                contest.getId(), submission.getId(), file.getId(), student))
                .isInstanceOf(TeamException.class)
                .hasMessage(TEAM_NOT_IN_CONTEST.errorMessage());
    }

    @Test
    @DisplayName("[성공] 제출 항목 × 분과 조합별로 제출 팀 수와 예상 용량을 집계한다.")
    void 항목_분과_조합별로_집계한다() {
        final DownloadTargetsResponse response = contestSubmissionFileQueryService.getDownloadTargets(
                contest.getId(), null, null);

        assertThat(response.targets())
                .extracting(DownloadTargetResponse::trackId, DownloadTargetResponse::submittedTeamCount,
                        DownloadTargetResponse::estimatedSize)
                .containsExactlyInAnyOrder(
                        tuple(trackAi.getId(), 2, 600L),
                        tuple(trackWeb.getId(), 1, 400L)
                );
    }

    @Test
    @DisplayName("[성공] 분과로 필터링하면 해당 분과 조합만 반환한다.")
    void 분과로_필터링한다() {
        final DownloadTargetsResponse response = contestSubmissionFileQueryService.getDownloadTargets(
                contest.getId(), null, trackWeb.getId());

        assertThat(response.targets())
                .extracting(DownloadTargetResponse::trackId, DownloadTargetResponse::submittedTeamCount)
                .containsExactly(tuple(trackWeb.getId(), 1));
    }

    @Test
    @DisplayName("[성공] 제출 항목으로 필터링하면 해당 항목 조합만 반환한다.")
    void 제출_항목으로_필터링한다() {
        final ContestSubmissionItem otherItem = submissionItemRepository.save(
                ContestSubmissionFixture.createSubmissionItem(contest));
        final Team otherTeam = teamRepository.save(buildTeam(trackAi.getId(), "기타팀"));
        saveFile(saveSubmission(otherTeam.getId(), otherItem).getId(), "기타.pdf", 50L, 0);

        final DownloadTargetsResponse response = contestSubmissionFileQueryService.getDownloadTargets(
                contest.getId(), item.getId(), null);

        assertThat(response.targets())
                .extracting(DownloadTargetResponse::submissionItemId)
                .containsOnly(item.getId());
    }

    @Test
    @DisplayName("[성공] 선택한 대상의 제출 파일을 팀별 폴더 구조로 zip에 담는다.")
    void 선택한_대상의_제출_파일을_zip에_담는다() throws Exception {
        final SubmissionDownloadRequest request = new SubmissionDownloadRequest(List.of(new DownloadTargetRequest(item.getId(), null)));

        final SubmissionDownload download = contestSubmissionFileQueryService.generateDownload(contest.getId(), request);
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        download.body().writeTo(out);

        assertThat(download.fileName()).endsWith(".zip");
        assertThat(readEntryNames(out.toByteArray()))
                .containsExactlyInAnyOrder(
                        "AI팀1/발표자료.pdf", "AI팀1/보고서.pdf", "AI팀2/발표자료.pdf", "웹팀1/발표자료.pdf");
    }

    @Test
    @DisplayName("[성공] 특정 분과를 지정하면 해당 분과 팀의 파일만 zip에 담는다.")
    void 특정_분과만_zip에_담는다() throws Exception {
        final SubmissionDownloadRequest request = new SubmissionDownloadRequest(
                List.of(new DownloadTargetRequest(item.getId(), trackWeb.getId())));

        final SubmissionDownload download = contestSubmissionFileQueryService.generateDownload(contest.getId(), request);
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        download.body().writeTo(out);

        assertThat(readEntryNames(out.toByteArray())).containsExactly("웹팀1/발표자료.pdf");
    }

    @Test
    @DisplayName("[성공] 같은 팀이 서로 다른 제출 항목에 동일 파일명을 내면 엔트리명을 디듀프한다.")
    void 동일_파일명이면_엔트리명을_디듀프한다() throws Exception {
        // 제출 항목별로 폴더를 나누지 않으므로(팀명/파일명) 같은 팀의 항목 간 파일명이 충돌할 수 있다.
        final ContestSubmissionItem otherItem = submissionItemRepository.save(
                ContestSubmissionFixture.createSubmissionItem(contest));
        final Team team = teamRepository.save(buildTeam(trackAi.getId(), "중복팀"));
        saveFile(saveSubmission(team.getId(), item).getId(), "자료.pdf", 100L, 0);
        saveFile(saveSubmission(team.getId(), otherItem).getId(), "자료.pdf", 200L, 0);

        final SubmissionDownloadRequest request = new SubmissionDownloadRequest(List.of(
                new DownloadTargetRequest(item.getId(), null),
                new DownloadTargetRequest(otherItem.getId(), null)));

        final SubmissionDownload download = contestSubmissionFileQueryService.generateDownload(contest.getId(), request);
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        download.body().writeTo(out);

        final List<String> names = readEntryNames(out.toByteArray());
        assertThat(names).contains("중복팀/자료.pdf", "중복팀/자료(1).pdf");
        assertThat(names).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("[성공] 제출물의 모든 파일을 팀명 zip으로 담되 파일을 루트에 둔다.")
    void 제출물의_모든_파일을_zip_루트에_담는다() throws Exception {
        final SubmissionDownload download = contestSubmissionFileQueryService.generateSubmissionDownload(
                contest.getId(), submissionAi1.getId());
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        download.body().writeTo(out);

        assertThat(download.fileName()).startsWith("AI팀1_").endsWith(".zip");
        assertThat(readEntryNames(out.toByteArray()))
                .containsExactlyInAnyOrder("발표자료.pdf", "보고서.pdf");
    }

    @Test
    @DisplayName("[성공] 경로 탈출 문자가 섞인 파일명은 무해화되어 zip 엔트리에 담긴다.")
    void 경로_탈출_파일명은_무해화되어_담긴다() throws Exception {
        final ContestSubmission submission = saveSubmission(
                teamRepository.save(buildTeam(trackAi.getId(), "무해화팀")).getId());
        saveFile(submission.getId(), "../../../etc/passwd", 100L, 0);

        final SubmissionDownload download = contestSubmissionFileQueryService.generateSubmissionDownload(
                contest.getId(), submission.getId());
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        download.body().writeTo(out);

        final List<String> names = readEntryNames(out.toByteArray());
        assertThat(names).containsExactly("passwd");
        assertThat(names).noneMatch(name -> name.contains(".."));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 제출물은 일괄 다운로드할 수 없다.")
    void 존재하지_않는_제출물은_일괄_다운로드할_수_없다() {
        assertThatThrownBy(() -> contestSubmissionFileQueryService.generateSubmissionDownload(
                contest.getId(), 99999L))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_SUBMISSION.errorMessage());
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 대회의 제출물은 일괄 다운로드할 수 없다.")
    void 존재하지_않는_대회의_제출물은_일괄_다운로드할_수_없다() {
        assertThatThrownBy(() -> contestSubmissionFileQueryService.generateSubmissionDownload(
                99999L, submissionAi1.getId()))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_CONTEST.errorMessage());
    }

    @Test
    @DisplayName("[실패] 다른 대회에 속한 제출물은 일괄 다운로드할 수 없다.")
    void 다른_대회에_속한_제출물은_일괄_다운로드할_수_없다() {
        final Contest otherContest = contestRepository.save(ContestFixture.createContest());
        final ContestSubmissionItem otherItem = submissionItemRepository.save(
                ContestSubmissionFixture.createSubmissionItem(otherContest));
        final ContestSubmission otherSubmission = saveSubmission(
                teamRepository.save(buildTeam(trackAi.getId(), "타대회팀")).getId(), otherItem);
        saveFile(otherSubmission.getId(), "발표자료.pdf", 100L, 0);

        assertThatThrownBy(() -> contestSubmissionFileQueryService.generateSubmissionDownload(
                contest.getId(), otherSubmission.getId()))
                .isInstanceOf(ContestException.class)
                .hasMessage(NOT_FOUND_SUBMISSION.errorMessage());
    }

    @Test
    @DisplayName("[실패] 대상에 해당하는 제출이 없으면 예외가 발생한다.")
    void 대상에_해당하는_제출이_없으면_예외가_발생한다() {
        final SubmissionDownloadRequest request = new SubmissionDownloadRequest(List.of(new DownloadTargetRequest(item.getId(), 99999L)));

        assertThatThrownBy(() -> contestSubmissionFileQueryService.generateDownload(contest.getId(), request))
                .isInstanceOf(ContestException.class)
                .hasMessage(NO_SUBMISSIONS_TO_DOWNLOAD.errorMessage());
    }

    private List<String> readEntryNames(final byte[] zipBytes) throws Exception {
        final List<String> names = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                names.add(entry.getName());
            }
        }
        return names;
    }

    private FileDocument saveFileWithVisibility(final SubmissionVisibility visibility) {
        final ContestSubmissionItem visibilityItem = submissionItemRepository.save(
                ContestSubmissionItemFixture.createSubmissionItemWithVisibility(contest, visibility));
        final ContestSubmission submission = saveSubmission(submissionAi1.getTeamId(), visibilityItem);
        return saveFile(submission.getId(), "발표자료.pdf", 100L, 0);
    }

    private Member saveMember(final MemberRoleType role) {
        return memberRepository.save(MemberFixture.createMemberWithRole("회원", 1, role));
    }

    private void joinTeam(final Member member, final Long teamId) {
        teamMemberRepository.save(TeamMember.builder()
                .memberId(member.getId())
                .team(teamRepository.findById(teamId).orElseThrow())
                .roles(Set.of(TeamMemberRoleType.ROLE_팀원))
                .build());
    }

    private void assignTeam(final Member member, final Long teamId) {
        contestMemberRepository.save(
                ContestMemberFixture.createContestMember(contest, member.getId(), List.of(teamId)));
    }

    private ContestSubmission saveSubmission(final Long teamId) {
        return saveSubmission(teamId, item);
    }

    private ContestSubmission saveSubmission(final Long teamId, final ContestSubmissionItem submissionItem) {
        return submissionRepository.save(ContestSubmissionFixture.createSubmission(teamId, submissionItem));
    }

    private FileDocument saveFile(final Long submissionId, final String name, final Long size, final int order) {
        return fileDocumentRepository.save(FileDocument.builder()
                .file(File.create(name, "files/2026-06-24/" + submissionId + "-" + order + ".pdf",
                        "application/pdf", size))
                .submissionId(submissionId)
                .fileOrder(order)
                .build());
    }

    private Team buildTeam(final Long trackId, final String teamName) {
        return Team.builder()
                .teamName(teamName)
                .projectName("프로젝트")
                .contestId(contest.getId())
                .trackId(trackId)
                .itemOrder(1)
                .teamMembers(new ArrayList<>())
                .teamAwards(new ArrayList<>())
                .build();
    }
}
