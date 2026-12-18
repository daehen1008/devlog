document.addEventListener("DOMContentLoaded", async () => {
	
	const titleInput = document.getElementById("wtitle");
	const bodyTextarea = document.getElementById("wbody");
	const previewTitle = document.getElementById("pvt");
	const previewBody = document.getElementById("pvb");

	const tagChipsEl = document.getElementById("tagChips");
	const tagInput = document.getElementById("tagInput");
	const categorySelect = document.getElementById("categorySelect") || document.querySelector("select.in");
	const thumbnailInput = document.getElementById("thumbnailInput") || document.querySelector('input[aria-label="썸네일 이미지 URL"]');
	const summaryTextarea = document.getElementById("summaryInput") || document.querySelector('textarea[placeholder*="요약"]');

	const draftBtn = document.querySelector('[data-act="draft"]');
	const publishBtn = document.querySelector('[data-act="publish"]');
	const exitBtn = document.querySelector('[data-go="myposts"]');

	/**
	 * 게시글 수정 모드 확인
	 *
	 * /write             → 새 글 작성
	 * /write/10          → 게시글 수정
	 * /write?postId=10   → 게시글 수정
	 *
	 * PathVariable 방식 우선 적용
	 */
	const pathMatch = window.location.pathname.match(
	    /^\/write\/(\d+)\/?$/
	);

	const queryPostId = new URLSearchParams(
	    window.location.search
	).get("postId");

	// 수정할 게시글 번호
	const editPostId = pathMatch
	    ? pathMatch[1]
	    : queryPostId;

	// 수정 모드 여부
	const isEditMode = Boolean(
	    editPostId && /^[1-9]\d*$/.test(editPostId)
	);

	// 잘못된 수정 주소에서 새 글이 생성되는 문제 방지
	if ((pathMatch || queryPostId !== null) && !isEditMode) {

	    alert("올바르지 않은 게시글 번호입니다.");

	    window.location.replace("/my/posts");

	    return;
	}
	
	const MAX_TAGS = 10;
	const MAX_TAG_LENGTH = 20;
	const MAX_SUMMARY_LENGTH = 100;
	
	let tags = [];
	
	// getAuthHeaders
	function getAuthHeaders(includeJson = true) {
		const token = sessionStorage.getItem("accessToken") || localStorage.getItem("accessToken") || localStorage.getItem("token");
		const headers = {};
		if (includeJson) {
			headers["Content-Type"] = "application/json";
		}
		if (token) {
			headers["Authorization"] = `Bearer ${token}`;
		}
		return headers;
	}
	// normalizeTag
	function normalizeTag(raw) {
		return String(raw || "")
			.replace(/^#+/, "")
			.trim()
			.slice(0, MAX_TAG_LENGTH);
	}
	// renderTags
	function renderTags() {
		if (!tagChipsEl) return;
		tagChipsEl.innerHTML = "";

		tags.forEach((tag, idx) => {
			const chip = document.createElement("span");
			chip.className = "chip";
			chip.style.display = "inline-flex";
			chip.style.alignItems = "center";
			chip.style.gap = "4px";
			chip.style.cursor = "pointer";
			chip.title = "클릭하면 태그 삭제";
			chip.textContent = `#${tag} ×`;

			chip.addEventListener("click", () => {
				tags.splice(idx, 1);
				renderTags();
			});

			tagChipsEl.appendChild(chip);
		});
	}
	// addTagFromInput
	function addTagFromInput() {
		if (!tagInput) return;
		const parts = tagInput.value.split(/[,\n]/);
		for (const part of parts) {
			const clean = normalizeTag(part);
			if (!clean) continue;
			if (tags.includes(clean)) continue;
			if (tags.length >= MAX_TAGS) {
				alert(`태그는 최대 ${MAX_TAGS}개까지 입력할 수 있습니다.`);
				break;
			}
			tags.push(clean);
		}
		tagInput.value = "";
		renderTags();
	}

	tagInput?.addEventListener("keydown", (e) => {
		if (e.key === "Enter" || e.key === ",") {
			e.preventDefault();
			addTagFromInput();
		} else if (e.key === "Backspace" && !tagInput.value && tags.length > 0) {
			tags.pop();
			renderTags();
		}
	});

	tagInput?.addEventListener("blur", () => {
		if (tagInput.value.trim()) {
			addTagFromInput();
		}
	});
	// loadCategories
	async function loadCategories() {
		if (!categorySelect) return;
		try {
			// 실제 카테고리 목록 조회 엔드포인트 경로에 맞게 확인하세요.
			const response = await fetch("/api/categories", {
				method: "GET",
				headers: getAuthHeaders(false),
				credentials: "include"
			});
			const result = await response.json().catch(() => null);
			const list = Array.isArray(result?.data)
				? result.data
				: Array.isArray(result?.data?.content)
					? result.data.content
					: Array.isArray(result)
						? result
						: [];

			categorySelect.innerHTML = `<option value="">카테고리 선택</option>`;
			list.forEach((cat) => {
				const catId = cat?.categoryId ?? cat?.id;
				if (catId == null) return;
				const option = document.createElement("option");
				option.value = String(catId);
				option.textContent = cat.name ?? cat.categoryName ?? cat.slug ?? `카테고리 ${catId}`;
				categorySelect.appendChild(option);
			});
		} catch (error) {
			console.error("카테고리 목록 조회 오류:", error);
		}
	}
	// loadPostforEdit
	async function loadPostforEdit(postId) {
		try {
			const response = await fetch(`/api/posts/${postId}`, {
				method: "GET",
				headers: getAuthHeaders(false),
				credentials: "include"
			});
			
			const result = await response.json().catch(() => null);
			if (!response.ok || !result?.data) {
				alert(result?.message || "기존 게시글을 불러오지 못했습니다.");
				return;
			}

			const post = result.data;
			if (titleInput) titleInput.value = post.title ?? "";
			if (bodyTextarea) bodyTextarea.value = (post.content ?? "").trim();
			if (summaryTextarea) summaryTextarea.value = post.summary ?? "";
			if (thumbnailInput) thumbnailInput.value = post.thumbnailUrl ?? "";

			if (Array.isArray(post.tags)) {
				tags = post.tags
					.map((t) => normalizeTag(typeof t === "string" ? t : t?.name))
					.filter(Boolean)
					.slice(0, MAX_TAGS);
				renderTags();
			}

			const targetCategoryId = post.categoryId ?? post.category?.id;
			if (categorySelect && targetCategoryId != null) {
				const targetValue = String(targetCategoryId);
				const hasOption = Array.from(categorySelect.options).some((opt) => opt.value === targetValue);

				if (!hasOption) {
					const option = document.createElement("option");
					option.value = targetValue;
					option.textContent = post.categoryName || `카테고리 #${targetCategoryId}`;
					option.dataset.inactive = "true";
					const placeholderOption = categorySelect.querySelector('option[value=""]');
					if(placeholderOption?.nextSibling){
						categorySelect.insertBefore(option,placeholderOption.nextSibling);
					}else{
						categorySelect.appendChild(option);				
					}
				}
				categorySelect.value = targetValue;
			}
			
			syncPreview();
		} catch (error) {
			console.error("기존 게시글 조회 오류:", error);
			alert("게시글 정보를 불러오는 중 오류가 발생했습니다.");
		}
	}

	if (bodyTextarea && bodyTextarea.value) {
		bodyTextarea.value = bodyTextarea.value.trim();
	}

	const previewBars = document.querySelectorAll(".bar, .pv-bar, .preview-bar");
	const previewThumbWrap = document.getElementById("pvthumbWrap");
	const previewThumb = document.getElementById("pvthumb");

	// syncPreview
	function syncPreview() {
		if (previewTitle) {
			previewTitle.textContent = titleInput?.value.trim() || "제목";
		}
		if (previewBody) {
			previewBody.textContent = bodyTextarea?.value || "";
		}
		const hasBody = (bodyTextarea?.value || "").trim().length > 0;

		previewBars.forEach((bar) => {
			bar.style.display = hasBody ? "none" : "";
		});

		const thumbUrl = thumbnailInput?.value.trim() || "";
		if (previewThumbWrap && previewThumb) {
			if (thumbUrl) {
				previewThumb.src = thumbUrl;
				previewThumbWrap.style.display = "block";
			} else {
				previewThumb.removeAttribute("src");
				previewThumbWrap.style.display = "none";
			}
		}
	}

	if (previewThumb && previewThumbWrap) {
		previewThumb.addEventListener("error", () => {
			previewThumbWrap.style.display = "none";
		});
	}

	titleInput?.addEventListener("input", syncPreview);
	bodyTextarea?.addEventListener("input", syncPreview);
	summaryTextarea?.addEventListener("input", syncPreview);
	thumbnailInput?.addEventListener("input", syncPreview);

	// getCategoryId
	function getCategoryId() {
		const raw = categorySelect?.value;
		if (!raw || raw === "카테고리 선택") {
			return null;
		}
		const parsed = Number(raw);
		return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
	}
	// generateSummaryFromContent
	function generateSummaryFromContent(content) {
		const plain = String(content || "")
			.replace(/```[\s\S]*?```/g, " ")
			.replace(/`([^`]+)`/g, "$1")
			.replace(/[#>*_~\-]+/g, " ")
			.replace(/\s+/g, " ")
			.trim();
		if (!plain) return null;
		return plain.length > MAX_SUMMARY_LENGTH
			? `${plain.slice(0, MAX_SUMMARY_LENGTH - 1).trim()}…`
			: plain;
	}
	// buildPayload
	function buildPayload(status) {
		if (tagInput?.value.trim()) {
			addTagFromInput();
		}

		const title = titleInput?.value.trim() ?? "";
		const content = bodyTextarea?.value ?? "";
		const summaryRaw = summaryTextarea?.value.trim() ?? "";
		const thumbnailRaw = thumbnailInput?.value.trim() ?? "";

		const resolvedSummary = summaryRaw !== ""
			? summaryRaw.slice(0, MAX_SUMMARY_LENGTH)
			: generateSummaryFromContent(content);

		return {
			categoryId: getCategoryId(),
			title,
			content: content.trim() === "" ? null : content,
			summary: resolvedSummary,
			thumbnailUrl: thumbnailRaw === "" ? null : thumbnailRaw,
			tags,
			status
		};
	}
	// submitPost
	async function submitPost(status) {
		const payload = buildPayload(status);

		if (!payload.title) {
			alert("제목을 입력해 주세요.");
			titleInput?.focus();
			return;
		}

		if (status === "PUBLISHED") {
			if (!payload.categoryId) {
				alert("카테고리를 선택해 주세요.");
				categorySelect?.focus();
				return;
			}
			if (!payload.content) {
				alert("본문을 입력해 주세요.");
				bodyTextarea?.focus();
				return;
			}
		}

		const url = isEditMode ? `/api/posts/${editPostId}` : "/api/posts";
		const method = isEditMode ? "PUT" : "POST";

		try {
			const response = await fetch(url, {
				method,
				headers: getAuthHeaders(true),
				credentials: "include",
				body: JSON.stringify(payload)
			});

			const result = await response.json().catch(() => null);

			if (!response.ok) {
				const message = result?.message || `글 저장에 실패했습니다. (${response.status})`;
				alert(message);
				return;
			}

			const savedId = result?.data?.id ?? result?.id ?? editPostId;
			alert(
				isEditMode
					? "게시글이 수정되었습니다."
					: status === "PUBLISHED"
						? "게시글이 발행되었습니다."
						: "임시저장되었습니다."
			);

			if (status === "PUBLISHED" && savedId) {
				window.location.href = `/posts/${savedId}`;
			} else {
				window.location.href = "/";
			}
		} catch (error) {
			console.error("글 저장 요청 오류:", error);
			alert("네트워크 오류가 발생했습니다.");
		}
	}

	draftBtn?.addEventListener("click", () => submitPost("DRAFT"));
	publishBtn?.addEventListener("click", () => submitPost("PUBLISHED"));

	exitBtn?.addEventListener("click", () => {
		window.location.href = "/";
	});

	await loadCategories();
	renderTags();

	if (isEditMode) {
		if (publishBtn) publishBtn.textContent = "수정 완료";
		await loadPostforEdit(editPostId);
	} else {
		syncPreview();
	}
	
	const uploadBtn = document.getElementById('tempUploadBtn');
	if(!uploadBtn) return;
	
	uploadBtn.addEventListener('click', async ()=> {
		const input = document.getElementById('tempFileInput');
		const resultEl = document.getElementById('tempUploadResult');
		
		if(!input?.files?.length){
			if(resultEl) resultEl.textContent = '파일을 먼저 선택해 주세요.';
			return;
		}
		
		const token = sessionStorage.getItem('accessToken') || localStorage.getItem('accessToken') || localStorage.getItem('token');
		const formData = new FormData();
		formData.append('file', input.files[0]);
		
		const headers = {};
		if(token) headers['Authorization'] = `Bearer ${token}`;
		
		try{
			const res = await fetch('/api/files', {
				method: 'POST',
				headers,
				body: formData,
				credentials: 'include'
			});
			const data = await res.json().catch(() => null);
			
			if(!res.ok || data?.success === false){
				if(resultEl){
					resultEl.textContent = data?.message || `업로드 실패 (${res.status})`;
				}
				return;
			}
			
			const uploadedUrl = data?.fileUrl ?? data?.data?.fileUrl ?? data?.url ?? data?.data?.url ?? "";
			if(uploadedUrl && thumbnailInput){
				thumbnailInput.value = uploadedUrl;
				syncPreview();
			}
			if(resultEl) resultEl.textContent = uploadedUrl ? '업로드 완료' : '';
			
		}catch(err){
			if(resultEl) resultEl.textContent = '요청 실패: ' + err.message;
		}
	});
});