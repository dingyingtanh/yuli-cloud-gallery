package com.ding.yulipicturewisdombackend.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.util.Arrays;
import java.util.List;
/**
 * 文件上传业务枚举
 * 统一管理：路径、校验规则、大小、类型
 * @author yuli
 */
@Getter
@AllArgsConstructor
public enum FileUploadBizEnum {

    /**
     * 用户头像
     */
    USER_AVATAR(
            "user/avatar",
            Arrays.asList("jpg", "jpeg", "png", "gif"),
            Arrays.asList("image/jpeg", "image/png", "image/gif"),
            2 * 1024 * 1024L, // 2MB
            true,
            "用户头像"
    ),

    /**
     *图片
     */
    IMAGE(
            "cloudVault/image",
            Arrays.asList("jpg", "jpeg", "png", "webp"),
            Arrays.asList("image/jpeg", "image/png", "image/webp", "image/jpeg"),
            5 * 1024 * 1024L, // 5MB
            true,
            "图片"
    ),

    /**
     * 合同文件
     */
    CONTRACT_FILE(
            "contract/file",
            Arrays.asList("pdf", "doc", "docx"),
            Arrays.asList("application/pdf", "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            20 * 1024 * 1024L, // 20MB
            false,
            "合同文件"
    ),

    /**
     * 视频上传
     */
    VIDEO_UPLOAD(
            "video/upload",
            Arrays.asList("mp4", "mov"),
            Arrays.asList("video/mp4", "video/quicktime"),
            100 * 1024 * 1024L, // 100MB
            false,
            "视频文件"
    ),

    /**
     * 私人空间图片
     */
    PRIVATE_SPACE_IMAGE(
            "space/private/image",
            Arrays.asList("jpg", "jpeg", "png", "webp", "gif"),
            Arrays.asList("image/jpeg", "image/png", "image/webp", "image/gif"),
                    10 * 1024 * 1024L, // 10MB
                    true,
                    "私人空间图片"
    );

    // ===================== 枚举固定字段 =====================
    /**
     * 文件上传路径
     */
    private final String path;

    /**
     * 允许的文件后缀（改成 List）
     */
    private final List<String> allowSuffix;

    /**
     * 允许的 Content-Type（改成 List）
     */
    private final List<String> allowContentType;

    /**
     * 最大文件大小（字节）
     */
    private final Long maxSize;

    /**
     * 是否必传
     */
    private final Boolean required;

    /**
     * 业务描述
     */
    private final String desc;

    // ===================== 工具方法 =====================
    /**
     * 根据枚举名称获取枚举
     */
    public static FileUploadBizEnum getByCode(String code) {
        for (FileUploadBizEnum bizEnum : FileUploadBizEnum.values()) {
            if (bizEnum.name().equals(code)) {
                return bizEnum;
            }
        }
        return null;
    }
}
