package com.ptech.devlog.global.response;

import com.ptech.devlog.global.exception.ErrorCode;

/**
 * 모든 API의 공통 응답 형식 (API 설계서 2.1)
 * { "success": true, "code": "SUCCESS", "message": "요청이 성공했습니다.", "data": { } }
 */
public record ApiResponse<T>(boolean success, String code, String message, T data) {

    /** 성공 + 데이터 */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "SUCCESS", "요청이 성공했습니다.", data);
    }

    /** 성공 + 데이터 없음 (삭제 등) */
    public static ApiResponse<Void> ok() {
        return new ApiResponse<>(true, "SUCCESS", "요청이 성공했습니다.", null);
    }

    /** 실패 (data는 null) */
    public static ApiResponse<Void> fail(ErrorCode errorCode) {
        return new ApiResponse<>(false, errorCode.name(), errorCode.getMessage(), null);
    }

    /** 실패 + 데이터 (INVALID_INPUT일 때 필드별 오류 목록) */
    public static <T> ApiResponse<T> fail(ErrorCode errorCode, T data) {
        return new ApiResponse<>(false, errorCode.name(), errorCode.getMessage(), data);
    }
}
