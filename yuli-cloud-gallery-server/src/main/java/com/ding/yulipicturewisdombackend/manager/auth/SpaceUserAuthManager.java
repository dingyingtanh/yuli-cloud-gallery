package com.ding.yulipicturewisdombackend.manager.auth;

import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.StrUtil;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.enums.PictureReviewStatusEnum;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermissionConstant;
import cn.hutool.json.JSONUtil;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserAuthConfig;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserRole;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.SpaceUser;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.SpaceRoleEnum;
import com.ding.yulipicturewisdombackend.model.enums.SpaceTypeEnum;
import com.ding.yulipicturewisdombackend.service.SpaceUserService;
import com.ding.yulipicturewisdombackend.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 空间用户权限管理
 */
@Component
public class SpaceUserAuthManager {
    @Resource
    private UserService userService;

    @Resource
    private SpaceUserService spaceUserService;
    
    public static final SpaceUserAuthConfig SPACE_USER_AUTH_CONFIG;
    
    static {
        String json = ResourceUtil.readUtf8Str("biz/spaceUserAuthConfig.json");
        SPACE_USER_AUTH_CONFIG = JSONUtil.toBean(json, SpaceUserAuthConfig.class);
    }

    /**
     * 根据角色获取权限列表
     *
     * @param spaceUserRole 空间用户角色
     * @return 权限列表
     */
    public List<String> getPermissionsByRole(String spaceUserRole){
        if (StrUtil.isBlank(spaceUserRole)){
            return new ArrayList<>();
        }
        SpaceUserRole role = SPACE_USER_AUTH_CONFIG.getRoles()
                .stream()
                .filter(r -> r.getKey().equals(spaceUserRole))
                .findFirst()
                .orElse(null);
        if (role == null){
            return new ArrayList<>();
        }
        return role.getPermissions();
    }
    
    public List<String> getPermissionList(Space space,User loginUser){
        if (loginUser == null){
            return new ArrayList<>();
        }
        //管理员权限
        List<String> ADMIN_PERMISSION = getPermissionsByRole(SpaceRoleEnum.ADMIN.getValue());
        // 公共图库
        if (space == null){
            if(userService.isAdmin(loginUser)){
                return ADMIN_PERMISSION;
            }
            return new ArrayList<>();
        }
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(space.getSpaceType());
        if (spaceTypeEnum == null){
            return new ArrayList<>();
        }
        // 根据空间获取对应的权限
        switch (spaceTypeEnum){
            case PRIVATE:
                // 私有空间, 仅本人或者管理员有权限
                if (space.getUserId().equals(loginUser.getId()) || userService.isAdmin(loginUser)){
                    return ADMIN_PERMISSION;
                }
                return List.of();
            case TEAM:
                // 团队空间, 根据用户在空间中的角色返回权限
                SpaceUser spaceUser = spaceUserService.lambdaQuery()
                        .eq(SpaceUser::getSpaceId, space.getId())
                        .eq(SpaceUser::getUserId, loginUser.getId())
                        .one();
                if (spaceUser != null){
                    return getPermissionsByRole(spaceUser.getSpaceRole());
                } else {
                    return new ArrayList<>();
                }
        }
        return new ArrayList<>();
    }


    /** 只有审核通过且不属于任何空间的图片可供游客浏览或交由外部搜图。 */
    public static boolean isPublished(Picture picture) {
        return picture.getSpaceId() == null
                && Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(picture.getReviewStatus());
    }

    /** 图片详情及操作按钮按真实归属计算。删除的空间不可回退为公共图库。 */
    public List<String> getPicturePermissions(Picture picture, Space space, User loginUser) {
        if (picture.getSpaceId() != null) {
            if (space == null || !picture.getSpaceId().equals(space.getId())) {
                return List.of();
            }
            return getPermissionList(space, loginUser);
        }
        if (loginUser != null && (loginUser.getId().equals(picture.getUserId()) || userService.isAdmin(loginUser))) {
            return getPermissionsByRole(SpaceRoleEnum.EDITOR.getValue());
        }
        return isPublished(picture) ? List.of(SpaceUserPermissionConstant.PICTURE_VIEW) : List.of();
    }
}
