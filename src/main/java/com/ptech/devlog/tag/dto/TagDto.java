package com.ptech.devlog.tag.dto;

/** 태그 API DTO (API-302) */
public class TagDto {

    private TagDto() {
    }

    /** [API-302] 인기 태그 항목 */
    public record PopularTag(String name, long postCount) {
    }
}
