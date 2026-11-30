package com.ding.yulipicturewisdombackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ding.yulipicturewisdombackend.annotation.AuthCheck;
import com.ding.yulipicturewisdombackend.common.BaseResponse;
import com.ding.yulipicturewisdombackend.common.DeleteRequest;
import com.ding.yulipicturewisdombackend.common.ResultUtils;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.manager.FileManager;
import com.ding.yulipicturewisdombackend.model.constant.UserConstant;
import com.ding.yulipicturewisdombackend.model.dto.user.*;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.UserRoleEnum;
import com.ding.yulipicturewisdombackend.model.vo.LoginUserVO;
import com.ding.yulipicturewisdombackend.model.vo.UserVO;
import com.ding.yulipicturewisdombackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/user")
public class UserController {
   @Resource
   private UserService userService;
   @Resource
   private FileManager fileManager;

   @Value("${gallery.admin-created-user-password:}")
   private String adminCreatedUserPassword;

   /**
    * 用户注册
    *
    * @param userRegisterRequest 用户注册请求
    * @return 用户注册结果
    */
   @PostMapping("/register")
   public BaseResponse<Long> register(UserRegisterRequest userRegisterRequest) {
      ThrowUtils.throwIf(userRegisterRequest == null, ErrorCode.PARAMS_ERROR);
      String userAccount = userRegisterRequest.getUserAccount();
      String userPassword = userRegisterRequest.getUserPassword();
      String checkPassword = userRegisterRequest.getCheckPassword();
      long result = userService.userRegister(userAccount, userPassword, checkPassword);
      return ResultUtils.success(result);
   }

   /**
    * 用户登录
    *
    * @param userLoginRequest 用户登录请求
    * @return 用户登录结果
    */
   @PostMapping("/login")
   public BaseResponse<LoginUserVO> login(UserLoginRequest userLoginRequest, HttpServletRequest request) {
      ThrowUtils.throwIf(userLoginRequest == null, ErrorCode.PARAMS_ERROR);
      String userAccount = userLoginRequest.getUserAccount();
      String userPassword = userLoginRequest.getUserPassword();
      LoginUserVO loginUserVo = userService.userLogin(userAccount, userPassword, request);
      return ResultUtils.success(loginUserVo);
   }

   /**
    * 获取当前登录用户
    *
    * @param request HttpServletRequest
    * @return 当前登录用户
    */
   @GetMapping("/get/lgoin")
   public BaseResponse<LoginUserVO> getLoingUser(HttpServletRequest request) {
      User currentUser = userService.getLoginUser(request);
      return ResultUtils.success(userService.getLoginUserVo(currentUser));
   }
   /**
    * 用户注销
    * @param request HttpServletRequest
    * @return 是否注销成功
    */
   @PostMapping("/logout")
   public BaseResponse<Boolean> logout(HttpServletRequest request) {
      ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
      boolean result = userService.userLogout(request);
      return ResultUtils.success(result);
   }

   /**
    * 创建用户
    */
   @PostMapping("/add")
   @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
   public BaseResponse<Long> addUser(@RequestBody UserAddRequest userAddRequest) {
      ThrowUtils.throwIf(userAddRequest == null, ErrorCode.PARAMS_ERROR);
      User user = new User();
      BeanUtils.copyProperties(userAddRequest, user);
      ThrowUtils.throwIf(adminCreatedUserPassword == null || adminCreatedUserPassword.isBlank()
              || adminCreatedUserPassword.length() < 8, ErrorCode.OPERATION_ERROR, "请先配置管理员代建账号的初始密码");
      String encryptPassword = userService.getEncryptPassword(adminCreatedUserPassword);
      user.setUserPassword(encryptPassword);
      boolean result = userService.save(user);
      ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
      return ResultUtils.success(user.getId());
   }

