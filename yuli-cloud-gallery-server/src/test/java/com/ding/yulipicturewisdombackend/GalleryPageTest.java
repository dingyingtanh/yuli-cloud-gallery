package com.ding.yulipicturewisdombackend;

import cn.hutool.core.lang.TypeReference;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ding.yulipicturewisdombackend.config.JsonConfig;
import com.ding.yulipicturewisdombackend.controller.PictureController;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.manager.CacheManager;
import com.ding.yulipicturewisdombackend.model.dto.picture.PictureQueryRequest;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.vo.PictureVO;
import com.ding.yulipicturewisdombackend.service.impl.PictureServiceImpl;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GalleryPageTest {
    @ParameterizedTest
    @CsvSource({"asc,ASC", "ascend,ASC", "desc,DESC", "descend,DESC"})
    void sortsTiedCreationTimesInTheRequestedDirection(String requestOrder, String sqlOrder) {
        PictureQueryRequest query = new PictureQueryRequest();
        query.setSortField("createTime");
        query.setSortOrder(requestOrder);
        String sql = new PictureServiceImpl().getQueryWrapper(query).getSqlSegment();
        assertEquals("ORDER BY createTime " + sqlOrder + ",id " + sqlOrder, sql.trim());
    }

    @Test
    void preservesDatesStatusAndLongIdsOnColdAndCachedResponses() throws Exception {
        Picture picture = new Picture();
        picture.setId(9_007_199_254_740_993L);
        picture.setCreateTime(Date.from(Instant.parse("2026-10-01T07:22:33Z")));
        picture.setEditTime(picture.getCreateTime());
        picture.setUpdateTime(picture.getCreateTime());
        picture.setReviewStatus(1);
        Page<PictureVO> result = new Page<>(1, 20, 1);
        result.setRecords(List.of(PictureVO.objToVo(picture)));
        Page<PictureVO> cached = JSONUtil.toBean(JSONUtil.toJsonStr(result), new TypeReference<Page<PictureVO>>() {}, false);
        var mapper = new JsonConfig().jacksonObjectMapper(Jackson2ObjectMapperBuilder.json()
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
        for (Page<PictureVO> page : List.of(result, cached)) {
            PictureVO record = page.getRecords().get(0);
            var json = mapper.valueToTree(record);
            assertEquals("9007199254740993", json.get("id").textValue());
            for (String field : List.of("createTime", "updateTime", "editTime")) {
                assertEquals(picture.getCreateTime().toInstant(), Instant.parse(json.get(field).textValue()));
            }
            assertEquals(1, record.getReviewStatus());
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void publicMutationsRotateCacheKeysAcrossNodes() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        Map<String, String> state = new HashMap<>();
        when(values.get(anyString())).thenAnswer(i -> state.get(i.getArgument(0)));
        when(values.setIfAbsent(anyString(), anyString()))
                .thenAnswer(i -> state.putIfAbsent(i.getArgument(0), i.getArgument(1)) == null);
        doAnswer(i -> state.put(i.getArgument(0), i.getArgument(1))).when(values).set(anyString(), anyString());
        CacheManager reader = new CacheManager();
        CacheManager writer = new CacheManager();
        ReflectionTestUtils.setField(reader, "stringRedisTemplate", redis);
        ReflectionTestUtils.setField(writer, "stringRedisTemplate", redis);
        String previous = reader.publicPageCacheKey("filtered-query");
        writer.pictureChanged(15L);
        assertEquals(previous, reader.publicPageCacheKey("filtered-query"));
        writer.pictureChanged(null);
        reader.getLocalCache().put(previous, "outdated");
        String current = reader.publicPageCacheKey("filtered-query");
        assertNotEquals(previous, current);
        assertNull(reader.getLocalCache().getIfPresent(current));
    }

    @Test
    void sharedCacheRejectsQueriesForPrivateSpaces() {
        PictureQueryRequest query = new PictureQueryRequest();
        query.setSpaceId(12L);
        assertThrows(BusinessException.class, () -> new PictureController().listPictureVOPageCache(query, null));
    }
}
