package com.ding.yulipicturewisdombackend.model.dto.user;

import com.ding.yulipicturewisdombackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;


import java.io.Serial;
import java.io.Serializable;

/**
 * 用户查询请求
 */
@EqualsAndHashCode(callSuper = true) // 继承父类属性
@Data
public class UserQueryRequest extends PageRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 用户昵称
     */
    private String userName;

    /**
     * 账号
     */
     private String userAccount;

    /**
     * 简介
     */
     private String userProfile;

    /**
     * 用户角色: user, admin
     */
     private String userRole;
}
