package com.ptech.devlog.stats.dto;

import java.time.LocalDate;
import java.util.List;

/** 작성자 통계 API DTO (API-018) */
public class StatsDto {

    private StatsDto() {
    }

    /** [API-018] 작성자 통계 응답 */
    public record StatsResponse(String period, Summary summary, List<Daily> daily, List<TopPost> topPosts) {
    }

    /** 기간 합계 */
    public record Summary(long postCount, long totalViews, long totalLikes, long totalComments) {
    }

    /** 일자별 수치 (데이터가 없는 날은 0) */
    public record Daily(LocalDate date, long views, long likes) {
    }

    /** 기간 안 조회수 상위 글 */
    public record TopPost(Long postId, String title, long views, long likes) {
    }
}
