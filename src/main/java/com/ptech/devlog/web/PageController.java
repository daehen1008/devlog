package com.ptech.devlog.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 화면(Thymeleaf) 컨트롤러
 * REST API(/api/**)와 분리해서, 화면 주소 → 템플릿 연결만 담당
 *
 * 화면 ID는 요구사항 명세서·피그마 와이어프레임 기준 (U-01 ~ U-08, A-01 ~ A-04)
 * TODO: API 구현 후 필요한 화면은 Model에 데이터를 담거나, 화면에서 fetch로 API 호출
 */
@Controller
public class PageController {

    /** U-01 메인 피드 */
    @GetMapping("/")
    public String feed() {
        return "user/feed";
    }

    /** U-02 글 상세 */
    @GetMapping("/posts/{postId}")
    public String postDetail(@PathVariable Long postId) {
        return "user/post-detail";
    }

    /** U-03 블로그 페이지 (주소: /@아이디) */
    @GetMapping("/@{username}")
    public String blog(@PathVariable String username) {
        return "user/blog";
    }

    /** U-04 글쓰기 (새 글) */
    @GetMapping("/write")
    public String write() {
        return "user/write";
    }

    /** U-04 글쓰기 (수정) */
    @GetMapping("/write/{postId}")
    public String edit(@PathVariable Long postId) {
        return "user/write";
    }

    /** U-05 내 글 관리 */
    @GetMapping("/my/posts")
    public String myPosts() {
        return "user/my-posts";
    }

    /** U-06 로그인·회원가입 */
    @GetMapping("/login")
    public String auth() {
        return "user/auth";
    }

    /** U-07 마이페이지 */
    @GetMapping("/mypage")
    public String myPage() {
        return "user/mypage";
    }

    /** U-08 작성자 통계 */
    @GetMapping("/my/stats")
    public String stats() {
        return "user/stats";
    }

    /** 관리자 첫 화면 → 회원 관리로 이동 */
    @GetMapping("/admin")
    public String admin() {
        return "redirect:/admin/members";
    }

    /** A-01 회원 관리 */
    @GetMapping("/admin/members")
    public String adminMembers() {
        return "admin/members";
    }

    /** A-02 작성자 신청 관리 */
    @GetMapping("/admin/writer-applications")
    public String adminWriterApplications() {
        return "admin/writer-applications";
    }

    /** A-03 신고 관리 */
    @GetMapping("/admin/reports")
    public String adminReports() {
        return "admin/reports";
    }

    /** A-04 카테고리 관리 */
    @GetMapping("/admin/categories")
    public String adminCategories() {
        return "admin/categories";
    }
}
