/*
 * DevLog 화면 공통 스크립트
 * - data-go="화면키" 버튼 → 해당 주소로 이동
 * - data-post="글ID" → 글 상세로 이동
 * - 헤더 메뉴 열기/닫기, 하단 토스트 메시지, 글쓰기 미리보기
 *
 * 로그인·회원가입 관련 기능은 auth.js에서 처리
 *
 * TODO: API 구현 후 좋아요·댓글·저장 버튼 등을
 * fetch('/api/...') 호출로 연결
 */

(function () {

    // 화면키 → 주소 (PageController와 맞춰야 함)
    const ROUTES = {
        'feed': '/',
        'blog': '/@writer1', // TODO: 로그인 회원의 username으로 바꾸기
        'write': '/write',
        'myposts': '/my/posts',
        'auth': '/login',
        'mypage': '/mypage',
        'stats': '/my/stats',
        'admin-members': '/admin/members',
        'admin-writers': '/admin/writer-applications',
        'admin-reports': '/admin/reports',
        'admin-categories': '/admin/categories'
    };

    const $ = (s) => document.querySelector(s);

    // 공통 토스트 메시지
    function toast(msg) {
        const t = $('#toast');

        if (!t) return;

        t.textContent = msg;
        t.classList.add('show');

        clearTimeout(toast.timer);

        toast.timer = setTimeout(
            () => t.classList.remove('show'), 1800
        );
    }

    // 공통 클릭 이벤트
    document.addEventListener('click', (e) => {

        const t = e.target.closest(
            '[data-go],[data-post],[data-act]'
        );

        const menu = $('#menu');

        if (menu && !(t && t.dataset.act === 'menu')) {
            menu.classList.remove('open');
        }

        if (!t) return;

        const d = t.dataset;

        if (d.post) {
            location.href = '/posts/' + d.post;
            return;
        }

        if (d.go) {
            location.href = ROUTES[d.go] || '/';
            return;
        }

        switch (d.act) {

            case 'menu':
                menu && menu.classList.toggle('open');
                break;

            case 'toast':
                toast(d.msg);
                break;

            case 'logout':
                toast('로그아웃 기능은 JWT 구현 후 연결돼요');
                break;

            default:
                if (d.act && d.act !== 'search'
                        && d.act !== 'hsearch') {
                    toast('API 연결 전이에요 (' + d.act + ')');
                }
        }
    });

    // 헤더 검색창에서 Enter → 피드 검색
    document.addEventListener('keydown', (e) => {

        if (e.key === 'Enter'
                && e.target.dataset.act === 'hsearch') {

            location.href =
                '/?keyword=' + encodeURIComponent(e.target.value);
        }
    });

    // 공통 폼 처리
    document.addEventListener('submit', (e) => {

        const formType = e.target.dataset.form;

        // 로그인·회원가입은 auth.js에서 처리
        if (formType === 'login' || formType === 'signup') {
            return;
        }

        // 나머지 폼은 기존 동작 유지
        e.preventDefault();

        toast('API 연결 전이에요');
    });

    // 글쓰기 화면: 제목·본문 입력 시 오른쪽 미리보기 갱신
    const title = $('#wtitle');
    const body = $('#wbody');

    if (title && body) {

        const update = () => {
            $('#pvt').textContent = title.value || '제목';
            $('#pvb').textContent = body.value;
        };

        title.addEventListener('input', update);
        body.addEventListener('input', update);

        update();
    }

})();