package com.ptech.devlog.reaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 좋아요·북마크 API DTO (API-107 ~ 110) */
public class ReactionDto {

    private ReactionDto() {
    }

    /** [API-107, 108] 좋아요 / 좋아요 취소 응답 */
    @Schema(name = "LikeResponse", description = "[API-107, 108] 좋아요 / 좋아요 취소 응답")
    public record LikeResponse(boolean liked, int likeCount) {
    }

    /** [API-109, 110] 북마크 / 북마크 취소 응답 */
    @Schema(name = "BookmarkResponse", description = "[API-109, 110] 북마크 / 북마크 취소 응답")
    public record BookmarkResponse(boolean bookmarked) {
    }
}
