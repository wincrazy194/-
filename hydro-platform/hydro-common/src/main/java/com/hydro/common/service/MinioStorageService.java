package com.hydro.common.service;

import io.minio.*;
import io.minio.errors.*;
import io.minio.http.Method;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 对象存储服务
 */
@Service
public class MinioStorageService {

    private static final Logger log = LoggerFactory.getLogger(MinioStorageService.class);

    @Autowired(required = false)
    private MinioClient minioClient;

    @Value("${hydro.minio.endpoint:http://127.0.0.1:9000}")
    private String endpoint;

    @Value("${hydro.minio.presign-expire-minutes:60}")
    private int presignExpireMinutes;

    /**
     * 上传文件到指定 bucket
     * @return 文件访问 URL
     */
    public String upload(String bucketName, MultipartFile file, String objectName) throws Exception {
        if (minioClient == null) {
            throw new RuntimeException("MinIO 不可用");
        }
        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .stream(is, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
            return getPublicUrl(bucketName, objectName);
        }
    }

    /**
     * 获取文件公共访问 URL（公开 bucket 直接返回 URL，私有 bucket 生成预签名 URL）
     */
    public String getPublicUrl(String bucketName, String objectName) throws Exception {
        // 已设置公开读取策略，直接返回 URL
        return endpoint + "/" + bucketName + "/" + objectName;
    }

    /**
     * 生成预签名下载 URL（临时访问，默认 60 分钟过期）
     */
    public String getPresignedUrl(String bucketName, String objectName) throws Exception {
        if (minioClient == null) {
            throw new RuntimeException("MinIO 不可用");
        }
        return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .method(Method.GET)
                .expiry(presignExpireMinutes, TimeUnit.MINUTES)
                .build());
    }

    /**
     * 删除文件
     */
    public void delete(String bucketName, String objectName) throws Exception {
        if (minioClient == null) {
            throw new RuntimeException("MinIO 不可用");
        }
        minioClient.removeObject(RemoveObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .build());
    }

    /**
     * 检查文件是否存在
     */
    public boolean exists(String bucketName, String objectName) {
        if (minioClient == null) return false;
        try {
            minioClient.statObject(StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * MinIO 是否可用
     */
    public boolean isAvailable() {
        return minioClient != null;
    }
}
