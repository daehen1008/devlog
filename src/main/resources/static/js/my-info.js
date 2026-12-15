/*
 * DevLog 내 정보 조회 전용 스크립트
 *
 * [API-011] 내 정보 조회
 *
 * - JWT 토큰을 이용한 로그인 회원 정보 조회
 * - 마이페이지에 실제 회원 정보 표시
 * - 미인증 및 토큰 만료 처리
 * - API-012에서 사용할 프로필 화면 갱신 기능 제공
 */

(function () {

    const $ = (s) => document.querySelector(s);

    // 1. 마이페이지 화면 요소 가져오기
    const nickname = $('#profileNickname');
    const bio = $('#profileBio');
    const profileImageUrl = $('#profileImageUrl');
    const email = $('#profileEmail');
    const username = $('#profileUsername');
    const role = $('#profileRole');

    const profileImage = $('#profileImage');
    const defaultProfileImage = $('#defaultProfileImage');

    const writerApplyStatus = $('#writerApplyStatus');

    const profileLoading = $('#profileLoading');
    const profileError = $('#profileError');
    const profileSuccess = $('#profileSuccess');
    const saveButton = $('#profileSaveButton');

    // 마이페이지가 아니면 실행하지 않음
    if (!nickname || !saveButton) {
        return;
    }
	// 현재 회원의 권한 및 작성자 신청 상태 저장
	let currentWriterInfo = null;

    // 2. 회원 권한 표시 문구
    const ROLE_LABELS = {
        USER: '일반 회원',
        WRITER: '작성자',
        ADMIN: '관리자'
    };

    // 3. 작성자 신청 상태 표시 문구
    const STATUS_LABELS = {
        NONE: '신청 전',
        PENDING: '승인 대기',
        APPROVED: '승인 완료',
        REJECTED: '반려'
    };

    // 4. 프로필 수정 입력란 활성화 및 비활성화
    function setEditable(enabled) {

        nickname.disabled = !enabled;
        bio.disabled = !enabled;
        profileImageUrl.disabled = !enabled;
        saveButton.disabled = !enabled;

    }

    // 5. 기존 메시지 초기화
    function clearMessages() {

        profileError.textContent = '';
        profileError.hidden = true;

        profileSuccess.textContent = '';
        profileSuccess.hidden = true;

    }

    // 6. 오류 메시지 표시
    function showError(message) {

        profileError.textContent = message;
        profileError.hidden = false;

    }

    // 7. 로그인 페이지 이동
    function redirectToLogin() {

        sessionStorage.removeItem('accessToken');
        sessionStorage.removeItem('loginMember');

        alert('로그인이 필요합니다. 다시 로그인해주세요.');

        location.href = '/login';

    }

    // 8. 기본 프로필 이미지 표시
    function showDefaultImage() {

        profileImage.hidden = true;
        profileImage.removeAttribute('src');

        defaultProfileImage.hidden = false;

    }

    // 9. 실제 프로필 이미지 표시
    function renderProfileImage(imageUrl) {

        showDefaultImage();

        // 이미지 URL이 없으면 기본 이미지 유지
        if (!imageUrl || !imageUrl.trim()) {
            return;
        }

        try {

            const url = new URL(imageUrl);

            // HTTP, HTTPS 주소만 허용
            if (url.protocol !== 'http:'
                    && url.protocol !== 'https:') {
                return;
            }

            profileImage.src = url.href;

        } catch (error) {

            showDefaultImage();

        }

    }

    // 이미지 로딩 성공
    profileImage.addEventListener('load', () => {

        if (!profileImage.hasAttribute('src')) {
            return;
        }

        profileImage.hidden = false;
        defaultProfileImage.hidden = true;

    });

    // 이미지 로딩 실패 시 기본 이미지 표시
    profileImage.addEventListener('error', () => {

        showDefaultImage();

    });

	// 10. 회원 정보를 마이페이지에 표시
	function renderMyInfo(member) {

	    nickname.value = member.nickname ?? '';

	    bio.value = member.bio ?? '';

	    profileImageUrl.value =
	        member.profileImageUrl ?? '';

	    email.value = member.email ?? '';

	    username.value = member.username ?? '';

	    role.value =
	        ROLE_LABELS[member.role]
	        ?? member.role
	        ?? '';

	    writerApplyStatus.textContent =
	        STATUS_LABELS[member.writerApplyStatus]
	        ?? member.writerApplyStatus
	        ?? '확인 불가';

	    renderProfileImage(member.profileImageUrl);

	    // [API-015] 작성자 신청에 필요한 회원 정보 저장
	    currentWriterInfo = {

	        role: member.role,

	        writerApplyStatus: member.writerApplyStatus
	    };

	    // [API-015] 회원 정보 조회 및 갱신 완료 이벤트 전달
	    document.dispatchEvent(
	        new CustomEvent('devlog:my-info-updated', {

	            detail: { ...currentWriterInfo }
	        })
	    );
	}

    // ==========================================
    // [API-011] 내 정보 조회 API 연결
    // ==========================================

    async function loadMyInfo() {

        // 11. 로그인 시 저장한 JWT 토큰 가져오기
        const accessToken =
            sessionStorage.getItem('accessToken');

        // 토큰이 없으면 로그인 페이지로 이동
        if (!accessToken) {

            redirectToLogin();
            return;

        }

        // 12. 조회 시작 전 화면 상태 초기화
        clearMessages();

        setEditable(false);

        profileLoading.hidden = false;

        try {

            // 13. 백엔드 내 정보 조회 API 호출
            const response = await fetch(
                '/api/members/me',
                {
                    method: 'GET',
                    headers: {
                        'Authorization':
                            'Bearer ' + accessToken
                    },
                    cache: 'no-store'
                }
            );

            // 14. 미인증 및 토큰 만료 처리
            if (response.status === 401) {

                redirectToLogin();
                return;

            }

            // 15. 서버 응답을 JSON으로 변환
            const result = await response.json();

            // 16. 조회 실패 처리
            if (!response.ok || !result.success) {

                showError(
                    result.message
                    || '회원 정보를 불러오지 못했습니다.'
                );

                return;

            }

            // 응답 데이터 확인
            if (!result.data
                    || result.data.memberId == null) {

                showError(
                    '회원 정보 응답이 올바르지 않습니다.'
                );

                return;

            }

            // 17. 실제 회원 정보 화면에 표시
            renderMyInfo(result.data);

            // 18. 조회 성공 후 수정 입력란 활성화
            setEditable(true);

        } catch (error) {

            showError(
                '서버와 통신하는 중 오류가 발생했습니다.'
            );

            console.error('내 정보 조회 오류:', error);

			} finally {

			    // 19. 조회 중 메시지 숨기기
			    profileLoading.hidden = true;

			    // [API-015] 회원 정보 조회 실패 전달
			    if (!currentWriterInfo) {

			        document.dispatchEvent(
			            new CustomEvent('devlog:my-info-failed')
			        );
			    }
			}

    }

	// 20. API-012, API-015에서 사용할 공통 기능 제공
	window.DevLogMyInfo = {

	    renderMyInfo: renderMyInfo,

	    setEditable: setEditable,

	    clearMessages: clearMessages,

	    showError: showError,

	    redirectToLogin: redirectToLogin,

	    // [API-015] 현재 작성자 신청 관련 정보 반환
	    getWriterInfo: function () {

	        return currentWriterInfo
	            ? { ...currentWriterInfo }
	            : null;
	    },

	    // [API-015] 작성자 신청 성공 후 상태 갱신
	    updateWriterApplyStatus: function (status) {

	        if (!currentWriterInfo) {

	            return;
	        }

	        currentWriterInfo.writerApplyStatus = status;

	        writerApplyStatus.textContent =
	            STATUS_LABELS[status]
	            ?? status
	            ?? '확인 불가';

	        document.dispatchEvent(
	            new CustomEvent('devlog:my-info-updated', {

	                detail: { ...currentWriterInfo }
	            })
	        );
	    }
	};

    // 21. 마이페이지 접속 시 내 정보 자동 조회
    loadMyInfo();

})();