package com.ding.yulipicturewisdombackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.mapper.SpaceUserMapper;
import com.ding.yulipicturewisdombackend.mapper.SpaceMapper;
import com.ding.yulipicturewisdombackend.model.enums.SpaceTypeEnum;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import com.ding.yulipicturewisdombackend.model.dto.spaceuser.SpaceUserAddRequest;
import com.ding.yulipicturewisdombackend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.SpaceUser;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.SpaceRoleEnum;
import com.ding.yulipicturewisdombackend.model.vo.SpaceUserVO;
import com.ding.yulipicturewisdombackend.model.vo.SpaceVO;
import com.ding.yulipicturewisdombackend.model.vo.UserVO;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.SpaceUserService;
import com.ding.yulipicturewisdombackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
* @author Administrator
* @description 针对表【space_user(空间用户关联)】的数据库操作Service实现
* @createDate 2026-07-08 15:30:10
*/
@Service
public class SpaceUserServiceImpl extends ServiceImpl<SpaceUserMapper, SpaceUser>
    implements SpaceUserService {
    
    @Resource
    private UserService userService;    
    
    @Resource
    private SpaceService spaceService;

    @Resource
    private SpaceMapper spaceMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest) {
        // 参数校验
        ThrowUtils.throwIf(spaceUserAddRequest == null, ErrorCode.PARAMS_ERROR);
        SpaceUser spaceUser = new SpaceUser();
        spaceUser.setSpaceId(spaceUserAddRequest.getSpaceId());
        spaceUser.setSpaceRole(spaceUserAddRequest.getSpaceRole() == null
                ? SpaceRoleEnum.VIEWER.getValue() : spaceUserAddRequest.getSpaceRole());
        spaceUser.setUserId(spaceUserAddRequest.getUserId());
        validSpaceUser(spaceUser, true);
        try {
            ThrowUtils.throwIf(!save(spaceUser), ErrorCode.OPERATION_ERROR);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "该用户已经是空间成员");
        }
        return spaceUser.getId();
    }

    @Override
    public void validSpaceUser(SpaceUser spaceUser, boolean add) {
        ThrowUtils.throwIf(spaceUser == null, ErrorCode.PARAMS_ERROR);
        // 创建时，空间id和用户id必填
        Long spaceId = spaceUser.getSpaceId();
        Long userId = spaceUser.getUserId();
        if(add){
            ThrowUtils.throwIf(ObjectUtil.hasEmpty(spaceId, userId), ErrorCode.PARAMS_ERROR);
            Space team = spaceMapper.lockActiveSpace(spaceId);
            ThrowUtils.throwIf(team == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            ThrowUtils.throwIf(!Integer.valueOf(SpaceTypeEnum.TEAM.getValue()).equals(team.getSpaceType()),
                    ErrorCode.PARAMS_ERROR, "只能向团队空间添加成员");
            User user = userService.getById(userId);
            ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR, "用户不存在");
            boolean exists = lambdaQuery().eq(SpaceUser::getSpaceId, spaceId).eq(SpaceUser::getUserId, userId).exists();
            ThrowUtils.throwIf(exists, ErrorCode.PARAMS_ERROR, "该用户已经是空间成员");
        }
        //校验空间角色
        String spaceRole = spaceUser.getSpaceRole();
        SpaceRoleEnum spaceRoleEnum = SpaceRoleEnum.getEnumByValue(spaceRole);
        if (spaceRole != null && spaceRoleEnum == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间角色错误");
        }
    }

    @Override
    public QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest) {
        QueryWrapper<SpaceUser> queryWrapper = new QueryWrapper<>();
        if (spaceUserQueryRequest == null){
            return queryWrapper;
        }
        //从对象中取值
        Long id = spaceUserQueryRequest.getId();
        Long spaceId = spaceUserQueryRequest.getSpaceId();
        Long userId = spaceUserQueryRequest.getUserId();
        String spaceRole = spaceUserQueryRequest.getSpaceRole();
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id)
                .eq(ObjUtil.isNotEmpty(spaceId), "spaceId", spaceId)
                .eq(ObjUtil.isNotEmpty(userId), "userId", userId)
                .eq(ObjUtil.isNotEmpty(spaceRole), "spaceRole", spaceRole);
        return queryWrapper;
    }

    @Override
    public SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request) {
        //对象转换封装类
        SpaceUserVO spaceUserVO = new SpaceUserVO();
        //关联查询用户信息
        Long userId = spaceUser.getUserId();
        if (userId != null && userId > 0){
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            spaceUserVO.setUser(userVO);
        }
        //关联查询空间信息
        Long spaceId = spaceUser.getSpaceId();
        if (spaceId != null && spaceId > 0){
            Space space = spaceService.getById(spaceId);
            SpaceVO spaceVO = spaceService.getSpaceVO(space, request);
            spaceUserVO.setSpace(spaceVO);
        }
        return spaceUserVO;
    }

    @Override
    public List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList) {
        //判断输入列表是否为空
        if (CollUtil.isEmpty(spaceUserList)){
            return Collections.emptyList();
        }
        //对象列表=>封装对象类
        List<SpaceUserVO> spaceUserVOList = spaceUserList.stream().map(SpaceUserVO::objToVo).toList();
        
        //1.收集需求关联查询的用户ID和空间ID
        Set<Long> collect = spaceUserList.stream().map(SpaceUser::getSpaceId).collect(Collectors.toSet());
        
        Set<Long> userIds = spaceUserList.stream().map(SpaceUser::getUserId).collect(Collectors.toSet());
        
        //2.批量查询用户和空间
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIds).stream().collect(Collectors.groupingBy(User::getId));
        Map<Long, List<Space>> spaceIdSpaceListMap = spaceService.listByIds(collect).stream().collect(Collectors.groupingBy(Space::getId));
        
        //3.填充SpaceUserVO的用户和空间信息
        spaceUserVOList.forEach(spaceUserVO -> {
            Long userId = spaceUserVO.getUserId();
            Long spaceId = spaceUserVO.getSpaceId();
            
            //填充用户信息
            User user = null;
            if (userIdUserListMap.containsKey(userId)){
                user = userIdUserListMap.get(userId).get(0);
            }
            spaceUserVO.setUser(userService.getUserVO(user));
            //填充空间信息
            Space space = null;
            if (spaceIdSpaceListMap.containsKey(spaceId)){
                space = spaceIdSpaceListMap.get(spaceId).get(0);
            }
            spaceUserVO.setSpace(SpaceVO.objToVo(space));
        });
        return spaceUserVOList;
    }

}




