package com.ding.yulipicturewisdombackend.mapper;

import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

/**
* @author Administrator
* @description 针对表【space(空间)】的数据库操作Mapper
* @createDate 2026-06-11 09:19:38
* @Entity com.ding.yulipicturewisdombackend.model.entity.Space
*/
public interface SpaceMapper extends BaseMapper<Space> {

    /** 在事务中锁定有效空间，串行化空间删除与新增成员。 */
    @Select("SELECT * FROM space WHERE id = #{id} AND isDelete = 0 FOR UPDATE")
    Space lockActiveSpace(long id);
}




