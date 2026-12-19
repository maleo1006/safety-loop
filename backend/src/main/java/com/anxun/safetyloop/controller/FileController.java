package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.service.FileService;
import com.anxun.safetyloop.vo.FileVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 统一附件（MinIO 后端中转，docs/04 §2.3）：
 * 先上传拿 fileId → 业务表单提交 fileId → 展示时换预签名 URL。
 */
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload")
    public Result<FileVO> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(fileService.upload(file));
    }

    /** 换预签名访问地址（1 小时有效，过期重调即可） */
    @GetMapping("/{fileId}")
    public Result<FileVO> presign(@PathVariable Long fileId) {
        return Result.ok(fileService.presign(fileId));
    }
}
