package com.ding.yulipicturewisdombackend.model.dto.picture;

import com.ding.yulipicturewisdombackend.api.aliyunai.model.CreateOutPaintingTaskRequest;
import com.ding.yulipicturewisdombackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class CreatePictureOutPaintingTaskRequest implements Serializable{

    /**
     * 图片id
     */
    private Long pictureId;

    /**
     * 扩图参数
     */
    private CreateOutPaintingTaskRequest.Parameters parameters;
    
    @Serial
    public static final long serialVersionUID = 1L;
}
