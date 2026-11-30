package com.ding.yulipicturewisdombackend.manager.websocket;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.ding.yulipicturewisdombackend.manager.auth.SpaceUserAuthManager;
import com.ding.yulipicturewisdombackend.model.constant.UserConstant;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.SpaceUser;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.SpaceTypeEnum;
import com.ding.yulipicturewisdombackend.service.PictureService;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.SpaceUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.session.MapSession;
import org.springframework.session.SessionRepository;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.WebSocketSession;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PictureEditAccessTest {
    private final PictureEditAccess access = new PictureEditAccess();
    private final SpaceUserService members = mock(SpaceUserService.class);
    private final WebSocketSession connection = mock(WebSocketSession.class);
    private final MockHttpSession http = new MockHttpSession();
    private final User user = new User();
    private final SpaceUser member = new SpaceUser();

    @BeforeEach
    void initialize() {
        user.setId(11L);
        http.setAttribute(UserConstant.USER_LOGIN_STATE, user);
        when(connection.isOpen()).thenReturn(true);
        when(connection.getAttributes()).thenReturn(Map.of("httpSession", http, "httpSessionId", http.getId(),
                "spaceId", 13L, "userId", 11L));
        Picture picture = new Picture();
        picture.setSpaceId(13L);
        PictureService pictures = mock(PictureService.class);
        when(pictures.getById(19L)).thenReturn(picture);
        Space space = new Space();
        space.setSpaceType(SpaceTypeEnum.TEAM.getValue());
        SpaceService spaces = mock(SpaceService.class);
        when(spaces.getById(13L)).thenReturn(space);
        member.setUserId(11L);
        member.setSpaceRole("editor");
        when(members.list(org.mockito.ArgumentMatchers.<Wrapper<SpaceUser>>any())).thenReturn(List.of(member));
        ReflectionTestUtils.setField(access, "pictureService", pictures);
        ReflectionTestUtils.setField(access, "spaceService", spaces);
        ReflectionTestUtils.setField(access, "spaceUserService", members);
        ReflectionTestUtils.setField(access, "permissions", new SpaceUserAuthManager());
    }

    @Test
    void newlyDowngradedRemovedAndLoggedOutMembersLoseAuthorization() {
        assertEquals(Set.of(connection), access.authorized(19L, Set.of(connection)));
        member.setSpaceRole("viewer");
        assertTrue(access.authorized(19L, Set.of(connection)).isEmpty());
        member.setSpaceRole("editor");
        when(members.list(org.mockito.ArgumentMatchers.<Wrapper<SpaceUser>>any())).thenReturn(List.of());
        assertTrue(access.authorized(19L, Set.of(connection)).isEmpty());
        when(members.list(org.mockito.ArgumentMatchers.<Wrapper<SpaceUser>>any())).thenReturn(List.of(member));
        http.invalidate();
        assertTrue(access.authorized(19L, Set.of(connection)).isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void distributedLogoutSupersedesLocalSnapshotAndNeverRefreshesSession() {
        SessionRepository<MapSession> repository = mock(SessionRepository.class);
        ReflectionTestUtils.setField(access, "sessionRepository", repository);
        Map<String, Object> attrs = new java.util.HashMap<>(Map.of("userId", 11L, "spaceId", 13L));
        access.bindSession(http, attrs);
        assertFalse(attrs.containsKey("httpSession"));
        when(connection.getAttributes()).thenReturn(attrs);
        MapSession active = new MapSession(http.getId());
        active.setAttribute(UserConstant.USER_LOGIN_STATE, user);
        when(repository.findById(http.getId())).thenReturn(active).thenReturn(null);
        assertEquals(Set.of(connection), access.authorized(19L, Set.of(connection)));
        assertTrue(access.authorized(19L, Set.of(connection)).isEmpty());
        verify(repository, never()).save(any());
    }
}
