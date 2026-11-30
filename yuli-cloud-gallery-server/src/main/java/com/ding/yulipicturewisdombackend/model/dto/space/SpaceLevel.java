package com.ding.yulipicturewisdombackend.model.dto.space;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 空间等级
 * @author: ding
 * @date: 2021/1/17
 * @description:
 */
@Data
@AllArgsConstructor
public class SpaceLevel {

    private int value ;

    private String text;

    private long maxColor;

    private long maxSize;
}
