package com.ding.yulipicturewisdombackend;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ding.yulipicturewisdombackend.controller.SpaceUserController;
import com.ding.yulipicturewisdombackend.controller.UserController;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.manager.auth.StpKit;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermissionConstant;
import com.ding.yulipicturewisdombackend.model.dto.spaceuser.SpaceUserAddRequest;
import com.ding.yulipicturewisdombackend.model.dto.user.UserUpdateRequest;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountManagementTest {
    @Test
    void selfServiceAndAdministrativeUpdatesUseSeparateFieldPermissions() {
        UserService users = mock(UserService.class);
        UserController controller = new UserController();
        ReflectionTestUtils.setField(controller, "userService", users);
        var request = new MockHttpServletRequest();
        var current = new User();
        current.setId(100L);
        when(users.getLoginUser(request)).thenReturn(current);
        when(users.updateById(any(User.class))).thenReturn(true);

        var update = new UserUpdateRequest();
        update.setId(current.getId());
        update.setUserName("图库作者");
        controller.updateUser(update, request);
        var saved = ArgumentCaptor.forClass(User.class);
        verify(users).updateById(saved.capture());
        assertEquals("图库作者", saved.getValue().getUserName());
        assertNull(saved.getValue().getUserRole());

        update.setUserRole("user");
        assertThrows(BusinessException.class, () -> controller.updateUser(update, request));
        when(users.isAdmin(current)).thenReturn(true);
        controller.updateUser(update, request);
        verify(users, times(2)).updateById(saved.capture());
        assertEquals("user", saved.getValue().getUserRole());
    }

    @Test
    void membershipManagementDeclaresTheTeamPermission() throws Exception {
        var method = SpaceUserController.class.getMethod("addSpaceUser", SpaceUserAddRequest.class,
                HttpServletRequest.class);
        var permission = AnnotatedElementUtils.findMergedAnnotation(method, SaCheckPermission.class);
        assertNotNull(permission);
        assertEquals(StpKit.SPACE_TYPE, permission.type());
        assertArrayEquals(new String[]{SpaceUserPermissionConstant.SPACE_USER_MANAGE}, permission.value());
    }
}
