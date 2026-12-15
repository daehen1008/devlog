/*
 * DevLog 작성자 신청 전용 스크립트
 *
 * [API-015] 작성자 신청
 *
 * - 회원 권한 및 신청 상태 확인
 * - 신청 사유 유효성 검사
 * - 신청 사유 글자 수 표시
 * - JWT 기반 작성자 신청 API 호출
 * - 중복 요청 방지
 * - 신청 성공 및 오류 메시지 표시
 * - 신청 성공 후 화면 상태 갱신
 */

(function () {

    const $ = (s) => document.querySelector(s);

    // 1. 작성자 신청 화면 요소 가져오기
    const status = $('#writerApplyStatus');
    const guide = $('#writerApplyGuide');
    const reason = $('#writerApplyReason');
    const count = $('#writerApplyCount');
    const errorMessage = $('#writerApplyError');
    const successMessage = $('#writerApplySuccess');
    const applyButton = $('#writerApplyButton');

    // 작성자 신청 화면이 아니면 실행하지 않음
    if (!status || !guide || !reason || !count
            || !errorMessage || !successMessage
            || !applyButton) {

        return;
    }

    // 2. 현재 회원 정보 및 요청 상태
    let currentMember = null;
    let isSubmitting = false;

    // 3. 신청 가능 여부 확인
    function canApply() {

        return currentMember !== null
            && currentMember.role === 'USER'
            && (
                currentMember.writerApplyStatus === 'NONE'
                || currentMember.writerApplyStatus === 'REJECTED'
            );
    }

    // 4. 기존 메시지 초기화
    function clearMessages() {

        errorMessage.textContent = '';
        errorMessage.hidden = true;

        successMessage.textContent = '';
        successMessage.hidden = true;
    }

    // 5. 오류 메시지 표시
    function showError(message) {

        errorMessage.textContent = message;
        errorMessage.hidden = false;
    }

    // 6. 성공 메시지 표시
    function showSuccess(message) {

        successMessage.textContent = message;
        successMessage.hidden = false;
    }

    // 7. 신청 사유 글자 수 갱신
    function updateCount() {

        count.textContent =
            reason.value.length + ' / 500자';
    }

    // 8. 로그인 페이지 이동
    function redirectToLogin() {

        sessionStorage.removeItem('accessToken');
        sessionStorage.removeItem('loginMember');

        alert('로그인이 필요합니다. 다시 로그인해주세요.');

        location.replace('/login');
    }

    // 9. 회원 권한 및 신청 상태별 화면 처리
    function renderWriterState() {

        // 기본적으로 신청 입력창과 버튼 비활성화
        reason.disabled = true;
        applyButton.disabled = true;

        // 회원 정보를 아직 불러오지 못한 경우
        if (!currentMember) {

            status.textContent = '조회 중';

            guide.textContent =
                '회원 정보를 불러오는 중입니다.';

            applyButton.textContent = '작성자 신청';

            return;
        }

        // 관리자 계정
        if (currentMember.role === 'ADMIN') {

            status.textContent = '관리자';

            guide.textContent =
                '관리자 계정은 작성자 신청을 할 수 없습니다.';

            applyButton.textContent = '신청 불가';

            return;
        }

        // 이미 작성자 권한을 보유한 회원
        if (currentMember.role === 'WRITER') {

            status.textContent = '작성자';

            guide.textContent =
                '이미 작성자 권한을 보유하고 있습니다.';

            applyButton.textContent = '작성자 권한 보유';

            return;
        }

        // 알 수 없는 회원 권한
        if (currentMember.role !== 'USER') {

            status.textContent = '확인 불가';

            guide.textContent =
                '작성자 신청 권한을 확인할 수 없습니다.';

            applyButton.textContent = '신청 불가';

            return;
        }

        // 일반 회원의 신청 상태 확인
        switch (currentMember.writerApplyStatus) {

            case 'NONE':

                status.textContent = '신청 전';

                guide.textContent =
                    '작성자가 되고 싶은 이유를 입력해주세요.';

                applyButton.textContent = '작성자 신청';

                break;

            case 'PENDING':

                status.textContent = '승인 대기';

                guide.textContent =
                    '관리자의 승인을 기다리고 있습니다.';

                applyButton.textContent = '승인 대기 중';

                break;

            case 'APPROVED':

                status.textContent = '승인 완료';

                guide.textContent =
                    '작성자 신청이 승인되었습니다.';

                applyButton.textContent = '승인 완료';

                break;

            case 'REJECTED':

                status.textContent = '반려';

                guide.textContent =
                    '작성자 신청이 반려되었습니다. 다시 신청할 수 있습니다.';

                applyButton.textContent = '작성자 재신청';

                break;

            default:

                status.textContent = '확인 불가';

                guide.textContent =
                    '작성자 신청 상태를 확인할 수 없습니다.';

                applyButton.textContent = '신청 불가';
        }

        // 신청 가능한 회원만 입력창 및 버튼 활성화
        if (canApply() && !isSubmitting) {

            reason.disabled = false;
            applyButton.disabled = false;
        }

        // API 요청 진행 중에는 중복 요청 방지
        if (isSubmitting) {

            reason.disabled = true;
            applyButton.disabled = true;

            applyButton.textContent = '신청 중...';
        }
    }

    // 10. 회원 정보 조회 결과 반영
    function updateMemberInfo(member) {

        currentMember = member
            ? { ...member }
            : null;

        renderWriterState();
    }

    // 11. 회원 정보 조회 실패 처리
    function handleMemberInfoFailure() {

        currentMember = null;

        reason.disabled = true;
        applyButton.disabled = true;

        status.textContent = '조회 실패';

        guide.textContent =
            '회원 정보를 불러오지 못했습니다. 새로고침해주세요.';

        applyButton.textContent = '신청 불가';
    }

    // ==========================================
    // [API-015] 작성자 신청 API 연결
    // ==========================================

    async function applyWriter() {

        // 12. 중복 요청 및 신청 권한 확인
        if (isSubmitting || !canApply()) {

            return;
        }

        clearMessages();

        // 13. JWT 토큰 가져오기
        const accessToken =
            sessionStorage.getItem('accessToken');

        if (!accessToken) {

            redirectToLogin();

            return;
        }

        // 14. 신청 사유 유효성 검사
        const rawReason = reason.value;
        const applyReason = rawReason.trim();

        if (!applyReason) {

            showError('신청 사유를 입력해주세요.');

            reason.focus();

            return;
        }

        if (rawReason.length > 500) {

            showError('신청 사유는 500자 이하로 입력해주세요.');

            return;
        }

        // 15. 요청 시작 및 버튼 비활성화
        isSubmitting = true;

        renderWriterState();

        try {

            // 16. 백엔드 작성자 신청 API 호출
            const response = await fetch(

                '/api/members/me/writer-application',

                {
                    method: 'POST',

                    headers: {

                        'Content-Type': 'application/json',

                        'Authorization':
                            'Bearer ' + accessToken
                    },

                    body: JSON.stringify({

                        reason: applyReason
                    })
                }
            );

            // 17. 미인증 및 토큰 만료 처리
            if (response.status === 401) {

                redirectToLogin();

                return;
            }

            // 18. 서버 응답을 JSON으로 변환
            const result = await response.json();

            // 19. 작성자 신청 실패 처리
            if (!response.ok || !result.success) {

                switch (result.code) {

                    case 'INVALID_INPUT':

                        showError(
                            '신청 사유를 500자 이하로 입력해주세요.'
                        );

                        break;

                    case 'ALREADY_APPLIED':

                        showError(
                            '이미 신청했거나 승인된 상태입니다. 페이지를 새로고침해주세요.'
                        );

                        currentMember = null;

                        break;

                    case 'FORBIDDEN':

                        showError(
                            '작성자 신청 권한이 없습니다. 페이지를 새로고침해주세요.'
                        );

                        currentMember = null;

                        break;

                    default:

                        showError(
                            result.message
                            || '작성자 신청에 실패했습니다.'
                        );
                }

                return;
            }

            // 20. 응답 데이터 확인
            if (!result.data
                    || result.data.status !== 'PENDING') {

                currentMember = null;

                showError(
                    '신청 결과를 확인할 수 없습니다. 페이지를 새로고침해주세요.'
                );

                return;
            }

            // 21. 작성자 신청 상태 갱신
            currentMember.writerApplyStatus =
                result.data.status;

            window.DevLogMyInfo?.updateWriterApplyStatus(
                result.data.status
            );

            // 22. 신청 사유 입력창 초기화
            reason.value = '';

            updateCount();

            // 23. 신청 성공 메시지 표시
            showSuccess(
                '작성자 신청이 정상적으로 접수되었습니다.'
            );

        } catch (error) {

            showError(
                '서버와 통신하는 중 오류가 발생했습니다.'
            );

            console.error('작성자 신청 오류:', error);

        } finally {

            // 24. 요청 종료 및 화면 상태 갱신
            isSubmitting = false;

            if (currentMember) {

                renderWriterState();

            } else {

                status.textContent = '확인 필요';

                guide.textContent =
                    '최신 회원 정보를 확인하려면 새로고침해주세요.';

                reason.disabled = true;
                applyButton.disabled = true;

                applyButton.textContent = '신청 불가';
            }
        }
    }

    // ==========================================
    // 화면 이벤트 연결
    // ==========================================

    // 25. 신청 사유 입력 이벤트
    reason.addEventListener('input', () => {

        updateCount();

        clearMessages();
    });

    // 26. 작성자 신청 버튼 클릭 이벤트
    applyButton.addEventListener('click', applyWriter);

    // 27. 내 정보 조회 및 갱신 이벤트
    document.addEventListener(

        'devlog:my-info-updated',

        (event) => {

            updateMemberInfo(event.detail);
        }
    );

    // 28. 내 정보 조회 실패 이벤트
    document.addEventListener(

        'devlog:my-info-failed',

        handleMemberInfoFailure
    );

    // 29. 이미 조회된 회원 정보가 있는 경우 반영
    const initialMember =
        window.DevLogMyInfo?.getWriterInfo();

    if (initialMember) {

        updateMemberInfo(initialMember);

    } else if (!window.DevLogMyInfo
            || $('#profileLoading')?.hidden) {

        handleMemberInfoFailure();

    } else {

        renderWriterState();
    }

    // 30. 초기 글자 수 표시
    updateCount();

})();