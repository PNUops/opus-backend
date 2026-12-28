package com.opus.opus.modules.contest.api;

import com.opus.opus.modules.contest.application.ContestTrackCommandService;
import com.opus.opus.modules.contest.application.ContestTrackQueryService;
import com.opus.opus.modules.contest.application.dto.request.ContestTrackRequest;
import com.opus.opus.modules.contest.application.dto.response.ContestTrackResponse;
import com.opus.opus.modules.team.application.dto.ImageResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;


@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/contests/{contestId}/tracks")
public class ContestTrackController {

    private final ContestTrackCommandService contestTrackCommandService;
    private final ContestTrackQueryService contestTrackQueryService;

    @Secured("ROLE_관리자")
    @PostMapping
    public ResponseEntity<Void> createContestTrack(@Valid @RequestBody final ContestTrackRequest request,
                                                   @PathVariable final Long contestId) {
        contestTrackCommandService.createTrack(contestId, request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Secured("ROLE_관리자")
    @PatchMapping("/{trackId}")
    public ResponseEntity<Void> updateContestTrack(@Valid @RequestBody final ContestTrackRequest request,
                                                   @PathVariable final Long contestId,
                                                   @PathVariable final Long trackId) {
        contestTrackCommandService.updateTrack(contestId, trackId, request);
        return ResponseEntity.noContent().build();
    }

    @Secured("ROLE_관리자")
    @DeleteMapping("/{trackId}")
    public ResponseEntity<Void> deleteContestTrack(@PathVariable final Long contestId,
                                                   @PathVariable final Long trackId) {
        contestTrackCommandService.deleteTrack(contestId, trackId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<ContestTrackResponse>> getAllContestTracks(@PathVariable final Long contestId) {
        List<ContestTrackResponse> response = contestTrackQueryService.getAllContestTracks(contestId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{trackId}/thumbnail")
    public ResponseEntity<Resource> getContestTrackDefaultThumbnail(@PathVariable final Long contestId,
                                                                    @PathVariable final Long trackId) {
        final ImageResponse imageResponse = contestTrackQueryService.getContestTrackDefaultThumbnail(contestId, trackId);

        return ResponseEntity.ok()
                .contentType(imageResponse.getMediaType())
                .body(imageResponse.resource());
    }

    @Secured("ROLE_관리자")
    @PostMapping("/{trackId}/thumbnail")
    public ResponseEntity<Void> saveContestTrackDefaultThumbnail(@PathVariable final Long contestId,
                                                                 @PathVariable final Long trackId,
                                                                 @RequestPart("image") final MultipartFile image) {
        contestTrackCommandService.saveContestTrackDefaultThumbnail(contestId, trackId, image);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Secured("ROLE_관리자")
    @DeleteMapping("/{trackId}/thumbnail")
    public ResponseEntity<Void> deleteContestTrackDefaultThumbnail(@PathVariable final Long contestId,
                                                                   @PathVariable final Long trackId) {
        contestTrackCommandService.deleteContestTrackDefaultThumbnail(contestId, trackId);
        return ResponseEntity.noContent().build();
    }
}
