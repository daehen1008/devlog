/* =========================================================
 * A-03 콘텐츠 관리 (admin-contents.js)
 * - 탭(글/댓글) 전환, 목록 조회·검색, 숨김/해제, 페이징
 * ========================================================= */

const PAGE_SIZE = 10;

const POST_STATUS_LABEL = { DRAFT: '임시저장', PUBLISHED: '발행', PRIVATE: '비공개' };

// 탭마다 다른 것만 모아 둠 (나머지 동작은 글/댓글이 같음)
const TABS = {
  POST: {
    url: '/api/admin/posts',          // [API-416] 목록, [API-411] /{id}/hidden
    label: '글',
    head: '제목',
    placeholder: '제목·내용 검색',
    empty: '작성된 글이 없습니다.',
    id: item => item.postId,
    main: postTitle,
    status: item => `<span class="badge">${POST_STATUS_LABEL[item.status] ?? escapeHtml(item.status)}</span>`,
  },
  COMMENT: {
    url: '/api/admin/comments',       // [API-417] 목록, [API-412] /{id}/hidden
    label: '댓글',
    head: '내용',
    placeholder: '댓글 내용 검색',
    empty: '등록된 댓글이 없습니다.',
    id: item => item.commentId,
    main: item => escapeHtml(item.content),
    status: item => item.hidden ? '' : '<span class="badge">공개</span>',
  },
};

// 현재 화면 상태
let currentTab  = 'POST';
let currentPage = 1;
let requestNo   = 0;   // 탭을 빠르게 바꿨을 때 늦게 온 이전 응답을 버리기 위한 번호

/** "2026-12-03T12:02:00" → "2026.12.03" */
function formatDate(dt) {
  return dt ? String(dt).slice(0, 10).replaceAll('-', '.') : '-';
}

/** 글 제목: 발행 글만 상세로 이동 (임시저장·비공개 글은 관리자도 상세를 볼 수 없음) */
function postTitle(item) {
  const title = escapeHtml(item.title);
  return item.status === 'PUBLISHED' ? `<a href="/posts/${item.postId}">${title}</a>` : title;
}

/** [API-416, 417] 선택된 탭의 목록 불러오기 */
async function loadContents(page = 1) {
  const tab = TABS[currentTab];
  const no  = ++requestNo;

  const params  = new URLSearchParams({ page, size: PAGE_SIZE });
  const keyword = document.querySelector('#keyword').value.trim();
  if (keyword) params.append('keyword', keyword);

  try {
    const data = await api(`${tab.url}?${params}`);
    if (no !== requestNo) return;

    // 보던 페이지가 비었으면 앞 페이지로
    if (data.content.length === 0 && page > 1) {
      return loadContents(page - 1);
    }

    currentPage = page;
    renderRows(data.content, keyword);
    renderPager(page, data.totalPages);
    setTabCount(data.totalElements);
  } catch (e) {
    if (no === requestNo) alert(e.message);
  }
}

/** 표 그리기 */
function renderRows(items, keyword) {
  const tab   = TABS[currentTab];
  const tbody = document.querySelector('#contentsList');

  if (items.length === 0) {
    tbody.innerHTML = `<tr><td colspan="5" class="mut">${keyword ? '검색 결과가 없습니다.' : tab.empty}</td></tr>`;
    return;
  }

  tbody.innerHTML = items.map(item => `
    <tr>
      <td>${formatDate(item.createdAt)}</td>
      <td>${tab.main(item)}</td>
      <td>${escapeHtml(item.writerNickname)} <span class="mut">(${escapeHtml(item.writerUsername)})</span></td>
      <td>${tab.status(item)} ${item.hidden ? '<span class="badge dark">숨김</span>' : ''}</td>
      <td>${manageCell(tab.id(item), item.hidden)}</td>
    </tr>
  `).join('');
}

/** 관리 칸: 숨김 상태면 [숨김 해제], 아니면 [숨김] (data-hidden = 눌렀을 때 바꿀 값) */
function manageCell(id, hidden) {
  return `<button class="btn ${hidden ? 'sec' : 'danger'} s" data-action="hidden" data-id="${id}" data-hidden="${!hidden}">${hidden ? '숨김 해제' : '숨김'}</button>`;
}

/** [API-411, 412] 숨김/해제 처리 후 보던 페이지 다시 불러오기 */
async function changeHidden(id, hidden) {
  const tab = TABS[currentTab];
  if (!confirm(`이 ${tab.label}을 ${hidden ? '숨기시' : '숨김 해제하시'}겠습니까?`)) return;

  try {
    await api(`${tab.url}/${id}/hidden`, {
      method: 'PATCH',
      body: JSON.stringify({ hidden }),
    });
    await loadContents(currentPage);
  } catch (e) {
    alert(e.message);
  }
}

/** 페이지 버튼 그리기: < 1 2 3 > (0건이어도 1페이지로 표시) */
function renderPager(page, totalPages) {
  const last = Math.max(totalPages || 0, 1);

  let html = `<button data-page="${page - 1}" ${page <= 1 ? 'disabled' : ''}>&lt;</button>`;
  for (let p = 1; p <= last; p++) {
    html += `<button class="${p === page ? 'on' : ''}" data-page="${p}">${p}</button>`;
  }
  html += `<button data-page="${page + 1}" ${page >= last ? 'disabled' : ''}>&gt;</button>`;

  document.querySelector('#pager').innerHTML = html;
}

/** 선택된 탭에만 건수 표시 */
function setTabCount(n) {
  document.querySelectorAll('#contentsStatus .chip').forEach(chip => {
    chip.querySelector('.count').textContent = chip.dataset.status === currentTab ? n : '';
  });
}

/** 탭 바꾸기: on 이동, 열 이름·검색창 바꾸고 1페이지부터 조회 */
function selectTab(status) {
  currentTab = status;
  document.querySelectorAll('#contentsStatus .chip').forEach(chip => {
    chip.classList.toggle('on', chip.dataset.status === status);
  });

  const keyword = document.querySelector('#keyword');
  keyword.value = '';
  keyword.placeholder = TABS[status].placeholder;
  document.querySelector('#contentsHead').textContent = TABS[status].head;

  loadContents(1);
}

/** 화면이 열리면 이벤트 연결 + 첫 목록 조회 */
document.addEventListener('DOMContentLoaded', () => {
  document.querySelector('#contentsStatus').addEventListener('click', e => {
    const chip = e.target.closest('.chip');
    if (!chip || chip.dataset.status === currentTab) return;
    selectTab(chip.dataset.status);
  });

  document.querySelector('#keyword').addEventListener('keydown', e => {
    if (e.key === 'Enter') loadContents(1);
  });

  // 표는 다시 그려지니까 tbody에 위임
  document.querySelector('#contentsList').addEventListener('click', e => {
    const btn = e.target.closest('button[data-action="hidden"]');
    if (!btn) return;
    changeHidden(btn.dataset.id, btn.dataset.hidden === 'true');
  });

  document.querySelector('#pager').addEventListener('click', e => {
    const btn = e.target.closest('button[data-page]');
    if (!btn || btn.disabled) return;
    loadContents(Number(btn.dataset.page));
  });

  loadContents(1);
});
