package com.ptech.devlog.file.entity;

import com.ptech.devlog.global.entity.BaseCreatedEntity;
import com.ptech.devlog.member.entity.Member;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "upload_file")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UploadFile extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "file_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploader_id", nullable = false, foreignKey = @ForeignKey(name = "fk_upload_file_uploader"))
    private Member uploader;

    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    @Column(name = "stored_name", nullable = false, unique = true, length = 100)
    private String storedName;

    @Column(name = "file_url", nullable = false, length = 500)
    private String fileUrl;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    // ※ length 50: 이미지 위주라면 충분. docx 등 긴 MIME 타입을 받으려면 ERD에서 늘려야 함
    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Builder
    public UploadFile(Member uploader, String originalName, String storedName, String fileUrl, Long fileSize, String contentType) {
        this.uploader = uploader;
        this.originalName = originalName;
        this.storedName = storedName;
        this.fileUrl = fileUrl;
        this.fileSize = fileSize;
        this.contentType = contentType;
    }
}
