package com.ding.yulipicturewisdombackend.service.impl;



import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ding.yulipicturewisdombackend.controller.UserController;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.manager.auth.StpKit;
import com.ding.yulipicturewisdombackend.model.constant.UserConstant;
import com.ding.yulipicturewisdombackend.model.dto.user.UserQueryRequest;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.UserRoleEnum;
import com.ding.yulipicturewisdombackend.model.vo.LoginUserVO;
import com.ding.yulipicturewisdombackend.model.vo.UserVO;
import com.ding.yulipicturewisdombackend.service.UserService;
import com.ding.yulipicturewisdombackend.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.DigestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.ding.yulipicturewisdombackend.model.constant.UserConstant.USER_LOGIN_STATE;

/**
* @author dingy
* @description 针对表【user(用户)】的数据库操作Service实现
* @createDate 2026-03-09 18:08:51
*/
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
    implements UserService{

    @Value("${gallery.password-salt}")
    private String passwordSalt;

    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        //1.校验参数
        // 老方法
//        if(StrUtil.hasBlank(userAccount, userPassword, checkPassword)){
//            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
//        }
//        if (userAccount.length() <4){
//            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户名过短");
//        }
//        if (userPassword.length() < 8 || checkPassword.length() < 8){
//            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
//        }
//        if (!userPassword.equals(checkPassword)){
//            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
//        }
        ThrowUtils.throwIf(StringUtils.isAllBlank(userAccount, userPassword, checkPassword), new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空"));
        ThrowUtils.throwIf(userAccount.length()<4, new BusinessException(ErrorCode.PARAMS_ERROR, "用户名过短"));
        ThrowUtils.throwIf(userPassword.length() < 8 || checkPassword.length() < 8, new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短"));
        ThrowUtils.throwIf(!userPassword.equals(checkPassword), new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致"));
        //2.查询用户账号是否和数据库中的重复
        QueryWrapper<User> queryWrapper = new QueryWrapper<User>().eq("userAccount", userAccount);
        long count = this.baseMapper.selectCount(queryWrapper);
        ThrowUtils.throwIf(count > 0, new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号已存在"));

        //3.密码加密
        String encryptPassword = this.getEncryptPassword(userPassword);
        //4.插入数据
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptPassword);
        user.setUserName("无名");
        user.setUserRole(UserRoleEnum.USER.getValue());
        boolean saveResult = this.save(user);
        ThrowUtils.throwIf(!saveResult, new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败,数据库操作失败"));
        return user.getId();
    }



    @Override
    public String getEncryptPassword(String userPassword) {
        return DigestUtils.md5DigestAsHex((userPassword + passwordSalt).getBytes());
    }

    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        //1.校验参数
        ThrowUtils.throwIf(StringUtils.isAllBlank(userAccount, userPassword), new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空"));
        ThrowUtils.throwIf(userAccount.length()<4, new BusinessException(ErrorCode.PARAMS_ERROR, "用户名过短"));
        ThrowUtils.throwIf(userPassword.length() < 8, new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短"));
        //3.加密密码
        String encryptPassword = this.getEncryptPassword(userPassword);
        //4.查询数据库是否存在这个用户
        QueryWrapper<User> queryWrapper = new QueryWrapper<User>()
                .eq("userAccount", userAccount)
                .eq("userPassword", encryptPassword);
        User user = this.baseMapper.selectOne(queryWrapper);
        //5.校验用户是否存在
        ThrowUtils.throwIf(user == null, new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号或密码错误"));
        //4.保存用户的登录态
        request.getSession().setAttribute(UserConstant.USER_LOGIN_STATE, user);
        // 将用户信息存储到session中
        request.getSession().setAttribute(UserConstant.USER_LOGIN_STATE, user);
        // 记录用户登录态到 Sa-token，便于空间鉴权时使用，注意保证该用户信息与 SpringSession 中的信息过期时间一致
        StpKit.SPACE.login(user.getId());
        StpKit.SPACE.getSession().set(UserConstant.USER_LOGIN_STATE, user);
        return this.getLoginUserVo(user);
    }

    @Override
    public LoginUserVO getLoginUserVo(User user){
        ThrowUtils.throwIf(user == null, new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在"));
        LoginUserVO loginUserVo = new LoginUserVO();
        BeanUtils.copyProperties(user,loginUserVo);
        return loginUserVo;
    }

    @Override
    public User getLoginUser(HttpServletRequest request) {
        //1.校验用户是否登录
        Object attribute = request.getSession().getAttribute(USER_LOGIN_STATE);
        User sessionUser = (User) attribute;
        ThrowUtils.throwIf((sessionUser == null || sessionUser.getId() == 0), new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "用户未登录"));
        //2.从数据库重新查询最新用户信息，确保数据一致性
        User currentUser = this.getById(sessionUser.getId());
        ThrowUtils.throwIf(currentUser == null, new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在"));
        //3.更新session中的用户信息
        request.getSession().setAttribute(USER_LOGIN_STATE, currentUser);
        //4.返回当前登录用户
        return currentUser;
    }

    @Override
    public boolean userLogout(HttpServletRequest request) {
        //1.校验用户是否登录
        Object attribute = request.getSession().getAttribute(USER_LOGIN_STATE);
        ThrowUtils.throwIf((attribute == null || ((User) attribute).getId() == 0), new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "用户未登录"));
        //2.注销用户
        StpKit.SPACE.logout();
        request.getSession().invalidate();
        return true;
    }

    @Override
    public UserVO getUserVO(User user) {
        ThrowUtils.throwIf(user == null, new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在"));
        UserVO userVO = new UserVO();
        //拷贝属性
        BeanUtils.copyProperties(user,userVO);
        return userVO;
    }

    @Override
    public List<UserVO> getUserVOList(List<User> userList) {
        if (CollectionUtils.isEmpty(userList)){
            return new ArrayList<>();
        }
        // 1.转换成VO
        return userList.stream().map(this::getUserVO).collect(Collectors.toList());
    }

    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        ThrowUtils.throwIf(userQueryRequest == null, new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空"));

        Long id = userQueryRequest.getId();
        String userAccount = userQueryRequest.getUserAccount();
        String userName = userQueryRequest.getUserName();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(Objects.nonNull(id), "id", id);
        queryWrapper.eq(StrUtil.isNotBlank(userRole), "userRole", userRole);
        queryWrapper.like(StrUtil.isNotBlank(userAccount), "userAccount", userAccount);
        queryWrapper.like(StrUtil.isNotBlank(userName), "userName", userName);
        queryWrapper.like(StrUtil.isNotBlank(userProfile), "userProfile", userProfile);
        queryWrapper.orderBy(StringUtils.isNoneBlank(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }

    @Override
    public boolean isAdmin(User user) {
        return user != null && UserRoleEnum.ADMIN.getValue().equals(user.getUserRole());
    }

}




