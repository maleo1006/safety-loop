package com.anxun.safetyloop.service;

import com.anxun.safetyloop.vo.FileVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 统一附件（MinIO 私有桶 + 后端中转，docs/04 §2.3）。
 * 上传返回 fileId；业务表单只提交 fileId；访问时换预签名 URL（短时效）。
 */
public interface FileService {

    /** 上传图片：类型/大小校验 → sha256 去重 → 存 MinIO → 落 sys_file */
    FileVO upload(MultipartFile file);

    /** 按 fileId 换预签名访问地址（1 小时有效） */
    FileVO presign(Long fileId);

    /** 校验文件存在且可用（隐患上报/整改提交时对 fileIds 的前置校验） */
    void requireFileExists(Long fileId);
}
