package com.ding.yulipicturewisdombackend.manager.auth;

import cn.dev33.satoken.stp.StpInterface;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.ding.yulipicturewisdombackend.config.RequestWrapper;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermissionConstant;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.SpaceUser;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.service.PictureService;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.SpaceUserService;
import com.ding.yulipicturewisdombackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.util.WebUtils;

import java.util.List;

/** 依据实际操作的图片或成员关系定位空间，再从数据库计算当前登录人的权限。 */
@Component
public class StpInterfaceImpl implements StpInterface {
    @Resource
    private SpaceUserService spaceUserService;
    @Resource
    private PictureService pictureService;
    @Resource
    private UserService userService;
    @Resource
    private SpaceService spaceService;
    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        if (!StpKit.SPACE_TYPE.equals(loginType)) {
            return List.of();
        }
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        User user = userService.getLoginUser(request);
        ThrowUtils.throwIf(!String.valueOf(user.getId()).equals(String.valueOf(loginId)), ErrorCode.NO_AUTH_ERROR);
        String path = request.getRequestURI().substring(request.getContextPath().length());
        RequestWrapper cached = WebUtils.getNativeRequest(request, RequestWrapper.class);
        boolean formUpload = path.equals("/picture/upload") || path.equals("/picture/url/upload");
        ThrowUtils.throwIf(!formUpload && cached == null, ErrorCode.PARAMS_ERROR, "需要 JSON 请求体");
        JSONObject body = formUpload ? null : JSONUtil.parseObj(cached.getBody());
        return switch (path) {
            case "/spaceUser/edit", "/spaceUser/delete" -> {
                Long id = resourceId(request, body, "id");
                ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
                SpaceUser member = spaceUserService.getById(id);
                ThrowUtils.throwIf(member == null, ErrorCode.NOT_FOUND_ERROR);
                yield spacePermissions(member.getSpaceId(), user);
            }
            case "/spaceUser/add", "/spaceUser/get", "/spaceUser/list",
                    "/picture/edit/batch", "/picture/search/color" ->
                    spacePermissions(resourceId(request, body, "spaceId"), user);
            case "/picture/edit", "/picture/delete" -> picturePermissions(resourceId(request, body, "id"), user);
            case "/picture/out_painting/create_task" -> picturePermissions(resourceId(request, body, "pictureId"), user);
            case "/picture/upload", "/picture/url/upload" -> {
                Long id = resourceId(request, body, "id");
                Long spaceId = resourceId(request, body, "spaceId");
                if (id != null) {
                    yield picturePermissions(id, user);
                }
                yield spaceId == null ? List.of(SpaceUserPermissionConstant.PICTURE_UPLOAD) : spacePermissions(spaceId, user);
            }
            default -> List.of();
        };
    }

    private static Long resourceId(HttpServletRequest request, JSONObject body, String name) {
        String value = body == null ? request.getParameter(name) : body.getStr(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            long id = Long.parseLong(value);
            ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
            return id;
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "资源编号无效");
        }
    }

    private List<String> spacePermissions(Long spaceId, User user) {
        ThrowUtils.throwIf(spaceId == null, ErrorCode.PARAMS_ERROR);
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);
        return spaceUserAuthManager.getPermissionList(space, user);
    }

    private List<String> picturePermissions(Long id, User user) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        Space space = picture.getSpaceId() == null ? null : spaceService.getById(picture.getSpaceId());
        return spaceUserAuthManager.getPicturePermissions(picture, space, user);
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return List.of();
    }
}
