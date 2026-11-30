package com.ding.yulipicturewisdombackend.controller;

import cn.hutool.core.util.StrUtil;
import com.ding.yulipicturewisdombackend.annotation.AuthCheck;
import com.ding.yulipicturewisdombackend.common.BaseResponse;
import com.ding.yulipicturewisdombackend.common.ResultUtils;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.manager.CacheManager;
import com.ding.yulipicturewisdombackend.model.constant.UserConstant;
import com.ding.yulipicturewisdombackend.model.dto.cache.CacheRefreshRequest;
import com.ding.yulipicturewisdombackend.model.vo.CacheStatsVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 缓存管理控制器
 * <p>
 * 提供缓存刷新和统计信息查看接口，仅管理员可访问。
 */
@Slf4j
@RestController
@RequestMapping("/cache")
public class CacheController {

    @Resource
    private CacheManager cacheManager;

    /**
     * 刷新全部缓存
     * <p>
     * 清除系统中所有业务缓存（包括本地缓存和 Redis 缓存）。
     */
    @PostMapping("/refresh/all")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Boolean> refreshAllCache() {
        cacheManager.refreshAll();
        return ResultUtils.success(true);
    }

    /**
     * 按类型刷新缓存
     * <p>
     * 支持按缓存层级精确刷新：LOCAL（仅本地缓存）、REDIS（仅 Redis 缓存）、ALL（全部）。
     */
    @PostMapping("/refresh")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Boolean> refreshCache(@RequestBody CacheRefreshRequest cacheRefreshRequest) {
        ThrowUtils.throwIf(cacheRefreshRequest == null || StrUtil.isBlank(cacheRefreshRequest.getCacheType()),
                ErrorCode.PARAMS_ERROR, "缓存类型不能为空");
        cacheManager.refreshByType(cacheRefreshRequest.getCacheType());
        return ResultUtils.success(true);
    }

    /**
     * 按 Key 精确刷新缓存
     * <p>
     * 针对特定的缓存 Key 进行精确刷新，适用于修改某条数据后只清除对应缓存的场景。
     */
    @PostMapping("/refresh/key")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Boolean> refreshCacheByKey(@RequestBody CacheRefreshRequest cacheRefreshRequest) {
        ThrowUtils.throwIf(cacheRefreshRequest == null || StrUtil.isBlank(cacheRefreshRequest.getCacheKey()),
                ErrorCode.PARAMS_ERROR, "缓存 Key 不能为空");
        String cacheType = StrUtil.isBlank(cacheRefreshRequest.getCacheType()) ? "ALL" : cacheRefreshRequest.getCacheType();
        cacheManager.refreshByKey(cacheRefreshRequest.getCacheKey(), cacheType);
        return ResultUtils.success(true);
    }

    /**
     * 查看缓存统计信息
     * <p>
     * 返回本地缓存条目数、命中率以及 Redis 缓存 Key 数量等统计数据。
     */
    @GetMapping("/stats")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<CacheStatsVO> getCacheStats() {
        return ResultUtils.success(cacheManager.getStats());
    }
}
