package com.ding.yulipicturewisdombackend.model.enums;

import cn.hutool.core.util.ObjUtil;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

@Getter
public enum SpaceRoleEnum {
    VIEWER("浏览器","viewer"),
    EDITOR("编辑器","editor"),
    ADMIN("管理员","admin");
    
    private final String text;
    
    private final String value;
    
    SpaceRoleEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }
    
    /**
     * 根据值获取枚举
     * @param value 值
     * @return 枚举
     */
    public static SpaceRoleEnum getEnumByValue(String value){
        if (ObjUtil.isEmpty(value)){
            return null;
        }
        for (SpaceRoleEnum anEnum : SpaceRoleEnum.values()){
            if (anEnum.value.equals(value)){
                return anEnum;
            }
        }
        return null;
    }
    
    /**
     * 获取所有枚举的文本
     * @return 所有枚举的文本
     */
    public static List<String> getAllTexts(){
        return Arrays.stream(SpaceRoleEnum.values())
                .map(SpaceRoleEnum::getText)
                .toList();
    }
    
    
    /**
     * 获取所有枚举的值
     * @return 所有枚举的值
     */
    public static List<String> getAllValues(){
        return Arrays.stream(SpaceRoleEnum.values())
                .map(SpaceRoleEnum::getValue)
                .toList();
    }
}
