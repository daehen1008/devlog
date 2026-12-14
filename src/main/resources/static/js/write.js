document.addEventListener("DOMContentLoaded", () => {
    
	const titleInput = document.getElementById("wtitle");
    const bodyTextarea = document.getElementById("wbody");
    const previewTitle = document.getElementById("pvt");
    const previewBody = document.getElementById("pvb");

    const categorySelect = document.querySelector("select.in");
    const thumbnailInput = document.querySelector('input[aria-label="썸네일 이미지 URL"]');
    const summaryTextarea = document.querySelector('textarea[placeholder*="요약"]');

    const draftBtn = document.querySelector('[data-act="draft"]');
    const publishBtn = document.querySelector('[data-act="publish"]');
    const exitBtn = document.querySelector('[data-go="myposts"]');

	const editPostId = new URLSearchParams(window.location.search).get("postId");
	const isEditMode = Boolean(editPostId && /^\d+$/.test(editPostId));
	
	async function loadPostforEdit(postId){
		const token = sessionStorage.getItem("accessToken") || localStorage.getItem("accessToken") || localStorage.getItem("token");
		const headers = {};
		if(token) {
			headers["Authorization"] = `Bearer ${token}`;
		}
		try{
			const response = await fetch(`/api/posts/${postId}`, {
			                method: "GET",
			                headers,
			                credentials: "include"
			});
			
			const result = await response.json().catch(() => null);
			if (!response.ok || !result?.data){
				alert(result?.message || "기존 게시글을 불러오지 못했습니다.");
				return;
			}
			
			const post = result.data;
			if(titleInput) titleInput.value = post.title ?? "";
			if(bodyTextarea) bodyTextarea.value = (post.content ?? "").trim();
			if(summaryTextarea) summaryTextarea.value = post.summary ?? "";
			if(thumbnailInput) thumbnailInput.value = post.thumbnailUrl ?? "";
			
			// 카테고리 select 값 매칭 (categoryId 또는 category.id 기준)
			const targetCategoryId = post.categoryId ?? post.category?.id;
			if(categorySelect && targetCategoryId != null){
				categorySelect.value = String(targetCategoryId);
			}
			syncPreview();
		}catch(error){
			console.error("기존 게시글 조회 오류:",error);
			alert("게시글 정보를 불러오는 중 오류가 발생했습니다.");
		}
	}
	
	
    // 처음 진입 시 예시 본문 앞뒤 공백 정리 및 미리보기 동기화
    if (bodyTextarea && bodyTextarea.value) { bodyTextarea.value = bodyTextarea.value.trim(); }

	const previewBars = document.querySelectorAll(".bar, .pv-bar, .preview-bar");
	const previewThumbWrap = document.getElementById("pvthumbWrap");
	const previewThumb = document.getElementById("pvthumb");
	
	function syncPreview() {
		if (previewTitle) { previewTitle.textContent = titleInput?.value.trim() || "제목"; }
		if (previewBody) { previewBody.textContent = bodyTextarea?.value || ""; }
		const hasBody = (bodyTextarea?.value || "").trim().length > 0;
		
		previewBars.forEach((bar) => {
			bar.style.display = hasBody ? "none" : "";
		});
		
		const thumbUrl = thumbnailInput?.value.trim() || "";
		if(previewThumbWrap && previewThumb) {
			if(thumbUrl){
				previewThumb.src = thumbUrl;
				previewThumbWrap.style.display = "block";
			}else{
				previewThumb.removeAttribute("src");
				previewThumbWrap.style.display = "none";
			}
		}
	}
	
	if(previewThumb && previewThumbWrap){
		previewThumb.addEventListener("error", () => {
			previewThumbWrap.style.display = "none";
		});
	}

    titleInput?.addEventListener("input", syncPreview);
    bodyTextarea?.addEventListener("input", syncPreview);
	summaryTextarea?.addEventListener("input", syncPreview);
	thumbnailInput?.addEventListener("input", syncPreview);
	
    function getCategoryId() {
        const raw = categorySelect?.value;
        if (!raw || raw === "카테고리 선택") { return null; }
        const parsed = Number(raw);
        return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
    }

    function buildPayload(status) {
        const title = titleInput?.value.trim() ?? "";
        const content = bodyTextarea?.value ?? "";
        const summaryRaw = summaryTextarea?.value.trim() ?? "";
        const thumbnailRaw = thumbnailInput?.value.trim() ?? "";

        return {
            categoryId: getCategoryId(),
            title,
            content: content.trim() === "" ? null : content,
            summary: summaryRaw === "" ? null : summaryRaw,
            thumbnailUrl: thumbnailRaw === "" ? null : thumbnailRaw,
            status
        };
    }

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

		const token = sessionStorage.getItem("accessToken") || localStorage.getItem("accessToken") || localStorage.getItem("token");
		const headers = { "Content-Type": "application/json" };
		
		if (token) { headers["Authorization"] = `Bearer ${token}`; }
		
		const url = isEditMode ? `/api/posts/${editPostId}` : "/api/posts";
		const method = isEditMode ? "PUT" : "POST";

		try {
			const response = await fetch(url, {
				method,
				headers,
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
	
	if (isEditMode){
		if(publishBtn) publishBtn.textContent = "수정 완료";
		loadPostforEdit(editPostId);
	}else{
		syncPreview();
	}
});