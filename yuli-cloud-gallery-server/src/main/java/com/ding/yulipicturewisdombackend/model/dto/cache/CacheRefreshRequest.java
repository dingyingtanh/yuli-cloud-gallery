package com.ding.yulipicturewisdombackend.model.dto.cache;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 缓存刷新请求 DTO
 */
@Data
public class CacheRefreshRequest implements Serializable {
    /**
     * 缓存类型：LOCAL / REDIS / ALL
     */
    private String cacheType;

    /**
     * 指定的缓存 Key（精确刷新时使用）
     */
    private String cacheKey;

    @Serial
    private static final long serialVersionUID = 1L;
}