package com.opus.opus.modules.contest.application;

import static com.opus.opus.modules.file.domain.FileImageType.THUMBNAIL;
import static com.opus.opus.modules.file.domain.ReferenceDomainType.TRACK;
import static com.opus.opus.modules.file.exception.FileExceptionType.NOT_WEBP_CONVERTED;

import com.opus.opus.modules.contest.application.convenience.ContestConvenience;
import com.opus.opus.modules.contest.application.convenience.ContestTrackConvenience;
import com.opus.opus.modules.contest.application.dto.response.ContestTrackResponse;
import com.opus.opus.modules.contest.domain.ContestTrack;
import com.opus.opus.modules.contest.domain.dao.ContestTrackRepository;
import com.opus.opus.modules.file.application.FileQueryService;
import com.opus.opus.modules.file.application.convenience.FileImageConvenience;
import com.opus.opus.modules.file.application.dto.FileResource;
import com.opus.opus.modules.file.domain.FileImage;
import com.opus.opus.modules.file.exception.FileException;
import com.opus.opus.modules.team.application.dto.ImageResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContestTrackQueryService {

    private final ContestTrackRepository contestTrackRepository;
    private final ContestConvenience contestConvenience;
    private final ContestTrackConvenience contestTrackConvenience;
    private final FileImageConvenience fileImageConvenience;

    private final FileQueryService fileQueryService;

    public List<ContestTrackResponse> getAllContestTracks(final Long contestId) {
        contestConvenience.getValidateExistContest(contestId);
        final List<ContestTrack> contestTracks = contestTrackRepository.findAllByContestId(contestId);
        return contestTracks.stream()
                .map(ContestTrackResponse::from)
                .toList();
    }

    public ImageResponse getContestTrackDefaultThumbnail(final Long contestId, final Long trackId) {
        contestTrackConvenience.getValidateExistTrack(contestId, trackId);
        final FileImage findThumbnail = fileImageConvenience.findByReferenceIdAndReferenceTypeAndImageType(trackId,
                TRACK, THUMBNAIL);

        checkImageConverted(findThumbnail);

        final FileResource storageResult = fileQueryService.findFileAndType(findThumbnail.getFile().getId());
        return new ImageResponse(storageResult.resource(), storageResult.mimeType());
    }

    private void checkImageConverted(final FileImage findFileImage) {
        if (!findFileImage.getIsWebpConverted()) {
            throw new FileException(NOT_WEBP_CONVERTED);
        }
    }
}
