/** 공통 API 호출: 성공하면 data 반환, 실패하면 서버 메시지로 에러 */
async function api(url, options = {}) {
  const token = sessionStorage.getItem('accessToken');
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (token) headers.Authorization = `Bearer ${token}`;

  const res = await fetch(url, { ...options, headers });

  // 본문이 비었거나 JSON이 아니어도(500 에러 페이지 등) 죽지 않게
  let body = null;
  try { body = await res.json(); } catch (e) { /* 본문 없음 */ }

  // 토큰이 없거나 만료 → 저장된 로그인 정보 지우고 로그인 화면으로
  if (res.status === 401) {
    sessionStorage.removeItem('accessToken');
    sessionStorage.removeItem('loginMember');
    location.href = '/login';
    throw new Error(body?.message || '로그인이 필요합니다.');
  }

  if (!res.ok || !body?.success) {
    throw new Error(body?.message || `요청에 실패했습니다. (${res.status})`);
  }
  return body.data;
}

/** 사용자 입력값을 innerHTML에 넣기 전에 태그 무력화 (XSS 방지) */
function escapeHtml(str) {
  return String(str ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}