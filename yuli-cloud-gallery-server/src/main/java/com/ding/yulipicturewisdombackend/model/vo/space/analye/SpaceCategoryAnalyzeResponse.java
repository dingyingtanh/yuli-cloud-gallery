package com.ding.yulipicturewisdombackend.model.vo.space.analye;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 空间分类图片分析响应
 *
 * @author ding
 * 
 */
@Data
// 生成所有参数的构造函数
@AllArgsConstructor
// 生成无参的构造函数
@NoArgsConstructor
public class SpaceCategoryAnalyzeResponse implements Serializable {
    
    /**
     * 图片类别
     */
    private String category;
    /**
     * 图片数量
     */
    private Long count;
    
    /**
     * 分类图片总大小
     */
    private Long totalSize;
    
    @Serial
    private static final long serialVersionUID = 1L;
}
