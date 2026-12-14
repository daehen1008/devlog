(function() {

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
		
	function renderDetail(post,postId) {
		const h1 = document.querySelector('main h1');
		if (h1) h1.textContent = post.title || '';

		const writerName = post.writerNickname || post.writerUsername || '작성자';
		const dateStr = formatDate(post.publishedAt || post.publishdAt || post.createdAt);
		const viewCnt = post.viewCnt ?? 0;
		const likeCnt = post.likeCnt ?? post.LikeCnt ?? 0;
		const commentCnt = post.commentCnt ?? 0;

		// 작성자 · 날짜 · 조회수 영역
		const metaContainer = document.querySelector('main .row.sb > span:first-child');
		if (metaContainer) {
			const bEl = metaContainer.querySelector('b');
			const mutEl = metaContainer.querySelector('.mut');
			if (bEl) bEl.textContent = writerName;
			if (mutEl) mutEl.textContent = `· ${dateStr} · 조회 ${viewCnt}`;
		}

		// 좋아요 버튼
		const likeBtn = document.querySelector('[data-act="like"]');
		if (likeBtn) likeBtn.textContent = `좋아요 ${likeCnt}`;

		// 썸네일
		const thumbEl = document.querySelector('main .thumb');
		if (thumbEl) {
			if (post.thumbnailUrl) {
				thumbEl.innerHTML = `<img src="${post.thumbnailUrl}" alt="${post.title || '썸네일'}" style="width:100%;max-height:360px;object-fit:cover;border-radius:8px;">`;
			} else {
				thumbEl.textContent = post.summary || '썸네일';
			}
		}

		// 본문 영역(기존 예시 bar/code 자리를 content로 대체)
		const firstH2 = document.querySelector('main h2');
		if (firstH2) {
			let contentBox = document.querySelector('#post-content-body');
			if (!contentBox) {
				contentBox = document.createElement('div');
				contentBox.id = 'post-content-body';
				contentBox.style.whiteSpace = 'pre-line';
				contentBox.style.lineHeight = '1.75';
				contentBox.style.margin = '12px 0 24px';
				
				// h2부터 작성자 박스(.box.row) 전까지 예시 블록 제거 후 본문 삽입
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

		// 작성자 소개 박스
		const authorBox = document.querySelector('main .box.row');

		if (authorBox) {
		    const authorB = authorBox.querySelector('b');
		    const authorMut = authorBox.querySelector('.mut');

		    if (authorB) {
		        authorB.textContent = writerName;
		    }

		    if (authorMut) {
		        // [API-014] 탈퇴한 사용자의 기존 아이디 표시 방지
		        authorMut.textContent =
		            writerName !== '탈퇴한 사용자' && post.writerUsername
		                ? `@${post.writerUsername}`
		                : '';
		    }
		}

		// 댓글 수 제목
		const commentHeading = document.querySelector('main h3');
		if (commentHeading) {
			commentHeading.textContent = `${commentCnt}개의 댓글`;
		}
		
		const editBtn = document.querySelector('[data-act="edit-post"]');
		if(editBtn && postId){
			editBtn.dataset.postId = postId;
		}
		
	}

	// 삭제 버튼 이벤트 등록 (페이지 로드 시 1번만)
	const deleteBtn = document.querySelector('main button.red');
	if (deleteBtn) {
		deleteBtn.removeAttribute('data-act');
		deleteBtn.removeAttribute('data-msg');

		deleteBtn.addEventListener('click', async (e) => {
			e.preventDefault();
			e.stopPropagation();

			const postId = getPostId();
			if (!postId) return;
			if (!confirm('이 게시글을 삭제할까요?')) return;
			
			const token =
			    localStorage.getItem('accessToken') ||
			    localStorage.getItem('token') ||
			    sessionStorage.getItem('accessToken');

			const headers = {};
			
			if (token) {
				headers['Authorization'] = `Bearer ${token}`;
			}

			try {
				const res = await fetch(`/api/posts/${postId}`, {
					method: 'DELETE',
					headers,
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
				showToast('삭제 요청 중 오류가 발생했습니다.');
			}
		});
	}
	// 글 수정 버튼
	const editBtn = document.querySelector('[data-act="edit-post"]');
	
	if(editBtn){
		editBtn.addEventListener('click', (e) => {
			e.preventDefault();
			e.stopPropagation(); // devlog.js 의 공통 클릭 핸들러와 겹침 방지
		
			const targetPostId = editBtn.dataset.postId || getPostId();
			if(!targetPostId){
				console.warn('수정할 게시글 ID를 찾지 못했습니다');
				return;
			}
			
			location.href=`/write?postId=${encodeURIComponent(targetPostId)}`;
		});
	}
	
	
	async function init() {
		const postId = getPostId();
		if (!postId) {
			showToast('잘못된 게시글 접근입니다.');
			return;
		}

		try {
			const res = await fetch(`/api/posts/${postId}`);
			const result = await res.json();
			if (!res.ok || !result.success || !result.data) {
				showToast(result.message || '게시글을 불러오지 못했습니다.');
				return;
			}
			renderDetail(result.data,postId);
		} catch (e) {
			showToast('상세 조회 중 오류가 발생했습니다.');
		}
	}

	init();
})();