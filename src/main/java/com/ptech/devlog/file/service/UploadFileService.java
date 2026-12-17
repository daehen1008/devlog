package com.ptech.devlog.file.service;

import com.ptech.devlog.file.entity.UploadFile;
import com.ptech.devlog.file.repository.UploadFileRepository;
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
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.stream.Stream;


@Service
@RequiredArgsConstructor
public class UploadFileService {
	private final UploadFileRepository uploadFileRepository;
	
	@Value("${file.upload-dir}")
	private String uploadDir;
	
	@Transactional
	public UploadFile store(MultipartFile file, Member uploader) throws IOException {
		if(file == null || file.isEmpty()) {
			throw new IllegalArgumentException("업도르 할 파일이 비어 있습니다.");
		}
		
		// 1. 저장 루트 디렉토리 준비 (없으면 자동 생성)
		Path rootPath = Path.of(uploadDir);
		Files.createDirectories(rootPath);
		
		// 2. 원본 파일명 및 확장자 추출 후 저장명(회원번호_업로드날짜_순번.확장자) 생성
		String originalName = file.getOriginalFilename();
		String extension = extractExtension(originalName);
		String dateStr = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
		
		int seq = nextSequence(uploader.getId(), dateStr, rootPath); // 오늘 해당 회원의 다음 순번 계산		
		String extWithDot = (extension == null || extension.isBlank()) ? "" : "." + extension;
		String storedName = String.format("%d_%s_%03d%s", uploader.getId(), dateStr, seq,extWithDot);
		
		
		// 3. 실제 로컬 디스크에 파일 저장
		Path targetPath = rootPath.resolve(storedName).normalize();
		Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
		
		// 4 DB 기록용 UploadFile 엔티티 생성 및 저장
		String fileUrl = "/uploads/" + storedName;
		String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
		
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
		return originalName.substring(dotIndex + 1).toLowerCase();
	}
	
}