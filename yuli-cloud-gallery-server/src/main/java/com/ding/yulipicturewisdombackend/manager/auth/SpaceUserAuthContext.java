package com.ding.yulipicturewisdombackend.manager.auth;

import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.SpaceUser;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * SpaceUserAuthContext
 * 表示用户在特定空间内的授权上下文，包括关联的图片、空间和用户信息。
 * @author yupi
 */
@Data
public class SpaceUserAuthContext implements Serializable {

    /**
     * 临时参数，不同请求对应的id可能不同
     */
    private Long id;

    /**
     * 图片id
     */
    private Long pictureId;

    /**
     * 空间 ID
     */
    private Long spaceId;

    /**
     * 空间用户id
     */
    private Long spaceUserId;

    /**
     * 图片信息
     */
    private Picture picture;

    /**
     * 空间信息
     */
    private Space space;

    /**
     * 空间用户信息
     */
    private SpaceUser spaceUser;
    
    @Serial
    private static final long serialVersionUID = 1L;
}
