package com.anxun.safetyloop.service.impl;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.entity.SysFile;
import com.anxun.safetyloop.mapper.SysFileMapper;
import com.anxun.safetyloop.security.UserContext;
import com.anxun.safetyloop.service.AuditService;
import com.anxun.safetyloop.service.FileService;
import com.anxun.safetyloop.vo.FileVO;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * MinIO 文件实现。私有桶 + 后端中转：压缩/校验/去重/鉴权都在后端做，9000 端口不暴露公网。
 * 库里只存 storageKey，URL 按需预签名——域名端口会变，落库即死链。
 */
@Slf4j
@Service
public class FileServiceImpl implements FileService {

    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_MIME = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Duration PRESIGN_TTL = Duration.ofHours(1);

    private final MinioClient minioClient;
    private final SysFileMapper sysFileMapper;
    private final AuditService auditService;

    @Value("${minio.bucket-name}")
    private String bucketName;

    /** 桶是否已确认存在（进程内缓存，失败下次重试） */
    private volatile boolean bucketReady;

    public FileServiceImpl(MinioClient minioClient, SysFileMapper sysFileMapper, AuditService auditService) {
        this.minioClient = minioClient;
        this.sysFileMapper = sysFileMapper;
        this.auditService = auditService;
    }

    @Override
    public FileVO upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.FILE_UPLOAD_EMPTY);
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(ResultCode.FILE_TOO_LARGE, "图片最大 10MB");
        }
        String mime = file.getContentType();
        String originalName = file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename();
        String ext = extensionOf(originalName);
        if (mime == null || !ALLOWED_MIME.contains(mime.toLowerCase(Locale.ROOT))) {
            throw new BizException(ResultCode.FILE_TYPE_NOT_ALLOWED, "仅支持 jpg / png / webp 图片");
        }
        if (!Set.of("jpg", "jpeg", "png", "webp").contains(ext)) {
            throw new BizException(ResultCode.FILE_TYPE_NOT_ALLOWED, "文件扩展名必须是 jpg / png / webp");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception e) {
            throw new BizException(ResultCode.FILE_UPLOAD_EMPTY, "读取文件失败");
        }
        String sha256 = sha256(bytes);

        // sha256 秒传：同一张图重复上传直接复用
        SysFile existing = sysFileMapper.findBySha256(sha256);
        if (existing != null) {
            return buildVO(existing);
        }

        String storageKey = buildKey(ext);
        try {
            ensureBucket();
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(storageKey)
                    .stream(new ByteArrayInputStream(bytes), bytes.length, -1)
                    .contentType(mime)
                    .build());
        } catch (Exception e) {
            log.error("MinIO 写入失败 key={}: {}", storageKey, e.getMessage());
            throw new BizException(ResultCode.FILE_WRITE_FAILED, "文件存储失败，请稍后重试");
        }

        SysFile record = new SysFile();
        record.setFileName(originalName);
        record.setStorageKey(storageKey);
        record.setFileSize((long) bytes.length);
        record.setMimeType(mime);
        record.setSha256(sha256);
        record.setBizType("HAZARD");
        record.setUploaderId(UserContext.getUserId());
        sysFileMapper.insert(record);

        auditService.record(null, "FILE", "FILE_UPLOAD", record.getId(),
                java.util.Map.of("fileName", originalName, "size", bytes.length));
        return buildVO(record);
    }

    @Override
    public FileVO presign(Long fileId) {
        SysFile record = sysFileMapper.selectById(fileId);
        if (record == null) {
            throw new BizException(ResultCode.FILE_NOT_FOUND);
        }
        return buildVO(record);
    }

    @Override
    public void requireFileExists(Long fileId) {
        if (sysFileMapper.selectById(fileId) == null) {
            throw new BizException(ResultCode.FILE_NOT_FOUND, "文件不存在: " + fileId);
        }
    }

    private FileVO buildVO(SysFile record) {
        FileVO vo = new FileVO();
        vo.setFileId(record.getId());
        vo.setFileName(record.getFileName());
        try {
            vo.setUrl(minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucketName)
                    .object(record.getStorageKey())
                    .expiry((int) PRESIGN_TTL.toSeconds())
                    .build()));
            vo.setExpiresIn(PRESIGN_TTL.toSeconds());
        } catch (Exception e) {
            // URL 签发失败不阻断业务：前端拿到 fileId，需要展示时再换一次
            log.warn("预签名失败 fileId={}: {}", record.getId(), e.getMessage());
        }
        return vo;
    }

    private void ensureBucket() throws Exception {
        if (bucketReady) {
            return;
        }
        synchronized (this) {
            if (bucketReady) {
                return;
            }
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                log.info("已创建 MinIO 桶: {}", bucketName);
            }
            bucketReady = true;
        }
    }

    private String buildKey(String ext) {
        LocalDate now = LocalDate.now();
        return "hazard/" + now.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
                + "/" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
    }

    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (Exception e) {
            // 摘要算法不可用只影响去重，不影响上传
            return UUID.randomUUID().toString().replace("-", "");
        }
    }
}
