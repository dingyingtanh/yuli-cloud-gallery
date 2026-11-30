package com.ding.yulipicturewisdombackend.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 缓存统计信息 VO
 */
@Data
public class CacheStatsVO implements Serializable {

    /**
     * 本地缓存条目数
     */
    private long localCacheSize;

    /**
     * 本地缓存命中率
     */
    private double localCacheHitRate;

    /**
     * Redis 缓存 Key 匹配模式
     */
    private String redisKeyPattern = "picture:*";

    /**
     * Redis 缓存 Key 数量
     */
    private int redisKeyCount;

    @Serial
    private static final long serialVersionUID = 1L;
}
