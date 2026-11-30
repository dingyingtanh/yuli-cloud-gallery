package com.ding.yulipicturewisdombackend.manager.websocket;

import cn.hutool.core.util.ObjUtil;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.manager.auth.SpaceUserAuthManager;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermissionConstant;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.SpaceTypeEnum;
import com.ding.yulipicturewisdombackend.service.PictureService;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.List;
import java.util.Map;

/**
 *  WebSocket 拦截器，建议连接前要先校验
 */
@Component
@Slf4j
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    @Resource
    private UserService userService;

    @Resource
    private PictureService  pictureService;

    @Resource
    private SpaceService spaceService;

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;
    @Resource
    private PictureEditAccess pictureEditAccess;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        // 获取当前登录用户
        if (request instanceof ServletServerHttpRequest){
            HttpServletRequest httpServletRequest = ((ServletServerHttpRequest) request).getServletRequest();
            //从请求中获取参数
            String pictureId = httpServletRequest.getParameter("pictureId");
            long id;
            try {
                id = Long.parseLong(pictureId);
                if (id <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                response.setStatusCode(HttpStatus.BAD_REQUEST);
                log.error("缺少图片参数，拒绝握手");
                return false;
            }
            //获取当前登录用户
            User loginUser;
            try {
                loginUser = userService.getLoginUser(httpServletRequest);
            } catch (BusinessException ex) {
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return false;
            }
            if (ObjUtil.isEmpty(loginUser)) {
                log.error("用户未登录，拒绝握手");
                return false;
            }
            //校验用户是否有编辑当前图片的权限
            Picture picture = pictureService.getById(id);
            if (ObjUtil.isEmpty(picture)) {
                log.error("图片不存在，拒绝握手");
                return false;
            }

            Long spaceId = picture.getSpaceId();
            // 只有团队空间的图片才支持 WebSocket 协同编辑
            if (spaceId == null) {
                log.error("个人图片不支持协同编辑，拒绝握手");
                return false;
            }
            Space space = spaceService.getById(spaceId);
            if (space == null) {
                log.error("空间不存在，拒绝握手");
                return false;
            }
            if (SpaceTypeEnum.getEnumByValue(space.getSpaceType()) != SpaceTypeEnum.TEAM) {
                log.error("非团队空间不支持协同编辑，拒绝握手");
                return false;
            }
            // 团队空间：校验用户是否有编辑权限
            List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
            if (!permissionList.contains(SpaceUserPermissionConstant.PICTURE_EDIT)) {
                log.error("没有图片编辑权限，拒绝握手");
                return false;
            }
            var httpSession = httpServletRequest.getSession(false);
            if (httpSession == null) return false;
            pictureEditAccess.bindSession(httpSession, attributes);
            attributes.put("spaceId", spaceId);
            //设置attributes
            attributes.put("user", loginUser);
            attributes.put("userId", loginUser.getId());
            attributes.put("pictureId", picture.getId());
            return true;
        }
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, @Nullable Exception exception) {
    }
}
