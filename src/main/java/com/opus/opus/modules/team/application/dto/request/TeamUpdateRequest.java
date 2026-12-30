package com.opus.opus.modules.team.application.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.openapitools.jackson.nullable.JsonNullable;

// 안 보낸 항목은 undefined, null로 보낸 항목은 of(null)이다. 대회는 비울 수 없어 JsonNullable을 쓰지 않는다.
public record TeamUpdateRequest(
        Long contestId,

        JsonNullable<Long> trackId,

        JsonNullable<String> projectName,

        JsonNullable<String> teamName,

        JsonNullable<String> professorName,

        @Pattern(
                regexp = "^https://github\\.com/.+",
                message = "올바른 GitHub 주소 형식이 아닙니다."
        )
        JsonNullable<String> githubPath,

        @Pattern(
                regexp = "^(https://(www\\.)?youtube\\.com/.+|https://youtu\\.be/.+)$",
                message = "올바른 YouTube 주소 형식이 아닙니다."
        )
        JsonNullable<String> youTubePath,

        JsonNullable<String> productionPath,

        @Size(max = 3000, message = "overview는 최대 3000자까지 가능합니다.")
        JsonNullable<String> overview
) {
}
