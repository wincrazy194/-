package com.hydro.common.controller;

import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.common.service.MinioStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Tag(name = "通用文件上传 API")
@RestController
@RequestMapping("/api/file")
public class FileUploadController {

    private static final Logger log = LoggerFactory.getLogger(FileUploadController.class);

    // 允许上传的文件扩展名白名单
    private static final java.util.Set<String> ALLOWED_EXTENSIONS = java.util.Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp",
            ".pdf", ".doc", ".docx", ".xls", ".xlsx",
            ".zip", ".rar", ".7z"
    );
    // 最大文件大小 10MB
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    @Autowired(required = false)
    private MinioStorageService minioStorageService;

    @Autowired
    private com.hydro.common.utils.JwtUtils jwtUtils;

    @Value("${hydro.upload.path:./uploads}")
    private String uploadPath;

    @Operation(summary = "通用文件上传（资质文件、合同附件等）")
    @PostMapping("/upload")
    public Result<String> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "qualifications") String bucket) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        if (file.isEmpty()) {
            return Result.error(400, "文件不能为空");
        }
        // 文件大小校验
        if (file.getSize() > MAX_FILE_SIZE) {
            return Result.error(400, "文件大小不能超过 10MB");
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
        }
        // 文件扩展名白名单校验
        if (ext.isEmpty() || !ALLOWED_EXTENSIONS.contains(ext)) {
            return Result.error(400, "不支持的文件类型，仅支持图片、PDF、Office文档和压缩包");
        }

        // 按租户 + 日期分目录
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String objectName = "tenant_" + user.getTenantId() + "/" + dateDir + "/" + UUID.randomUUID().toString().replace("-", "") + ext;

        try {
            // MinIO 可用时优先使用对象存储
            if (minioStorageService != null && minioStorageService.isAvailable()) {
                String fileUrl = minioStorageService.upload(bucket, file, objectName);
                log.info("【文件上传】 用户 {} 上传文件 {} 到 MinIO bucket={}，URL：{}", user.getUserId(), originalName, bucket, fileUrl);
                return Result.success(fileUrl);
            }

            // 降级为本地文件上传
            String subDir = "tenant_" + user.getTenantId();
            Path dirPath = Paths.get(uploadPath, subDir);
            Files.createDirectories(dirPath);
            Path targetPath = dirPath.resolve(UUID.randomUUID().toString().replace("-", "") + ext);
            file.transferTo(targetPath);

            String fileUrl = "/uploads/" + subDir + "/" + targetPath.getFileName();
            log.info("【文件上传】 用户 {} 上传文件 {}，本地存储：{}", user.getUserId(), originalName, targetPath);
            return Result.success(fileUrl);
        } catch (IOException e) {
            log.error("【文件上传】 失败：{}", e.getMessage(), e);
            return Result.error(500, "文件上传失败，请稍后重试");
        } catch (Exception e) {
            log.error("【文件上传】 MinIO 上传失败，降级到本地: {}", e.getMessage());
            // MinIO 失败时降级
            return uploadToLocal(file, user, originalName, ext);
        }
    }

    @Operation(summary = "文件下载（APP端用于加载本地上传的头像等文件，token经query参数传递）")
    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@RequestParam String path, @RequestParam(required = false) String token) {
        if (token == null || token.isEmpty()) return ResponseEntity.status(401).build();
        try {
            UserContext.LoginUser user = jwtUtils.parseToken(token);
            if (user == null) return ResponseEntity.status(401).build();
            // 规范化路径，防止目录穿越（如 ../ 绕过租户隔离）
            Path filePath = Paths.get(uploadPath).resolve(path.replace("/uploads/", "")).normalize();
            Path basePath = Paths.get(uploadPath).resolve("tenant_" + user.getTenantId()).normalize();
            if (!filePath.startsWith(basePath)) return ResponseEntity.status(403).build();
            if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) return ResponseEntity.notFound().build();
            byte[] bytes = Files.readAllBytes(filePath);
            String contentType = java.nio.file.Files.probeContentType(filePath);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType != null ? contentType : "image/png"))
                    .body(bytes);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    @Operation(summary = "删除已上传的文件")
    @PostMapping("/delete")
    public Result<Void> delete(@RequestParam String url, @RequestParam(defaultValue = "qualifications") String bucket) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");

        // 租户隔离：验证文件 URL 中的租户路径（用 "/" 边界防止 tenant_1 匹配 tenant_12）
        String tenantSegment = "/tenant_" + user.getTenantId() + "/";
        if (!url.contains(tenantSegment) && !url.startsWith("tenant_" + user.getTenantId() + "/")) {
            return Result.error(403, "无权删除其他企业的文件");
        }

        if (minioStorageService != null && minioStorageService.isAvailable()) {
            // 从 URL 提取 objectName（格式: http://host/bucket/tenant_xxx/date/uuid.ext）
            String objectName = extractObjectName(url, bucket);
            if (objectName != null) {
                try {
                    minioStorageService.delete(bucket, objectName);
                    return Result.success(null);
                } catch (Exception e) {
                    log.error("【文件删除】 MinIO 删除失败: {}", e.getMessage());
                    return Result.error(500, "删除失败");
                }
            }
        }
        return Result.success(null);
    }

    private Result<String> uploadToLocal(MultipartFile file, UserContext.LoginUser user, String originalName, String ext) {
        try {
            String subDir = "tenant_" + user.getTenantId();
            Path dirPath = Paths.get(uploadPath, subDir);
            Files.createDirectories(dirPath);
            Path targetPath = dirPath.resolve(UUID.randomUUID().toString().replace("-", "") + ext);
            file.transferTo(targetPath);
            String fileUrl = "/uploads/" + subDir + "/" + targetPath.getFileName();
            log.info("【文件上传】 降级到本地: {}", targetPath);
            return Result.success(fileUrl);
        } catch (IOException e) {
            log.error("【文件上传】 本地上传也失败: {}", e.getMessage());
            return Result.error(500, "文件上传失败");
        }
    }

    private String extractObjectName(String url, String bucket) {
        String prefix = endpointOrDefault() + "/" + bucket + "/";
        if (url.startsWith(prefix)) {
            return url.substring(prefix.length());
        }
        return null;
    }

    @Value("${hydro.minio.endpoint:http://127.0.0.1:9000}")
    private String endpoint;

    private String endpointOrDefault() {
        return endpoint;
    }
}
