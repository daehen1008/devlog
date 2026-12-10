/** 공통 API 호출: 성공하면 data만 반환, 실패하면 서버 메시지로 에러 */
async function api(url, options = {}) {
  const res = await fetch(url, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
  });
  const body = await res.json();
  if (!body.success) throw new Error(body.message);
  return body.data;
}

const STATUS_LABEL = { ACTIVE: '정상', SUSPENDED: '정지', WITHDRAWN: '탈퇴' };

/** [API-401] 회원 목록 불러오기 */
async function loadMembers(page = 1) {
  const params = new URLSearchParams({ page, size: 10 });
  const keyword = document.querySelector('#keyword').value.trim();
  const role    = document.querySelector('#roleFilter').value;
  const status  = document.querySelector('#statusFilter').value;
  if (keyword) params.append('keyword', keyword);
  if (role)    params.append('role', role);
  if (status)  params.append('status', status);

  try {
    const data = await api(`/api/admin/members?${params}`);
    renderRows(data.content);
    renderPager(data.page, data.totalPages);
  } catch (e) {
    alert(e.message);
  }
}

/** 표 그리기 (화면 프로토타입 A-01 모양) */
function renderRows(members) {
  const tbody = document.querySelector('#memberRows');
  if (members.length === 0) {
    tbody.innerHTML = `<tr><td colspan="7" class="mut">검색 결과가 없습니다.</td></tr>`;
    return;
  }
  tbody.innerHTML = members.map(m => `
    <tr>
      <td>${m.memberId}</td>
      <td>${m.email}</td>
      <td>${m.username}</td>
      <td>${m.nickname}</td>
      <td><span class="badge ${m.role === 'ADMIN' ? 'dark' : ''}">${m.role}</span></td>
      <td><span class="badge ${m.status === 'SUSPENDED' ? 'red' : ''}">${STATUS_LABEL[m.status]}</span></td>
      <td>${m.role === 'ADMIN' ? '<span class="mut">-</span>' : manageCell(m)}</td>
    </tr>`).join('');
}

/** 관리 칸 모양만 (동작은 API-402, 403 구현 후 연결) */
function manageCell(m) {
  const options = ['USER', 'WRITER']
    .map(r => `<option value="${r}" ${r === m.role ? 'selected' : ''}>${r}</option>`).join('');
  const suspended = m.status === 'SUSPENDED';
  // TODO [API-402] select 변경 시 역할 변경 요청
  // TODO [API-403] 버튼 클릭 시 정지·해제 요청
  return `<span class="row">
            <select class="in" style="width:auto;padding:4px 8px;font-size:13px" data-id="${m.memberId}" aria-label="역할 변경">${options}</select>
            <button class="btn ${suspended ? 'sec' : 'danger'} s" data-id="${m.memberId}">${suspended ? '해제' : '정지'}</button>
          </span>`;
}

/** 페이지 버튼 그리기 (결과가 1페이지 이하여도 항상 표시) */
function renderPager(page, totalPages) {
  const pager = document.querySelector('#pager');
  const last = Math.max(totalPages, 1);   // 검색 결과 0건이어도 최소 1페이지로 표시

  let html = `<button ${page <= 1 ? 'disabled' : ''} onclick="loadMembers(${page - 1})">&lt;</button>`;
  for (let i = 1; i <= last; i++) {
    html += `<button class="${i === page ? 'on' : ''}" onclick="loadMembers(${i})">${i}</button>`;
  }
  html += `<button ${page >= last ? 'disabled' : ''} onclick="loadMembers(${page + 1})">&gt;</button>`;
  pager.innerHTML = html;
}

// 검색 버튼, 엔터키, 화면 처음 열릴 때
document.querySelector('#searchBtn').addEventListener('click', () => loadMembers(1));
document.querySelector('#keyword').addEventListener('keydown', e => { if (e.key === 'Enter') loadMembers(1); });
loadMembers(1);