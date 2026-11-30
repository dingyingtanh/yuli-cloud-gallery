package com.ding.yulipicturewisdombackend.annotation;


import com.ding.yulipicturewisdombackend.model.enums.UserRoleEnum;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
/**
 * 权限校验注解
 */

// 方法级别的注解
@Target(ElementType.METHOD)
// 运行时校验
@Retention(RetentionPolicy.RUNTIME)
public @interface AuthCheck {
    /**
     * 必须有某个角色
     *
     * @return 角色名称
     */
    String mustRole() default "";
}
