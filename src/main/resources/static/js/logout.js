
/*
 * DevLog 로그아웃 기능
 *
 * - 로그아웃 확인
 * - JWT 및 로그인 회원 정보 삭제
 * - 비로그인 상태로 전환
 * - 메인 페이지 이동
 */

(function () {

    // 1. 삭제할 인증 관련 저장소 키
    const AUTH_KEYS = [
        'accessToken',
        'token',
        'loginMember',
        'loginUser',
        'user',
        'nickname',
        'username',
        'userRole'
    ];

    // 2. 로그인 정보 삭제
    function clearAuthInfo() {

        AUTH_KEYS.forEach((key) => {

            sessionStorage.removeItem(key);
            localStorage.removeItem(key);

        });
    }

    // 3. 로그아웃 처리
    function logout() {

        const confirmed = window.confirm(
            '로그아웃 하시겠습니까?'
        );

        // 취소하면 로그인 상태 유지
        if (!confirmed) {
            return;
        }

        // 인증 정보 삭제
        clearAuthInfo();

        // 로그아웃 완료 안내
        window.alert('로그아웃되었습니다.');

        // 메인 페이지로 이동
        window.location.replace('/');
    }

    // 4. 로그아웃 버튼 클릭 이벤트
    document.addEventListener('click', (event) => {

        const button = event.target.closest(
            '#menuLogout'
        );

        if (!button) {
            return;
        }

        event.preventDefault();

        logout();
    });

})();
