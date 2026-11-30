package com.ding.yulipicturewisdombackend;

import com.ding.yulipicturewisdombackend.model.dto.picture.PictureQueryRequest;
import com.ding.yulipicturewisdombackend.service.impl.PictureServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GalleryFilterTest {
    @Test
    void indexedTagsPreservePunctuationThroughBindingAndQueryConditions() {
        var request = new MockHttpServletRequest();
        List<String> tags = List.of("蓝,绿", "100%_完成", "a\"b\\c");
        for (int i = 0; i < tags.size(); i++) {
            request.addParameter("tags[" + i + "]", tags.get(i));
        }
        PictureQueryRequest query = bind(request);
        assertEquals(tags, query.getTags());

        var wrapper = new PictureServiceImpl().getQueryWrapper(query);
        String sql = wrapper.getSqlSegment();
        assertEquals(tags.size(), sql.split("JSON_CONTAINS", -1).length - 1);
        assertFalse(sql.contains(" LIKE "));
        assertTrue(wrapper.getParamNameValuePairs().values().containsAll(tags));
    }

    @Test
    void legacyCommaSeparatedTagsStillBind() {
        var request = new MockHttpServletRequest();
        request.addParameter("tags", "艺术,生活");
        assertEquals(List.of("艺术", "生活"), bind(request).getTags());
    }

    private PictureQueryRequest bind(MockHttpServletRequest request) {
        var query = new PictureQueryRequest();
        var binder = new ServletRequestDataBinder(query);
        binder.setConversionService(new DefaultFormattingConversionService());
        binder.bind(request);
        assertFalse(binder.getBindingResult().hasErrors());
        return query;
    }
}
