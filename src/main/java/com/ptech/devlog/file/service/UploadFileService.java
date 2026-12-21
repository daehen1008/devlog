package com.ptech.devlog.file.service;

import com.ptech.devlog.file.entity.UploadFile;
import com.ptech.devlog.file.repository.UploadFileRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.member.entity.Member;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class UploadFileService {
	
	private static final long MAX_FILE_SIZE = 5L * 1024 * 1024; // 5MB
	private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg","jpeg","png","gif","webp");
	private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg","image/png","image/gif","image/webp");
	
	
	private final UploadFileRepository uploadFileRepository;
	
	@Value("${file.upload-dir}")
	private String uploadDir;
	
	@Transactional
	public UploadFile store(MultipartFile file, Member uploader) throws IOException {
		
		// 1. 빈파일 검사
		if(file == null || file.isEmpty()) {
			throw new BusinessException(ErrorCode.INVALID_INPUT);
		}
		
		// 2. 파일 크기 검사 (5MB 이하)
		if(file.getSize() > MAX_FILE_SIZE) {
			throw new BusinessException(ErrorCode.FILE_SIZE_EXCEEDED);
		}
		
		// 3. 확장자 및 MIME 타입 검사 (JPG,PNG,GIF,WEBP만)
		String originalName = file.getOriginalFilename();
		String extension = extractExtension(originalName);
		String contentType = file.getContentType() != null
				? file.getContentType().toLowerCase(Locale.ROOT)
				: "";
		
		boolean extensionOk = ALLOWED_EXTENSIONS.contains(extension);
		boolean contentTypeOk = contentType.isBlank() || "application/octet-stream".equals(contentType) || ALLOWED_CONTENT_TYPES.contains(contentType);

		if(!extensionOk || !contentTypeOk) {
			throw new BusinessException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
		}
		
		// 4. 저장 루트 디렉토리 준비 (없으면 자동 생성)
		Path rootPath = Path.of(uploadDir);
		Files.createDirectories(rootPath);
		
		// 5. UUID 기반 저장 파일명 생성 (덮어쓰기 방지)
		String storedName = UUID.randomUUID() + "." + extension;
		
		// 6. 로컬 디스크 저장
		Path targetPath = rootPath.resolve(storedName).normalize();
		Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
		
		// 7. DB에 기록
		String fileUrl = "/uploads/" + storedName;
		
		UploadFile uploadFile = UploadFile.builder()
			.uploader(uploader)
			.originalName(originalName != null ? originalName : storedName)
			.storedName(storedName)
			.fileUrl(fileUrl)
			.fileSize(file.getSize())
			.contentType(contentType)
			.build();
		
		return uploadFileRepository.save(uploadFile);
	}
	
	private int nextSequence(Long memberId, String dateStr, Path rootPath) throws IOException {
		String prefix = memberId + "_" + dateStr + "_";
		if(!Files.exists(rootPath)) {
			return 1;
		}
		try(Stream<Path> stream = Files.list(rootPath)){
			long count = stream
				.map(path -> path.getFileName().toString())
				.filter(name -> name.startsWith(prefix))
				.count();
			return (int)count + 1;
		}
	}

	private String extractExtension(String originalName) {
		if(originalName == null || originalName.isBlank()) {
			return "";
		}
		int dotIndex = originalName.lastIndexOf('.');
		if(dotIndex < 0 || dotIndex == originalName.length() - 1) {
			return "";
		}
		return originalName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
	}
}