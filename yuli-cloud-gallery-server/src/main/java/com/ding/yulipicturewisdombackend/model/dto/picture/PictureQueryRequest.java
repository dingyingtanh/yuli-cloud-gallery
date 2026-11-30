package com.ding.yulipicturewisdombackend.model.dto.picture;

import com.ding.yulipicturewisdombackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 图片查询请求分页
 *
 * @author ding
 */

@EqualsAndHashCode(callSuper = true) //使用 @EqualsAndHashCode(callSuper = true) 是为了：
// 保证相等的完整性：父类和子类的所有字段都参与比较
// 避免潜在Bug：防止因忽略父类字段导致错误的相等判断
// 符合业务逻辑：查询请求的分页参数也是查询条件的一部分，应该参与比较
@Data
public class PictureQueryRequest extends PageRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 图片名称
     */
    private String name;

    /**
     * 简介
     */
    private String introduction;

    /**
     * 分类
     */
    private String category;

    /**
     * 标签
     */
    private List<String> tags;

    /**
     * 文件体积
     */
    private Long picSize;

    /**
     * 图片宽度
     */
    private Integer picWidth;

    /**
     * 图片高度
     */
    private Integer picHeight;

    /**
     * 图片比例
     */
    private Double picScale;

    /**
     * 图片格式
     */
    private String picFormat;

    /**
     * 搜索词（同时搜名称、简介等）
     */
    private String searchText;

    /**
     * 用户 id
     */
    private Long userId;

    /**
     * 状态：0-待审核; 1-通过; 2-拒绝
     */
    private Integer reviewStatus;

    /**
     * 审核信息
     */
    private String reviewMessage;

    /**
     * 审核人 id
     */
    private Long reviewerId;

    /**
     * 缩略图 url
     */
    private String thumbnailUrl;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 是否只查询 spaceId为null的数据
     */
    private boolean nullSpaceId;

    /**
     * 编辑开始时间
     */
    private String startEditTime;

    /**
     * 编辑结束时间
     */
    private String endEditTime;
    @Serial
    private static final long serialVersionUID = 1L;
}
