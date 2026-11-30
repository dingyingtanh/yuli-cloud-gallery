package com.ding.yulipicturewisdombackend.model.vo;

import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.enums.PictureReviewStatusEnum;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.util.Date;

/** 作者私有的投稿摘要。公共图库复用的 PictureVO 不携带审核原因。 */
@Data
public class PictureSubmissionVO {
    private Long id;
    private String name;
    private String url;
    private String thumbnailUrl;
    private Integer reviewStatus;
    private String reviewMessage;
    private Date createTime;
    private Date editTime;
    private Date updateTime;

    /** 退回状态附带最后一次退回的说明，待审核重提稿不显示旧意见。 */
    public static PictureSubmissionVO from(Picture picture) {
        PictureSubmissionVO submission = new PictureSubmissionVO();
        BeanUtils.copyProperties(picture, submission, "reviewMessage");
        if (Integer.valueOf(PictureReviewStatusEnum.REJECT.getValue()).equals(picture.getReviewStatus())) {
            submission.setReviewMessage(picture.getReviewMessage());
        }
        return submission;
    }
}
