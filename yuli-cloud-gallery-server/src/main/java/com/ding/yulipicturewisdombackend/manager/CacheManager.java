package com.ding.yulipicturewisdombackend.manager;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ding.yulipicturewisdombackend.model.vo.CacheStatsVO;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class CacheManager {

    private static final String PUBLIC_PAGE_VERSION = "picture:public:page:version";

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private final Cache<String, String> LOCAL_CACHE =
            Caffeine.newBuilder()
                    .initialCapacity(1024)
                    .maximumSize(10000L)
                    .expireAfterWrite(5L, TimeUnit.MINUTES)
                    .recordStats()  //开启统计，便于查看命中率
                    .build();

    public String publicPageCacheKey(String queryHash) {
        ValueOperations<String, String> values = stringRedisTemplate.opsForValue();
        String version = values.get(PUBLIC_PAGE_VERSION);
        if (version == null) {
            String initialVersion = UUID.randomUUID().toString();
            boolean initialized = Boolean.TRUE.equals(values.setIfAbsent(PUBLIC_PAGE_VERSION, initialVersion));
            version = initialized ? initialVersion : values.get(PUBLIC_PAGE_VERSION);
            // 若管理端在初始化间隙清空缓存，此请求的键不与后续请求共享。
            if (version == null) {
                version = initialVersion;
            }
        }
        return "picture:public:page:" + version + ":" + queryHash;
    }

    public void pictureChanged(Long spaceId) {
        if (spaceId != null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    rotatePublicPageVersion();
                }
            });
        } else {
            rotatePublicPageVersion();
        }
    }

    private void rotatePublicPageVersion() {
        try {
            stringRedisTemplate.opsForValue().set(PUBLIC_PAGE_VERSION, UUID.randomUUID().toString());
        } catch (DataAccessException e) {
            log.warn("公共图库数据已更新，Redis 缓存版本更新失败", e);
        }
    }

    /** 刷新全部缓存 */
    public void refreshAll(){
        LOCAL_CACHE.invalidateAll();
        Set<String> keys = stringRedisTemplate.keys("picture:*");
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
        }
        log.info("已刷新全部缓存");
    }

    /** 按类型刷新缓存 */
    public void refreshByType(String cacheType){
        switch (cacheType.toUpperCase()){
            case "LOCAL" -> {
                LOCAL_CACHE.invalidateAll();
                log.info("已刷新本地缓存");
            }
            case "REDIS" -> {
                Set<String> keys = stringRedisTemplate.keys("picture:*");
                if (keys != null && !keys.isEmpty()) {
                    stringRedisTemplate.delete(keys);
                }
                log.info("已刷新 Redis 缓存，共清除 {} 个 Key", keys != null ? keys.size() : 0);
            }
            default -> refreshAll();
        }
    }

    /** 按 Key 精确刷新 */
    public void refreshByKey(String cacheKey, String cacheType) {
        if ("LOCAL".equalsIgnoreCase(cacheType) || "ALL".equalsIgnoreCase(cacheType)) {
            LOCAL_CACHE.invalidate(cacheKey);
        }
        if ("REDIS".equalsIgnoreCase(cacheType) || "ALL".equalsIgnoreCase(cacheType)) {
            Boolean deleted = stringRedisTemplate.delete(cacheKey);
            log.info("Redis 缓存 Key [{}] 删除结果: {}", cacheKey, deleted);
        }
        log.info("已刷新指定缓存 Key: {}", cacheKey);
    }

    /** 获取缓存统计信息 */
    public CacheStatsVO getStats() {
        CacheStatsVO stats = new CacheStatsVO();
        stats.setLocalCacheSize(LOCAL_CACHE.estimatedSize());
        stats.setLocalCacheHitRate(LOCAL_CACHE.stats().hitRate());
        Set<String> redisKeys = stringRedisTemplate.keys("picture:*");
        stats.setRedisKeyCount(redisKeys != null ? redisKeys.size() : 0);
        return stats;
    }

    /** 提供本地缓存实例（供业务读取使用） */
    public Cache<String, String> getLocalCache() {
        return LOCAL_CACHE;
    }
}
