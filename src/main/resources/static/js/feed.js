(function () {
	const grid = document.querySelector('.grid');
	const chips = document.querySelectorAll('.chip[data-cat]');
	const tabs = document.querySelectorAll('.tab[data-sort]');
	const searchInput = document.querySelector('input.search[data-act="search"]');
	const pager = document.querySelector('.pager');

	if (!grid) return;
	FEED_PAGE_KEY = 'devlog.feed.page';
	const BLOCK_SIZE = 10;
	const searchParams = new URLSearchParams(location.search);
	const initialTag = (searchParams.get('tag') || '')
		.replace(/^#+/, '')
		.trim()
		.toLowerCase();

	// 화면 카테고리 칩 텍스트 -> DB category.slug 매핑
	const CATEGORY_SLUG_MAP = {
		'전체': null,
		'백엔드': 'back_end',
		'프론트엔드': 'front_end',
		'DevOps': 'devops',
		'CS': 'cs',
		'AI·데이터': 'ai_data',
		'커리어·회고': 'career_retrospective'
	};
	
	function getInitialPage() {
		const fromQuery = Number(searchParams.get('page'));
		if (Number.isInteger(fromQuery) && fromQuery >= 1) {
			return fromQuery;
		}

		const fromStorage = Number(sessionStorage.getItem(FEED_PAGE_KEY));
		if (Number.isInteger(fromStorage) && fromStorage >= 1) {
			return fromStorage;
		}

		return 1;
	}

	const state = {
		sort: 'latest',
		period: 'week',
		categorySlug: null,
		tag: initialTag,
		keyword: (searchParams.get('keyword') || '').trim(),
		page: getInitialPage(),
		size: 9
	};

	function persistPage(page) {
		const safePage = Math.max(Number(page) || 1, 1);
		state.page = safePage;
		sessionStorage.setItem(FEED_PAGE_KEY, String(safePage));
	}

	function showToast(msg) {
		const el = document.querySelector('#toast');
		if (!el) return;
		el.textContent = msg;
		el.classList.add('show');
		clearTimeout(showToast.timer);
		showToast.timer = setTimeout(() => el.classList.remove('show'), 1800);
	}

	function escapeHtml(str) {
		return String(str ?? '').replace(/[&<>"']/g, (m) => ({
			'&': '&amp;',
			'<': '&lt;',
			'>': '&gt;',
			'"': '&quot;',
			"'": '&#39;'
		}[m]));
	}

	function formatDate(raw) {
		if (!raw) return '';
		return String(raw).slice(0, 10).replace(/-/g, '.');
	}

	function renderCards(posts) {
		if (!Array.isArray(posts) || posts.length === 0) {
			grid.innerHTML = '<p class="mut">표시할 게시글이 없습니다.</p>';
			return;
		}

		grid.innerHTML = posts.map((post) => {
			const id = post.id;
			const title = escapeHtml(post.title);
			const summary = escapeHtml(post.summary || '');
			const writer = escapeHtml(post.writerNickname || post.writerUsername || `writer${post.writerId ?? ''}`);
			const likeCnt = post.likeCnt ?? 0;
			const commentCnt = post.commentCnt ?? 0;
			const dateStr = escapeHtml(formatDate(post.publishedAt));

			const rawThumb = (post.thumbnailUrl || '').trim();
			const hasThumb = rawThumb !== '' && rawThumb.toLowerCase() !== 'null';
			const thumb = hasThumb
				? `<div class="thumb"><img src="${escapeHtml(rawThumb)}" alt="${title}" onload="const t=this.closest('.thumb'); if(t){ const p=this.naturalHeight>this.naturalWidth; t.classList.toggle('is-portrait',p); t.classList.toggle('is-landscape',!p); }" onerror="const t=this.closest('.thumb'); if(t){ t.classList.remove('is-portrait','is-landscape'); t.classList.add('is-empty'); } this.remove();"></div>`
				: '<div class="thumb is-empty" aria-hidden="true"></div>';

			return `
			<article class="card" data-post="${id}">
				${thumb}
				<div class="cb">
					<b>${title}</b>
					<span class="mut sm">${summary}</span>
					<span class="mut" style="font-size:12px">${dateStr} · ${commentCnt}개의 댓글</span>
				</div>
				<div class="cf">
					<span><i class="mini"></i>by ${writer}</span>
					<span>좋아요 ${likeCnt}</span>
				</div>
			</article>`;
		}).join('');
	}

	function renderPager(pageData) {
		if (!pager || !pageData) return;

		const size = Number(pageData.size) || state.size || 9;
		const totalElements = typeof pageData.totalElements === 'number'
			? pageData.totalElements
			: null;
		const computedTotalPages = totalElements !== null
			? Math.max(Math.ceil(totalElements / size), 1)
			: (typeof pageData.totalPages === 'number' ? Math.max(pageData.totalPages, 1) : 1);

		const rawPage = typeof pageData.page === 'number'
			? pageData.page
			: (typeof pageData.number === 'number' ? pageData.number + 1 : state.page);
		const current = Math.min(Math.max(rawPage, 1), computedTotalPages);
		state.page = current;

		const blockIndex = Math.floor((current - 1) / BLOCK_SIZE);
		const startPage = blockIndex * BLOCK_SIZE + 1;
		const endPage = Math.min(startPage + BLOCK_SIZE - 1, computedTotalPages);

		const prevBlockPage = Math.max(startPage - 1, 1);
		const nextBlockPage = Math.min(endPage + 1, computedTotalPages);

		const items = [];
		if (startPage > 1) {
			items.push(`<span data-page="${prevBlockPage}" title="이전 10페이지">&laquo;</span>`);
		}
		items.push(`<span data-page="${Math.max(current - 1, 1)}" title="이전 페이지">&lt;</span>`);

		for (let i = startPage; i <= endPage; i++) {
			const active = i === current ? ' class="on"' : '';
			items.push(`<span data-page="${i}"${active}>${i}</span>`);
		}

		items.push(`<span data-page="${Math.min(current + 1, computedTotalPages)}" title="다음 페이지">&gt;</span>`);
		if (endPage < computedTotalPages) {
			items.push(`<span data-page="${nextBlockPage}" title="다음 10페이지">&raquo;</span>`);
		}

		pager.innerHTML = items.join('');
	}

	function syncActiveTagBanner() {
		const chipRow = document.querySelector('.chip[data-cat]')?.parentElement;
		if (!chipRow) return;

		let tagBadge = document.getElementById('activeTagFilter');
		if (!state.tag) {
			if (tagBadge) tagBadge.remove();
			return;
		}

		if (!tagBadge) {
			tagBadge = document.createElement('button');
			tagBadge.type = 'button';
			tagBadge.id = 'activeTagFilter';
			tagBadge.className = 'chip on';
			tagBadge.style.marginLeft = 'auto';
			tagBadge.title = '태그 필터 해제';
			tagBadge.addEventListener('click', () => {
				state.tag = '';
				persistPage(1);

				const url = new URL(location.href);
				url.searchParams.delete('tag');
				history.replaceState(null, '', url.pathname + url.search);

				fetchFeed();
			});
			chipRow.appendChild(tagBadge);
		}
		tagBadge.textContent = `#${state.tag} ×`;
	}

	async function fetchFeed() {
		syncActiveTagBanner();

		const params = new URLSearchParams({
			sort: state.sort,
			page: String(state.page),
			size: String(state.size)
		});

		if (state.sort === 'popular' && state.period) {
			params.set('period', state.period);
		}
		if (state.categorySlug) {
			params.set('category', state.categorySlug);
		}
		if (state.keyword.trim()) {
			params.set('keyword', state.keyword.trim());
		}
		if (state.tag) {
			params.set('tag', state.tag);
		}

		try {
			const res = await fetch('/api/posts?' + params.toString());
			const result = await res.json();

			if (!res.ok || !result.success) {
				showToast(result.message || '게시글 목록을 불러오지 못했습니다.');
				return;
			}

			const data = result.data;
			const posts = Array.isArray(data)
				? data
				: (data?.items || data?.content || []);

			renderCards(posts);
			renderPager(data);
		} catch (err) {
			showToast('게시글 목록 조회 중 오류가 발생했습니다.');
		}
	}

	grid.addEventListener('click', (e) => {
		const card = e.target.closest('.card[data-post]');
		if (!card) return;
		const postId = card.dataset.post;
		if (!postId) return;
		persistPage(state.page);
		location.href = `/posts/${postId}`;
	});

/*	document.addEventListener('click', (e) => {
		const logoBtn = e.target.closest('header .logo[data-go="feed"], [data-reset-feed-page]');
		if(!logoBtn) return;
		sessionStorage.removeItem(FEED_PAGE_KEY);
		state.page = 1;
	});
*/
	tabs.forEach((tab) => {
		tab.addEventListener('click', () => {
			tabs.forEach((el) => el.classList.remove('on'));
			tab.classList.add('on');
			state.sort = tab.dataset.sort || 'latest';
			persistPage(1);
			fetchFeed();
		});
	});

	chips.forEach((chip) => {
		chip.addEventListener('click', () => {
			chips.forEach((el) => el.classList.remove('on'));
			chip.classList.add('on');
			const label = (chip.dataset.cat || chip.textContent || '').trim();
			state.categorySlug = CATEGORY_SLUG_MAP[label] ?? null;
			persistPage(1);
			fetchFeed();
		});
	});

	if (searchInput) {
		if (state.keyword) {
			searchInput.value = state.keyword;
		}
		searchInput.addEventListener('keydown', (e) => {
			if (e.key === 'Enter') {
				e.preventDefault();
				state.keyword = searchInput.value;
				persistPage(1);
				fetchFeed();
			}
		});
	}
	
	const headerSearchInput = document.querySelector('input[data-act="hsearch"]');
	if(headerSearchInput && state.keyword && !headerSearchInput.value){
		headerSearchInput.value = state.keyword;
	}
/*	const headerSearchInput = document.querySelector('input[data-act="hsearch"]');
	if(headerSearchInput){
		if(state.keyword && !headerSearchInput.value){
			headerSearchInput.value = state.keyword;
		}
		headerSearchInput.addEventListener('keydown', (e) => {
			if(e.key !== 'Enter') return;
			e.preventDefault();
			
			const kw = headerSearchInput.value.trim();
			persistPage(1);
			
			const isFeedPage = location.pathname === '/feed' || location.pathname === '/';
			if(!isFeedPage){
				const targetUrl = new URL('/feed', location.origin);
				if(kw) targetUrl.searchParams.set('keyword', kw);
				location.href = targetUrl.toString();
				return;
			}
			
			state.keyword = kw;
			if(searchInput) searchInput.value = kw;
			fetchFeed();
		});
	} 
*/
	document.addEventListener('keydown', (e) => {
		if(e.key !== 'Backspace') return;
		const tag = e.target?.tagName;
		const isEditable = e.target?.isContentEditable || tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT';
		
		if(isEditable) return;
		if(state.page <= 1) return;
		
		e.preventDefault();
		persistPage(1);
		fetchFeed();
	});

	if (pager) {
		pager.addEventListener('click', (e) => {
			const target = e.target.closest('[data-page]');
			if (!target) return;
			const nextPage = Number(target.dataset.page);
			if (!Number.isNaN(nextPage) && nextPage !== state.page) {
				persistPage(nextPage);
				fetchFeed();
			}
		});
	}

	window.addEventListener('pageshow', (event) => {
		if (!event.persisted) return;
		const savedPage = getInitialPage();
		if (savedPage !== state.page) {
			state.page = savedPage;
			fetchFeed();
		}
	});

	fetchFeed();
})();