package com.ptech.devlog.file.repository;

import com.ptech.devlog.file.entity.UploadFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UploadFileRepository extends JpaRepository<UploadFile, Long> {
	Optional<UploadFile> findByStoredName(String storedName);
}