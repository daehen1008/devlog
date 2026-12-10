/*
 * DevLog 화면 공통 스크립트 (뼈대 단계)
 * - data-go="화면키" 버튼 → 해당 주소로 이동
 * - data-post="글ID"     → 글 상세로 이동
 * - 헤더 메뉴 열기/닫기, 하단 토스트 메시지, 글쓰기 미리보기
 *
 * TODO: API 구현 후 좋아요·댓글·저장 버튼 등을 fetch('/api/...') 호출로 연결
 */
(function () {
  // 화면키 → 주소 (PageController와 맞춰야 함)
  const ROUTES = {
    'feed': '/',
    'blog': '/@writer1',            // TODO: 로그인 회원의 username으로 바꾸기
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

  function toast(msg) {
    const t = $('#toast');
    if (!t) return;
    t.textContent = msg;
    t.classList.add('show');
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => t.classList.remove('show'), 1800);
  }

  document.addEventListener('click', (e) => {
    const t = e.target.closest('[data-go],[data-post],[data-act]');
    const menu = $('#menu');
    if (menu && !(t && t.dataset.act === 'menu')) menu.classList.remove('open');
    if (!t) return;
    const d = t.dataset;

    if (d.post) { location.href = '/posts/' + d.post; return; }
    if (d.go) { location.href = ROUTES[d.go] || '/'; return; }

    switch (d.act) {
      case 'menu': menu && menu.classList.toggle('open'); break;
      case 'toast': toast(d.msg); break;
      case 'logout': toast('로그아웃 기능은 JWT 구현 후 연결돼요'); break;
      default: if (d.act && d.act !== 'search' && d.act !== 'hsearch') toast('API 연결 전이에요 (' + d.act + ')');
    }
  });

  // 헤더 검색창에서 Enter → 피드 검색
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && e.target.dataset.act === 'hsearch') {
      location.href = '/?keyword=' + encodeURIComponent(e.target.value);
    }
  });

  // [API-002] 로그인 API 연결
  document.addEventListener('submit', async (e) => {

      e.preventDefault();

	  // [API-001] 회원가입 폼인 경우 회원가입 함수 호출
	  if (e.target.dataset.form === 'signup') {
	      await handleSignup();
	      return;
	  }

	  // 로그인·회원가입 이외의 폼은 기존 동작 유지
	  if (e.target.dataset.form !== 'login') {
	      toast('API 연결 전이에요');
	      return;
	  }

      // 1. 로그인 입력값 및 화면 요소 가져오기
      const email = $('#loginEmail').value.trim();
      const password = $('#loginPassword').value;
      const loginError = $('#loginError');
      const loginButton = $('#loginButton');

      // 2. 기존 오류 메시지 초기화
      loginError.textContent = '';
      loginError.hidden = true;

      // 중복 로그인 요청 방지
      if (loginButton.disabled) return;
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

          // 5. 로그인 실패 시 서버 오류 메시지 표시
          if (!response.ok || !result.success) {
              loginError.textContent = result.message;
              loginError.hidden = false;
              return;
          }

          // 6. 로그인 성공 시 JWT 토큰과 회원 정보 저장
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

      } finally {

          // 로그인 버튼 다시 활성화
          loginButton.disabled = false;
      }
  });

  // [API-001] 회원가입 API 연결
  async function handleSignup() {

      // 1. 회원가입 입력값 가져오기
      const email = $('#signupEmail').value.trim();
      const password = $('#signupPassword').value;
      const passwordConfirm = $('#signupPasswordConfirm').value;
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

              // 유효성 검사 오류인 경우 상세 메시지 표시
              if (result.code === 'INVALID_INPUT'
                      && Array.isArray(result.data)
                      && result.data.length > 0) {

                  signupError.textContent =
                      result.data.map(item => item.reason).join(' / ');

              } else {

                  // 이메일·아이디 중복 등 서버 오류 표시
                  signupError.textContent =
                      result.message || '회원가입에 실패했습니다.';
              }

              signupError.hidden = false;
              return;
          }

          // 8. 회원가입 성공 메시지 표시
          signupSuccess.textContent =
              '회원가입이 완료되었습니다. 로그인해주세요.';

          signupSuccess.hidden = false;

          // 회원가입 입력 폼 초기화
          $('[data-form="signup"]').reset();

          // 9. 가입한 이메일을 로그인 폼에 자동 입력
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

      } finally {

          // 회원가입 버튼 다시 활성화
          signupButton.disabled = false;
      }
  }
  
  // 글쓰기 화면: 제목·본문 입력 시 오른쪽 미리보기 갱신
  const title = $('#wtitle'), body = $('#wbody');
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
