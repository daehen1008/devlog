package com.ptech.devlog.global.exception;

/**
 * 비즈니스 규칙 위반 시 던지는 예외
 * 예) throw new BusinessException(ErrorCode.POST_NOT_FOUND);
 * GlobalExceptionHandler가 잡아서 공통 응답 형식으로 바꿔 줌
 */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
