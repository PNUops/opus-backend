package com.opus.opus.modules.invitation.application.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record AdminInvitationSearchRequest(

        String keyword,

        String status,

        Long contestId,

        @PositiveOrZero(message = "page는 0 이상이어야 합니다.")
        Integer page,

        @Positive(message = "size는 1 이상이어야 합니다.")
        @Max(value = 100, message = "size는 100 이하여야 합니다.")
        Integer size
) {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;

    public AdminInvitationSearchRequest {
        page = page == null ? DEFAULT_PAGE : page;
        size = size == null ? DEFAULT_SIZE : size;
    }
}
