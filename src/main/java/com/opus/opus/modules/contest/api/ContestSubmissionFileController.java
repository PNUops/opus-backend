package com.opus.opus.modules.contest.api;

import com.opus.opus.global.security.annotation.LoginMember;
import com.opus.opus.modules.contest.application.ContestSubmissionFileQueryService;
import com.opus.opus.modules.contest.application.dto.request.SubmissionDownloadRequest;
import com.opus.opus.modules.contest.application.dto.response.DownloadTargetsResponse;
import com.opus.opus.modules.contest.application.dto.response.SubmissionDownload;
import com.opus.opus.global.util.FileDownloadUtil;
import com.opus.opus.modules.file.application.dto.DocumentFileDownload;
import com.opus.opus.modules.member.domain.Member;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequiredArgsConstructor
@RequestMapping("/contests/{contestId}/submissions")
public class ContestSubmissionFileController {

    private final ContestSubmissionFileQueryService contestSubmissionFileQueryService;

    @Secured("ROLE_관리자")
    @GetMapping("/downloads")
    public ResponseEntity<DownloadTargetsResponse> getDownloadTargets(
            @PathVariable final Long contestId,
            @RequestParam(required = false) final Long submissionItemId,
            @RequestParam(required = false) final Long trackId
    ) {
        return ResponseEntity.ok(contestSubmissionFileQueryService.getDownloadTargets(contestId, submissionItemId, trackId));
    }

    @Secured("ROLE_관리자")
    @PostMapping("/downloads")
    public ResponseEntity<StreamingResponseBody> downloadSubmissions(
            @PathVariable final Long contestId,
            @Valid @RequestBody final SubmissionDownloadRequest request
    ) {
        final SubmissionDownload submissionDownload = contestSubmissionFileQueryService.generateDownload(contestId, request);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, FileDownloadUtil.attachmentHeader(submissionDownload.fileName()))
                .body(submissionDownload.body());
    }

    @Secured("ROLE_관리자")
    @GetMapping("/{submissionId}/files")
    public ResponseEntity<StreamingResponseBody> downloadSubmissionFiles(
            @PathVariable final Long contestId,
            @PathVariable final Long submissionId
    ) {
        final SubmissionDownload download = contestSubmissionFileQueryService.generateSubmissionDownload(contestId, submissionId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, FileDownloadUtil.attachmentHeader(download.fileName()))
                .body(download.body());
    }

    @Secured({"ROLE_관리자", "ROLE_학생", "ROLE_교수", "ROLE_외부멘토"})
    @GetMapping("/{submissionId}/files/{fileId}")
    public ResponseEntity<Resource> downloadSubmissionFile(
            @PathVariable final Long contestId,
            @PathVariable final Long submissionId,
            @PathVariable final Long fileId,
            @LoginMember final Member member
    ) {
        final DocumentFileDownload download = contestSubmissionFileQueryService.downloadSubmissionFile(contestId, submissionId, fileId, member);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, FileDownloadUtil.attachmentHeader(download.fileName()))
                .contentLength(download.fileSize())
                .body(download.resource());
    }
}
