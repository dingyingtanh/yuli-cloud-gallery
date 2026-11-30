package com.ding.yulipicturewisdombackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ding.yulipicturewisdombackend.model.dto.user.UserQueryRequest;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ding.yulipicturewisdombackend.model.vo.LoginUserVO;
import com.ding.yulipicturewisdombackend.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
* @author dingy
* @description 针对表【user(用户)】的数据库操作Service
* @createDate 2026-03-09 18:08:51
*/
public interface UserService extends IService<User> {
    /**
     * 用户注册
     * @param userAccount 用户账号
     * @param userPassword 用户密码
     * @param checkPassword 确认密码
     * @return 新用户ID
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);

    /**
     * 获取加密密码
      * @param userPassword 原始密码
     * @return 加密密码
     */
    String getEncryptPassword(String userPassword);

    /**
     * 用户登录
     * @param userAccount 用户账号
     * @param userPassword 用户密码
     * @return 登录结果
     */
    LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request);

    /**
     * 获取登录用户VO
     * @param user 用户实体
     * @return 登录用户VO
     */
    LoginUserVO getLoginUserVo(User user);

    /**
     * 获取当前用户消息
     * @param request HTTP请求对象
     * @return 当前用户VO
     */
     User getLoginUser(HttpServletRequest request);

    /**
     * 用户注销
     * @param request HTTP请求对象
     * @return 是否注销成功
     */
     boolean userLogout(HttpServletRequest request);

     /**
      * 获取用户VO
      * @param user 用户实体
      * @return 用户VO
      */
     UserVO getUserVO(User user);

     /**
      * 获取用户列表
      *
      * @param userList 用户列表
      * @return 用户列表VO
      */
     List<UserVO> getUserVOList(List<User> userList);

     /**
      * 获取查询条件
      * @param userQueryRequest 查询条件
      * @return 查询条件
      */
     QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);

     /**
     * 是否为管理员
     * @param user 用户
     * @return 是否为管理员
     */
     boolean isAdmin(User user);


}
