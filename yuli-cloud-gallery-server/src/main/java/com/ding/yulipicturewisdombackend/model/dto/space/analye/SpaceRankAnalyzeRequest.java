package com.ding.yulipicturewisdombackend.model.dto.space.analye;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 空间排名分析请求
 */
@Data
public class SpaceRankAnalyzeRequest implements Serializable {
    /**
     * 排名前N空间
     */
    private Integer topN = 10;
    
    @Serial
    private static final long serialVersionUID = 1L;
}
