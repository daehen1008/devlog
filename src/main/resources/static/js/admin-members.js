/* =========================================================
 * A-03 카테고리 관리 (admin-members.js)
 * - 탭(대기/승인/반려) 전환, 목록 조회, 승인/반려, 페이징
 * ========================================================= */

const API_BASE  = '/api/admin/members';
const PAGE_SIZE = 10;

const STATUS_LABEL = { ACTIVE: '정상', SUSPENDED: '정지', WITHDRAWN: '탈퇴' };

/** [API-401] 회원 목록 불러오기 */
async function loadMembers(page = 1) {
  const params = new URLSearchParams({ page, size: PAGE_SIZE });
  const keyword = document.querySelector('#keyword').value.trim();
  const role    = document.querySelector('#roleFilter').value;
  const status  = document.querySelector('#statusFilter').value;
  if (keyword) params.append('keyword', keyword);
  if (role)    params.append('role', role);
  if (status)  params.append('status', status);

  try {
    const data = await api(`${API_BASE}?${params}`);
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

/**
 * 관리 칸: 정지·해제 버튼 (동작은 API-403 구현 후 연결)
 * 역할 변경(API-402)은 v1.3에서 제외 → 작성자 지정은 작성자 신청 승인(API-405)으로만
 */
function manageCell(m) {
  const suspended = m.status === 'SUSPENDED';
  return `
  	<button class="btn ${suspended ? 'sec' : 'danger'} s" 
	data-action="change" 
	data-id="${m.memberId}" data-status="${suspended ? 'ACTIVE' : 'SUSPENDED'}">${suspended ? '해제' : '정지'}
	</button>
	`;
}

// [API-403] 버튼 클릭 시 정지·해제 요청
async function changeStatus(memberId, status) {
	if(status === 'ACTIVE') if (!confirm('선택한 계정의 정지를 해제하시겠습니까?')) return;
	if(status === 'SUSPENDED') if (!confirm('선택한 계정을 정지하시겠습니까?')) return;
	
	try {
	    await api(`${API_BASE}/`+memberId+`/status`, {
		  method: 'PATCH',
		  body: JSON.stringify({
  		    status: status
  		  }),
		});
	    loadMembers();
  	} catch (e) {
	    alert(e.message);
  	}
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

// 회원 정지/헤제 버튼 클릭 (표는 다시 그려지니까 tbody에 위임)
document.querySelector('#memberRows').addEventListener('click', e => {
	const btn = e.target.closest('button[data-action]');
    if (!btn) return;
	const memberId = Number(btn.dataset.id);
	const status = btn.dataset.status;
	
	if (btn.dataset.action === "change") {
		changeStatus(memberId, status);
	}
});

// 검색 버튼, 엔터키, 화면 처음 열릴 때
document.querySelector('#searchBtn').addEventListener('click', () => loadMembers(1));
document.querySelector('#keyword').addEventListener('keydown', e => { if (e.key === 'Enter') loadMembers(1); });
loadMembers(1);