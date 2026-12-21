(function () {
	const grid = document.querySelector('.grid');
	const chips = document.querySelectorAll('.chip[data-cat]');
	const tabs = document.querySelectorAll('.tab[data-sort]');
	const searchInput = document.querySelector('input.search[data-act="search"]');
	const pager = document.querySelector('.pager');
	const initialTag = (new URLSearchParams(location.search)
		.get('tag') || '')
		.replace(/^#+/, '')
		.trim()
		.toLowerCase();
		
	if (!grid) return;
	
	grid.addEventListener('click', (e) => {
		const card = e.target.closest('.card[data-post]');
		if (!card) return;
		const postId = card.dataset.post;
		if (!postId) return;
		location.href = `/posts/${postId}`;
	});	
	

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

	const state = {
		sort: 'latest',
		period: 'week',
		categorySlug: null,
		tag: initialTag,
		keyword: new URLSearchParams(location.search).get('keyword') || '',
		page: 1, // API-101 기본값 1
		size: 10
	};

	if (searchInput && state.keyword) {
		searchInput.value = state.keyword;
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
			const thumb = post.thumbnailUrl
				? `<div class="thumb"><img src="${escapeHtml(post.thumbnailUrl)}" alt="${title}"></div>`
				: '<div class="thumb">썸네일</div>';
	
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

		const totalPages = typeof pageData.totalPages === 'number'
			? Math.max(pageData.totalPages, 1)
			: 1;
		const current = typeof pageData.page === 'number'
			? pageData.page
			: state.page;
	
		const prevPage = Math.max(current - 1, 1);
		const nextPage = Math.min(current + 1, totalPages);
	
	    const items = [`<span data-page="${prevPage}">&lt;</span>`];
		for (let i = 1; i <= totalPages; i++) {
			const active = i === current ? ' class="on"' : '';
			items.push(`<span data-page="${i}"${active}>${i}</span>`);
		}
		items.push(`<span data-page="${nextPage}">&gt;</span>`);
	
		pager.innerHTML = items.join('');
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
		if(state.tag){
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
	
	function syncActiveTagBanner(){
		const chipRow = document.querySelector('.chip[data-cat]')?.parentElement;
		if(!chipRow) return;
		
		let tagBadge = document.getElementById('activeTagFilter');
		if(!state.tag){
			if(tagBadge) tagBadge.remove();
			return;
		}
		
		if(!tagBadge){
			tagBadge = document.createElement('button');
			tagBadge.type= 'button';
			tagBadge.id = 'activeTagFilter';
			tagBadge.className = 'chip on';
			tagBadge.style.marginLeft = 'auto';
			tagBadge.title = '태그 필터 해제';
			tagBadge.addEventListener('click', () => {
				state.tag = '';
				state.page = 1;
				
				const url = new URL(location.href);
				url.searchParams.delete('tag');
				history.replaceState(null, '', url.pathname + url.search);
				
				// syncActiveTagBanner();
				fetchFeed();
			});
			chipRow.appendChild(tagBadge);
		}
		tagBadge.textContent = `#${state.tag} ×`;
	}

	tabs.forEach((tab) => {
		tab.addEventListener('click', () => {
			tabs.forEach((el) => el.classList.remove('on'));
			tab.classList.add('on');
			state.sort = tab.dataset.sort || 'latest';
			state.page = 1;
			fetchFeed();
		});
	});

	chips.forEach((chip) => {
		chip.addEventListener('click', () => {
			chips.forEach((el) => el.classList.remove('on'));
			chip.classList.add('on');
			const label = (chip.dataset.cat || chip.textContent || '').trim();
			state.categorySlug = CATEGORY_SLUG_MAP[label] ?? null;
			state.page = 1;
			fetchFeed();
		});
	});

	if (searchInput) {
		searchInput.addEventListener('keydown', (e) => {
			if (e.key === 'Enter') {
				e.preventDefault();
				state.keyword = searchInput.value;
				state.page = 1;
				fetchFeed();
			}
		});
	}

	if (pager) {
		pager.addEventListener('click', (e) => {
			const target = e.target.closest('[data-page]');
			if (!target) return;
			const nextPage = Number(target.dataset.page);
			if (!Number.isNaN(nextPage) && nextPage !== state.page) {
				state.page = nextPage;
				fetchFeed();
			}
		});
	}

	fetchFeed();
})();