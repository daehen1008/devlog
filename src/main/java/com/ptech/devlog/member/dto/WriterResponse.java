package com.ptech.devlog.member.dto;

/**
 * 작성자 정보 (API 설계서 2.3: 어디서나 같은 형태로 내려줌)
 * 게시글, 댓글, 북마크 등 작성자가 나오는 모든 응답에서 공통으로 사용
 */
public record WriterResponse(String username, String nickname, String profileImageUrl) {
}
