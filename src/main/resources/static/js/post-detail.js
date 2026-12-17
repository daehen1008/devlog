(function() {
	let currentPost = null;

	function getPostId() {
		const queryId = new URLSearchParams(location.search).get('id');
		if (queryId) return queryId;

		const parts = location.pathname.split('/').filter(Boolean);
		const last = parts[parts.length - 1];
		if (last && /^\d+$/.test(last)) return last;

		return null;
	}

	function formatDate(raw) {
		if (!raw) return '';
		return String(raw).slice(0, 10).replace(/-/g, '.');
	}

	function showToast(msg) {
		const el = document.querySelector('#toast');
		if (!el) return;
		el.textContent = msg;
		el.classList.add('show');
		clearTimeout(showToast.timer);
		showToast.timer = setTimeout(() => el.classList.remove('show'), 1800);
	}

	function getToken() {
		return (
			sessionStorage.getItem('accessToken') ||
			localStorage.getItem('accessToken') ||
			localStorage.getItem('token')
		);
	}

	function getAuthHeaders(includeJson = false) {
		const headers = {};
		if (includeJson) {
			headers['Content-Type'] = 'application/json';
		}
		const token = getToken();
		if (token) {
			headers['Authorization'] = `Bearer ${token}`;
		}
		return headers;
	}
	
	function renderCategoryAndTags(post, categoryNameMap = new Map()){
		const badgeEl = document.getElementById("postCategoryBadge");
		const tagListEl = document.getElementById("postTagList");
		
		const categoryName = 
			post?.categoryName ??
			post?.category?.name ??
			(post?.categoryId != null ? categoryNameMap.get(String(post.categoryId)) : null);
		
		if(badgeEl) {
			if(categoryName) {
				badgeEl.textContent = categoryName;
				badgeEl.style.display = "";
			}else{
				badgeEl.textContent = "";
				badgeEl.style.display = "none";
			}
		}
		
		if(tagListEl){
			const tags = Array.isArray(post?.tags) ? post.tags : [];
			tagListEl.innerHTML = tags.map((tag) => {
				const clean = String(tag).replace(/^#+/, "");
				return `<button type="button" class="chip" data-tag="${esc(clean)}">#${esc(clean)}</button>`;
			}).join("");
		}
	}
	
	// 유저 정보
	function getCurrentUserFromStorage() {
		const rawUser =
			sessionStorage.getItem('loginMember') ||
			localStorage.getItem('loginMember') ||
			sessionStorage.getItem('loginUser') ||
			localStorage.getItem('loginUser') ||
			sessionStorage.getItem('user') ||
			localStorage.getItem('user');

		if (rawUser) {
			try {
				const parsed = JSON.parse(rawUser);
				return {
					id: parsed.id ?? parsed.memberId ?? parsed.userId ?? null,
					username: parsed.username ?? parsed.loginId ?? parsed.writerUsername ?? '',
					role: String(parsed.role ?? parsed.memberRole ?? parsed.authority ?? '').toUpperCase()
				};
			} catch (_) {
				return {
					id: null,
					username: rawUser,
					role: String(sessionStorage.getItem('userRole') || localStorage.getItem('userRole') || '').toUpperCase()
				};
			}
		}

		const token = getToken();
		if (token && token.split('.').length === 3) {
			try {
				const base64Url = token.split('.')[1];
				const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
				const jsonPayload = decodeURIComponent(
					atob(base64)
						.split('')
						.map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
						.join('')
				);
				const payload = JSON.parse(jsonPayload);
				return {
					id: payload.id ?? payload.memberId ?? payload.userId ?? null,
					username: payload.username ?? payload.sub ?? '',
					role: String(payload.role ?? payload.auth ?? payload.authority ?? '').toUpperCase()
				};
			} catch (_) {
				// 디코딩 실패 시 무시
			}
		}

		return {
			id: null,
			username: sessionStorage.getItem('username') || localStorage.getItem('username') || '',
			role: String(sessionStorage.getItem('userRole') || localStorage.getItem('userRole') || '').toUpperCase()
		};
	}
	// 비공개 버튼
	function findPrivateButton() {
		return (
			document.querySelector('[data-act="private-post"]') ||
			document.querySelector('[data-act="toggle-private"]') ||
			document.querySelector('[data-act="status-private"]') ||
			Array.from(document.querySelectorAll('main button')).find((btn) =>
				btn.textContent.includes('비공개') || btn.textContent.includes('공개 전환')
			)
		);
	}
	// 숨김 버튼
	function findAdminHideButton() {
		return (
			document.querySelector('[data-act="hide-post"]') ||
			document.querySelector('[data-act="admin-hide"]') ||
			Array.from(document.querySelectorAll('main button')).find((btn) => {
				const text = btn.textContent.trim();
				return text === '숨김' || text === '보이기' || text.includes('숨김 처리');
			})
		);
	}

	function syncPostActionButtons(post) {
		const editButton = document.querySelector('[data-act="edit-post"]');
		const deleteButton = document.querySelector('main button.red');
		const privateButton = findPrivateButton();
		const adminHideButton = findAdminHideButton();

		if (privateButton) {
			const isPrivatePost = String(post?.status || '').toUpperCase() === 'PRIVATE';
			privateButton.textContent = isPrivatePost ? '공개 전환' : '비공개 전환';
		}

		const isHiddenPost = String(post?.hiddenYn || '').toUpperCase() === 'Y';
		if (adminHideButton) {
			adminHideButton.textContent = isHiddenPost ? '보이기' : '숨김';
		}

		const writerButtons = [editButton, privateButton, deleteButton].filter(Boolean);
		writerButtons.forEach((btn) => {
			btn.style.display = 'none';
		});

		if (adminHideButton) {
			adminHideButton.style.display = 'none';
		}

		const me = getCurrentUserFromStorage();
		const isAdmin = me.role.includes('ADMIN');

		const postAuthorUsername =
			post.writerUsername ?? post.authorUsername ?? post.username ?? '';
		const postAuthorId =
			post.writerId ?? post.authorId ?? post.memberId ?? null;

		const isOwnerByUsername =
			Boolean(me.username) &&
			Boolean(postAuthorUsername) &&
			String(me.username) === String(postAuthorUsername);

		const isOwnerById =
			me.id != null &&
			postAuthorId != null &&
			String(me.id) === String(postAuthorId);

		const isOwner = isOwnerByUsername || isOwnerById;

		// 명세서 2.2: 글 수정·상태 변경(비공개 전환)·삭제는 본인 글에서만 노출 (ADMIN은 제외)
		if (isOwner && !isAdmin) {
			writerButtons.forEach((btn) => {
				btn.style.display = '';
			});
		}

		// 명세서 2.2 & FR-805: 관리자(ADMIN)는 숨김/보이기 버튼만 노출
		if (isAdmin && adminHideButton) {
			adminHideButton.style.display = '';
		}
	}

	function esc(value){
		return String(value ?? '').replace(/[&<>"']/g, (ch) => ({
			'&': '&amp;',
			'<': '&lt;',
			'>': '&gt;',
			'"': '&quot;',
			"'": '&#39;'
		}[ch]));
	}
	
	async function loadCategoryNameMap(){
		const map = new Map();
		try{
			const res = await fetch('/api/categories',{
				method:'GET',
				headers : getAuthHeaders(false),
				credentials: 'include'
			});
			const result = await res.json().catch(() => null);
			const list = Array.isArray(result?.data) ? result.data : [];
			list.forEach((cat) => {
				const id = cat?.categoryId ?? cat?.id;
				const name = cat?.name ?? cat?.categoryName;
				if(id != null && name){
					map.set(String(id), String(name));
				}
			});
		}catch(err){
			console.warn('카테고리 이름 조회 실패:',err);
		}
		return map;
	}
	
	function renderDetail(post, postId) {
		currentPost = post;

		const h1 = document.querySelector('main h1');
		if (h1) h1.textContent = post.title || '';

		const writerName = post.writerNickname || post.writerUsername || '작성자';
		const dateStr = formatDate(post.publishedAt || post.publishdAt || post.createdAt);
		const viewCnt = post.viewCnt ?? 0;
		const likeCnt = post.likeCnt ?? post.LikeCnt ?? 0;
		const commentCnt = post.commentCnt ?? 0;

		const metaContainer = document.querySelector('main .row.sb > span:first-child');
		if (metaContainer) {
			const bEl = metaContainer.querySelector('b');
			const mutEl = metaContainer.querySelector('.mut');
			if (bEl) bEl.textContent = writerName;
			if (mutEl) mutEl.textContent = `· ${dateStr} · 조회 ${viewCnt}`;
		}

		const likeBtn = document.querySelector('[data-act="like"]');
		if (likeBtn) likeBtn.textContent = `좋아요 ${likeCnt}`;

		const thumbEl = document.querySelector('main .thumb');
		if (thumbEl) {
			if (post.thumbnailUrl) {
				//thumbEl.innerHTML = `<img src="${post.thumbnailUrl}" alt="${post.title || '썸네일'}" style="width:100%;max-height:360px;object-fit:cover;border-radius:8px;">`;
				thumbEl.innerHTML = `<img src="${esc(post.thumbnailUrl)}" alt="${esc(post.title || '썸네일')}" style="display:block;max-width:100%;max-height:360px;width:auto;height:auto;margin:0 auto;object-fit:contain;border-radius:8px;">`;
			} else {
				thumbEl.textContent = post.summary || '썸네일';
			}
		}

				const firstH2 = document.querySelector('main h2');
		if (firstH2) {
			let contentBox = document.querySelector('#post-content-body');
			if (!contentBox) {
				contentBox = document.createElement('div');
				contentBox.id = 'post-content-body';
				contentBox.style.whiteSpace = 'pre-line';
				contentBox.style.lineHeight = '1.75';
				contentBox.style.margin = '12px 0 24px';

				let cur = firstH2;
				const authorBox = document.querySelector('main .box.row');
				while (cur && cur !== authorBox) {
					const next = cur.nextElementSibling;
					cur.remove();
					cur = next;
				}

				if (authorBox) {
					authorBox.parentNode.insertBefore(contentBox, authorBox);
				}
			}
			contentBox.textContent = post.content || '';
		}

		const authorBox = document.querySelector('main .box.row');
		if (authorBox) {
			const authorB = authorBox.querySelector('b');
			const authorMut = authorBox.querySelector('.mut');
			if (authorB) authorB.textContent = writerName;
			if (authorMut) {
				authorMut.textContent = post.writerUsername ? `@${post.writerUsername}` : '';
			}
		}

		const commentHeading = document.querySelector('main h3');
		if (commentHeading) {
			commentHeading.textContent = `${commentCnt}개의 댓글`;
		}

		const editBtn = document.querySelector('[data-act="edit-post"]');
		if (editBtn && postId) {
			editBtn.dataset.postId = postId;
		}

		syncPostActionButtons(post);
	}

	function bindActionEvents() {
		
		// 태그 클릭 -> 필터링된 메인 목록 이동
		const tagListEl = document.getElementById('postTagList');
		if(tagListEl){
			tagListEl.addEventListener('click', (e) => {
				const tagBtn = e.target.closest('[data-tag]');
				if(!tagBtn || !tagListEl.contains(tagBtn)) return;
				
				const tag = tagBtn.dataset.tag?.trim();
				if(!tag) return;
				
				location.href = `/?tag=${encodeURIComponent(tag)}`;
			});
		}
		
		// 작성자 본인: 비공개 <-> 공개 전환
		const privateBtn = findPrivateButton();
		if (privateBtn) {
			privateBtn.removeAttribute('data-act');
			privateBtn.removeAttribute('data-msg');

			privateBtn.addEventListener('click', async (e) => {
				e.preventDefault();
				e.stopPropagation();
				e.stopImmediatePropagation();

				const postId = getPostId();
				if (!postId) return;

				const currentStatus = String(currentPost?.status || '').toUpperCase();
				const isPrivate = currentStatus === 'PRIVATE';
				const nextStatus = isPrivate ? 'PUBLISHED' : 'PRIVATE';
				const actionLabel = isPrivate ? '공개 전환' : '비공개 전환';
				const doneLabel = isPrivate ? '공개로 전환했어요.' : '비공개로 전환했어요.';
				const failLabel = isPrivate ? '공개 전환에 실패했습니다.' : '비공개 전환에 실패했습니다.';

				if (!confirm(`이 게시글을 ${actionLabel}할까요?`)) return;

				try {
					const res = await fetch(`/api/posts/${postId}/status`, {
						method: 'PATCH',
						headers: getAuthHeaders(true),
						credentials: 'include',
						body: JSON.stringify({ status: nextStatus })
					});
					const result = await res.json().catch(() => ({}));
					if (!res.ok || result.success === false) {
						showToast(result.message || failLabel);
						return;
					}
					showToast(doneLabel);
					init();
				} catch (err) {
					console.error('상태 전환 에러:', err);
					showToast('상태 전환 요청 중 오류가 발생했습니다.');
				}
			});
		}

		// 관리자: 숨김 <-> 보이기 토글
		const adminHideBtn = findAdminHideButton();
		if (adminHideBtn) {
			adminHideBtn.removeAttribute('data-act');
			adminHideBtn.removeAttribute('data-msg');

			adminHideBtn.addEventListener('click', async (e) => {
				e.preventDefault();
				e.stopPropagation();
				e.stopImmediatePropagation();

				const postId = getPostId();
				if (!postId) return;

				const isCurrentlyHidden = String(currentPost?.hiddenYn || '').toUpperCase() === 'Y';
				const confirmMsg = isCurrentlyHidden
					? '이 게시글을 다시 보이게 할까요?'
					: '이 게시글을 숨김 처리할까요?';
				const doneMsg = isCurrentlyHidden
					? '게시글을 보이게 했어요.'
					: '게시글을 숨김 처리했어요.';
				const failMsg = isCurrentlyHidden
					? '보이기 처리에 실패했습니다.'
					: '숨김 처리에 실패했습니다.';

				if (!confirm(confirmMsg)) return;

				try {
					const res = await fetch(`/api/posts/${postId}/hide`, {
						method: 'PATCH',
						headers: getAuthHeaders(false),
						credentials: 'include'
					});
					const result = await res.json().catch(() => ({}));
					if (!res.ok || result.success === false) {
						showToast(result.message || failMsg);
						return;
					}
					showToast(doneMsg);
					init();
				} catch (err) {
					console.error('숨김 토글 에러:', err);
					showToast('숨김 상태 변경 요청 중 오류가 발생했습니다.');
				}
			});
		}

		// 삭제 버튼
		const deleteBtn = document.querySelector('main button.red');
		if (deleteBtn) {
			deleteBtn.removeAttribute('data-act');
			deleteBtn.removeAttribute('data-msg');

			deleteBtn.addEventListener('click', async (e) => {
				e.preventDefault();
				e.stopPropagation();
				e.stopImmediatePropagation();

				const postId = getPostId();
				if (!postId) return;
				if (!confirm('이 게시글을 삭제할까요?')) return;

				try {
					const res = await fetch(`/api/posts/${postId}`, {
						method: 'DELETE',
						headers: getAuthHeaders(false),
						credentials: 'include'
					});
					const result = await res.json().catch(() => ({}));
					if (!res.ok || result.success === false) {
						showToast(result.message || '삭제 권한이 없거나 처리에 실패했습니다.');
						return;
					}
					showToast('글을 삭제했어요.');
					setTimeout(() => {
						location.href = '/';
					}, 500);
				} catch (err) {
					console.error('삭제 요청 에러:', err);
					showToast('삭제 요청 중 오류가 발생했습니다.');
				}
			});
		}

		// 글 수정 버튼
		const editBtn = document.querySelector('[data-act="edit-post"]');
		if (editBtn) {
			editBtn.addEventListener('click', (e) => {
				e.preventDefault();
				e.stopPropagation();
				e.stopImmediatePropagation();

				const targetPostId = editBtn.dataset.postId || getPostId();
				if (!targetPostId) {
					console.warn('수정할 게시글 ID를 찾지 못했습니다');
					return;
				}

				location.href = `/write?postId=${encodeURIComponent(targetPostId)}`;
			});
		}
	}

	async function init() {
		const postId = getPostId();
		if (!postId) {
			showToast('잘못된 게시글 접근입니다.');
			return;
		}

		try {
			const res = await fetch(`/api/posts/${postId}`, {
				headers: getAuthHeaders(false),
				credentials: 'include'
			});

			const result = await res.json();
			if (!res.ok || !result.success || !result.data) {
				showToast(result.message || '게시글을 불러오지 못했습니다.');
				return;
			}
			renderDetail(result.data, postId);
			const categoryMap = await loadCategoryNameMap();
			renderCategoryAndTags(result.data, categoryMap);
		} catch (e) {
			showToast('상세 조회 중 오류가 발생했습니다.');
		}
	}

	
	
	
	bindActionEvents();
	init();
})();