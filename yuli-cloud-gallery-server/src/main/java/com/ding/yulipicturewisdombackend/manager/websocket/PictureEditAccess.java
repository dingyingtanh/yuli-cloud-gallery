package com.ding.yulipicturewisdombackend.manager.websocket;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ding.yulipicturewisdombackend.manager.auth.SpaceUserAuthManager;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermissionConstant;
import com.ding.yulipicturewisdombackend.model.constant.UserConstant;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.SpaceUser;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.SpaceTypeEnum;
import com.ding.yulipicturewisdombackend.service.PictureService;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.SpaceUserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** 在活动发生时重新核验图片、团队角色和登录会话；房间内仅复用本次核验结果。 */
@Component
@Slf4j
class PictureEditAccess {
    @Resource private PictureService pictureService;
    @Resource private SpaceService spaceService;
    @Resource private SpaceUserService spaceUserService;
    @Resource private SpaceUserAuthManager permissions;
    @Autowired(required = false) private SessionRepository<? extends Session> sessionRepository;

    /** 分布式会话仅保留标识，避免长连接引用原握手请求和响应。 */
    void bindSession(HttpSession session, Map<String, Object> attributes) {
        attributes.put("httpSessionId", session.getId());
        if (sessionRepository == null) attributes.put("httpSession", session);
    }

    Set<WebSocketSession> authorized(long pictureId, Set<WebSocketSession> connections) {
        if (connections.isEmpty()) return Set.of();
        try {
            Picture picture = pictureService.getById(pictureId);
            if (picture == null || picture.getSpaceId() == null) return Set.of();
            Space space = spaceService.getById(picture.getSpaceId());
            if (space == null || SpaceTypeEnum.getEnumByValue(space.getSpaceType()) != SpaceTypeEnum.TEAM) {
                return Set.of();
            }
            Map<WebSocketSession, Long> candidates = new HashMap<>();
            Map<String, Long> identities = new HashMap<>();
            for (WebSocketSession connection : connections) {
                Map<String, Object> attrs = connection.getAttributes();
                if (!connection.isOpen() || !picture.getSpaceId().equals(attrs.get("spaceId"))) continue;
                HttpSession http = (HttpSession) attrs.get("httpSession");
                String sessionId = (String) attrs.get("httpSessionId");
                if (sessionId == null || (sessionRepository == null && http == null)) continue;
                if (!identities.containsKey(sessionId)) identities.put(sessionId, loginId(http, sessionId));
                Long currentId = identities.get(sessionId);
                if (currentId != null && currentId.equals(attrs.get("userId"))) candidates.put(connection, currentId);
            }
            if (candidates.isEmpty()) return Set.of();
            Set<Long> editors = new HashSet<>();
            for (SpaceUser member : spaceUserService.list(Wrappers.<SpaceUser>lambdaQuery()
                    .eq(SpaceUser::getSpaceId, picture.getSpaceId())
                    .in(SpaceUser::getUserId, new HashSet<>(candidates.values())))) {
                if (permissions.getPermissionsByRole(member.getSpaceRole()).contains(SpaceUserPermissionConstant.PICTURE_EDIT)) {
                    editors.add(member.getUserId());
                }
            }
            candidates.values().removeIf(id -> !editors.contains(id));
            return candidates.keySet();
        } catch (RuntimeException e) {
            log.warn("无法核验图片协作权限，关闭本房间连接，pictureId={}", pictureId, e);
            return Set.of();
        }
    }

    private Long loginId(HttpSession original, String id) {
        // 共享会话仅查不保存，其他节点上的注销和会话过期均生效。
        Object value;
        if (sessionRepository != null) {
            Session current = sessionRepository.findById(id);
            value = current == null ? null : current.getAttribute(UserConstant.USER_LOGIN_STATE);
        } else {
            try {
                value = original.getAttribute(UserConstant.USER_LOGIN_STATE);
            } catch (IllegalStateException expired) {
                return null;
            }
        }
        return value instanceof User user ? user.getId() : null;
    }
}
