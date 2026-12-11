/*
 * DevLog 중복 확인 전용 스크립트
 *
 * [API-003] 이메일·아이디 중복 확인
 *
 * - 중복 확인 버튼 클릭 시 API 호출
 * - 이메일 및 아이디 사용 가능 여부 표시
 * - 입력값 변경 시 중복 확인 상태 초기화
 * - 회원가입 시 중복 확인 완료 여부 제공
 */

(function () {

    const $ = (s) => document.querySelector(s);

    // ==========================================
    // 1. 화면 요소 가져오기
    // ==========================================

    const emailInput = $('#signupEmail');
    const usernameInput = $('#signupUsername');

    const emailButton = $('#checkEmailButton');
    const usernameButton = $('#checkUsernameButton');

    const emailMessage = $('#emailCheckMessage');
    const usernameMessage = $('#usernameCheckMessage');

    const signupForm = $('[data-form="signup"]');

    // 회원가입 화면이 아니면 실행하지 않음
    if (!emailInput || !usernameInput
            || !emailButton || !usernameButton
            || !emailMessage || !usernameMessage
            || !signupForm) {
        return;
    }

    // ==========================================
    // 2. 중복 확인 상태 관리
    // ==========================================

    const emailState = {
        checkedValue: null,
        requestId: 0
    };

    const usernameState = {
        checkedValue: null,
        requestId: 0
    };

    // 메시지 색상
    const COLOR_DEFAULT = '#6b7280';
    const COLOR_SUCCESS = '#16a34a';
    const COLOR_ERROR = '#dc2626';

    // ==========================================
    // 3. 메시지 표시 공통 함수
    // ==========================================

    function showMessage(element, message, color) {

        element.textContent = message;
        element.style.color = color;
    }

    // ==========================================
    // 4. 중복 확인 상태 초기화
    // ==========================================

    function resetCheck(state, messageElement, button) {

        state.checkedValue = null;

        // 이전 API 요청 결과가 반영되지 않도록 처리
        state.requestId++;

        button.disabled = false;

        showMessage(
            messageElement,
            '중복확인을 눌러주세요.',
            COLOR_DEFAULT
        );
    }

    function resetEmailCheck() {

        resetCheck(
            emailState,
            emailMessage,
            emailButton
        );
    }

    function resetUsernameCheck() {

        resetCheck(
            usernameState,
            usernameMessage,
            usernameButton
        );
    }

    // ==========================================
    // 5. 입력값 변경 감지
    // ==========================================

    // 입력 중에는 중복 확인 API를 호출하지 않는다.
    // 기존 확인 결과만 초기화한다.

    emailInput.addEventListener(
        'input',
        resetEmailCheck
    );

    usernameInput.addEventListener(
        'input',
        resetUsernameCheck
    );

    // 회원가입 성공 후 폼 초기화 시 확인 상태도 초기화
    signupForm.addEventListener('reset', () => {

        resetEmailCheck();
        resetUsernameCheck();
    });

    // ==========================================
    // 6. 중복 확인 API 공통 호출 함수
    // ==========================================

    async function checkAvailability(
        type,
        input,
        button,
        messageElement,
        state
    ) {

        // 중복 API 요청 방지
        if (button.disabled) return;

        const value = input.value.trim();

        // 기존 확인 결과 초기화
        state.checkedValue = null;

        const requestId = ++state.requestId;

        const isEmail = type === 'email';
        const fieldName = isEmail ? '이메일' : '아이디';

        // 필수 입력값 확인
        if (!value) {

            showMessage(
                messageElement,
                fieldName + '을(를) 입력해주세요.',
                COLOR_ERROR
            );

            return;
        }

        // 이메일 형식 검사
        if (isEmail) {

            const emailPattern =
                /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

            if (!emailPattern.test(value)
                    || value.length > 100) {

                showMessage(
                    messageElement,
                    '이메일 형식이 올바르지 않습니다.',
                    COLOR_ERROR
                );

                return;
            }

        } else {

            // 아이디 형식 검사
            const usernamePattern = /^[a-z0-9_]{4,20}$/;

            if (!usernamePattern.test(value)) {

                showMessage(
                    messageElement,
                    '아이디는 영문 소문자·숫자·_ 4~20자입니다.',
                    COLOR_ERROR
                );

                return;
            }
        }

        // API 요청 중 버튼 비활성화
        button.disabled = true;

        showMessage(
            messageElement,
            '중복 확인 중입니다.',
            COLOR_DEFAULT
        );

        try {

            // [API-003] GET 요청 파라미터 생성
            const params = new URLSearchParams();

            params.set(type, value);

            // 백엔드 중복 확인 API 호출
            const response = await fetch(
                '/api/auth/availability?' + params.toString(),
                {
                    method: 'GET',
                    cache: 'no-store'
                }
            );

            const result = await response.json();

            // 요청 중 입력값이 변경됐다면 이전 결과 무시
            if (requestId !== state.requestId
                    || input.value.trim() !== value) {
                return;
            }

            // 서버 오류 처리
            if (!response.ok || !result.success) {

                showMessage(
                    messageElement,
                    result.message || '중복 확인에 실패했습니다.',
                    COLOR_ERROR
                );

                return;
            }

            // 서버 응답 형식 확인
            if (!result.data
                    || typeof result.data.available !== 'boolean') {

                showMessage(
                    messageElement,
                    '중복 확인 응답 정보가 올바르지 않습니다.',
                    COLOR_ERROR
                );

                return;
            }

            // 사용 가능한 이메일 또는 아이디
            if (result.data.available) {

                state.checkedValue = value;

                showMessage(
                    messageElement,
                    '사용 가능한 ' + fieldName + '입니다.',
                    COLOR_SUCCESS
                );

            } else {

                // 이미 사용 중인 이메일 또는 아이디
                showMessage(
                    messageElement,
                    '이미 사용 중인 ' + fieldName + '입니다.',
                    COLOR_ERROR
                );
            }

        } catch (error) {

            // 입력값 변경으로 무효화된 요청은 무시
            if (requestId !== state.requestId
                    || input.value.trim() !== value) {
                return;
            }

            showMessage(
                messageElement,
                '서버와 통신하는 중 오류가 발생했습니다.',
                COLOR_ERROR
            );

            console.error('중복 확인 오류:', error);

        } finally {

            // 현재 요청에 대해서만 버튼 다시 활성화
            if (requestId === state.requestId) {
                button.disabled = false;
            }
        }
    }

    // ==========================================
    // 7. 이메일 중복 확인 버튼 이벤트
    // ==========================================

    emailButton.addEventListener('click', () => {

        checkAvailability(
            'email',
            emailInput,
            emailButton,
            emailMessage,
            emailState
        );
    });

    // ==========================================
    // 8. 아이디 중복 확인 버튼 이벤트
    // ==========================================

    usernameButton.addEventListener('click', () => {

        checkAvailability(
            'username',
            usernameInput,
            usernameButton,
            usernameMessage,
            usernameState
        );
    });

    // ==========================================
    // 9. auth.js와 중복 확인 상태 연동
    // ==========================================

    window.DevLogAvailability = {

        // 현재 이메일이 중복 확인을 통과했는지 확인
        isEmailAvailable() {

            return emailState.checkedValue !== null
                && emailState.checkedValue
                    === emailInput.value.trim();
        },

        // 현재 아이디가 중복 확인을 통과했는지 확인
        isUsernameAvailable() {

            return usernameState.checkedValue !== null
                && usernameState.checkedValue
                    === usernameInput.value.trim();
        },

        // 중복 확인 상태 개별 초기화
        resetEmail: resetEmailCheck,

        resetUsername: resetUsernameCheck,

        // 전체 중복 확인 상태 초기화
        reset() {

            resetEmailCheck();
            resetUsernameCheck();
        }
    };

})();