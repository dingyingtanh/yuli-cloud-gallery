package com.ding.yulipicturewisdombackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.manager.sharding.DynamicShardingManager;
import com.ding.yulipicturewisdombackend.model.dto.space.SpaceAddRequest;
import com.ding.yulipicturewisdombackend.model.dto.space.SpaceQueryRequest;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.SpaceUser;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.SpaceLevelEnum;
import com.ding.yulipicturewisdombackend.model.enums.SpaceRoleEnum;
import com.ding.yulipicturewisdombackend.model.enums.SpaceTypeEnum;
import com.ding.yulipicturewisdombackend.model.vo.SpaceVO;
import com.ding.yulipicturewisdombackend.model.vo.UserVO;
import com.ding.yulipicturewisdombackend.mapper.SpaceUserMapper;
import com.ding.yulipicturewisdombackend.mapper.PictureMapper;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.mapper.SpaceMapper;
import com.ding.yulipicturewisdombackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
* @author Administrator
* @description 针对表【space(空间)】的数据库操作Service实现
* @createDate 2026-06-11 09:19:38
*/
@Service
public class SpaceServiceImpl extends ServiceImpl<SpaceMapper, Space>
    implements SpaceService{

    /**
     * 事务模板
     */
    @Resource
    private TransactionTemplate transactionTemplate;
    /**
     * 用户服务
     */
    @Resource
    private UserService userService ;
    
    @Resource
    private SpaceUserMapper spaceUserMapper;

    @Resource
    private PictureMapper pictureMapper;

//    @Resource
//    private DynamicShardingManager dynamicShardingManager;
    @Override
    public void validSpace(Space space, boolean add) {
        ThrowUtils.throwIf(space == null, ErrorCode.PARAMS_ERROR);

        String spaceName = space.getSpaceName();
        Integer spaceLevel = space.getSpaceLevel();
        Integer spaceType = space.getSpaceType();
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(spaceLevel);
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(spaceType);
        //要创建
        if (add){
            if (StrUtil.isBlank(spaceName)){
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间名称不能为空");
            }
            if (spaceLevel == null){
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间等级不能为空");
            }
            if (spaceType == null){
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间类型不能为空");
            }
        }

        // 修改数据时，如果要改空间级别
        if (spaceLevel != null && spaceLevelEnum == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间级别不存在");
        }
        // 修改数据时，如果要改空间级别
        if (spaceType != null && spaceTypeEnum == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间类别不存在");
        }
        // 修改数据时，空间名称进行校验
        if (StrUtil.isNotBlank(spaceName) && spaceName.length() >30){
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间名称过长，最多30个字符");
        }
    }

    @Override
    public void fillSpaceBySpaceLevel(Space space) {
        // 根据空间级别，自动填充限额
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(space.getSpaceLevel());
        if(spaceLevelEnum != null){
            long maxSize = spaceLevelEnum.getMaxSize();
            if (space.getMaxSize() == null){
                space.setMaxSize(maxSize);
            }
            long maxCount = spaceLevelEnum.getMaxCount();
            if (space.getMaxCount() == null){
                space.setMaxCount(maxCount);
            }
        }
    }
/*     设计亮点 ✨
    细粒度锁：按用户 ID 加锁，而不是全局锁，提高并发性能
    双重保障：应用层锁 + 数据库事务，确保数据一致性
    明确错误提示：每个校验点都有清晰的错误信息
    权限分级：普通用户和管理员有不同的创建权限
    自动填充：根据空间等级自动设置配额，减少前端传参*/
    @Override
    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        //在此处将实体类和 DTo进行转换
        Space space = new Space();
        BeanUtils.copyProperties(spaceAddRequest, space);
        //默认值
        if (StrUtil.isBlank(spaceAddRequest.getSpaceName())){
            space.setSpaceName("默认空间");
        }
        if (spaceAddRequest.getSpaceLevel() == null ){
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
        }
        if (space.getSpaceType() == null){
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }  
        //填充容量和大小
        this.fillSpaceBySpaceLevel(space);
        // 2. 校验参数
        this.validSpace(space, true);
        // 3. 校验权限，非管理员只能创建普通级别的空间
        Long userId = loginUser.getId();
        space.setUserId(userId);
        //权限校验
        if (SpaceLevelEnum.COMMON.getValue() != space.getSpaceLevel() && !userService.isAdmin(loginUser)){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限创建高级空间");
        }
        //针对用进行加锁
        String lock = String.valueOf(userId).intern();
        //加锁
        synchronized (lock) {
            Long newSpaceId = transactionTemplate.execute(status -> {
                // 判断是否已有空间
                if (!userService.isAdmin(loginUser)) {
                    boolean exists = this.lambdaQuery()
                            .eq(Space::getUserId, userId)
                            .eq(Space::getSpaceType, space.getSpaceType())
                            .exists();
                    // 如果已有空间，就不能再创建
                    ThrowUtils.throwIf(exists, ErrorCode.PARAMS_ERROR, "每个用户只能创建一个空间");
                }
                //写入数据库
                boolean result = this.save(space);
                ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "保存空间到数据库失败");
                //创建成功后，如果是团队空间，关联新增空间和团队成员记录
                if (SpaceTypeEnum.TEAM.getValue() == space.getSpaceType()){
                    SpaceUser spaceUser = new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(userId);
                    spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());
                    result = spaceUserMapper.insert(spaceUser) > 0;
                    ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "保存空间用户记录失败");
                }
//                // 分库分表
//                dynamicShardingManager.createSpacePictureTable(space);
                //返回新写入的数据id
                return space.getId();
            });
            //返回结果是包装类，可以做一些处理
            return Optional.ofNullable(newSpaceId).orElse(-1L);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteEmptySpace(long spaceId, User loginUser) {
        ThrowUtils.throwIf(!userService.isAdmin(loginUser), ErrorCode.NO_AUTH_ERROR);
        Space space = baseMapper.lockActiveSpace(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        // 上传须在同一事务内写入图片并更新有效空间的配额。
        boolean hasPictures = pictureMapper.exists(Wrappers.<Picture>lambdaQuery().eq(Picture::getSpaceId, spaceId));
        ThrowUtils.throwIf(hasPictures, ErrorCode.OPERATION_ERROR, "请先处理空间内的图片");
        boolean hasMembers = spaceUserMapper.exists(Wrappers.<SpaceUser>lambdaQuery()
                .eq(SpaceUser::getSpaceId, spaceId).ne(SpaceUser::getUserId, space.getUserId()));
        ThrowUtils.throwIf(hasMembers, ErrorCode.OPERATION_ERROR, "请先移除空间的其他成员");
        spaceUserMapper.delete(Wrappers.<SpaceUser>lambdaQuery()
                .eq(SpaceUser::getSpaceId, spaceId).eq(SpaceUser::getUserId, space.getUserId()));
        ThrowUtils.throwIf(!removeById(spaceId), ErrorCode.OPERATION_ERROR, "空间删除失败");
    }

    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }
        //从对象中取值
        Long id = spaceQueryRequest.getId();
        Long userId = spaceQueryRequest.getUserId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Integer spaceLevel = spaceQueryRequest.getSpaceLevel();
        Integer spaceType = spaceQueryRequest.getSpaceType();
        String sortField = spaceQueryRequest.getSortField();
        String sortOrder = spaceQueryRequest.getSortOrder();
        //拼接查询条件
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.like(StrUtil.isNotBlank(spaceName), "spaceName", spaceName);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceLevel), "spaceLevel", spaceLevel);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceType), "spaceType", spaceType);
        //排序
        if (StrUtil.isNotEmpty(sortField)) {
            ThrowUtils.throwIf(!Set.of("id", "spaceName", "spaceLevel", "spaceType", "maxSize", "maxCount",
                    "totalSize", "totalCount", "createTime", "editTime", "updateTime", "userId").contains(sortField),
                    ErrorCode.PARAMS_ERROR, "空间排序字段无效");
            queryWrapper.orderBy(true, "ascend".equals(sortOrder) || "asc".equals(sortOrder), sortField);
        }
        return queryWrapper;
    }

    @Override
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request) {
        // 对象转封装类
        SpaceVO spaceVO = SpaceVO.objToVo(space);
        // 关联查询用户信息
        Long userId = space.getUserId();
        if (userId != null && userId > 0) {
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            spaceVO.setUser(userVO);
        }
        return spaceVO;
    }

    @Override
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request) {
        List<Space> spaceList =spacePage.getRecords();
        Page<SpaceVO> spaceVOpage = new Page<>(spacePage.getCurrent(), spacePage.getSize(), spacePage.getTotal());
        if (CollUtil.isEmpty(spaceList)){
            return spaceVOpage;
        }
        // 对象列表 => 封装对象列表
        List<SpaceVO> spaceVOList = spaceList.stream()
                .map(SpaceVO::objToVo)
                .collect(Collectors.toList());
        //1.关联查询用户信息
        //1,2,3,4
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());
        //1 => user1 , 2 => user2
        Map<Long, List<User>>  userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        //2.填充信息
        spaceVOList.forEach(spaceVO ->{
            Long userId = spaceVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)){
                user = userIdUserListMap.get(userId).get(0);
            }
            spaceVO.setUser(userService.getUserVO(user));
        });
        spaceVOpage.setRecords(spaceVOList);
        return spaceVOpage;
    }

    @Override
    public void checkSpaceAuth(User loginUser, Space space) {
        if (loginUser.getId().equals(space.getUserId()) || userService.isAdmin(loginUser)) {
            return;
        }
        // 已被授予团队管理员的成员也可以从空间页面查看本团队统计。
        boolean teamAdmin = space.getSpaceType() == SpaceTypeEnum.TEAM.getValue()
                && spaceUserMapper.exists(Wrappers.<SpaceUser>lambdaQuery()
                .eq(SpaceUser::getSpaceId, space.getId()).eq(SpaceUser::getUserId, loginUser.getId())
                .eq(SpaceUser::getSpaceRole, SpaceRoleEnum.ADMIN.getValue()));
        ThrowUtils.throwIf(!teamAdmin, ErrorCode.NO_AUTH_ERROR);
    }


}




