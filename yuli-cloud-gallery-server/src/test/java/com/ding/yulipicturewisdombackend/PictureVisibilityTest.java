package com.ding.yulipicturewisdombackend;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.ding.yulipicturewisdombackend.controller.PictureController;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.manager.CacheManager;
import com.ding.yulipicturewisdombackend.manager.auth.SpaceUserAuthManager;
import com.ding.yulipicturewisdombackend.mapper.PictureMapper;
import com.ding.yulipicturewisdombackend.mapper.SpaceUserMapper;
import com.ding.yulipicturewisdombackend.model.constant.UserConstant;
import com.ding.yulipicturewisdombackend.model.dto.picture.PictureEditRequest;
import com.ding.yulipicturewisdombackend.model.dto.picture.PictureQueryRequest;
import com.ding.yulipicturewisdombackend.model.dto.picture.PictureSubmissionQueryRequest;
import com.ding.yulipicturewisdombackend.model.dto.picture.SearchPictureByPictureRequest;
import com.ding.yulipicturewisdombackend.model.dto.user.PictureReviewRequest;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.vo.PictureSubmissionVO;
import com.ding.yulipicturewisdombackend.model.vo.PictureVO;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.UserService;
import com.ding.yulipicturewisdombackend.service.impl.PictureServiceImpl;
import com.ding.yulipicturewisdombackend.service.impl.SpaceUserServiceImpl;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PictureVisibilityTest {
    private final UserService users = mock(UserService.class);
    private final SpaceService spaces = mock(SpaceService.class);
    private final PictureServiceImpl pictures = new PictureServiceImpl();
    private final PictureController controller = new PictureController();
    private final User author = user(10);
    private final User colleague = user(20);
    private final User administrator = user(30);
    private SqlSession database;

    @BeforeEach
    void setUp() throws SQLException {
        var source = new UnpooledDataSource("org.h2.Driver",
                "jdbc:h2:mem:;MODE=MySQL;DATABASE_TO_UPPER=FALSE", "sa", "");
        var config = new MybatisConfiguration(new Environment("test", new JdbcTransactionFactory(), source));
        config.setMapUnderscoreToCamelCase(false);
        config.addMapper(PictureMapper.class);
        config.addMapper(SpaceUserMapper.class);
        var pagination = new MybatisPlusInterceptor();
        pagination.addInnerInterceptor(new PaginationInnerInterceptor());
        config.addInterceptor(pagination);
        database = new MybatisSqlSessionFactoryBuilder().build(config).openSession();
        try (var statement = database.getConnection().createStatement()) {
            statement.execute("""
                    CREATE TABLE picture (
                        id BIGINT PRIMARY KEY, url VARCHAR, name VARCHAR, introduction VARCHAR, tags VARCHAR,
                        category VARCHAR, picSize BIGINT, picWidth INT, picHeight INT, picScale DOUBLE,
                        picFormat VARCHAR, userId BIGINT, createTime TIMESTAMP, editTime TIMESTAMP,
                        updateTime TIMESTAMP, isDelete INT DEFAULT 0, reviewStatus INT, reviewMessage VARCHAR,
                        reviewerId BIGINT, reviewTime TIMESTAMP, thumbnailUrl VARCHAR, spaceId BIGINT, picColor VARCHAR)
                    """);
            statement.execute("""
                    INSERT INTO picture(id,userId,spaceId,reviewStatus,reviewMessage,reviewerId) VALUES
                    (1,10,NULL,1,NULL,NULL), (2,10,NULL,0,NULL,NULL), (3,10,NULL,2,'原退回原因',30),
                    (4,20,NULL,0,NULL,NULL), (5,10,100,0,NULL,NULL), (6,10,200,2,NULL,NULL)
                    """);
            statement.execute("CREATE TABLE space_user(id BIGINT,spaceId BIGINT,userId BIGINT,"
                    + "spaceRole VARCHAR,createTime TIMESTAMP,updateTime TIMESTAMP)");
            statement.execute("INSERT INTO space_user(id,spaceId,userId,spaceRole) VALUES (1,200,20,'editor')");
        }

        var members = new SpaceUserServiceImpl();
        ReflectionTestUtils.setField(members, "baseMapper", database.getMapper(SpaceUserMapper.class));
        var auth = new SpaceUserAuthManager();
        ReflectionTestUtils.setField(auth, "spaceUserService", members);
        ReflectionTestUtils.setField(auth, "userService", users);
        when(users.isAdmin(administrator)).thenReturn(true);
        when(spaces.getById(100L)).thenReturn(space(100L, 0));
        when(spaces.getById(200L)).thenReturn(space(200L, 1));
        ReflectionTestUtils.setField(pictures, "baseMapper", database.getMapper(PictureMapper.class));
        ReflectionTestUtils.setField(pictures, "userService", users);
        ReflectionTestUtils.setField(pictures, "spaceService", spaces);
        ReflectionTestUtils.setField(pictures, "spaceUserAuthManager", auth);
        ReflectionTestUtils.setField(pictures, "cacheManager", mock(CacheManager.class));
        ReflectionTestUtils.setField(controller, "userService", users);
        ReflectionTestUtils.setField(controller, "spaceService", spaces);
        ReflectionTestUtils.setField(controller, "pictureService", pictures);
        ReflectionTestUtils.setField(controller, "spaceUserAuthManager", auth);
    }

    @AfterEach
    void tearDown() {
        database.close();
    }

    @Test
    void publicDetailAndListRequireApprovalExceptForAuthorAndModerator() {
        var guest = new MockHttpServletRequest();
        assertEquals(1L, controller.getPictureVOById(1, guest).getData().getId());
        assertNull(guest.getSession(false));
        assertEquals(Set.of(1L), visibleIds(null, guest));
        for (long id : List.of(2L, 3L)) {
            assertThrows(BusinessException.class, () -> controller.getPictureVOById(id, guest));
            assertThrows(BusinessException.class, () -> controller.getPictureVOById(id, session(colleague)));
            assertEquals(id, controller.getPictureVOById(id, session(author)).getData().getId());
            assertEquals(id, controller.getPictureVOById(id, session(administrator)).getData().getId());
        }
    }

    @Test
    void spaceListsAndDirectLinksUseSpaceRolesEvenForLegacyUnreviewedFiles() {
        assertEquals(Set.of(5L), visibleIds(100L, session(author)));
        assertEquals(Set.of(5L), visibleIds(100L, session(administrator)));
        assertThrows(BusinessException.class, () -> visibleIds(100L, session(colleague)));
        assertThrows(BusinessException.class, () -> controller.getPictureVOById(5, session(colleague)));
        assertEquals(Set.of(6L), visibleIds(200L, session(colleague)));
        assertTrue(controller.getPictureVOById(6, session(colleague)).getData().getPermissions()
                .contains("picture:delete"));
        assertThrows(BusinessException.class, () -> visibleIds(200L, session(administrator)));
        assertThrows(BusinessException.class, () -> controller.getPictureVOById(6, session(author)));
    }

    @Test
    void onlyPublishedPublicImagesQualifyForExternalSearch() {
        for (long id : List.of(2L, 3L, 5L, 6L)) {
            var request = new SearchPictureByPictureRequest();
            request.setPictureId(id);
            assertThrows(BusinessException.class, () -> controller.searchPictureByPicture(request));
        }
    }

    @Test
    void submissionsAreScopedAndARevisionReplacesTheRejectedDraft() {
        var filter = new PictureSubmissionQueryRequest();
        filter.setReviewStatus(2);
        var rejected = controller.listMySubmissions(filter, session(author)).getData();
        assertEquals(1L, rejected.getTotal());
        assertEquals("原退回原因", rejected.getRecords().get(0).getReviewMessage());
        assertEquals(0L, controller.listMySubmissions(filter, session(colleague)).getData().getTotal());

        var edit = new PictureEditRequest();
        edit.setId(3L);
        edit.setName("修订稿");
        pictures.editPicture(edit, author);
        filter.setReviewStatus(0);
        var pending = controller.listMySubmissions(filter, session(author)).getData().getRecords();
        assertEquals(List.of(3L, 2L), pending.stream().map(PictureSubmissionVO::getId).toList());
        assertNull(pictures.getById(3L).getReviewMessage());
        assertNull(pictures.getById(3L).getReviewerId());
        var review = new PictureReviewRequest();
        review.setId(3L);
        review.setReviewStatus(2);
        review.setReviewMessage("   ");
        assertThrows(BusinessException.class, () -> pictures.doPictureReview(review, administrator));
        review.setReviewStatus(1);
        pictures.doPictureReview(review, administrator);
        assertEquals(Set.of(1L, 3L), visibleIds(null, new MockHttpServletRequest()));
    }

    private Set<Long> visibleIds(Long spaceId, MockHttpServletRequest viewer) {
        var query = new PictureQueryRequest();
        query.setSpaceId(spaceId);
        return controller.listPicturePageForUser(query, viewer).getData().getRecords()
                .stream().map(PictureVO::getId).collect(Collectors.toSet());
    }

    private static User user(long id) {
        User user = new User();
        user.setId(id);
        return user;
    }

    private Space space(long id, int type) {
        Space space = new Space();
        space.setId(id);
        space.setSpaceType(type);
        space.setUserId(author.getId());
        return space;
    }

    private MockHttpServletRequest session(User user) {
        var request = new MockHttpServletRequest();
        request.getSession().setAttribute(UserConstant.USER_LOGIN_STATE, user);
        when(users.getLoginUser(request)).thenReturn(user);
        return request;
    }
}
