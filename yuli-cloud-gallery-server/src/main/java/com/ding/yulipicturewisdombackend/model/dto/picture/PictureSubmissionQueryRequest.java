package com.ding.yulipicturewisdombackend.model.dto.picture;

import lombok.Data;

/** 投稿筛选只接收页码、页大小和审核状态；作者身份取自服务端会话。 */
@Data
public class PictureSubmissionQueryRequest {
    private int current = 1;
    private int pageSize = 10;
    private Integer reviewStatus;
}
