package com.ptech.devlog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
//엔티티의 생성일시와 수정일시를 자동으로 관리하기 위한 JPA Auditing 설정
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

//BaseTimeEntity의 @CreatedDate, @LastModifiedDate 자동 기록 기능 활성화
@EnableJpaAuditing
@SpringBootApplication
public class DevlogApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevlogApplication.class, args);
    }

}