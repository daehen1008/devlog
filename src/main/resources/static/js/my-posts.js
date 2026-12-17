/*
 * [API-016] 내 글 관리
 * [API-105] 게시글 상태 변경
 * [API-106] 게시글 삭제
 *
 * - 로그인한 작성자 및 관리자의 게시글 조회
 * - 상태별 필터링
 * - 관리자 숨김 게시글 표시
 * - 페이징 처리
 * - 게시글 수정 화면 이동
 * - 비공개 및 공개 전환
 * - 게시글 소프트 삭제
 * - 인증 및 권한 오류 처리
 */

(function () {

    const $ = (s) => document.querySelector(s);

    const filters = $('#myPostFilters');
    const loading = $('#myPostLoading');
    const errorMessage = $('#myPostError');
    const total = $('#myPostTotal');
    const table = $('#myPostTable');
    const list = $('#myPostList');
    const empty = $('#myPostEmpty');
    const pager = $('#myPostPager');

    // 내 글 관리 화면에서만 실행
    if (!filters || !loading || !errorMessage ||
        !total || !table || !list || !empty || !pager) {
        return;
    }

    const API_URL = '/api/members/me/posts';

    const PAGE_SIZE = 10;

    const STATUS_LABELS = {
        PUBLISHED: '발행',
        DRAFT: '임시저장',
        PRIVATE: '비공개'
    };

    let currentStatus = '';
    let currentPage = 1;
    let isLoading = false;

    const filterButtons = filters.querySelectorAll('[data-mf]');

    // 1. 로그인 화면 이동
    function redirectToLogin() {

        sessionStorage.removeItem('accessToken');
        sessionStorage.removeItem('loginMember');

        alert('로그인이 필요합니다. 다시 로그인해주세요.');

        location.replace('/login');
    }

    // 2. 필터 버튼 활성화 및 비활성화
    function setFiltersDisabled(disabled) {

        filterButtons.forEach(button => {
            button.disabled = disabled;
        });
    }

    // 3. 현재 선택된 필터 표시
    function updateFilters() {

        filterButtons.forEach(button => {

            const selected =
                button.dataset.mf === currentStatus;

            button.classList.toggle('on', selected);

            button.setAttribute(
                'aria-pressed',
                String(selected)
            );
        });
    }

    // 4. 화면 초기화
    function clearScreen() {

        errorMessage.textContent = '';
        errorMessage.hidden = true;

        total.hidden = true;
        table.hidden = true;
        empty.hidden = true;
        pager.hidden = true;

        list.replaceChildren();
        pager.replaceChildren();
    }

    // 5. 오류 메시지 표시
    function showError(message) {

        errorMessage.textContent = message;
        errorMessage.hidden = false;
    }

    // 6. 날짜 표시 형식 변환
    function formatDate(value) {

        if (!value) {
            return '-';
        }

        return value.substring(0, 10)
            .replace(/-/g, '.');
    }

    // 7. 숫자 표시 형식 변환
    function formatCount(value) {

        return Number(value ?? 0)
            .toLocaleString('ko-KR');
    }

    // 8. 일반 테이블 셀 생성
    function createCell(value) {

        const td = document.createElement('td');

        td.textContent = value ?? '-';

        return td;
    }

    // 9. 상태 배지 생성
    function createBadge(text, dark = false) {

        const badge = document.createElement('span');

        badge.className = dark ? 'badge dark' : 'badge';

        badge.textContent = text;

        return badge;
    }

    // 10. 관리 버튼 생성
    function createActionButton(text, disabled = false) {

        const button = document.createElement('button');

        button.type = 'button';
        button.className = 'link';
        button.textContent = text;
        button.disabled = disabled;

        return button;
    }

    // 11. 작업 결과 토스트 메시지 표시
    function notifyUser(message) {

        let box = document.getElementById('myPostNotice');

        if (!box) {

            box = document.createElement('div');

            box.id = 'myPostNotice';

            box.setAttribute('role', 'status');

            box.style.cssText = `
                position: fixed;
                bottom: 32px;
                left: 50%;
                transform: translateX(-50%);
                background: #263342;
                color: white;
                border-radius: 8px;
                padding: 12px 20px;
                z-index: 9999;
                max-width: 90vw;
            `;

            document.body.appendChild(box);
        }

        clearTimeout(notifyUser.timer);

        box.textContent = message;
        box.hidden = false;

        notifyUser.timer = setTimeout(() => {
            box.hidden = true;
        }, 3500);
    }

    /**
     * 12. 게시글 상태 변경 및 삭제
     *
     * [API-105] PATCH /api/posts/{postId}/status
     * [API-106] DELETE /api/posts/{postId}
     *
     * - PUBLISHED → PRIVATE
     * - PRIVATE → PUBLISHED
     * - 게시글 삭제 → DELETED
     * - 관리자 숨김 상태는 별도로 유지
     */
    async function managePost(post, next) {

        // 중복 요청 방지
        if (isLoading) {
            return;
        }

        const deleting = next === 'DELETED';

        const label = deleting
            ? '삭제'
            : next === 'PRIVATE'
                ? '비공개 전환'
                : '공개 전환';

        // 작업별 안내 문구
        const warning = deleting
            ? '\n삭제 후 복구할 수 없습니다.'
            : post.hidden && next === 'PUBLISHED'
                ? '\n관리자 숨김은 유지됩니다.'
                : '';

        // 사용자 확인
        const confirmed = confirm(
            '「' + post.title + '」 글을 ' +
            label + '하시겠습니까?' + warning
        );

        if (!confirmed) {
            return;
        }

        const token = sessionStorage.getItem('accessToken');

        if (!token) {
            redirectToLogin();
            return;
        }

        isLoading = true;

        setFiltersDisabled(true);

        // 작업 처리 중 버튼 비활성화
        const buttons = [
            ...list.querySelectorAll('button:enabled'),
            ...pager.querySelectorAll('button:enabled')
        ];

        buttons.forEach(button => {
            button.disabled = true;
        });

        const url =
            '/api/posts/' + encodeURIComponent(post.id);

        const options = {
            method: deleting ? 'DELETE' : 'PATCH',

            headers: {
                'Authorization': 'Bearer ' + token
            }
        };

        // 상태 변경 요청에만 JSON 데이터 추가
        if (!deleting) {

            options.headers['Content-Type'] =
                'application/json';

            options.body = JSON.stringify({
                status: next
            });
        }

        let refresh = false;

        let page = currentPage;

        try {

            const response = await fetch(
                url + (deleting ? '' : '/status'),
                options
            );

            // 인증 만료
            if (response.status === 401) {
                redirectToLogin();
                return;
            }

            const result = await response.json()
                .catch(() => null);

            // API 요청 실패
            if (!response.ok || !result?.success) {

                // 게시글이 없거나 상태가 변경된 경우 목록 갱신
                refresh = [404, 409].includes(response.status);

                notifyUser(
                    result?.message ||
                    label + '에 실패했습니다.'
                );

            } else {

                refresh = true;

                // 현재 페이지의 마지막 게시글이 사라지는 경우
                // 이전 페이지로 이동
                if ((deleting || currentStatus) &&
                    list.rows.length === 1) {

                    page = Math.max(1, currentPage - 1);
                }

                // 작업 성공 메시지
                notifyUser(
                    label + ' 완료' +
                    (next === 'PUBLISHED' && post.hidden
                        ? ' · 관리자 숨김 유지'
                        : '')
                );
            }

        } catch (error) {

            console.error('게시글 관리 요청 실패:', error);

            notifyUser(
                '처리 결과를 확인할 수 없습니다. 목록을 다시 확인해 주세요.'
            );

            refresh = true;

        } finally {

            // 버튼 활성화
            buttons.forEach(button => {
                button.disabled = false;
            });

            setFiltersDisabled(false);

            isLoading = false;
        }

        // 기존 필터를 유지하면서 목록 재조회
        if (refresh) {

            await loadMyPosts(page);
        }
    }

    // 13. 게시글 한 행 생성
    function createPostRow(post) {

        const tr = document.createElement('tr');

        // 제목
        const titleCell = document.createElement('td');

        const titleButton = document.createElement('button');

        titleButton.type = 'button';
        titleButton.className = 'link';

        titleButton.style.color = 'var(--ink)';
        titleButton.style.fontSize = '14px';
        titleButton.style.textAlign = 'left';

        titleButton.textContent = post.title;

        // 공개되고 숨김 처리되지 않은 글만 상세 화면 연결
        if (post.status === 'PUBLISHED' && !post.hidden) {

            titleButton.dataset.post = String(post.id);

        } else {

            titleButton.disabled = true;
        }

        titleCell.appendChild(titleButton);

        // 게시글 상태
        const statusCell = document.createElement('td');

        const statusLabel =
            STATUS_LABELS[post.status] ?? post.status;

        statusCell.appendChild(
            createBadge(
                statusLabel,
                post.status === 'PUBLISHED'
            )
        );

        // 관리자 숨김 여부
        if (post.hidden) {

            const hiddenBadge = createBadge('관리자 숨김');

            hiddenBadge.style.color = '#dc2626';
            hiddenBadge.style.marginLeft = '4px';

            statusCell.appendChild(hiddenBadge);
        }

        // 관리 버튼 영역
        const actionCell = document.createElement('td');

        // 테이블 구조 유지를 위한 내부 버튼 영역
        const actionGroup = document.createElement('div');

        actionGroup.className = 'row';

        actionGroup.style.flexWrap = 'nowrap';

        actionCell.appendChild(actionGroup);

        // 13-1. 수정 버튼
        const editButton = createActionButton('수정');

        editButton.addEventListener('click', () => {

            location.href =
                '/write/' + encodeURIComponent(post.id);
        });

        actionGroup.appendChild(editButton);

        // 13-2. 비공개 및 공개 전환 버튼
        // 임시저장 게시글에는 표시하지 않음
        if (post.status === 'PUBLISHED' ||
            post.status === 'PRIVATE') {

            const published =
                post.status === 'PUBLISHED';

            const statusButton = createActionButton(
                published ? '비공개' : '공개'
            );

            statusButton.addEventListener('click', () => {

                managePost(
                    post,
                    published ? 'PRIVATE' : 'PUBLISHED'
                );
            });

            actionGroup.appendChild(statusButton);
        }

        // 13-3. 삭제 버튼
        const deleteButton = createActionButton('삭제');

        deleteButton.classList.add('red');

        deleteButton.addEventListener('click', () => {

            managePost(post, 'DELETED');
        });

        actionGroup.appendChild(deleteButton);

        // 테이블 행 구성
        tr.append(
            titleCell,
            statusCell,
            createCell(post.categorySlug ?? '-'),
            createCell(formatCount(post.viewCnt)),
            createCell(formatCount(post.likeCnt)),
            createCell(formatCount(post.commentCnt)),
            createCell(formatDate(post.createdAt)),
            actionCell
        );

        return tr;
    }

    // 14. 게시글 목록 출력
    function renderPosts(posts) {

        list.replaceChildren();

        if (posts.length === 0) {

            table.hidden = true;
            empty.hidden = false;

            return;
        }

        const fragment = document.createDocumentFragment();

        posts.forEach(post => {

            fragment.appendChild(createPostRow(post));
        });

        list.appendChild(fragment);

        table.hidden = false;
        empty.hidden = true;
    }

    // 15. 페이지 버튼 생성
    function createPageButton(
        text,
        page,
        disabled = false,
        selected = false
    ) {

        const button = document.createElement('button');

        button.type = 'button';
        button.className = selected ? 'chip on' : 'chip';

        button.textContent = text;
        button.disabled = disabled;

        if (selected) {

            button.setAttribute('aria-current', 'page');
        }

        button.addEventListener('click', () => {

            if (isLoading || page === currentPage) {
                return;
            }

            loadMyPosts(page);
        });

        return button;
    }

    // 16. 페이징 출력
    function renderPager(data) {

        pager.replaceChildren();

        if (data.totalPages <= 1) {

            pager.hidden = true;

            return;
        }

        // 이전 페이지
        pager.appendChild(
            createPageButton(
                '<',
                data.page - 1,
                data.page <= 1
            )
        );

        // 현재 페이지 주변 최대 5개 번호 표시
        const start = Math.max(
            1,
            Math.min(data.page - 2, data.totalPages - 4)
        );

        const end = Math.min(
            data.totalPages,
            start + 4
        );

        for (let page = start; page <= end; page++) {

            pager.appendChild(
                createPageButton(
                    String(page),
                    page,
                    page === data.page,
                    page === data.page
                )
            );
        }

        // 다음 페이지
        pager.appendChild(
            createPageButton(
                '>',
                data.page + 1,
                !data.hasNext
            )
        );

        pager.hidden = false;
    }

    // 17. [API-016] 내 글 관리 목록 조회
    async function loadMyPosts(page = 1) {

        if (isLoading) {
            return;
        }

        const token = sessionStorage.getItem('accessToken');

        if (!token) {

            redirectToLogin();

            return;
        }

        isLoading = true;

        let canRetry = true;

        clearScreen();

        loading.hidden = false;

        setFiltersDisabled(true);

        updateFilters();

        try {

            const params = new URLSearchParams();

            params.set('page', String(page));
            params.set('size', String(PAGE_SIZE));

            // 전체 조회인 경우 status 파라미터 생략
            if (currentStatus) {

                params.set('status', currentStatus);
            }

            const response = await fetch(
                API_URL + '?' + params.toString(),
                {
                    method: 'GET',

                    headers: {
                        'Authorization': 'Bearer ' + token
                    },

                    cache: 'no-store'
                }
            );

            // 인증 실패
            if (response.status === 401) {

                canRetry = false;

                redirectToLogin();

                return;
            }

            // 작성자 및 관리자 권한 없음
            if (response.status === 403) {

                canRetry = false;

                showError(
                    '내 글 관리는 작성자 및 관리자만 이용할 수 있습니다.'
                );

                return;
            }

            const result = await response.json();

            // API 오류
            if (!response.ok || !result.success) {

                showError(
                    result.message ||
                    '게시글 목록을 불러오지 못했습니다.'
                );

                return;
            }

            const data = result.data;

            // 응답 데이터 확인
            if (!data || !Array.isArray(data.content)) {

                showError(
                    '게시글 응답 형식이 올바르지 않습니다.'
                );

                return;
            }

            currentPage = data.page;

            // 현재 필터에 해당하는 전체 게시글 개수
            total.textContent =
                '총 ' + formatCount(data.totalElements) + '개의 글';

            total.hidden = false;

            renderPosts(data.content);

            renderPager(data);

        } catch (error) {

            console.error('내 글 목록 조회 실패:', error);

            showError(
                '서버와 통신하는 중 오류가 발생했습니다.'
            );

        } finally {

            isLoading = false;

            loading.hidden = true;

            setFiltersDisabled(!canRetry);
        }
    }

    // 18. 상태별 필터 클릭 이벤트
    filterButtons.forEach(button => {

        button.addEventListener('click', () => {

            if (isLoading) {
                return;
            }

            currentStatus = button.dataset.mf;

            // 필터 변경 시 첫 번째 페이지부터 조회
            loadMyPosts(1);
        });
    });

    // 19. 최초 화면 진입 시 전체 게시글 조회
    loadMyPosts(1);

})();