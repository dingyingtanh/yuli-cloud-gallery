package com.ding.yulipicturewisdombackend.model.enums;

import cn.hutool.core.util.ObjUtil;
import lombok.Getter;

/**
 * 图片审核状态枚举
 *
 * @author ding
 */
@Getter
public enum PictureReviewStatusEnum {
    //审核状态：0-待审核; 1-通过; 2-拒绝
    REVIEWING("待审核", 0),
    PASS("通过", 1),
    REJECT("拒绝", 2);


    private final String text;
    private final int value;
    /**
     * 枚举构造函数
     *
     * @param value    状态码
     * @param text 状态信息
     */
    PictureReviewStatusEnum(String text, int value) {
        this.value = value;
        this.text = text;
    }

    /**
     * 根据状态码获取枚举
     *
     * @param value 状态码
     * @return 枚举
     */
    public static PictureReviewStatusEnum getEnumByValue(Integer value){
        if (ObjUtil.isEmpty(value)){
            return null;
        }
        for (PictureReviewStatusEnum pictureReviewStatusEnum : PictureReviewStatusEnum.values()){
            if (pictureReviewStatusEnum.value == value){
                return pictureReviewStatusEnum;
            }
        }
        return null;
    }
}