   /**
    * 根据 id 获取用户（仅管理员）
    */
   @GetMapping("/get")
   @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
   public BaseResponse<User> getUserById(long id) {
      ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
      User user = userService.getById(id);
      ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR);
      return ResultUtils.success(user);
   }

   /**
    * 根据 id 获取包装类
    */
   @GetMapping("/get/vo")
   public BaseResponse<UserVO> getUserVOById(long id) {
      BaseResponse<User> response = getUserById(id);
      User user = response.getData();
      return ResultUtils.success(userService.getUserVO(user));
   }

   /**
    * 删除用户
    */
   @PostMapping("/delete")
   @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
   public BaseResponse<Boolean> deleteUser(@RequestBody DeleteRequest deleteRequest) {
      if (deleteRequest == null || deleteRequest.getId() <= 0) {
         throw new BusinessException(ErrorCode.PARAMS_ERROR);
      }
      boolean b = userService.removeById(deleteRequest.getId());
      return ResultUtils.success(b);
   }

   /**
    * 本人可修改公开资料。管理其他账号或变更角色须具有平台管理员权限。
    */
   @PostMapping("/update")
   public BaseResponse<Boolean> updateUser(@RequestBody UserUpdateRequest userUpdateRequest, HttpServletRequest request) {
      if (userUpdateRequest == null || userUpdateRequest.getId() == null) {
         throw new BusinessException(ErrorCode.PARAMS_ERROR);
      }
      User currentUser = userService.getLoginUser(request);
      boolean admin = userService.isAdmin(currentUser);
      if (!admin && (!currentUser.getId().equals(userUpdateRequest.getId()) || userUpdateRequest.getUserRole() != null)) {
         throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
      }
      User user = new User();
      user.setId(userUpdateRequest.getId());
      user.setUserName(userUpdateRequest.getUserName());
      user.setUserAvatar(userUpdateRequest.getUserAvatar());
      user.setUserProfile(userUpdateRequest.getUserProfile());
      if (userUpdateRequest.getUserRole() != null) {
         ThrowUtils.throwIf(UserRoleEnum.getEnumByValue(userUpdateRequest.getUserRole()) == null,
                 ErrorCode.PARAMS_ERROR, "用户角色无效");
         user.setUserRole(userUpdateRequest.getUserRole());
      }
      boolean result = userService.updateById(user);
      ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
      return ResultUtils.success(true);
   }

   /**
     * 分页获取用户封装列表（仅管理员）
     *
     * @param userQueryRequest 查询请求参数
     */
    @PostMapping("/list/page/vo")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Page<UserVO>> listUserVOByPage(@RequestBody UserQueryRequest userQueryRequest) {
        ThrowUtils.throwIf(userQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long current = userQueryRequest.getCurrent();
        long pageSize = userQueryRequest.getPageSize();
        Page<User> userPage = userService.page(new Page<>(current, pageSize),
                userService.getQueryWrapper(userQueryRequest));
        Page<UserVO> userVOPage = new Page<>(current, pageSize, userPage.getTotal());
        List<UserVO> userVOList = userService.getUserVOList(userPage.getRecords());
        userVOPage.setRecords(userVOList);
        return ResultUtils.success(userVOPage);
    }

    /**
     * 上传头像
     *
     * @param multipartFile 头像文件
     * @param request HTTP请求对象
     * @return 更新后的登录用户信息
     */
    @PostMapping("/avatar/upload")
       public BaseResponse<String> uploadAvatar(@RequestPart("file") MultipartFile multipartFile, HttpServletRequest request) {
        ThrowUtils.throwIf(multipartFile == null, ErrorCode.PARAMS_ERROR, "文件不能为空");
       User currentUser = userService.getLoginUser(request);
       ThrowUtils.throwIf(currentUser == null, ErrorCode.PARAMS_ERROR, "用户不存在");
       String avatarUrl = fileManager.uploadAvatar(multipartFile);
       return ResultUtils.success(avatarUrl);
    }


}
