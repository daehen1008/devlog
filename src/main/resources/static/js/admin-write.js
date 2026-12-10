/* =========================================================
 * A-02 작성자 신청 관리 (admin-write.js)
 * - 탭(대기/승인/반려) 전환, 목록 조회, 승인/반려, 페이징
 * ========================================================= */

const API_BASE  = '/api/admin/writer-applications';
const PAGE_SIZE = 10;

const STATUS_LABEL = { PENDING: '대기', APPROVED: '승인', REJECTED: '반려' };

// 승인/반려 버튼 클래스 (프로토타입과 동일)
const BTN_CLASS = {
  approve: 'btn s',      // 승인
  reject:  'btn sec s',  // 반려
};

const EMPTY_TEXT = {
  PENDING:  '대기 중인 신청이 없습니다.',
  APPROVED: '승인된 신청이 없습니다.',
  REJECTED: '반려된 신청이 없습니다.'
};

// 현재 화면 상태 (기본값은 HTML에서 on이 붙은 탭을 읽어서 정함)
let currentStatus = 'PENDING';
let currentPage   = 1;

/** 공통 API 호출: 성공하면 data 반환, 실패하면 서버 메시지로 에러 */
async function api(url, options = {}) {
  const res = await fetch(url, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
  });
  const body = await res.json();
  if (!body.success) throw new Error(body.message);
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

/** "2026-12-03T12:02:00" → "2026.12.03" */
function formatDate(dt) {
  return dt ? String(dt).slice(0, 10).replaceAll('-', '.') : '-';
}

/** [API-404] 선택된 탭 상태의 신청 목록 불러오기 */
async function loadApplications(page = 1) {
  const params = new URLSearchParams({ status: currentStatus, page, size: PAGE_SIZE });

  try {
    const data = await api(`${API_BASE}?${params}`);

    // 마지막 페이지의 마지막 건을 처리해서 빈 페이지가 되면 앞 페이지로
    if (data.content.length === 0 && page > 1) {
      return loadApplications(page - 1);
    }

    currentPage = page;
    renderRows(data.content);
    renderPager(page, data.totalPages);

    // 선택된 탭에만 건수 표시
    setTabCount(currentStatus, data.totalElements);
  } catch (e) {
    alert(e.message);
  }
}

/** 선택된 탭에만 숫자 표시, 나머지 탭은 숫자 지움 */
function setTabCount(status, n) {
  document.querySelectorAll('#writerApplyStatus .chip').forEach(chip => {
    const count = chip.querySelector('.count');
    if (!count) return;
    count.textContent = chip.dataset.status === status ? (n ?? 0) : '';
  });
}

/** 표 그리기 (화면 프로토타입 A-02 모양) */
function renderRows(items) {
  const tbody = document.querySelector('#writeMemberList');

  if (!items || items.length === 0) {
    tbody.innerHTML = `<tr><td colspan="5" class="mut">${EMPTY_TEXT[currentStatus]}</td></tr>`;
    return;
  }

  tbody.innerHTML = items.map(m => `
    <tr>
      <td>${formatDate(m.writerAppliedAt)}</td>
      <td>${escapeHtml(m.username)}</td>
      <td>${escapeHtml(m.nickname)}</td>
      <td>${escapeHtml(m.writerApplyReason)}</td>
      <td class="row">${manageCell(m.memberId)}</td>
    </tr>
  `).join('');
}

/** 관리 칸: 대기 탭에서만 승인/반려 버튼, 나머지 탭은 상태 글자만 */
function manageCell(memberId) {
  if (currentStatus !== 'PENDING') {
    return `<span class="mut">${STATUS_LABEL[currentStatus]}</span>`;
  }
  return `
    <button class="${BTN_CLASS.approve}" data-action="approve" data-id="${memberId}">승인</button>
    <button class="${BTN_CLASS.reject}"  data-action="reject"  data-id="${memberId}">반려</button>
  `;
}

/** 페이지 버튼 그리기: < 1 2 3 > (회원 관리와 같은 모양, 0건이어도 1페이지로 표시) */
function renderPager(page, totalPages) {
  const pager = document.querySelector('#pager');
  if (!pager) return;

  const last = Math.max(totalPages || 0, 1);

  let html = `<button data-page="${page - 1}" ${page <= 1 ? 'disabled' : ''}>&lt;</button>`;
  for (let p = 1; p <= last; p++) {
    html += `<button class="${p === page ? 'on' : ''}" data-page="${p}">${p}</button>`;
  }
  html += `<button data-page="${page + 1}" ${page >= last ? 'disabled' : ''}>&gt;</button>`;

  pager.innerHTML = html;
}

/** 탭 on 옮기기: 클릭한 탭에만 on, 나머지는 on 제거 */
function selectTab(status) {
  document.querySelectorAll('#writerApplyStatus .chip').forEach(chip => {
    chip.classList.toggle('on', chip.dataset.status === status);
  });
}

/** [API-405] 승인/반려 처리 후 목록 다시 불러오기 */
async function changeApplyStatus(memberId, action) {
  const label = action === 'approve' ? '승인' : '반려';
  if (!confirm(`이 신청을 ${label}하시겠습니까?`)) return;

  try {
    await api(`${API_BASE}/${memberId}`, {
      method: 'PATCH',
      body: JSON.stringify({ status: action === 'approve' ? 'APPROVED' : 'REJECTED' }),
    });
    alert(`${label} 처리되었습니다.`);
    await loadApplications(currentPage); // 목록 + 건수 같이 갱신됨
  } catch (e) {
    alert(e.message);
  }
}

/** 화면이 열리면 이벤트 연결 + 첫 목록 조회 */
document.addEventListener('DOMContentLoaded', () => {
  const tabs = document.querySelector('#writerApplyStatus');

  // 기본 탭: HTML에서 on이 붙은 탭 (없으면 대기)
  const initial = tabs.querySelector('.chip.on');
  currentStatus = initial?.dataset.status || 'PENDING';

  // 탭 클릭 (이벤트 위임: 부모 div에 한 번만)
  tabs.addEventListener('click', e => {
    const chip = e.target.closest('.chip');
    if (!chip || chip.dataset.status === currentStatus) return;

    currentStatus = chip.dataset.status;
    selectTab(currentStatus);
    loadApplications(1); // 탭이 바뀌면 무조건 1페이지
  });

  // 승인/반려 버튼 클릭 (표는 다시 그려지니까 tbody에 위임)
  document.querySelector('#writeMemberList').addEventListener('click', e => {
    const btn = e.target.closest('button[data-action]');
    if (!btn) return;
    changeApplyStatus(btn.dataset.id, btn.dataset.action);
  });

  // 페이지 번호 클릭 (disabled 버튼은 클릭 이벤트가 안 생김)
  document.querySelector('#pager')?.addEventListener('click', e => {
    const btn = e.target.closest('button[data-page]');
    if (!btn || btn.disabled) return;
    loadApplications(Number(btn.dataset.page));
  });

  loadApplications(1);
});
