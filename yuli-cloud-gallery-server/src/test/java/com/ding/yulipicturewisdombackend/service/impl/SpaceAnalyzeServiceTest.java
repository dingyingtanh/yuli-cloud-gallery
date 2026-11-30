package com.ding.yulipicturewisdombackend.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.mapper.PictureMapper;
import com.ding.yulipicturewisdombackend.model.dto.space.analye.SpaceUsageAnalyzeRequest;
import com.ding.yulipicturewisdombackend.model.dto.space.analye.SpaceUserAnalyzeRequest;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.vo.space.analye.SpaceUserAnalyzeResponse;
import com.ding.yulipicturewisdombackend.service.PictureService;
import com.ding.yulipicturewisdombackend.service.UserService;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpaceAnalyzeServiceTest {
    private final User admin = new User();
    private final SpaceAnalyzeServiceImpl service = new SpaceAnalyzeServiceImpl();
    private SqlSession session;

    @BeforeEach
    void setUp() throws SQLException {
        var dataSource = new UnpooledDataSource("org.h2.Driver",
                "jdbc:h2:mem:;MODE=MySQL;DATABASE_TO_UPPER=FALSE", "sa", "");
        var configuration = new MybatisConfiguration(new Environment("test", new JdbcTransactionFactory(), dataSource));
        configuration.setMapUnderscoreToCamelCase(false);
        configuration.addMapper(PictureMapper.class);
        session = new MybatisSqlSessionFactoryBuilder().build(configuration).openSession();
        service.pictureService = mock(PictureService.class);
        when(service.pictureService.getBaseMapper()).thenReturn(session.getMapper(PictureMapper.class));
        service.userService = mock(UserService.class);
        when(service.userService.isAdmin(admin)).thenReturn(true);
        try (Statement sql = session.getConnection().createStatement()) {
            sql.execute("""
                    CREATE TABLE picture (
                        spaceId BIGINT, userId BIGINT, createTime DATE, picSize BIGINT, isDelete INT
                    )
                    """);
        }
    }

    @AfterEach
    void tearDown() {
        session.close();
    }

    private void insertPictures() throws SQLException {
        try (Statement sql = session.getConnection().createStatement()) {
            sql.executeUpdate("""
                    INSERT INTO picture (spaceId, userId, createTime, picSize, isDelete) VALUES
                    (NULL, 100, '2026-01-01', 3000000000, 0),
                    (NULL, 101, '2026-01-01', NULL, 0),
                    (NULL, 100, '2025-12-31', 5, 0),
                    (20,   100, '2026-01-02', 8, 0),
                    (NULL, 100, '2026-01-03', 55, 1)
                    """);
        }
    }

    @Test
    void usageCountsVisiblePicturesIncludingThoseWithoutSize() throws SQLException {
        insertPictures();
        var request = new SpaceUsageAnalyzeRequest();
        request.setQueryPublic(true);
        var publicUsage = service.getSpaceUsageAnalyze(request, admin);
        assertEquals(3L, publicUsage.getUsedCount());
        assertEquals(3_000_000_005L, publicUsage.getUsedSize());
        assertNull(publicUsage.getMaxSize());
        assertNull(publicUsage.getMaxCount());

        request.setQueryPublic(false);
        request.setQueryAll(true);
        var allUsage = service.getSpaceUsageAnalyze(request, admin);
        assertEquals(4L, allUsage.getUsedCount());
        assertEquals(3_000_000_013L, allUsage.getUsedSize());
    }

    @Test
    void reportsZeroUsageForEmptyGallery() {
        var request = new SpaceUsageAnalyzeRequest();
        request.setQueryPublic(true);
        var empty = service.getSpaceUsageAnalyze(request, admin);
        assertEquals(0L, empty.getUsedCount());
        assertEquals(0L, empty.getUsedSize());
    }

    @Test
    void countsPicturesWhenAllSizesAreUnknown() throws SQLException {
        try (Statement sql = session.getConnection().createStatement()) {
            sql.executeUpdate("INSERT INTO picture (isDelete) VALUES (0)");
        }
        var request = new SpaceUsageAnalyzeRequest();
        request.setQueryPublic(true);
        var unknownSize = service.getSpaceUsageAnalyze(request, admin);
        assertEquals(1L, unknownSize.getUsedCount());
        assertEquals(0L, unknownSize.getUsedSize());
    }

    @Test
    void yearlyCountsRespectGalleryScopeAndOptionalUserFilter() throws SQLException {
        insertPictures();
        var request = new SpaceUserAnalyzeRequest();
        request.setQueryPublic(true);
        request.setTimeDimension("year");
        var previousYear = new SpaceUserAnalyzeResponse("2025", 1L);
        assertEquals(List.of(previousYear, new SpaceUserAnalyzeResponse("2026", 2L)),
                service.getSpaceUserAnalyze(request, admin));
        request.setUserId(100L);
        assertEquals(List.of(previousYear, new SpaceUserAnalyzeResponse("2026", 1L)),
                service.getSpaceUserAnalyze(request, admin));
        request.setUserId(200L);
        assertTrue(service.getSpaceUserAnalyze(request, admin).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "quarter")
    void rejectsMissingOrUnsupportedTimeDimensions(String dimension) {
        var request = new SpaceUserAnalyzeRequest();
        request.setQueryAll(true);
        request.setTimeDimension(dimension);
        var error = assertThrows(BusinessException.class, () -> service.getSpaceUserAnalyze(request, admin));
        assertEquals(ErrorCode.PARAMS_ERROR.getCode(), error.getCode());
    }
}
