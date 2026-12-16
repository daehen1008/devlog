/* =========================================================
 * A-03 카테고리 관리 (admin-categories.js)
 * - 탭(대기/승인/반려) 전환, 목록 조회, 승인/반려, 페이징
 * ========================================================= */

const API_BASE  = '/api/admin/categories';

let categoriesList = [];

/** [API-415] 관리자 카테고리 목록 불러오기 */
async function loadcategories() {
	try {
	    const data = await api(`${API_BASE}`);
		categoriesList = data;
		renderCategories(data);
  	} catch (e) {
	    alert(e.message);
  	}
}

/** 표 그리기 (화면 프로토타입 A-04 모양) */
function renderCategories(Categories) {
	const tbody = document.querySelector('#categoryList');
	tbody.innerHTML = Categories.map(c => `
	    <tr>
	      <td>${c.sortOrder}</td>
	      <td>${c.name}</td>
	      <td>${c.slug}</td>
	      <td>${c.postCount}</td>
		  <td>${manageUse(c.categoryId, c.useYn)}</td>
	      <td class="row">${manageCell(c.categoryId)}</td>
	    </tr>`).join('');
} 

function manageUse(categoryId, categoryUseYn) {
	if(categoryUseYn === 'Y') {
		return `
			<button class="badge dark" style="border:0;cursor:pointer" data-action="change" data-id="${categoryId}">사용</button>
			`;
	} else if(categoryUseYn === 'N') {
		return `
			<button class="badge " style="border:0;cursor:pointer" data-action="change" data-id="${categoryId}">사용 안함</button>
			`;
	}
	
}	

function manageCell(categoryId) {
	return `
		<button class="btn danger s" data-action="delete" data-id="${categoryId}">삭제</button>
		`;
}	

/** [API-406] 카테고리 추가 */
async function createCategory() {
	const name = document.querySelector('#categoryName').value.trim();
	const slug = document.querySelector('#categorySlug').value.trim();
	
	if(!name) {
		alert('카테고리명을 입력해 주세요.')
		return;	
	}
	if(!slug) {
		alert('slug (URL)을 입력해 주세요.') 
		return;
	} 
	
	try {
	    await api(`${API_BASE}`, {
		  method: 'POST',
		  body: JSON.stringify({ name, slug }),
		});
		document.querySelector('#categoryName').value = '';
		document.querySelector('#categorySlug').value = '';
	    loadcategories();
  	} catch (e) {
	    alert(e.message);
  	}
}

/** [API-407] 카테고리 수정 */
async function updateCategory(categoryId) {
	
	if (!confirm('사용 여부를 변경하시겠습니까?')) return;
	const category = categoriesList.find(c => c.categoryId === categoryId);
	
	try {
	    await api(`${API_BASE}/`+categoryId, {
		  method: 'PUT',
		  body: JSON.stringify({
		    name: category.name,
		    slug: category.slug,
		    sortOrder: category.sortOrder,
		    useYn: category.useYn === 'Y' ? 'N' : 'Y',   
		  }),
		});
	    loadcategories();
  	} catch (e) {
	    alert(e.message);
  	}
}

/** [API-408] 카테고리 삭제 */
async function deleteCategory(categoryId) {
	
	if (!confirm('해당 카테고리를 삭제 하시겠습니까?')) return;
	
	try {
	    await api(`${API_BASE}/`+categoryId, {
		  method: 'DELETE',
		});
	    loadcategories();
  	} catch (e) {
	    alert(e.message);
  	}
}

// 카테고리 사용여부 수정/카테고리 삭제 버튼 클릭 (표는 다시 그려지니까 tbody에 위임)
document.querySelector('#categoryList').addEventListener('click', e => {
	const btn = e.target.closest('button[data-action]');
    if (!btn) return;
	const categoryId = Number(btn.dataset.id);
	
	if (btn.dataset.action === "delete") {
		deleteCategory(categoryId);
	} else if(btn.dataset.action === "change") {
		updateCategory(categoryId);
	}
});

// 카테고리 추가 버튼
document.querySelector('#createCategory').addEventListener('click', () => createCategory());
// 화면 처음 열릴 때 카테고리 목록 조회
loadcategories();
	