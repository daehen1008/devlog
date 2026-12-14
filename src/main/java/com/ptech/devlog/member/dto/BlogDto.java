package com.ptech.devlog.member.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

/** 블로그 API DTO (API-021 ~ 022) */
public class BlogDto {

    private BlogDto() {
    }

    /** [API-021] 블로그 정보 응답 */
    @Schema(name = "BlogInfoResponse", description = "[API-021] 블로그 정보 응답")
    public record BlogInfoResponse(
            String username,
            String nickname,
            String bio,
            String profileImageUrl,
            long postCount,
            List<TagCount> tags) {
    }

    /** 블로그 왼쪽 태그 목록: 태그명 + 글 수 */
    @Schema(name = "BlogTagCount", description = "블로그 태그 목록 항목 (태그명 + 글 수)")
    public record TagCount(String name, long count) {
    }
}
