// 일반 댓글을 페이지 단위로 조회하고 각 댓글 아래에 답글을 표시한다.
async function loadComments(
	postId,
	submitComment,
	getAuthHeaders,
	showToast,
	deleteComment,
	updateComment,
	page = 1,
	goToLastPage = false
) {
	const url = `/api/posts/${postId}/comments?page=${page}&size=20`;

	const res = await fetch(url, {
		headers: getAuthHeaders()
	});
	const result = await res.json();

	if (!res.ok || !result.success) {
		showToast(result.message || "댓글 목록을 불러오지 못했습니다.");
	    return;
	}
	
	const comments = result.data.content;

	// 일반 댓글을 등록하거나 삭제로 현재 페이지가 사라지면 마지막 페이지를 다시 조회한다.
	const lastPage = Math.max(result.data.totalPages, 1);

	if (page > lastPage || (goToLastPage && page < lastPage)) {
		return loadComments(postId, submitComment, getAuthHeaders, showToast, deleteComment, updateComment, lastPage);
	}

	const commentList = document.getElementById("commentList");
	const commentPagination = document.getElementById("commentPagination");

	commentList.replaceChildren();
	commentPagination.replaceChildren();

	// 일반 댓글과 대댓글에 같은 수정 폼을 사용한다.
	function addEditControls(comment, commentItem) {
		if (comment.isOwner && !comment.deleted) {
			const editBtn = document.createElement("button");
			editBtn.className = "link";
			editBtn.textContent = "수정";
			commentItem.append(" ", editBtn);

			const editInput = document.createElement("textarea");
			editInput.className = "in";
			editInput.value = comment.content;
			editInput.hidden = true;
			commentItem.appendChild(editInput);

			const editSubmitBtn = document.createElement("button");
			editSubmitBtn.className = "btn";
			editSubmitBtn.textContent = "수정 완료";
			editSubmitBtn.hidden = true;
			commentItem.appendChild(editSubmitBtn);

			editBtn.addEventListener('click', (event) => {
				event.stopPropagation();

				editInput.hidden = !editInput.hidden;
				editSubmitBtn.hidden = editInput.hidden;

				// 수정을 취소하면 작성 중이던 내용을 원래 댓글로 되돌린다.
				if (editInput.hidden) {
					editInput.value = comment.content;
				}

				editBtn.textContent = editInput.hidden ? "수정" : "취소";
			});

			editSubmitBtn.addEventListener('click', async (event) => {
				event.stopPropagation();

				const content = editInput.value.trim();
				const commentId = comment.commentId;
				await updateComment(commentId, content, editSubmitBtn, result.data.page);
			});
		}
	}

	for (const comment of comments) {
		const commentItem = document.createElement("div");
		commentItem.className = "cm";
		commentItem.textContent = comment.content;

		// 삭제된 부모 댓글은 대댓글이 남아 있어도 작성자 정보가 없다.
		if (comment.writer !== null) {
			const writerName = document.createElement("strong");
			writerName.textContent = comment.writer.nickname;
			commentItem.prepend(writerName, " ");
		}

		const createdAt = document.createElement("time");
		createdAt.textContent = comment.createdAt.slice(0, 10);
		commentItem.append(" ", createdAt);
		addEditControls(comment, commentItem);

		// 글 작성자와 관리자도 삭제할 수 있으므로 서버가 내려준 권한을 사용한다.
		if (comment.canDelete) {
			const deleteBtn = document.createElement("button");
			deleteBtn.className = "link red";
			deleteBtn.textContent = "삭제";
			commentItem.append(" ", deleteBtn);

			deleteBtn.addEventListener('click', async (event) => {
				event.stopPropagation();

				const commentId = comment.commentId;
				await deleteComment(commentId, deleteBtn, result.data.page);
			});
		}

		// 답글은 삭제되지 않은 일반 댓글에만 한 단계까지 달 수 있다.
		if (!comment.deleted) {
			const replyBtn = document.createElement("button");
			replyBtn.className = "link";
			replyBtn.textContent = "답글 달기";
			commentItem.append(" ", replyBtn);

			const replyInput = document.createElement("textarea");
			replyInput.className = "in";
			replyInput.placeholder = "답글을 작성하세요.";
			replyInput.hidden = true;
			commentItem.appendChild(replyInput);

			const replySubmitBtn = document.createElement("button");
			replySubmitBtn.className = "btn";
			replySubmitBtn.textContent = "답글 등록";
			replySubmitBtn.hidden = true;
			commentItem.appendChild(replySubmitBtn);

			replyBtn.addEventListener('click', (event) => {
				event.stopPropagation();

				replyInput.hidden = !replyInput.hidden;
				replySubmitBtn.hidden = replyInput.hidden;
				replyBtn.textContent = replyInput.hidden ? "답글 달기" : "취소";
			});

			replySubmitBtn.addEventListener('click', async (event) => {
				event.stopPropagation();

				const parentId = comment.commentId;
				await submitComment(replyInput, replySubmitBtn, parentId, result.data.page);
			});
		}

		const replies = comment.replies;

		for (const reply of replies) {
			const replyItem = document.createElement("div");
			replyItem.textContent = reply.content;
			replyItem.className = "cm reply";

			if (reply.writer !== null) {
				const writerName = document.createElement("strong");
				writerName.textContent = reply.writer.nickname;
				replyItem.prepend(writerName, " ");
			}

			const createdAt = document.createElement("time");
			createdAt.textContent = reply.createdAt.slice(0, 10);
			replyItem.append(" ", createdAt);
			addEditControls(reply, replyItem);

			if (reply.canDelete) {
				const replyDeleteBtn = document.createElement("button");
				replyDeleteBtn.className = "link red";
				replyDeleteBtn.textContent = "삭제";
				replyItem.append(" ", replyDeleteBtn);

				replyDeleteBtn.addEventListener('click', async (event) => {
					event.stopPropagation();
					await deleteComment(reply.commentId, replyDeleteBtn, result.data.page);
				});
			}

			commentItem.appendChild(replyItem);
		}

		commentList.appendChild(commentItem);
	}

	const prevBtn = document.createElement("button");
	prevBtn.className = "btn sec";
	prevBtn.textContent = "이전";
	prevBtn.disabled = result.data.page === 1;
	commentPagination.append(" ", prevBtn);

	const nextBtn = document.createElement("button");
	nextBtn.className = "btn sec";
	nextBtn.textContent = "다음";
	nextBtn.disabled = !result.data.hasNext;
	commentPagination.append(" ", nextBtn);

	prevBtn.addEventListener('click', async (event) => {
		event.stopPropagation();

		const prevPage = result.data.page - 1;

		await loadComments(postId, submitComment, getAuthHeaders, showToast, deleteComment, updateComment, prevPage);
	});

	nextBtn.addEventListener('click', async (event) => {
		event.stopPropagation();

		const nextPage = result.data.page + 1;

		await loadComments(postId, submitComment, getAuthHeaders, showToast, deleteComment, updateComment, nextPage);
	});
}

