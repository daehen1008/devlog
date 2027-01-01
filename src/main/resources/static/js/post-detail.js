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

	/**
	 * 토스트 알림 메시지 표시
	 * - 기존 타이머 초기화
	 * - 1.8초 후 자동으로 알림 숨김
	 */
	function showToast(msg) {

	    const el = document.querySelector('#toast');

	    if (!el) return;

	    el.textContent = msg;

	    el.classList.add('show');

	    // 기존 알림 타이머 초기화
	    clearTimeout(showToast.timer);

	    // 1.8초 후 알림 자동 종료
	    showToast.timer = setTimeout(() => {
	        el.classList.remove('show');
	    }, 1800);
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
	// ** //
	function renderCategoryAndTags(post, categoryNameMap = new Map()) {
		const badgeEl = document.getElementById("postCategoryBadge");
		const tagListEl = document.getElementById("postTagList");

		const categoryName =
			post?.categoryName ??
			post?.category?.name ??
			(post?.categoryId != null ? categoryNameMap.get(String(post.categoryId)) : null);

		if (badgeEl) {
			if (categoryName) {
				badgeEl.textContent = categoryName;
				badgeEl.style.display = "";
			} else if (post?.categoryId != null) {
				badgeEl.textContent = `카테고리 #${post.categoryId}`;
				badgeEl.style.display = "";
			} else {
				badgeEl.textContent = "";
				badgeEl.style.display = "none";
			}
		}

		if (tagListEl) {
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

	/**
	 * 게시글 관리 메뉴 닫기
	 */
	function closePostActionMenu() {

	    const moreButton =
	        document.getElementById('postMoreButton');

	    const actionList =
	        document.getElementById('postActionList');

	    if (!moreButton || !actionList) {
	        return;
	    }

	    actionList.hidden = true;

	    moreButton.setAttribute('aria-expanded', 'false');
	}


	/**
	 * 게시글 관리 메뉴 권한 설정
	 *
	 * WRITER 본인 글
	 * - 수정, 비공개 및 공개 전환, 삭제
	 *
	 * ADMIN 본인 글
	 * - 수정, 비공개 및 공개 전환, 삭제
	 * - 관리자 숨김 및 숨김 해제
	 *
	 * ADMIN 타인 글
	 * - 관리자 숨김 및 숨김 해제
	 *
	 * 일반 회원 및 타인 글
	 * - 관리 메뉴 미표시
	 */
	function syncPostActionButtons(post) {

	    const menu =
	        document.getElementById('postActionMenu');

	    const editButton =
	        document.getElementById('postEditButton');

	    const statusButton =
	        document.getElementById('postStatusButton');

	    const deleteButton =
	        document.getElementById('postDeleteButton');

	    const hideButton =
	        document.getElementById('postHideButton');

	    const divider =
	        document.getElementById('postActionDivider');

	    if (!menu || !editButton || !statusButton ||
	        !deleteButton || !hideButton || !divider) {

	        return;
	    }

	    // 초기화
	    closePostActionMenu();

	    menu.hidden = true;

	    editButton.hidden = true;
	    statusButton.hidden = true;
	    deleteButton.hidden = true;
	    hideButton.hidden = true;
	    divider.hidden = true;

	    // 비로그인 사용자 및 삭제 게시글 제외
	    if (!getToken() || !post || post.status === 'DELETED') {
	        return;
	    }

	    const me = getCurrentUserFromStorage();

	    const role = String(me.role || '')
	        .toUpperCase()
	        .replace(/^ROLE_/, '');

	    const isAdmin = role === 'ADMIN';

	    const isWriter = role === 'WRITER';

	    // 게시글 작성자 정보
	    const postAuthorId =
	        post.writerId ?? post.authorId ?? post.memberId ?? null;

	    const postAuthorUsername =
	        post.writerUsername ??
	        post.authorUsername ??
	        post.username ??
	        '';

	    // 회원 번호 우선 비교
	    const hasMemberIds =
	        me.id != null && postAuthorId != null;

	    const isOwner = hasMemberIds
	        ? String(me.id) === String(postAuthorId)
	        : Boolean(me.username) &&
	          Boolean(postAuthorUsername) &&
	          String(me.username) === String(postAuthorUsername);

	    // 작성자 본인 기능 사용 가능 여부
	    const canManageOwnPost =
	        isOwner && (isWriter || isAdmin);

	    // 관리자 숨김 여부
	    const isHidden =
	        String(post.hiddenYn || '').toUpperCase() === 'Y';

	    // 메뉴 사용 권한이 없는 경우
	    if (!canManageOwnPost && !isAdmin) {
	        return;
	    }

	    // 더보기 버튼 표시
	    menu.hidden = false;

	    // 1. 작성자 본인 기능
	    if (canManageOwnPost) {

	        editButton.hidden = false;

	        deleteButton.hidden = false;

	        // 발행 및 비공개 글만 상태 전환 가능
	        if (post.status === 'PUBLISHED' ||
	            post.status === 'PRIVATE') {

	            statusButton.hidden = false;

	            statusButton.textContent =
	                post.status === 'PRIVATE'
	                    ? '공개 전환'
	                    : '비공개 전환';
	        }
	    }

	    // 2. 관리자 기능
	    // 본인 글인 경우에도 관리자 기능 표시
	    if (isAdmin) {

	        hideButton.hidden = false;

	        hideButton.textContent =
	            isHidden
	                ? '관리자 숨김 해제'
	                : '관리자 숨김';
	    }

	    // 3. 관리자 본인 글에서만 구분선 표시
	    divider.hidden = !(canManageOwnPost && isAdmin);
	}


	/**
	 * 게시글 관리 API 요청 처리
	 *
	 * - API-105 게시글 상태 변경
	 * - API-106 게시글 삭제
	 * - 관리자 숨김 및 숨김 해제
	 */
	let isPostActionLoading = false;

	async function requestPostAction(action) {

	    if (isPostActionLoading || !currentPost) {
	        return;
	    }

	    const postId = currentPost.id;

	    if (!postId) {

	        showToast('게시글 번호를 확인할 수 없습니다.');

	        return;
	    }

	    if (!getToken()) {

	        alert('로그인이 필요합니다.');

	        location.href = '/login';

	        return;
	    }

	    const baseUrl =
	        '/api/posts/' + encodeURIComponent(postId);

	    let url = baseUrl;
	    let method = 'PATCH';
	    let body = null;
	    let confirmMessage = '';
	    let successMessage = '';
	    let failMessage = '';

	    // API 요청별 설정
	    switch (action) {

	        // 공개 및 비공개 전환
	        case 'status': {

	            if (currentPost.status !== 'PUBLISHED' &&
	                currentPost.status !== 'PRIVATE') {

	                showToast('상태를 변경할 수 없는 게시글입니다.');

	                return;
	            }

	            const isPrivate =
	                currentPost.status === 'PRIVATE';

	            const nextStatus =
	                isPrivate ? 'PUBLISHED' : 'PRIVATE';

	            url = baseUrl + '/status';

	            body = {
	                status: nextStatus
	            };

	            confirmMessage = isPrivate
	                ? '이 게시글을 공개하시겠습니까?'
	                : '이 게시글을 비공개로 전환하시겠습니까?';

	            if (isPrivate && currentPost.hiddenYn === 'Y') {

	                confirmMessage +=
	                    '\n관리자 숨김 상태는 유지됩니다.';
	            }

	            successMessage = isPrivate
	                ? '게시글을 공개했습니다.'
	                : '게시글을 비공개로 전환했습니다.';

	            failMessage = '게시글 상태 변경에 실패했습니다.';

	            break;
	        }

	        // 게시글 삭제
	        case 'delete': {

	            method = 'DELETE';

	            confirmMessage =
	                '이 게시글을 삭제하시겠습니까?\n' +
	                '삭제한 게시글은 복구할 수 없습니다.';

	            successMessage = '게시글을 삭제했습니다.';

	            failMessage = '게시글 삭제에 실패했습니다.';

	            break;
	        }

	        // 관리자 숨김 및 숨김 해제
	        case 'hide': {

	            const isHidden =
	                currentPost.hiddenYn === 'Y';

	            url = baseUrl + '/hide';

	            confirmMessage = isHidden
	                ? '이 게시글의 관리자 숨김을 해제하시겠습니까?'
	                : '이 게시글을 관리자 권한으로 숨기시겠습니까?';

	            successMessage = isHidden
	                ? '관리자 숨김을 해제했습니다.'
	                : '관리자 숨김 처리했습니다.';

	            failMessage =
	                '관리자 숨김 상태 변경에 실패했습니다.';

	            break;
	        }

	        default:
	            return;
	    }

	    closePostActionMenu();

	    // 사용자 확인
	    if (!confirm(confirmMessage)) {
	        return;
	    }

	    isPostActionLoading = true;

	    const moreButton =
	        document.getElementById('postMoreButton');

	    if (moreButton) {
	        moreButton.disabled = true;
	    }

	    let navigating = false;

	    try {

	        const options = {
	            method: method,
	            headers: getAuthHeaders(body !== null),
	            credentials: 'include'
	        };

	        if (body !== null) {

	            options.body = JSON.stringify(body);
	        }

	        const response = await fetch(url, options);

	        const result = await response.json()
	            .catch(() => null);

	        // 인증 만료
	        if (response.status === 401) {

	            alert('로그인이 만료되었습니다. 다시 로그인해주세요.');

	            navigating = true;

	            location.replace('/login');

	            return;
	        }

	        // 권한 부족
	        if (response.status === 403) {

	            showToast('해당 작업을 수행할 권한이 없습니다.');

	            return;
	        }

	        // 존재하지 않거나 삭제된 게시글
	        if (response.status === 404) {

	            showToast('게시글을 찾을 수 없습니다.');

	            navigating = true;

	            setTimeout(() => {
	                location.replace('/');
	            }, 1200);

	            return;
	        }

	        // API 요청 실패
	        if (!response.ok || !result?.success) {

	            showToast(result?.message || failMessage);

	            return;
	        }

	        showToast(successMessage);

	        navigating = true;

	        // 삭제 성공 후 내 글 관리로 이동
	        if (action === 'delete') {

	            setTimeout(() => {
	                location.replace('/my/posts');
	            }, 1000);

	            return;
	        }

	        // 상태 변경 및 관리자 숨김 처리 후
	        // 최신 게시글 정보 다시 조회
	        setTimeout(() => {
	            location.reload();
	        }, 1000);

	    } catch (error) {

	        console.error('게시글 관리 요청 오류:', error);

	        showToast('처리 결과를 확인할 수 없습니다. 새로고침해주세요.');

	    } finally {

	        if (!navigating) {

	            isPostActionLoading = false;

	            if (moreButton) {
	                moreButton.disabled = false;
	            }
	        }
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
	// 활성된 카테고리만 Map으로 만들어줌
	async function loadCategoryNameMap(){
		const map = new Map();
		const endpoints = ['/api/categories'];
		
		for(const url of endpoints){
			try{
				const res = await fetch(url,{
					method: 'GET',
					headers: getAuthHeaders(false),
					credentials: 'include'
				});
				if(!res.ok) continue;
				
				const result = await res.json().catch(() => null);
				const list = Array.isArray(result?.data) ? result.data : [];
				list.forEach((cat) => {
					const id = cat?.categoryId ?? cat?.id;
					const name= cat?.name ?? cat?.categoryName;
					if(id != null && name && !map.has(String(id))){
						map.set(String(id), String(name));
					}
				});
			} catch(_){
				// 일반 사용자라 관리자 API가 401/403인 경우 무시
			}
		}
		return map;
	}
	
	// 글의 댓글 수는 대댓글을 포함하므로 일반 댓글만 세는 totalElements와 다를 수 있다.
	function renderCommentCount(commentCnt) {
		const commentHeading = document.querySelector('main h3');
		if (commentHeading) {
			commentHeading.textContent = `${commentCnt}개의 댓글`;
		}
	}

	function changeCommentCount(amount) {
		const count = currentPost.commentCnt ?? 0;

		currentPost.commentCnt = count + amount;
		renderCommentCount(currentPost.commentCnt);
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
		if (likeBtn) {
			if (post.liked) {
				likeBtn.textContent = `좋아요 취소 ${likeCnt}`;
			} else {
				likeBtn.textContent = `좋아요 ${likeCnt}`;
			}
		}

		const bookmarkBtn = document.querySelector('[data-act="bm"]');
		if (bookmarkBtn) {
			if (post.bookmarked) {
				bookmarkBtn.textContent = "북마크 취소";
			} else {
				bookmarkBtn.textContent = "북마크";
			}
		}

		const thumbEl = document.querySelector('main .thumb');
		
		if (thumbEl) {
			const rawThumb = (post.thumbnailUrl || '').trim();
			const hasThumb = rawThumb !== '' && rawThumb.toLowerCase() !== 'null';
		
			if (hasThumb) {
				thumbEl.style.display = '';
				thumbEl.innerHTML = `<img src="${esc(rawThumb)}" alt="${esc(post.title || '썸네일')}" style="display:block;max-width:100%;max-height:360px;width:auto;height:auto;margin:0 auto;object-fit:contain;border-radius:8px;" onerror="const box=this.closest('.thumb'); if(box){ box.innerHTML=''; box.style.display='none'; }">`;
			} else {
				thumbEl.innerHTML = '';
				// thumbEl.style.display = 'none'; // 상세 내용에서 thumbnail 상자 완전히 지우려면 주석 제거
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

		renderCommentCount(commentCnt);

		// 게시글 관리 메뉴 권한 및 상태 반영
		syncPostActionButtons(post);
	}

	/**
	 * 게시글 상세 화면 이벤트 연결
	 */
	function bindActionEvents() {

	    // 1. 태그 클릭 시 해당 태그 검색
	    const tagListEl =
	        document.getElementById('postTagList');

	    if (tagListEl) {

	        tagListEl.addEventListener('click', (e) => {

	            const tagBtn = e.target.closest('[data-tag]');

	            if (!tagBtn || !tagListEl.contains(tagBtn)) {
	                return;
	            }

	            const tag = tagBtn.dataset.tag?.trim();

	            if (!tag) {
	                return;
	            }

	            location.href =
	                '/?tag=' + encodeURIComponent(tag);
	        });
	    }

		// 좋아요 등록 및 취소
		const likeBtn = document.querySelector('[data-act="like"]');

		if (likeBtn) {
			likeBtn.addEventListener('click', async (event) => {
				event.stopPropagation();

				if (!getToken()) {
					showToast("로그인 후 이용해주세요.");
					return;
				}

				if (!currentPost) {
					return;
				}

				const liked = currentPost.liked;
				const method = liked ? "DELETE" : "POST";

				const url = `/api/posts/${currentPost.id}/likes`;

				likeBtn.disabled = true;
				try {
					const res = await fetch(url, {
						method: method,
						headers: getAuthHeaders()
					});
					const result = await res.json();

					if (!res.ok || !result.success) {
						showToast(result.message);
						return;
					}

					// 글 상세는 likeCnt, 좋아요 응답은 likeCount를 사용한다.
					currentPost.liked = result.data.liked;
					currentPost.likeCnt = result.data.likeCount;

					if (currentPost.liked) {
						likeBtn.textContent = `좋아요 취소 ${currentPost.likeCnt}`;
					} else {
						likeBtn.textContent = `좋아요 ${currentPost.likeCnt}`;
					}
				} catch (error) {
					showToast("좋아요 요청 중 오류가 발생했습니다.");
				} finally {
					likeBtn.disabled = false;
				}
			});
		}

		// 북마크 등록 및 취소
		const bookmarkBtn = document.querySelector('[data-act="bm"]');

		if (bookmarkBtn) {
			bookmarkBtn.addEventListener('click', async (event) => {
				event.stopPropagation();

				if (!getToken()) {
					showToast("로그인 후 이용해주세요.");
					return;
				}

				if (!currentPost) {
					return;
				}

				const bookmarked = currentPost.bookmarked;
				const method = bookmarked ? "DELETE" : "POST";

				const url = `/api/posts/${currentPost.id}/bookmarks`;

				bookmarkBtn.disabled = true;
				try {
					const res = await fetch(url, {
						method: method,
						headers: getAuthHeaders()
					});
					const result = await res.json();

					if (!res.ok || !result.success) {
						showToast(result.message);
						return;
					}

					currentPost.bookmarked = result.data.bookmarked;

					if (currentPost.bookmarked) {
						bookmarkBtn.textContent = "북마크 취소";
					} else {
						bookmarkBtn.textContent = "북마크";
					}
				} catch (error) {
					showToast("북마크 요청 중 오류가 발생했습니다.");
				} finally {
					bookmarkBtn.disabled = false;
				}
			});
		}

	    // 2. 게시글 관리 메뉴 요소
	    const menu =
	        document.getElementById('postActionMenu');

	    const moreButton =
	        document.getElementById('postMoreButton');

	    const actionList =
	        document.getElementById('postActionList');

	    const editButton =
	        document.getElementById('postEditButton');

	    const statusButton =
	        document.getElementById('postStatusButton');

	    const deleteButton =
	        document.getElementById('postDeleteButton');

	    const hideButton =
	        document.getElementById('postHideButton');

	    if (!menu || !moreButton || !actionList ||
	        !editButton || !statusButton ||
	        !deleteButton || !hideButton) {

	        return;
	    }

	    // 3. 더보기 메뉴 열기 및 닫기
	    moreButton.addEventListener('click', () => {

	        if (isPostActionLoading) {
	            return;
	        }

	        const willOpen = actionList.hidden;

	        actionList.hidden = !willOpen;

	        moreButton.setAttribute(
	            'aria-expanded',
	            String(willOpen)
	        );
	    });

	    // 4. 메뉴 외부 클릭 시 닫기
	    document.addEventListener('click', (e) => {

	        if (!menu.contains(e.target)) {

	            closePostActionMenu();
	        }
	    });

	    // 5. ESC 키로 메뉴 닫기
	    document.addEventListener('keydown', (e) => {

	        if (e.key === 'Escape' && !actionList.hidden) {

	            closePostActionMenu();

	            moreButton.focus();
	        }
	    });

	    // 6. 게시글 수정
	    editButton.addEventListener('click', () => {

	        if (isPostActionLoading || !currentPost) {
	            return;
	        }

	        const postId = currentPost.id;

	        if (!postId) {

	            showToast('수정할 게시글 번호를 찾을 수 없습니다.');

	            return;
	        }

	        closePostActionMenu();

	        // 내 글 관리와 동일한 수정 주소 사용
	        location.href =
	            '/write/' + encodeURIComponent(postId);
	    });

	    // 7. 공개 및 비공개 전환
	    statusButton.addEventListener('click', () => {

	        requestPostAction('status');
	    });

	    // 8. 게시글 삭제
	    deleteButton.addEventListener('click', () => {

	        requestPostAction('delete');
	    });

	    // 9. 관리자 숨김 및 숨김 해제
	    hideButton.addEventListener('click', () => {

	        requestPostAction('hide');
	    });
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
			initCommentForm(postId, getToken, getAuthHeaders, showToast, changeCommentCount);
			const categoryMap = await loadCategoryNameMap();
			renderCategoryAndTags(result.data, categoryMap);
		} catch (e) {
			showToast('상세 조회 중 오류가 발생했습니다.');
		}
	}

	bindActionEvents();
	init();
})();