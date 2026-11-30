package com.ding.yulipicturewisdombackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ding.yulipicturewisdombackend.model.dto.space.SpaceAddRequest;
import com.ding.yulipicturewisdombackend.model.dto.space.SpaceQueryRequest;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.vo.SpaceVO;
import jakarta.servlet.http.HttpServletRequest;

/**
* @author Administrator
* @description 针对表【space(空间)】的数据库操作Service
* @createDate 2026-06-11 09:19:38
*/
public interface SpaceService extends IService<Space> {

    /**
     * 校验空间信息
     * @param space 空间信息
     * @param add 是否是新增
     */
    void validSpace(Space space, boolean add);

    /**
     * 根据空间等级填充空间信息
      * @param space 空间信息
     */
    void fillSpaceBySpaceLevel(Space space);

    /**
     * 添加空间
     * @param spaceAddRequest 空间信息
     * @param loginUser 登录用户
     * @return 空间id
     */
    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);

    /** 由平台管理员删除空空间，并在同一事务内清除创建者的成员关系。 */
    void deleteEmptySpace(long spaceId, User loginUser);

    /**
     *获取查询对象
      * @param spaceQueryRequest 空间查询条件
     * @return 查询条件
     */
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);


    /**
     * 获取空间包装类
     */
    SpaceVO getSpaceVO(Space space, HttpServletRequest request);
    /**
     * 获取空间包装类(分页)
     */
    Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request);

    /**
     * 空间校验
     * @param loginUser 登录用户
     * @param space 空间
     */
    void checkSpaceAuth(User loginUser, Space space);

}
