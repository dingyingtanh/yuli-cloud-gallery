package com.ding.yulipicturewisdombackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ding.yulipicturewisdombackend.model.dto.space.analye.*;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.vo.space.analye.*;

import java.util.List;

public interface SpaceAnalyzeService extends IService<Space> {
    
    /**
     * 获取空间使用情况。公共图库和全空间返回图片数量与总字节数，缺少大小的图片只计入数量。
     * @param spaceUsageAnalyzeRequest 分析条件
     * @param loginUser 登录用户
     * @return 分析结果
     */
    SpaceUsageAnalyzeResponse getSpaceUsageAnalyze(SpaceUsageAnalyzeRequest spaceUsageAnalyzeRequest, User loginUser);
    
    /**
     * 获取空间分类情况分析
     * @param spaceCategoryAnalyzeRequest 分析条件
     * @param loginUser 登录用户
     * @return 分析结果
     */
    List<SpaceCategoryAnalyzeResponse> getSpaceCategoryAnalyze(SpaceCategoryAnalyzeRequest spaceCategoryAnalyzeRequest, User loginUser);
    
    /**
     * 获取空间标签情况分析
     * @param spaceTagAnalyzeRequest 分析条件
     * @param loginUser 登录用户
     * @return 分析结果
     */
    List<SpaceTagAnalyzeResponse> getSpaceTagAnalyze(SpaceTagAnalyzeRequest spaceTagAnalyzeRequest, User loginUser);
    
    
    /**
     * 获取空间大小情况分析
     * @param spaceSizeAnalyzeRequest 分析条件
     * @param loginUser 登录用户
     * @return 分析结果
     */
    List<SpaceSizeAnalyzeResponse> getSpaceSizeAnalyze(SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, User loginUser);
    
    
    /**
     * 在指定范围内按日、周、月或年统计上传数量。传入用户 ID 时只统计该用户的图片。
     * @param spaceUserAnalyzeRequest 分析条件
     * @param loginUser 登录用户
     * @return 分析结果
     */
    List<SpaceUserAnalyzeResponse> getSpaceUserAnalyze(SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, User loginUser);
    
    /**
     * 获取空间排名情况分析
     * @param spaceRankAnalyzeRequest 分析条件
     * @param loginUser 登录用户
     * @return 分析结果
     */
    List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, User loginUser);
}
