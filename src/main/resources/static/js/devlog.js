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
	    'admin-contents': '/admin/contents',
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

		if(t && (t.dataset.go === 'feed' || t.hasAttribute('data-reset-feed-page'))){
			sessionStorage.removeItem('devlog.feed.page');
		}
				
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
			    // 실제 로그아웃 처리는 logout.js에서 담당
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
/*        if (e.key === 'Enter' && e.target.dataset.act === 'hsearch') {
			location.href = '/?keyword=' + encodeURIComponent(e.target.value);
        }*/
		if(e.isComposing) return;
		if(e.key === 'Enter' && e.target?.dataset?.act === 'hsearch'){
			e.preventDefault();
			const kw = e.target.value.trim();
			sessionStorage.removeItem('devlog.feed.page');
			const target = kw ? `/?keyword=${encodeURIComponent(kw)}` : '/';
			location.href = target;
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
	
		// header에 로그인 회원 정보(닉네임) 표시
	function decodeJwtPayload(token) {
		if (!token || token.split('.').length !== 3) return null;
		try {
			const base64Url = token.split('.')[1];
			const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
			const jsonPayload = decodeURIComponent(
					atob(base64)
					.split('')
					.map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
					.join('')
			);
			return JSON.parse(jsonPayload);
		} catch (_) {
			return null;
		}
	}

	function getCurrentSessionInfo() {
		const token =
			sessionStorage.getItem('accessToken') ||
			localStorage.getItem('accessToken') ||
			localStorage.getItem('token') ||
			'';
		const payload = decodeJwtPayload(token) || {};
		const rawUser =
			sessionStorage.getItem('loginMember') ||
			localStorage.getItem('loginMember') ||
			sessionStorage.getItem('loginUser') ||
			localStorage.getItem('loginUser') ||
			sessionStorage.getItem('user') ||
			localStorage.getItem('user');

		let parsedUser = {};
		if (rawUser) {
			try {
				const temp = JSON.parse(rawUser);
				if (temp && typeof temp === 'object') {
					parsedUser = temp;
				} else if (typeof temp === 'string') {
					parsedUser = { username: temp };
				}
			} catch (_) {
				parsedUser = { username: rawUser };
			}
		}

		const nickname = String(
			parsedUser.nickname ??
			parsedUser.nickName ??
			sessionStorage.getItem('nickname') ??
			localStorage.getItem('nickname') ??
			payload.nickname ??
			payload.nickName ??
			''
		).trim();

		const username = String(
			parsedUser.username ??
			parsedUser.loginId ??
			sessionStorage.getItem('username') ??
			localStorage.getItem('username') ??
			payload.username ??
			payload.sub ??
			''
		).trim();

		const role = String(
			parsedUser.role ??
			parsedUser.memberRole ??
			parsedUser.authority ??
			sessionStorage.getItem('userRole') ??
			localStorage.getItem('userRole') ??
			payload.role ??
			payload.auth ??
			payload.authority ??
			''
		).toUpperCase();

		const isLoggedIn = Boolean(token);
		return { isLoggedIn, nickname, username, role };
	}

	function syncHeaderUI() {

	    const info = getCurrentSessionInfo();

	    // 1. 회원 권한 확인
	    const isLoggedIn = info.isLoggedIn;

	    const role = info.role.replace(/^ROLE_/, '');

	    const isWriter =
	        isLoggedIn && role === 'WRITER';

	    const isAdmin =
	        isLoggedIn && role === 'ADMIN';

	    // 작성자와 관리자 모두 작성자 기능 사용 가능
	    const canWrite = isWriter || isAdmin;

	    // 2. 헤더 닉네임 표시
	    const nickEl = $('#headerNickname');

	    if (nickEl) {

	        if (isLoggedIn && info.nickname) {

	            nickEl.textContent = `${info.nickname}님`;
	            nickEl.style.display = '';
	            nickEl.style.flexShrink = '0';

	        } else {

	            nickEl.textContent = '';
	            nickEl.style.display = 'none';
	        }
	    }

	    // 3. 로그인 버튼
	    const loginBtn = $('#btnLogin');

	    if (loginBtn) {

	        loginBtn.style.whiteSpace = 'nowrap';
	        loginBtn.style.flexShrink = '0';

	        loginBtn.style.display =
	            isLoggedIn ? 'none' : '';
	    }

	    // 4. 새 글 작성 버튼
	    const writeBtn = $('#btnWritePost');

	    if (writeBtn) {

	        writeBtn.style.whiteSpace = 'nowrap';
	        writeBtn.style.flexShrink = '0';

	        writeBtn.style.display =
	            canWrite ? '' : 'none';
	    }

	    // 5. 사용자 메뉴 표시 제어
	    const setVisible = (selector, visible) => {

	        const element = $(selector);

	        if (element) {
	            element.style.display =
	                visible ? '' : 'none';
	        }
	    };

	    // 로그인 회원 공통 메뉴
	    setVisible('#btnUserMenu', isLoggedIn);
	    setVisible('#menuMyPage', isLoggedIn);
	    setVisible('#menuLogout', isLoggedIn);

	    // 작성자 및 관리자 공통 메뉴
	    setVisible('#menuMyBlog', canWrite);
	    setVisible('#menuMyPosts', canWrite);

	    // 관리자 전용 메뉴
	    setVisible('#menuAdmin', isAdmin);

	    // 6. 비로그인 상태에서는 메뉴 닫기
	    const menu = $('#menu');

	    if (menu && !isLoggedIn) {
	        menu.classList.remove('open');
	    }

	    // 7. 내 블로그 경로 동적 반영
	    if (isLoggedIn && info.username) {

	        ROUTES.blog =
	            '/@' + encodeURIComponent(info.username);
	    }
	}

		syncHeaderUI();
})();