function initCommentForm(postId, getToken, getAuthHeaders, showToast, changeCommentCount) {
	const commentInput = document.getElementById("cmtxt");
	const commentBtn = document.querySelector('[data-act="addcm"]');

	async function submitComment(input, button, parentId, currentPage) {
		if (!getToken()) {
			showToast("로그인 후 이용해주세요.");
			return;
		}

		const content = input.value.trim();

		if (content === "") {
			showToast("댓글 내용을 입력해주세요.");
			return;
		}

		const url = `/api/posts/${postId}/comments`;

		const requestBody = {
			content: content,
			parentId: parentId
		};

		const body = JSON.stringify(requestBody);

		button.disabled = true;
		try {
			const res = await fetch(url, {
				method: "POST",
				headers: getAuthHeaders(true),
				body: body
			});
			const result = await res.json();

			if (!res.ok || !result.success) {
				showToast(result.message);
				return;
			}

			input.value = "";

			changeCommentCount(1);

			// 등록순 정렬이므로 일반 댓글은 마지막 페이지로 이동하고 답글은 현재 페이지를 유지한다.
			const goToLastPage = parentId === null;

			await loadComments(
				postId, submitComment, getAuthHeaders, showToast, deleteComment, updateComment,
				currentPage, goToLastPage
			);
		} catch (error) {
			showToast("요청 결과를 확인하지 못했습니다. 새로고침 후 확인해주세요.");
		} finally {
			button.disabled = false;
		}
	}

	async function deleteComment(commentId, button, currentPage) {
		const confirmed = confirm("댓글을 삭제하시겠습니까?");
		if (!confirmed) {
			return;
		}

		const url = `/api/comments/${commentId}`;

		button.disabled = true;
		try {
			const res = await fetch(url, {
				method: "DELETE",
				headers: getAuthHeaders()
			});
			const result = await res.json();

			if (!res.ok || !result.success) {
				showToast(result.message);
				return;
			}

			changeCommentCount(-1);

			await loadComments(postId, submitComment, getAuthHeaders, showToast, deleteComment, updateComment, currentPage);
		} catch (error) {
			showToast("삭제 결과를 확인하지 못했습니다. 새로고침해 주세요");
		} finally {
			button.disabled = false;
		}
	}

	async function updateComment(commentId, content, button, currentPage) {
		if (content === "") {
			showToast("댓글 내용을 입력해주세요.");
			return;
		}

		const url = `/api/comments/${commentId}`;

		const requestBody = {
			content: content,
		};

		const body = JSON.stringify(requestBody);

		button.disabled = true;
		try {
			const res = await fetch(url, {
				method: "PATCH",
				headers: getAuthHeaders(true),
				body: body
			});
			const result = await res.json();

			if (!res.ok || !result.success) {
				showToast(result.message);
				return;
			}

			await loadComments(postId, submitComment, getAuthHeaders, showToast, deleteComment, updateComment, currentPage);
		} catch (error) {
			showToast("수정 결과를 확인하지 못했습니다. 새로고침해 주세요");
		} finally {
			button.disabled = false;
		}
	}

	commentBtn.addEventListener('click', async (event) => {
		event.stopPropagation();
		await submitComment(commentInput, commentBtn, null);
	});

	loadComments(postId, submitComment, getAuthHeaders, showToast, deleteComment, updateComment);
}
