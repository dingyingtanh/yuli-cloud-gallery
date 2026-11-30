package com.ding.yulipicturewisdombackend.manager.websocket;

import com.ding.yulipicturewisdombackend.manager.websocket.model.PictureEditActionEnum;
import com.ding.yulipicturewisdombackend.manager.websocket.model.PictureEditMessageTypeEnum;
import com.ding.yulipicturewisdombackend.manager.websocket.model.PictureEditRequestMessage;
import com.ding.yulipicturewisdombackend.manager.websocket.model.PictureEditResponseMessage;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class PictureEditHandler extends TextWebSocketHandler {
    @Resource
    private UserService userService;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private PictureEditAccess access;

    private final Map<Long, EditRoom> rooms = new ConcurrentHashMap<>();

    /** 同一张图的成员、编辑权和消息顺序由同一把房间锁保护。 */
    private static class EditRoom {
        private final Set<WebSocketSession> sessions = new HashSet<>();
        private WebSocketSession editor;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long pictureId = (Long) session.getAttributes().get("pictureId");
        User user = (User) session.getAttributes().get("user");
        rooms.compute(pictureId, (id, current) -> {
            EditRoom room = current == null ? new EditRoom() : current;
            synchronized (room) {
                room.sessions.add(session);
            }
            return room;
        });
        dispatch(pictureId, session, false, room -> {
            broadcast(room, message(PictureEditMessageTypeEnum.INFO, user, "加入编辑"), null);
            if (room.editor != null) {
                User editor = (User) room.editor.getAttributes().get("user");
                send(session, message(PictureEditMessageTypeEnum.ENTER_EDIT, editor, "正在编辑图片"), room);
            }
        });
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        PictureEditRequestMessage request = objectMapper.readValue(message.getPayload(), PictureEditRequestMessage.class);
        User user = (User) session.getAttributes().get("user");
        Long pictureId = (Long) session.getAttributes().get("pictureId");
        PictureEditMessageTypeEnum type = PictureEditMessageTypeEnum.getEnumByValue(request.getType());
        if (type == PictureEditMessageTypeEnum.ENTER_EDIT) {
            handleEnterEditMessage(request, session, user, pictureId);
        } else if (type == PictureEditMessageTypeEnum.EXIT_EDIT) {
            handleExitEditMessage(request, session, user, pictureId);
        } else if (type == PictureEditMessageTypeEnum.EDIT_ACTION) {
            handleEditActionMessage(request, session, user, pictureId);
        } else {
            dispatch(pictureId, session, false, room ->
                    send(session, message(PictureEditMessageTypeEnum.ERROR, user, "消息类型错误"), room));
        }
    }

    /** 编辑权归属于申请的连接，避免同一用户的另一个标签页占用或释放它。 */
    public void handleEnterEditMessage(PictureEditRequestMessage request, WebSocketSession session, User user, Long pictureId) {
        dispatch(pictureId, session, false, room -> {
            if (room.editor == null) {
                room.editor = session;
                broadcast(room, message(PictureEditMessageTypeEnum.ENTER_EDIT, user, "开始编辑图片"), null);
            } else {
                User editor = (User) room.editor.getAttributes().get("user");
                send(session, message(PictureEditMessageTypeEnum.ENTER_EDIT, editor, "正在编辑图片"), room);
            }
        });
    }

    public void handleEditActionMessage(PictureEditRequestMessage request, WebSocketSession session, User user, Long pictureId) {
        PictureEditActionEnum action = PictureEditActionEnum.getEnumByValue(request.getEditAction());
        if (action == null) return;
        dispatch(pictureId, session, false, room -> {
            if (room.editor != session) return;
            PictureEditResponseMessage response = message(PictureEditMessageTypeEnum.EDIT_ACTION, user, "执行" + action.getText());
            response.setEditAction(action.getValue());
            broadcast(room, response, session);
        });
    }

    public void handleExitEditMessage(PictureEditRequestMessage request, WebSocketSession session, User user, Long pictureId) {
        dispatch(pictureId, session, false, room -> release(room, session, user));
    }

    private void release(EditRoom room, WebSocketSession session, User user) {
        if (room.editor == session) {
            room.editor = null;
            broadcast(room, message(PictureEditMessageTypeEnum.EXIT_EDIT, user, "退出编辑图片"), null);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long pictureId = (Long) session.getAttributes().get("pictureId");
        dispatch(pictureId, session, true, room -> {});
    }

    /** 每次分发前剔除已登出或被撤权的连接，再将释放编辑权的消息交给仍有权限的成员。 */
    private void dispatch(long pictureId, WebSocketSession actor, boolean leaving, Consumer<EditRoom> action) {
        EditRoom room = rooms.get(pictureId);
        if (room == null) return;
        List<WebSocketSession> denied = new ArrayList<>();
        boolean empty;
        synchronized (room) {
            if (!room.sessions.contains(actor)) return;
            if (leaving) room.sessions.remove(actor);
            Set<WebSocketSession> allowed = access.authorized(pictureId, room.sessions);
            for (WebSocketSession connection : room.sessions) {
                if (!allowed.contains(connection)) denied.add(connection);
            }
            room.sessions.removeAll(denied);
            if (room.editor != null && !room.sessions.contains(room.editor)) {
                WebSocketSession previous = room.editor;
                release(room, previous, (User) previous.getAttributes().get("user"));
            }
            if (!leaving && room.sessions.contains(actor)) action.accept(room);
            empty = room.sessions.isEmpty();
        }
        if (empty) {
            rooms.computeIfPresent(pictureId, (id, active) -> {
                synchronized (active) {
                    return active == room && active.sessions.isEmpty() ? null : active;
                }
            });
        }
        for (WebSocketSession connection : denied) {
            try {
                if (connection.isOpen()) connection.close(CloseStatus.POLICY_VIOLATION);
            } catch (IOException | IllegalStateException ex) {
                log.debug("协作连接已移出房间，关闭失败 {}", connection.getId(), ex);
            }
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws IOException {
        afterConnectionClosed(session, CloseStatus.SERVER_ERROR);
        if (session.isOpen()) session.close(CloseStatus.SERVER_ERROR);
    }

    private PictureEditResponseMessage message(PictureEditMessageTypeEnum type, User user, String action) {
        PictureEditResponseMessage response = new PictureEditResponseMessage();
        response.setType(type.getValue());
        response.setMessage(user.getUserName() + action);
        response.setUser(userService.getUserVO(user));
        return response;
    }

    private void broadcast(EditRoom room, PictureEditResponseMessage response, WebSocketSession exclude) {
        for (WebSocketSession recipient : room.sessions) {
            if (recipient != exclude) send(recipient, response, room);
        }
    }

    private void send(WebSocketSession recipient, PictureEditResponseMessage response, EditRoom room) {
        if (!recipient.isOpen()) return;
        response.setOwnsEdit(recipient == room.editor);
        try {
            recipient.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
        } catch (IOException | IllegalStateException e) {
            log.debug("协作消息未送达会话 {}", recipient.getId(), e);
        }
    }
}
