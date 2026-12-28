package com.opus.opus.contest.application;

import static com.opus.opus.modules.contest.exception.ContestTrackExceptionType.INVALID_TRACK_FOR_CONTEST;
import static com.opus.opus.modules.file.exception.FileExceptionType.NOT_EXISTS_MATCHING_IMAGE_ID;
import static com.opus.opus.modules.file.exception.FileExceptionType.NOT_WEBP_CONVERTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.opus.opus.contest.ContestFixture;
import com.opus.opus.contest.ContestTrackFixture;
import com.opus.opus.file.FileFixture;
import com.opus.opus.helper.IntegrationTest;
import com.opus.opus.modules.contest.application.ContestTrackQueryService;
import com.opus.opus.modules.contest.domain.Contest;
import com.opus.opus.modules.contest.domain.ContestTrack;
import com.opus.opus.modules.contest.domain.dao.ContestRepository;
import com.opus.opus.modules.contest.domain.dao.ContestTrackRepository;
import com.opus.opus.modules.contest.exception.ContestTrackException;
import com.opus.opus.modules.file.application.FileQueryService;
import com.opus.opus.modules.file.application.dto.FileResource;
import com.opus.opus.modules.file.domain.FileImage;
import com.opus.opus.modules.file.domain.dao.FileImageRepository;
import com.opus.opus.modules.file.exception.FileException;
import com.opus.opus.modules.team.application.dto.ImageResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;

public class ContestTrackQueryServiceTest extends IntegrationTest {

    @Autowired
    private ContestTrackQueryService contestTrackQueryService;

    @Autowired
    private ContestRepository contestRepository;
    @Autowired
    private ContestTrackRepository contestTrackRepository;
    @Autowired
    private FileImageRepository fileImageRepository;

    @Autowired
    private FileQueryService fileQueryService;

    private Contest contest;
    private ContestTrack track;

    @BeforeEach
    void setUp() {
        contest = contestRepository.save(ContestFixture.createContest());
        track = contestTrackRepository.save(ContestTrackFixture.createTrack(contest));
    }

    @Test
    @DisplayName("[성공] 분과 기본 썸네일을 조회한다.")
    void 분과_기본_썸네일을_조회한다() {
        // given
        final FileImage fileImage = FileFixture.createTrackThumbnailFileImage(track.getId());
        fileImage.markWebpConverted();
        fileImageRepository.saveAndFlush(fileImage);

        final ByteArrayResource resource = new ByteArrayResource("track".getBytes());
        given(fileQueryService.findFileAndType(fileImage.getFile().getId()))
                .willReturn(new FileResource(resource, "image/webp"));

        // when
        final ImageResponse response = contestTrackQueryService.getContestTrackDefaultThumbnail(contest.getId(),
                track.getId());

        // then
        assertThat(response.resource()).isEqualTo(resource);
        assertThat(response.contentType()).isEqualTo("image/webp");
    }

    @Test
    @DisplayName("[실패] 분과 기본 썸네일이 없으면 시스템 기본 이미지로 대체하지 않고 예외가 발생한다.")
    void 분과_기본_썸네일이_없으면_예외가_발생한다() {
        assertThatThrownBy(() -> contestTrackQueryService.getContestTrackDefaultThumbnail(contest.getId(),
                track.getId()))
                .isInstanceOf(FileException.class)
                .hasMessage(NOT_EXISTS_MATCHING_IMAGE_ID.errorMessage());
    }

    @Test
    @DisplayName("[실패] 분과 기본 썸네일이 변환 중이면 예외가 발생한다.")
    void 분과_기본_썸네일이_변환_중이면_예외가_발생한다() {
        // given
        fileImageRepository.saveAndFlush(FileFixture.createTrackThumbnailFileImage(track.getId()));

        // when & then
        assertThatThrownBy(() -> contestTrackQueryService.getContestTrackDefaultThumbnail(contest.getId(),
                track.getId()))
                .isInstanceOf(FileException.class)
                .hasMessage(NOT_WEBP_CONVERTED.errorMessage());
    }

    @Test
    @DisplayName("[실패] 다른 대회의 분과면 예외가 발생한다.")
    void 다른_대회의_분과면_예외가_발생한다() {
        // given
        final Contest otherContest = contestRepository.save(ContestFixture.createContest());

        // when & then
        assertThatThrownBy(() -> contestTrackQueryService.getContestTrackDefaultThumbnail(otherContest.getId(),
                track.getId()))
                .isInstanceOf(ContestTrackException.class)
                .hasMessage(INVALID_TRACK_FOR_CONTEST.errorMessage());
    }
}
