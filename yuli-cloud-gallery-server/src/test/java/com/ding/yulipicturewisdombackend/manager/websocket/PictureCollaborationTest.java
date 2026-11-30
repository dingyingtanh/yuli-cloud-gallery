package com.ding.yulipicturewisdombackend.manager.websocket;

import com.ding.yulipicturewisdombackend.config.JsonConfig;
import com.ding.yulipicturewisdombackend.manager.auth.SpaceUserAuthManager;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermissionConstant;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.SpaceTypeEnum;
import com.ding.yulipicturewisdombackend.model.vo.UserVO;
import com.ding.yulipicturewisdombackend.service.PictureService;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PictureCollaborationTest {
    private static final long PICTURE_ID = 9007199254740993L;
    private final ObjectMapper mapper = new JsonConfig().jacksonObjectMapper(Jackson2ObjectMapperBuilder.json());
    private final UserService users = mock(UserService.class);
    private final PictureEditHandler handler = new PictureEditHandler();

    private final Set<WebSocketSession> denied = new HashSet<>();

    @BeforeEach
    void initializeHandler() {
        PictureEditAccess access = mock(PictureEditAccess.class);
        when(access.authorized(anyLong(), anySet())).thenAnswer(call -> {
            Set<WebSocketSession> allowed = new HashSet<>(call.getArgument(1, Set.class));
            allowed.removeAll(denied);
            return allowed;
        });
        ReflectionTestUtils.setField(handler, "access", access);
        ReflectionTestUtils.setField(handler, "objectMapper", mapper);
        ReflectionTestUtils.setField(handler, "userService", users);
    }

    @Test
    void handshakeChecksTeamEditPermissionForTheRequestedLongId() throws Exception {
        PictureService pictures = mock(PictureService.class);
        SpaceService spaces = mock(SpaceService.class);
        SpaceUserAuthManager permissions = mock(SpaceUserAuthManager.class);
        WsHandshakeInterceptor handshake = new WsHandshakeInterceptor();
        ReflectionTestUtils.setField(handshake, "pictureEditAccess", new PictureEditAccess());
        ReflectionTestUtils.setField(handshake, "pictureService", pictures);
        ReflectionTestUtils.setField(handshake, "spaceService", spaces);
        ReflectionTestUtils.setField(handshake, "userService", users);
        ReflectionTestUtils.setField(handshake, "spaceUserAuthManager", permissions);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession();
        request.setParameter("pictureId", Long.toString(PICTURE_ID));
        User user = new User();
        user.setId(101L);
        when(users.getLoginUser(request)).thenReturn(user);
        Picture picture = new Picture();
        picture.setId(PICTURE_ID);
        picture.setSpaceId(123L);
        when(pictures.getById(PICTURE_ID)).thenReturn(picture);
        Space team = new Space();
        team.setSpaceType(SpaceTypeEnum.TEAM.getValue());
        when(spaces.getById(123L)).thenReturn(team);
        var incoming = new ServletServerHttpRequest(request);
        var outgoing = mock(ServerHttpResponse.class);
        var attributes = new HashMap<String, Object>();
        when(permissions.getPermissionList(team, user)).thenReturn(List.of(SpaceUserPermissionConstant.PICTURE_VIEW));
        assertFalse(handshake.beforeHandshake(incoming, outgoing, handler, attributes));
        assertTrue(attributes.isEmpty());
        when(permissions.getPermissionList(team, user)).thenReturn(List.of(SpaceUserPermissionConstant.PICTURE_EDIT));
        assertTrue(handshake.beforeHandshake(incoming, outgoing, handler, attributes));
        assertEquals(PICTURE_ID, attributes.get("pictureId"));
        assertEquals(request.getSession().getId(), attributes.get("httpSessionId"));
        assertEquals(123L, attributes.get("spaceId"));
        team.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        assertFalse(handshake.beforeHandshake(incoming, outgoing, handler, new HashMap<>()));
    }

    @Test
    void editingOwnershipFollowsTheSocketAndTransfersOnDisconnect() throws Exception {
        Client owner = join(PICTURE_ID, 9007199254740995L);
        send(owner, "ENTER_EDIT", null);
        assertTrue(owner.last().get("ownsEdit").booleanValue());

        Client peer = join(PICTURE_ID, 202L);
        assertEquals("ENTER_EDIT", peer.last().get("type").textValue());
        assertEquals("9007199254740995", peer.last().path("user").path("id").textValue());
        assertFalse(peer.last().get("ownsEdit").booleanValue());

        Client otherTab = join(PICTURE_ID, 9007199254740995L);
        int received = peer.messages.size();
        send(otherTab, "EDIT_ACTION", "ROTATE_LEFT");
        handler.afterConnectionClosed(otherTab.session, CloseStatus.NORMAL);
        assertEquals(received, peer.messages.size());

        Client differentPicture = join(PICTURE_ID - 1, 303L);
        send(owner, "EDIT_ACTION", "ROTATE_LEFT");
        assertEquals("ROTATE_LEFT", peer.last().get("editAction").textValue());
        assertEquals(1, differentPicture.messages.size());

        handler.handleTransportError(owner.session, new java.io.IOException());
        assertEquals("EXIT_EDIT", peer.last().get("type").textValue());
        send(peer, "ENTER_EDIT", null);
        assertTrue(peer.last().get("ownsEdit").booleanValue());
        handler.afterConnectionClosed(owner.session, CloseStatus.NORMAL);
        assertTrue(peer.last().get("ownsEdit").booleanValue());
    }

    @Test
    void revocationReleasesEditorAndDropsIncomingAndOutgoingActions() throws Exception {
        Client removed = join(PICTURE_ID, 101L);
        Client member = join(PICTURE_ID, 102L);
        send(removed, "ENTER_EDIT", null);
        int before = removed.messages.size();
        denied.add(removed.session);
        send(removed, "EDIT_ACTION", "ROTATE_LEFT");
        assertEquals("EXIT_EDIT", member.last().get("type").textValue());
        verify(removed.session).close(CloseStatus.POLICY_VIOLATION);
        send(member, "ENTER_EDIT", null);
        assertTrue(member.last().get("ownsEdit").booleanValue());
        send(member, "EDIT_ACTION", "ROTATE_RIGHT");
        assertEquals(before, removed.messages.size());
    }

    @Test
    void loggedOutListenerIsExcludedBeforeNextBroadcast() throws Exception {
        Client editor = join(PICTURE_ID, 101L);
        Client listener = join(PICTURE_ID, 102L);
        send(editor, "ENTER_EDIT", null);
        int before = listener.messages.size();
        denied.add(listener.session);
        send(editor, "EDIT_ACTION", "ROTATE_RIGHT");
        assertEquals(before, listener.messages.size());
        verify(listener.session).close(CloseStatus.POLICY_VIOLATION);
    }

    private record Client(WebSocketSession session, List<JsonNode> messages) {
        JsonNode last() { return messages.get(messages.size() - 1); }
    }

    private Client join(long pictureId, long userId) throws Exception {
        User user = new User();
        user.setId(userId);
        user.setUserName("成员" + userId);
        UserVO view = new UserVO();
        view.setId(userId);
        view.setUserName(user.getUserName());
        when(users.getUserVO(user)).thenReturn(view);
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getAttributes()).thenReturn(Map.of("user", user, "pictureId", pictureId));
        when(session.isOpen()).thenReturn(true);
        List<JsonNode> messages = new ArrayList<>();
        doAnswer(call -> {
            TextMessage message = call.getArgument(0);
            messages.add(mapper.readTree(message.getPayload()));
            return null;
        }).when(session).sendMessage(any(TextMessage.class));
        handler.afterConnectionEstablished(session);
        return new Client(session, messages);
    }

    private void send(Client client, String type, String editAction) throws Exception {
        Map<String, String> payload = new HashMap<>();
        payload.put("type", type);
        if (editAction != null) payload.put("editAction", editAction);
        handler.handleTextMessage(client.session, new TextMessage(mapper.writeValueAsString(payload)));
    }
}
