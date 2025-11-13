package org.example.backend.global.image;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * 테스트용 S3 설정
 * 실제 AWS S3 연결 없이 테스트를 수행하기 위한 Mock 빈 제공
 */
@Configuration
@Profile("test")
public class TestS3Config {

    @Bean
    @Primary
    public S3Client s3Client() {
        // 테스트용 S3Client - AnonymousCredentialsProvider 사용
        return S3Client.builder()
            .region(Region.AP_NORTHEAST_2)
            .credentialsProvider(AnonymousCredentialsProvider.create())
            .build();
    }

    @Bean
    @Primary
    public S3Presigner s3Presigner() {
        // 테스트용 S3Presigner - AnonymousCredentialsProvider 사용
        return S3Presigner.builder()
            .region(Region.AP_NORTHEAST_2)
            .credentialsProvider(AnonymousCredentialsProvider.create())
            .build();
    }
}

