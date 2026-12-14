// [API-014] 회원 탈퇴 전용 JavaScript
(function () {
    'use strict';

    // 1. 회원 탈퇴 화면 요소 가져오기
    const withdrawPassword =
        document.getElementById('withdrawPassword');

    const withdrawButton =
        document.getElementById('withdrawButton');

    const withdrawError =
        document.getElementById('withdrawError');

    // 필요한 화면 요소가 없으면 실행하지 않음
    if (!withdrawPassword || !withdrawButton || !withdrawError) {
        return;
    }

    // 중복 요청 방지 상태
    let isSubmitting = false;

    // 2. 오류 메시지 초기화
    function clearError() {
        withdrawError.textContent = '';
        withdrawError.hidden = true;
    }

    // 3. 오류 메시지 표시
    function showError(message) {
        withdrawError.textContent = message;
        withdrawError.hidden = false;
    }

    // 4. 로그인 정보 삭제 및 로그인 페이지 이동
    function redirectToLogin() {
        sessionStorage.removeItem('accessToken');
        sessionStorage.removeItem('loginMember');

        location.replace('/login');
    }

    // 5. 회원 탈퇴 요청 상태 관리
    function setSubmitting(submitting) {
        isSubmitting = submitting;

        withdrawPassword.disabled = submitting;
        withdrawButton.disabled = submitting;

        withdrawButton.textContent = submitting
            ? '탈퇴 처리 중...'
            : '회원 탈퇴';
    }

    // 6. 회원 탈퇴 요청
    async function withdraw() {

        // 중복 요청 방지
        if (isSubmitting) {
            return;
        }

        clearError();

        const password = withdrawPassword.value;
        const accessToken =
            sessionStorage.getItem('accessToken');

        // 로그인 여부 확인
        if (!accessToken) {
            redirectToLogin();
            return;
        }

        // 비밀번호 입력 여부 확인
        if (!password.trim()) {
            showError('현재 비밀번호를 입력해주세요.');
            withdrawPassword.focus();
            return;
        }

        // 회원 탈퇴 최종 확인
        const confirmed = window.confirm(
            '정말 회원 탈퇴하시겠습니까?\n\n' +
            '탈퇴 후에는 해당 계정으로 로그인할 수 없습니다.\n' +
            '기존에 작성한 게시글은 삭제되지 않습니다.'
        );

        // 취소 버튼을 누르면 탈퇴 요청 중단
        if (!confirmed) {
            return;
        }

        setSubmitting(true);

        let redirecting = false;

        try {
            // 회원 탈퇴 API 요청
            const response = await fetch('/api/members/me', {
                method: 'DELETE',

                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${accessToken}`
                },

                body: JSON.stringify({
                    password: password
                })
            });

            // 인증 실패 또는 JWT 만료
            if (response.status === 401) {
                redirecting = true;

                alert('로그인이 필요합니다. 다시 로그인해주세요.');

                redirectToLogin();
                return;
            }

            const result = await response.json();

            // 회원 탈퇴 실패 처리
            if (!response.ok || !result.success) {

                if (result.code === 'INVALID_INPUT') {
                    showError('현재 비밀번호가 올바르지 않습니다.');

                } else if (response.status === 403) {
                    showError('회원 탈퇴 권한이 없습니다.');

                } else {
                    showError(
                        result.message ||
                        '회원 탈퇴 처리에 실패했습니다.'
                    );
                }

                return;
            }

            // 회원 탈퇴 성공
            withdrawPassword.value = '';
            redirecting = true;

            // 로그인 정보 삭제
            sessionStorage.removeItem('accessToken');
            sessionStorage.removeItem('loginMember');

            // 회원 탈퇴 성공 안내
            alert('회원 탈퇴가 완료되었습니다.');

            // 로그인 페이지 이동
            location.replace('/login');

        } catch (error) {

            showError(
                '회원 탈퇴 요청 중 오류가 발생했습니다. ' +
                '다시 시도해주세요.'
            );

        } finally {

            // 페이지 이동 중에는 버튼을 다시 활성화하지 않음
            if (!redirecting) {
                setSubmitting(false);
            }
        }
    }

    // 7. 비밀번호 입력 시 기존 오류 메시지 초기화
    withdrawPassword.addEventListener('input', clearError);

    // 8. 회원 탈퇴 버튼 클릭 이벤트 등록
    withdrawButton.addEventListener('click', withdraw);

    // 9. 초기 로그인 여부 확인
    if (sessionStorage.getItem('accessToken')) {
        withdrawButton.disabled = false;
    } else {
        redirectToLogin();
    }

})();