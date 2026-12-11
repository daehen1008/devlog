
/*
 * DevLog 인증 전용 스크립트
 *
 * [API-001] 회원가입
 * [API-002] 로그인
 */
(function () {

    'use strict';

    // HTML 요소 선택 함수
    const $ = (selector) => document.querySelector(selector);


    /*
     * 이메일 형식 검증
     * AuthDto.java의 이메일 정규식과 동일한 기준 적용
     */
    function isValidEmail(email) {

        const emailPattern =
            /^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}$/;

        return email.length <= 100
            && emailPattern.test(email);
    }


    /*
     * 로그인 및 회원가입 폼 제출 이벤트 처리
     */
    document.addEventListener('submit', async (e) => {

        const formType = e.target.dataset.form;

        // 인증 관련 폼이 아니면 기존 devlog.js에서 처리
        if (formType !== 'login' && formType !== 'signup') {
            return;
        }

        // 브라우저 기본 폼 제출 방지
        e.preventDefault();

        // 기존 devlog.js의 submit 이벤트 실행 방지
        e.stopImmediatePropagation();

        if (formType === 'login') {
            await handleLogin();
        } else if (formType === 'signup') {
            await handleSignup();
        }

    }, true);


    /*
     * [API-002] 로그인 API 연결
     */
    async function handleLogin() {

        // 1. 로그인 화면 요소 가져오기
        const loginEmail = $('#loginEmail');
        const loginPassword = $('#loginPassword');
        const loginError = $('#loginError');
        const loginButton = $('#loginButton');

        // HTML 요소 누락 방지
        if (!loginEmail || !loginPassword
                || !loginError || !loginButton) {

            console.error(
                '로그인 화면 요소를 찾을 수 없습니다.'
            );

            return;
        }

        // 로그인 입력값 가져오기
        const email = loginEmail.value.trim();
        const password = loginPassword.value;

        // 중복 로그인 요청 방지
        if (loginButton.disabled) return;

        // 기존 오류 메시지 초기화
        loginError.textContent = '';
        loginError.hidden = true;

        // 2. 필수 입력값 확인
        if (!email || !password) {

            loginError.textContent =
                '이메일과 비밀번호를 입력해주세요.';

            loginError.hidden = false;
            return;
        }

        // 3. 이메일 형식 확인
        if (!isValidEmail(email)) {

            loginError.textContent =
                '이메일 형식이 올바르지 않습니다.';

            loginError.hidden = false;
            return;
        }

        // 로그인 요청 중 버튼 비활성화
        loginButton.disabled = true;

        try {

            // 4. 백엔드 로그인 API 호출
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

            // 서버 응답을 JSON으로 변환
            const result = await response.json();

            // 5. 로그인 실패 처리
            if (!response.ok || !result.success) {

                loginError.textContent =
                    result.message || '로그인에 실패했습니다.';

                loginError.hidden = false;
                return;
            }

            // 로그인 응답 데이터 확인
            if (!result.data
                    || !result.data.accessToken
                    || !result.data.member) {

                loginError.textContent =
                    '로그인 응답 정보가 올바르지 않습니다.';

                loginError.hidden = false;
                return;
            }

            // 6. JWT 토큰 저장
            sessionStorage.setItem(
                'accessToken',
                result.data.accessToken
            );

            // 로그인 회원 정보 저장
            sessionStorage.setItem(
                'loginMember',
                JSON.stringify(result.data.member)
            );

            // 7. 메인 피드 화면으로 이동
            location.href = '/';

        } catch (error) {

            console.error('로그인 오류:', error);

            loginError.textContent =
                '서버와 통신하는 중 오류가 발생했습니다.';

            loginError.hidden = false;

        } finally {

            // 로그인 버튼 다시 활성화
            loginButton.disabled = false;
        }
    }


    /*
     * [API-001] 회원가입 API 연결
     */
    async function handleSignup() {

        // 1. 회원가입 화면 요소 가져오기
        const signupEmail = $('#signupEmail');
        const signupPassword = $('#signupPassword');

        const signupPasswordConfirm =
            $('#signupPasswordConfirm');

        const signupUsername = $('#signupUsername');
        const signupNickname = $('#signupNickname');

        const signupError = $('#signupError');
        const signupSuccess = $('#signupSuccess');
        const signupButton = $('#signupButton');

        const signupForm = $('[data-form="signup"]');

        // HTML 요소 누락 방지
        if (!signupEmail
                || !signupPassword
                || !signupPasswordConfirm
                || !signupUsername
                || !signupNickname
                || !signupError
                || !signupSuccess
                || !signupButton
                || !signupForm) {

            console.error(
                '회원가입 화면 요소를 찾을 수 없습니다.'
            );

            return;
        }

        // 회원가입 입력값 가져오기
        const email = signupEmail.value.trim();
        const password = signupPassword.value;
        const passwordConfirm = signupPasswordConfirm.value;
        const username = signupUsername.value.trim();
        const nickname = signupNickname.value.trim();

        // 중복 회원가입 요청 방지
        if (signupButton.disabled) return;

        // 기존 오류 메시지 초기화
        signupError.textContent = '';
        signupError.hidden = true;

        // 기존 성공 메시지 초기화
        signupSuccess.textContent = '';
        signupSuccess.hidden = true;

        // 2. 필수 입력값 확인
        if (!email
                || !password
                || !passwordConfirm
                || !username
                || !nickname) {

            signupError.textContent =
                '모든 항목을 입력해주세요.';

            signupError.hidden = false;
            return;
        }

        // 3. 이메일 형식 확인
        if (!isValidEmail(email)) {

            signupError.textContent =
                '이메일 형식이 올바르지 않습니다.';

            signupError.hidden = false;
            return;
        }

        // 4. 비밀번호 일치 확인
        if (password !== passwordConfirm) {

            signupError.textContent =
                '비밀번호가 일치하지 않습니다.';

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

            // 서버 응답을 JSON으로 변환
            const result = await response.json();

            // 6. 회원가입 실패 처리
            if (!response.ok || !result.success) {

                // 유효성 검사 오류 상세 메시지 표시
                if (result.code === 'INVALID_INPUT'
                        && Array.isArray(result.data)
                        && result.data.length > 0) {

                    signupError.textContent =
                        result.data
                            .map(item => item.reason)
                            .join(' / ');

                } else {

                    signupError.textContent =
                        result.message || '회원가입에 실패했습니다.';
                }

                signupError.hidden = false;
                return;
            }

            // 7. 회원가입 성공 메시지 표시
            signupSuccess.textContent =
                '회원가입이 완료되었습니다. 로그인해주세요.';

            signupSuccess.hidden = false;

            // 회원가입 입력 폼 초기화
            signupForm.reset();

            // 8. 로그인 화면 요소 가져오기
            const loginEmail = $('#loginEmail');
            const loginPassword = $('#loginPassword');
            const loginButton = $('#loginButton');
            const loginError = $('#loginError');

            // 가입한 이메일 자동 입력
            if (loginEmail) {
                loginEmail.value = email;
            }

            // 가입한 비밀번호 자동 입력
            if (loginPassword) {
                loginPassword.value = password;
            }

            // 로그인 버튼으로 커서 이동
            if (loginButton) {
                loginButton.focus();
            }

            // 기존 로그인 오류 메시지 초기화
            if (loginError) {
                loginError.textContent = '';
                loginError.hidden = true;
            }

        } catch (error) {

            console.error('회원가입 오류:', error);

            signupError.textContent =
                '서버와 통신하는 중 오류가 발생했습니다.';

            signupError.hidden = false;

        } finally {

            // 회원가입 버튼 다시 활성화
            signupButton.disabled = false;
        }
    }

})();
