document.addEventListener("DOMContentLoaded", () => {
	const username = extractUsernameFromPath();
	if (!username) {
		return;
	}

	let allPosts = [];
	let selectedTag = "";

	loadBlogInfo(username);
	loadBlogPosts(username, selectedTag);

	function extractUsernameFromPath() {
		const path = decodeURIComponent(window.location.pathname || "");
		const match = path.match(/^\/@?([^/?#]+)/);
		return match ? match[1] : "";
	}

	async function loadBlogInfo(targetUsername) {
		try {
			const res = await fetch(`/api/blogs/${encodeURIComponent(targetUsername)}`);
			const json = await res.json();
			if (!res.ok || !json.success || !json.data) {
				throw new Error(json.message || "블로그 정보를 불러오지 못했습니다.");
			}
			renderProfile(json.data);
			renderTags(json.data);
		} catch (err) {
			console.error(err);
		}
	}

	function renderProfile(data) {
		const nicknameEl = document.getElementById("blogNickname");
		const usernameEl = document.getElementById("blogUsername");
		const bioEl = document.getElementById("blogBio");
		const imgEl = document.getElementById("blogProfileImg");
		const fallbackEl = document.getElementById("blogProfileFallback");

		if (nicknameEl) nicknameEl.textContent = data.nickname ?? data.username;
		if (usernameEl) usernameEl.textContent = `@${data.username}`;
		if (bioEl) bioEl.textContent = data.bio ?? "";

		if (imgEl && fallbackEl) {
			if (data.profileImageUrl) {
				imgEl.src = data.profileImageUrl;
				imgEl.style.display = "";
				fallbackEl.style.display = "none";
			} else {
				imgEl.removeAttribute("src");
				imgEl.style.display = "none";
				fallbackEl.style.display = "";
			}
		}
	}

	function renderTags(data) {
		const tagListEl = document.getElementById("blogTagList");
		if (!tagListEl) return;

		const tags = Array.isArray(data.tags) ? data.tags : [];
		tagListEl.innerHTML = "";

		const allItem = createTagElement("", `전체보기 (${data.postCount ?? 0})`, selectedTag === "");
		tagListEl.appendChild(allItem);

		tags.forEach((tag) => {
			const item = createTagElement(tag.name, `${tag.name} (${tag.count})`, selectedTag === tag.name);
			tagListEl.appendChild(item);
		});
	}

	function createTagElement(tagName, label, isActive) {
		const div = document.createElement("div");
		div.style.padding = "4px 0";
		div.style.cursor = "pointer";
		div.style.fontWeight = isActive ? "700" : "400";
		div.dataset.tag = tagName;
		div.textContent = label;

		div.addEventListener("click", () => {
			selectedTag = tagName;
			updateTagActiveStyle();
			// 서버 getFeed가 tag 파라미터를 처리하면 서버 조회로 바로 필터링 가능
			loadBlogPosts(username, selectedTag);
		});
		return div;
	}

	function updateTagActiveStyle() {
		const tagListEl = document.getElementById("blogTagList");
		if (!tagListEl) return;

		tagListEl.querySelectorAll("[data-tag]").forEach((el) => {
			el.style.fontWeight = el.dataset.tag === selectedTag ? "700" : "400";
		});
	}

	async function loadBlogPosts(targetUsername, tag = "") {
		try {
			const params = new URLSearchParams({
				username: targetUsername,
				page: "1",
				size: "20"
			});
			if (tag) {
				params.set("tag", tag);
			}

			const res = await fetch(`/api/posts?${params.toString()}`);
			const json = await res.json();

			if (!res.ok || !json.success || !json.data) {
				throw new Error(json.message || "글 목록을 불러오지 못했습니다.");
			}

			allPosts = Array.isArray(json.data.content)
				? json.data.content
				: (Array.isArray(json.data.items) ? json.data.items : []);

			renderPosts(allPosts);
		} catch (err) {
			console.error(err);
		}
	}

	function renderPosts(posts) {
		const listEl = document.getElementById("blogPostList");
		if (!listEl) return;

		if (!posts.length) {
			listEl.innerHTML = `<p class="mut">표시할 게시글이 없습니다.</p>`;
			return;
		}

		listEl.innerHTML = posts.map((post) => {
			const id = post.id ?? "";
			const title = escapeHtml(post.title ?? "");
			const summary = escapeHtml(post.summary ?? "");
			const thumbUrl = post.thumbnailUrl || "";
			const tags = Array.isArray(post.tags) ? post.tags : [];
			const chipsHtml = tags
				.map((t) => `<span class="chip">#${escapeHtml(typeof t === "string" ? t : (t.name ?? ""))}</span>`)
				.join("");

			const dateText = escapeHtml(formatDate(post.publishedAt));
			const commentCount = post.commentCnt ?? 0;
			const likeCount = post.likeCnt ?? 0;

			const thumbHtml = thumbUrl
				? `<div class="thumb" style="border-radius:8px;overflow:hidden"><img src="${escapeAttribute(thumbUrl)}" alt="${title}" style="width:100%;height:100%;object-fit:cover"></div>`
				: `<div class="thumb" style="border-radius:8px">썸네일</div>`;

			return `
				<article style="cursor:pointer;padding-bottom:28px;border-bottom:1px solid var(--line)" data-post="${escapeAttribute(String(id))}">
					${thumbHtml}
					<h2 style="margin:14px 0 6px">${title}</h2>
					<p class="mut" style="margin:0 0 8px">${summary}</p>
					<div class="row">${chipsHtml}</div>
					<p class="mut sm">${dateText}${dateText ? " · " : ""}${commentCount}개의 댓글 · 좋아요 ${likeCount}</p>
				</article>`;
		}).join("");

		listEl.querySelectorAll("article[data-post]").forEach((article) => {
			article.addEventListener("click", () => {
				const postId = article.dataset.post;
				if (postId) {
					window.location.href = `/posts/${encodeURIComponent(postId)}`;
				}
			});
		});
	}

	function formatDate(value) {
		if (!value) return "";
		const date = new Date(value);
		if (Number.isNaN(date.getTime())) return String(value);
		const yyyy = date.getFullYear();
		const mm = String(date.getMonth() + 1).padStart(2, "0");
		const dd = String(date.getDate()).padStart(2, "0");
		return `${yyyy}.${mm}.${dd}`;
	}

	function escapeHtml(str) {
		return String(str)
			.replace(/&/g, "&amp;")
			.replace(/</g, "&lt;")
			.replace(/>/g, "&gt;")
			.replace(/"/g, "&quot;")
			.replace(/'/g, "&#39;");
	}

	function escapeAttribute(str) {
		return escapeHtml(str);
	}
});