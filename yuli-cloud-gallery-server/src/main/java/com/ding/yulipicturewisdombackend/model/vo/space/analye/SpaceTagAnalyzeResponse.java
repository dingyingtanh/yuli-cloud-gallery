package com.ding.yulipicturewisdombackend.model.vo.space.analye;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 空间标签分析响应
 *
 * @author ding
 * @date 2023/07/07
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SpaceTagAnalyzeResponse implements Serializable {
    /**
     * 标签
     */
    private String tag;
    
    /**
     * 使用次数
     */
    private Long count;
    
    @Serial
    private static final long serialVersionUID = 1L;
}
