package com.ding.yulipicturewisdombackend.model.dto.picture;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class SearchPictureByPictureRequest implements Serializable {
    /**
     * 图片id
     */
    private Long pictureId;

    @Serial
    private static final long serialVersionUID = 1L;
}

