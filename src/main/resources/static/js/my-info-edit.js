/*
 * DevLog 내 정보 수정 전용 스크립트
 *
 * [API-012] 내 정보 수정
 *
 * - 닉네임, 소개글, 프로필 이미지 URL 수정
 * - 입력값 유효성 검사
 * - JWT 인증을 이용한 PATCH 요청
 * - 중복 저장 요청 방지
 * - 수정 성공 및 실패 메시지 표시
 *
 * my-info.js의 회원 정보 표시 기능을 재사용
 */

(function () {

    const $ = (s) => document.querySelector(s);

    // 1. 마이페이지 화면 요소 가져오기
    const nickname = $('#profileNickname');
    const bio = $('#profileBio');
    const profileImageUrl = $('#profileImageUrl');

    const saveButton = $('#profileSaveButton');
    const profileSuccess = $('#profileSuccess');

    // 마이페이지가 아니면 실행하지 않음
    if (!nickname || !saveButton) {
        return;
    }

    // 2. 내 정보 조회 스크립트 연결 확인
    const myInfo = window.DevLogMyInfo;

    if (!myInfo) {

        console.error(
            '내 정보 조회 기능을 불러오지 못했습니다.'
        );

        saveButton.disabled = true;

        return;

    }

    // 3. 프로필 이미지 URL 유효성 검사
    function isValidProfileImageUrl(value) {

        // 빈 문자열은 프로필 이미지 삭제를 의미
        if (!value) {
            return true;
        }

        try {

            const url = new URL(value);

            return url.protocol === 'http:'
                || url.protocol === 'https:';

        } catch (error) {

            return false;

        }

    }

    // 4. 프로필 수정 입력값 유효성 검사
    function validateInput(request) {

        // 닉네임 필수 입력
        if (!request.nickname) {

            myInfo.showError(
                '닉네임을 입력해주세요.'
            );

            nickname.focus();

            return false;

        }

        // 닉네임 길이 검사
        if (request.nickname.length < 2
                || request.nickname.length > 20) {

            myInfo.showError(
                '닉네임은 2~20자입니다.'
            );

            nickname.focus();

            return false;

        }

        // 소개글 길이 검사
        if (request.bio.length > 200) {

            myInfo.showError(
                '소개글은 200자 이하입니다.'
            );

            bio.focus();

            return false;

        }

        // 프로필 이미지 URL 길이 검사
        if (request.profileImageUrl.length > 500) {

            myInfo.showError(
                '프로필 이미지 URL은 500자 이하입니다.'
            );

            profileImageUrl.focus();

            return false;

        }

        // 프로필 이미지 URL 형식 검사
        if (!isValidProfileImageUrl(
                request.profileImageUrl)) {

            myInfo.showError(
                '프로필 이미지 URL은 HTTP 또는 '
                + 'HTTPS 주소를 입력해주세요.'
            );

            profileImageUrl.focus();

            return false;

        }

        return true;

    }

    // 5. 서버 오류 메시지 처리
    function showResponseError(result) {

        // DTO 유효성 검사 상세 오류
        if (result.code === 'INVALID_INPUT'
                && Array.isArray(result.data)
                && result.data.length > 0) {

            myInfo.showError(

                result.data
                    .map(item => item.reason)
                    .join(' / ')

            );

            return;

        }

        // 일반 비즈니스 예외 처리
        myInfo.showError(

            result.message
            || '회원 정보 수정에 실패했습니다.'

        );

    }

    // 6. sessionStorage 회원 정보 갱신
    function updateStoredMember(member) {

        try {

            const storedMember =
                sessionStorage.getItem('loginMember');

            if (!storedMember) {
                return;
            }

            const loginMember =
                JSON.parse(storedMember);

            if (!loginMember
                    || typeof loginMember !== 'object'
                    || Array.isArray(loginMember)) {
                return;
            }

            // 기존 로그인 회원 정보 구조 유지
            const updatedMember = {

                ...loginMember,

                nickname: member.nickname,
                bio: member.bio,
                profileImageUrl: member.profileImageUrl

            };

            sessionStorage.setItem(

                'loginMember',

                JSON.stringify(updatedMember)

            );

        } catch (error) {

            console.warn(
                '로그인 회원 정보 갱신 오류:',
                error
            );

        }

    }

    // ==========================================
    // [API-012] 내 정보 수정 API 연결
    // ==========================================

    async function updateMyInfo() {

        // 7. 중복 저장 요청 방지
        if (saveButton.disabled) {
            return;
        }

        // 8. 기존 성공 및 오류 메시지 초기화
        myInfo.clearMessages();

        // 9. JWT 토큰 가져오기
        const accessToken =
            sessionStorage.getItem('accessToken');

        if (!accessToken) {

            myInfo.redirectToLogin();

            return;

        }

        // 10. 수정할 회원 정보 가져오기
        const request = {

            nickname: nickname.value.trim(),

            bio: bio.value.trim(),

            profileImageUrl:
                profileImageUrl.value.trim()

        };

        // 11. 입력값 유효성 검사
        if (!validateInput(request)) {
            return;
        }

        // 12. 수정 요청 중 입력란 및 버튼 비활성화
        myInfo.setEditable(false);

        saveButton.textContent = '저장 중...';

        let redirecting = false;

        try {

            // 13. 백엔드 내 정보 수정 API 호출
            const response = await fetch(

                '/api/members/me',

                {

                    method: 'PATCH',

                    headers: {

                        'Content-Type':
                            'application/json',

                        'Authorization':
                            'Bearer ' + accessToken

                    },

                    body: JSON.stringify(request)

                }

            );

            // 14. 미인증 및 JWT 만료 처리
            if (response.status === 401) {

                redirecting = true;

                myInfo.redirectToLogin();

                return;

            }

            // 15. 서버 응답을 JSON으로 변환
            const result = await response.json();

            // 16. 내 정보 수정 실패 처리
            if (!response.ok || !result.success) {

                showResponseError(result);

                return;

            }

            // 17. 응답 데이터 확인
            if (!result.data
                    || result.data.memberId == null) {

                myInfo.showError(
                    '회원 정보 수정 응답이 '
                    + '올바르지 않습니다.'
                );

                return;

            }

            // 18. 수정된 회원 정보를 화면에 즉시 반영
            myInfo.renderMyInfo(result.data);

            // 19. sessionStorage 회원 정보 갱신
            updateStoredMember(result.data);

            // 20. 수정 성공 메시지 표시
            profileSuccess.textContent =
                '회원 정보가 수정되었습니다.';

            profileSuccess.hidden = false;
			
			// 수정 성공 후 자동 새로고침
			redirecting = true;
			myInfo.setEditable(false);
			saveButton.textContent = '저장 완료';

			setTimeout(() => {
			    window.location.reload();
			}, 1000);

        } catch (error) {

            // 서버 연결 또는 통신 오류 처리
            myInfo.showError(
                '서버와 통신하는 중 오류가 발생했습니다.'
            );

            console.error(
                '내 정보 수정 오류:',
                error
            );

        } finally {

            // 21. 수정 입력란 및 저장 버튼 다시 활성화
            if (!redirecting) {

                myInfo.setEditable(true);

                saveButton.textContent = '저장';

            }

        }

    }

    // 22. 저장 버튼 클릭 이벤트 연결
    saveButton.addEventListener(
        'click',
        updateMyInfo
    );

    // 23. 입력값 변경 시 이전 메시지 초기화
    [nickname, bio, profileImageUrl]
        .forEach(input => {

            input.addEventListener('input', () => {

                myInfo.clearMessages();

            });

        });

})();