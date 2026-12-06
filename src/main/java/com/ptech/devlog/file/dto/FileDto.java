package com.ptech.devlog.file.dto;

/** 파일 API DTO (API-303) */
public class FileDto {

    private FileDto() {
    }

    /** [API-303] 이미지 업로드 응답 */
    public record UploadResponse(Long fileId, String url) {
    }
}
