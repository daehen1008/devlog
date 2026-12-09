package com.ptech.devlog.global.util;

import org.jsoup.Jsoup;

public class HtmlCleaner {

    /**
     * HTML 태그를 제거하고 순수 텍스트만 반환 (summary 생성용)
     * [수정] Jsoup.clean(Safelist.none()) -> Jsoup.parse().text()
     *        clean()은 "<"를 "&lt;"로 이스케이프해서 저장 -> Thymeleaf th:text 출력 시 "&lt;"가 그대로 보이는 문제
     */
    public static String clean(String html) {
        if (html == null) {
            return "";
        }
        return Jsoup.parse(html).text().trim();
    }

    /** [추가] summary 컬럼 길이(150)에 맞춰 자르기 */
    public static String summary(String html, int maxLength) {
        String text = clean(html);
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }
}
