/**
 * [API-013] 비밀번호 변경
 *
 * - 현재 비밀번호 및 새 비밀번호 유효성 검사
 * - JWT 인증을 통한 비밀번호 변경 API 호출
 * - 성공 및 실패 메시지 표시
 * - 중복 요청 방지
 * - 인증 실패 처리
 */
(function () {

    'use strict';

    // 1. HTML 요소 가져오기
    const currentPasswordInput =
        document.getElementById('currentPassword');

    const newPasswordInput =
        document.getElementById('newPassword');

    const changeButton =
        document.getElementById('passwordChangeButton');

    const errorMessage =
        document.getElementById('passwordChangeError');

    const successMessage =
        document.getElementById('passwordChangeSuccess');
		
	const currentPasswordLength =
		document.getElementById('currentPasswordLength');

	const newPasswordLength =
		document.getElementById('newPasswordLength');

	const showPasswords =
		document.getElementById('showPasswords');

    // 비밀번호 변경 영역이 없는 페이지에서는 실행하지 않음
	if (!currentPasswordInput
	        || !newPasswordInput
	        || !changeButton
	        || !errorMessage
	        || !successMessage
	        || !currentPasswordLength
	        || !newPasswordLength
	        || !showPasswords) {

	    return;
	}
    // 2. 중복 요청 방지를 위한 상태
    let isSubmitting = false;

    // 백엔드 DTO와 동일한 비밀번호 검사 규칙
    const passwordPattern =
        /^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z\d]).{8,20}$/;
		
		// 비밀번호 입력 길이 표시 및 20자 초과 처리
		function updatePasswordLength() {

		    const currentLength = currentPasswordInput.value.length;
		    const newLength = newPasswordInput.value.length;

		    // 현재 비밀번호 길이 표시
		    currentPasswordLength.textContent =
		        currentLength + '자';

		    // 새 비밀번호 길이 표시
		    const exceeded = newLength > 20;

		    newPasswordLength.textContent =
		        newLength + ' / 20자'
		        + (exceeded ? ' (최대 길이 초과)' : '');

		    newPasswordLength.style.color =
		        exceeded ? '#dc2626' : '';

		    newPasswordInput.setAttribute(
		        'aria-invalid',
		        String(exceeded)
		    );

		    // 20자 초과 또는 요청 진행 중에는 변경 차단
		    changeButton.disabled =
		        isSubmitting
		        || exceeded
		        || !sessionStorage.getItem('accessToken');
		}

		// 비밀번호 보기 및 숨기기
		function togglePasswordVisibility() {

		    const type =
		        showPasswords.checked ? 'text' : 'password';

		    currentPasswordInput.type = type;
		    newPasswordInput.type = type;
		}

    // 3. 기존 안내 메시지 초기화
    function clearMessages() {

        errorMessage.textContent = '';
        errorMessage.hidden = true;

        successMessage.textContent = '';
        successMessage.hidden = true;
    }

    // 4. 오류 메시지 표시
    function showError(message) {

        clearMessages();

        errorMessage.textContent = message;
        errorMessage.hidden = false;
    }

    // 5. 성공 메시지 표시
    function showSuccess(message) {

        clearMessages();

        successMessage.textContent = message;
        successMessage.hidden = false;
    }

    // 6. 인증 정보 삭제 및 로그인 페이지 이동
    function redirectToLogin() {

        sessionStorage.removeItem('accessToken');
        sessionStorage.removeItem('loginMember');

        window.location.replace('/login');
    }

	// 7. 요청 진행 상태 설정
	function setSubmitting(submitting) {

	    isSubmitting = submitting;

	    currentPasswordInput.disabled = submitting;
	    newPasswordInput.disabled = submitting;
	    showPasswords.disabled = submitting;

	    changeButton.textContent =
	        submitting ? '변경 중...' : '변경';

	    updatePasswordLength();
	}

    // 8. 비밀번호 변경
    async function changePassword() {

        // 중복 요청 방지
        if (isSubmitting) {
            return;
        }

        clearMessages();

        // 비밀번호는 공백도 실제 입력값이므로 trim()하지 않음
        const currentPassword = currentPasswordInput.value;
        const newPassword = newPasswordInput.value;

        // JWT 토큰 가져오기
        const accessToken =
            sessionStorage.getItem('accessToken');

        if (!accessToken) {

            redirectToLogin();
            return;
        }

        // 9. 현재 비밀번호 미입력 검사
        if (!currentPassword.trim()) {

            showError('현재 비밀번호를 입력하세요.');
            currentPasswordInput.focus();
            return;
        }

        // 10. 새 비밀번호 미입력 검사
        if (!newPassword.trim()) {

            showError('새 비밀번호를 입력하세요.');
            newPasswordInput.focus();
            return;
        }

		// 새 비밀번호 최대 길이 초과 검사
		if (newPassword.length > 20) {

		    showError('비밀번호는 20자 이하로 입력하세요.');

		    newPasswordInput.focus();

		    return;
		}
		
        // 11. 새 비밀번호 유효성 검사
        if (!passwordPattern.test(newPassword)) {

            showError(
                '비밀번호는 8~20자이며, '
                + '영문·숫자·특수문자를 포함해야 합니다.'
            );

            newPasswordInput.focus();
            return;
        }

        // 12. 요청 중 입력 및 버튼 비활성화
        setSubmitting(true);

        try {

            // 13. 비밀번호 변경 API 호출
            const response = await fetch(
                '/api/members/me/password',
                {
                    method: 'PATCH',

                    headers: {
                        'Content-Type': 'application/json',
                        'Authorization': 'Bearer ' + accessToken
                    },

                    body: JSON.stringify({
                        currentPassword: currentPassword,
                        newPassword: newPassword
                    })
                }
            );

            // 14. 인증 실패 처리
            if (response.status === 401) {

                redirectToLogin();
                return;
            }

            // 15. 서버 응답 JSON 변환
            const result = await response.json();

            // 16. 비밀번호 변경 실패 처리
            if (!response.ok || !result.success) {

                if (result.code === 'INVALID_INPUT') {

                    showError(
                        '현재 비밀번호가 올바르지 않거나 '
                        + '새 비밀번호가 조건을 만족하지 않습니다.'
                    );

                } else if (response.status === 403) {

                    showError('접근 권한이 없습니다.');

                } else {

                    showError(
                        result.message
                        || '비밀번호 변경에 실패했습니다.'
                    );
                }

                return;
            }

			// 17. 비밀번호 변경 성공
			currentPasswordInput.value = '';
			newPasswordInput.value = '';

			// 다시 비밀번호 숨김 상태로 변경
			showPasswords.checked = false;
			togglePasswordVisibility();

			// 글자 수 초기화
			updatePasswordLength();

			showSuccess(
			    '비밀번호가 정상적으로 변경되었습니다.'
			);

        } catch (error) {

            // 네트워크 및 서버 응답 처리 오류
            showError(
                '서버와 통신하는 중 오류가 발생했습니다.'
            );

        } finally {

            // 18. 입력 및 버튼 다시 활성화
            setSubmitting(false);
        }
    }

	// 19. 입력값 변경 시 메시지 초기화 및 길이 표시
	currentPasswordInput.addEventListener('input', () => {

	    clearMessages();
	    updatePasswordLength();
	});

	newPasswordInput.addEventListener('input', () => {

	    clearMessages();
	    updatePasswordLength();
	});

	// 비밀번호 보기 체크박스 이벤트
	showPasswords.addEventListener(
	    'change',
	    togglePasswordVisibility
	);

    // 20. 비밀번호 변경 버튼 클릭 이벤트
    changeButton.addEventListener(
        'click',
        changePassword
    );

	// 21. 로그인 토큰 확인 후 화면 상태 초기화
	if (sessionStorage.getItem('accessToken')) {

	    updatePasswordLength();

	} else {

	    redirectToLogin();
	}

})();