package com.ding.yulipicturewisdombackend.model.dto.space.analye;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SpaceUserAnalyzeRequest extends SpaceAnalyzeRequest {
    
    /**
     * 用户id
     */
    private Long userId;
    
    /**
     * 时间维度，可选值：day, week, month, year
     */
    private String timeDimension;
}
