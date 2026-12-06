package com.ptech.devlog.file.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ptech.devlog.file.dto.FileDto;
import com.ptech.devlog.file.service.FileService;
import com.ptech.devlog.global.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

/**
 * 파일 API: 이미지 업로드 (API-303)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "파일", description = "이미지 업로드 (API-303)")
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @Operation(summary = "[API-303] 이미지 업로드", description = "권한: 회원 · multipart/form-data, 파트 이름 file · JPG·PNG·GIF·WEBP, 5MB 이하")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileDto.UploadResponse> uploadImage(
            @RequestPart("file") MultipartFile file) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-303] return ApiResponse.ok(fileService.uploadImage(loginMemberId, file));
        return ApiResponse.ok(null);
    }
}
