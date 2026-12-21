package com.ptech.devlog.file.controller;

import com.ptech.devlog.file.entity.UploadFile;
import com.ptech.devlog.file.service.UploadFileService;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class UploadFileController {

    private final UploadFileService uploadFileService;
    private final MemberRepository memberRepository;

    @PostMapping
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file) throws IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "로그인이 필요합니다."));
        }

        Long memberId = Long.valueOf(auth.getName());
        
        Member uploader = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        UploadFile saved = uploadFileService.store(file, uploader);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "fileId", saved.getId(),
                "fileUrl", saved.getFileUrl(),
                "storedName", saved.getStoredName(),
                "originalName", saved.getOriginalName()
        ));
        
    }
}