package com.hydro.common.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketPolicyArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {

    private static final Logger log = LoggerFactory.getLogger(MinioConfig.class);

    @Value("${hydro.minio.endpoint:http://127.0.0.1:9000}")
    private String endpoint;

    @Value("${hydro.minio.access-key:minioadmin}")
    private String accessKey;

    @Value("${hydro.minio.secret-key:minioadmin}")
    private String secretKey;

    @Bean
    public MinioClient minioClient() {
        try {
            MinioClient client = MinioClient.builder()
                    .endpoint(endpoint)
                    .credentials(accessKey, secretKey)
                    .build();

            // 创建默认 bucket（contracts）
            ensureBucket(client, "contracts");
            ensureBucket(client, "qualifications");
            ensureBucket(client, "photos");

            log.info("【MinIO】 对象存储连接成功: {}", endpoint);
            return client;
        } catch (Exception e) {
            log.warn("【MinIO】 连接失败，降级为本地文件上传: {}", e.getMessage());
            return null;
        }
    }

    private void ensureBucket(MinioClient client, String bucketName) throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            // 设置为只读公开（前端可直接访问文件 URL）
            String policy = "{\"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\",\"Principal\":{\"AWS\":\"*\"},\"Action\":[\"s3:GetObject\"],\"Resource\":[\"arn:aws:s3:::" + bucketName + "/*\"]}]}";
            client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucketName).config(policy).build());
            log.info("【MinIO】 创建 bucket: {}", bucketName);
        }
    }
}
