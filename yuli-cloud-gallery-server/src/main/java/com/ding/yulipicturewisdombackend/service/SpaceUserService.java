package com.ding.yulipicturewisdombackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ding.yulipicturewisdombackend.model.dto.spaceuser.SpaceUserAddRequest;
import com.ding.yulipicturewisdombackend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.ding.yulipicturewisdombackend.model.entity.SpaceUser;
import com.ding.yulipicturewisdombackend.model.vo.SpaceUserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
* @author Administrator
* @description 针对表【space_user(空间用户关联)】的数据库操作Service
* @createDate 2026-07-08 15:30:11
*/
public interface SpaceUserService extends IService<SpaceUser> {
    /**
     * 添加空间用户
     * @param spaceUserAddRequest 添加空间用户请求
     * @return 添加结果
     */
    long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest);
    
    /**
     * 校验空间用户
     * @param spaceUser 空间用户
     * @param add 是否是添加
     */
    void validSpaceUser(SpaceUser spaceUser, boolean add);
    
    /**
     * 获取查询条件
     * @param spaceUserQueryRequest 查询条件
     * @return 查询条件
     */
    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);
    
    /**
     * 获取空间用户VO
     * @param spaceUser 空间用户
     * @param request 请求
     * @return 空间用户VO
     */
    SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request);
    
    /**
     * 获取空间用户VO列表
     * @param spaceUserList 空间用户列表
     * @return 空间用户VO列表
     */
    List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList);
    
    
}
