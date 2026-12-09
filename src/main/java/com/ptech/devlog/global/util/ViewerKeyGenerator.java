package com.ptech.devlog.global.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class ViewerKeyGenerator {

    // memberId가 null이면 비회원
    // 결과 길이: 회원 "M:" + id, 비회원 "G:" + 64자 = 66자 (viewer_key length 66)
    public static String create(Long memberId, String ip, String userAgent) {
        if (memberId != null) {
            return "M:" + memberId;
        }
        // [수정] null이면 "null" 문자열이 섞이지 않도록 빈 문자열 처리
        String safeIp = ip == null ? "" : ip;
        String safeUa = userAgent == null ? "" : userAgent;
        try {
            // [수정] ip와 userAgent 사이에 구분자 추가 (경계가 모호해지는 것 방지)
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest((safeIp + "|" + safeUa).getBytes(StandardCharsets.UTF_8));
            return "G:" + HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
