/*
 * DevLog 인증 전용 스크립트
 *
 * [API-001] 회원가입
 * [API-002] 로그인
 * [API-003] 이메일·아이디 중복 확인 (추후 연결)
 *
 * 기존 devlog.js에서 인증 관련 기능 분리
 */

(function () {

    const $ = (s) => document.querySelector(s);

    // 로그인·회원가입 폼 제출 이벤트
    document.addEventListener('submit', async (e) => {

        const formType = e.target.dataset.form;

        // 인증 관련 폼이 아니면 처리하지 않음
        if (formType !== 'login' && formType !== 'signup') {
            return;
        }

        e.preventDefault();

        // [API-002] 로그인
        if (formType === 'login') {
            await handleLogin();
            return;
        }

        // [API-001] 회원가입
        if (formType === 'signup') {
            await handleSignup();
        }
    });


    // ==========================================
    // [API-002] 로그인 API 연결
    // ==========================================

    async function handleLogin() {

        // 1. 로그인 입력값 및 화면 요소 가져오기
        const email = $('#loginEmail').value.trim();
        const password = $('#loginPassword').value;

        const loginError = $('#loginError');
        const loginButton = $('#loginButton');

        // 중복 로그인 요청 방지
        if (loginButton.disabled) return;

        // 2. 기존 오류 메시지 초기화
        loginError.textContent = '';
        loginError.hidden = true;

        // 필수 입력값 확인
        if (!email || !password) {
            loginError.textContent =
                '이메일과 비밀번호를 입력해주세요.';
            loginError.hidden = false;
            return;
        }

        loginButton.disabled = true;

        try {

            // 3. 백엔드 로그인 API 호출
            const response = await fetch('/api/auth/login', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    email: email,
                    password: password
                })
            });

            // 4. 서버 응답을 JSON으로 변환
            const result = await response.json();

            // 5. 로그인 실패 처리
            if (!response.ok || !result.success) {

                loginError.textContent =
                    result.message || '로그인에 실패했습니다.';

                loginError.hidden = false;
                return;
            }

            // JWT 토큰 발급 여부 확인
            if (!result.data || !result.data.accessToken) {

                loginError.textContent =
                    '로그인 응답 정보가 올바르지 않습니다.';

                loginError.hidden = false;
                return;
            }

            // 6. JWT 토큰과 회원 정보 저장
            sessionStorage.setItem(
                'accessToken',
                result.data.accessToken
            );

            sessionStorage.setItem(
                'loginMember',
                JSON.stringify(result.data.member)
            );

            // 7. 메인 피드 화면으로 이동
            location.href = '/';

        } catch (error) {

            // 서버 연결 또는 통신 오류 처리
            loginError.textContent =
                '서버와 통신하는 중 오류가 발생했습니다.';

            loginError.hidden = false;

            console.error('로그인 오류:', error);

        } finally {

            // 로그인 버튼 다시 활성화
            loginButton.disabled = false;
        }
    }


    // ==========================================
    // [API-001] 회원가입 API 연결
    // ==========================================

    async function handleSignup() {

        // 1. 회원가입 입력값 가져오기
        const email = $('#signupEmail').value.trim();
        const password = $('#signupPassword').value;
        const passwordConfirm =
            $('#signupPasswordConfirm').value;

        const username = $('#signupUsername').value.trim();
        const nickname = $('#signupNickname').value.trim();

        // 회원가입 화면 요소 가져오기
        const signupError = $('#signupError');
        const signupSuccess = $('#signupSuccess');
        const signupButton = $('#signupButton');

        // 2. 중복 회원가입 요청 방지
        if (signupButton.disabled) return;

        // 기존 성공 및 오류 메시지 초기화
        signupError.textContent = '';
        signupError.hidden = true;

        signupSuccess.textContent = '';
        signupSuccess.hidden = true;

        // 3. 필수 입력값 확인
        if (!email || !password || !passwordConfirm
                || !username || !nickname) {

            signupError.textContent =
                '모든 항목을 입력해주세요.';

            signupError.hidden = false;
            return;
        }

		// 4. 비밀번호와 비밀번호 확인 일치 검사
		if (password !== passwordConfirm) {
		    signupError.textContent =
		        '비밀번호가 일치하지 않습니다.';
		    signupError.hidden = false;
		    return;
		}

		// [API-003] 중복 확인 기능 연결 여부 검사
		if (!window.DevLogAvailability) {
		    signupError.textContent =
		        '중복 확인 기능을 불러오지 못했습니다.';
		    signupError.hidden = false;
		    return;
		}

		// [API-003] 이메일 중복 확인 완료 여부 검사
		if (!window.DevLogAvailability.isEmailAvailable()) {
		    signupError.textContent =
		        '이메일 중복확인을 완료해주세요.';
		    signupError.hidden = false;
		    return;
		}

		// [API-003] 아이디 중복 확인 완료 여부 검사
		if (!window.DevLogAvailability.isUsernameAvailable()) {
		    signupError.textContent =
		        '아이디 중복확인을 완료해주세요.';
		    signupError.hidden = false;
		    return;
		}

		// 회원가입 요청 중 버튼 비활성화
		signupButton.disabled = true;

        try {

            // 5. 백엔드 회원가입 API 호출
            const response = await fetch('/api/auth/signup', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    email: email,
                    password: password,
                    username: username,
                    nickname: nickname
                })
            });

            // 6. 서버 응답을 JSON으로 변환
            const result = await response.json();

			// 7. 회원가입 실패 처리
			if (!response.ok || !result.success) {

			    // [API-003] 회원가입 시 이메일 중복 발생
			    if (result.code === 'DUPLICATE_EMAIL') {
			        window.DevLogAvailability.resetEmail();
			    }

			    // [API-003] 회원가입 시 아이디 중복 발생
			    if (result.code === 'DUPLICATE_USERNAME') {
			        window.DevLogAvailability.resetUsername();
			    }

                // 유효성 검사 상세 오류 메시지
                if (result.code === 'INVALID_INPUT'
                        && Array.isArray(result.data)
                        && result.data.length > 0) {

                    signupError.textContent =
                        result.data
                            .map(item => item.reason)
                            .join(' / ');

                } else {

                    // 이메일·아이디 중복 등 서버 오류
                    signupError.textContent =
                        result.message
                        || '회원가입에 실패했습니다.';
                }

                signupError.hidden = false;
                return;
            }

            // 회원가입 응답 데이터 확인
            if (!result.data || result.data.memberId == null) {

                signupError.textContent =
                    '회원가입 응답 정보가 올바르지 않습니다.';

                signupError.hidden = false;
                return;
            }

            // 8. 회원가입 성공 메시지 표시
            signupSuccess.textContent =
                '회원가입이 완료되었습니다. 로그인해주세요.';

            signupSuccess.hidden = false;

            // 회원가입 입력 폼 초기화
            $('[data-form="signup"]').reset();

            // 9. 가입한 이메일과 비밀번호를 로그인 폼에 입력
            $('#loginEmail').value = email;
            $('#loginPassword').value = password;

            // 로그인 버튼으로 커서 이동
            $('#loginButton').focus();

            // 기존 로그인 오류 메시지 초기화
            $('#loginError').textContent = '';
            $('#loginError').hidden = true;

        } catch (error) {

            // 서버 연결 또는 통신 오류 처리
            signupError.textContent =
                '서버와 통신하는 중 오류가 발생했습니다.';

            signupError.hidden = false;

            console.error('회원가입 오류:', error);

        } finally {

            // 회원가입 버튼 다시 활성화
            signupButton.disabled = false;
        }
    }

})();