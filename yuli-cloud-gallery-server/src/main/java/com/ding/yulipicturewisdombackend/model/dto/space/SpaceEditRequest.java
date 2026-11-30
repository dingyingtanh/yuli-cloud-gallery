package com.ding.yulipicturewisdombackend.model.dto.space;

import lombok.Data;

import java.io.Serializable;

/**
 * 编辑请求
 *
 * @author yuli
 */
@Data
public class SpaceEditRequest implements Serializable {

    /**
     * 空间id
     */
    private Long id;

    /**
     * 空间名称
     */
    private String spaceName;
}
