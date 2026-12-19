package com.anxun.safetyloop.vo;

import lombok.Data;

/**
 * 文件上传/访问返回。url 是预签名临时地址（默认 1 小时），
 * 前端不落库、不长期缓存，过期就重新调 GET /api/files/{fileId}。
 */
@Data
public class FileVO {

    private Long fileId;

    private String fileName;

    private String url;

    /** 预签名 URL 剩余有效秒数 */
    private Long expiresIn;
}
