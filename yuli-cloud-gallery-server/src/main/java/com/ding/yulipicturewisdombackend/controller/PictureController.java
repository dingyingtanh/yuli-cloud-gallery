package com.ding.yulipicturewisdombackend.controller;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.lang.TypeReference;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ding.yulipicturewisdombackend.annotation.AuthCheck;
import com.ding.yulipicturewisdombackend.api.aliyunai.AliYunAiApi;
import com.ding.yulipicturewisdombackend.api.aliyunai.model.CreateOutPaintingTaskRequest;
import com.ding.yulipicturewisdombackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.ding.yulipicturewisdombackend.api.aliyunai.model.GetOutPaintingTaskResponse;
import com.ding.yulipicturewisdombackend.api.imagesearch.ImageSearchApiFacade;
import com.ding.yulipicturewisdombackend.api.imagesearch.model.ImageSearchResult;
import com.ding.yulipicturewisdombackend.common.BaseResponse;
import com.ding.yulipicturewisdombackend.common.DeleteRequest;
import com.ding.yulipicturewisdombackend.common.ResultUtils;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.manager.auth.SpaceUserAuthManager;
import com.ding.yulipicturewisdombackend.model.vo.PictureSubmissionVO;
import jakarta.servlet.http.HttpSession;
import com.ding.yulipicturewisdombackend.manager.auth.annotaion.SaSpaceCheckPermission;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserAuthConfig;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermission;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermissionConstant;
import com.ding.yulipicturewisdombackend.model.constant.UserConstant;
import com.ding.yulipicturewisdombackend.model.dto.picture.*;
import com.ding.yulipicturewisdombackend.model.dto.user.PictureReviewRequest;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.PictureReviewStatusEnum;
import com.ding.yulipicturewisdombackend.model.vo.PictureTagCategory;
import com.ding.yulipicturewisdombackend.model.vo.PictureVO;
import com.ding.yulipicturewisdombackend.service.PictureService;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.UserService;
import com.ding.yulipicturewisdombackend.manager.CacheManager;
import com.github.benmanes.caffeine.cache.Cache;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/picture")
public class PictureController {

    @Resource
    private UserService userService;

    @Resource
    private PictureService pictureService;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CacheManager cacheManager;

    @Resource
    private SpaceService spaceService;
    
    @Resource
    private AliYunAiApi aliYunAiApi;
    
    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    /**
     * 上传图片
     *
     * @param multipartFile 图片
     * @param pictureUploadRequest 图片上传请求
     * @param request 请求
     * @return 图片上传结果
     */
    @PostMapping("/upload")
//    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_UPLOAD)
    public BaseResponse<PictureVO> uploadPicture(@RequestPart("file") MultipartFile multipartFile,
                                                 PictureUploadRequest pictureUploadRequest, HttpServletRequest request){
        User loginUser = userService.getLoginUser(request);
        PictureVO pictureVO = pictureService.uploadPicture(multipartFile, pictureUploadRequest, loginUser);

        return ResultUtils.success(pictureVO);
    }

    /**
     * Url上传图片
     *
     * @param pictureUploadRequest 图片上传请求
     * @param request 请求
     * @return 图片上传结果
     */
    @PostMapping("/url/upload")
//    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_UPLOAD)
    public BaseResponse<PictureVO> uploadPictureByUrl(PictureUploadRequest pictureUploadRequest, HttpServletRequest request){
        User loginUser = userService.getLoginUser(request);
        String fileUrl = pictureUploadRequest.getFileUrl();
        PictureVO pictureVO = pictureService.uploadPicture(fileUrl,pictureUploadRequest, loginUser);
        return ResultUtils.success(pictureVO);
    }

    /**
     * 删除图片
     *
     * @param deleteRequest 删除请求
     * @param request 请求
     * @return 删除结果
     */
    @PostMapping("/delete")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_DELETE)
    public BaseResponse<Boolean> deletePicture(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request){
        if (deleteRequest == null || deleteRequest.getId()<=0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        pictureService.deletePicture(deleteRequest.getId(), loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 更新图片(管理员)
     *
     * @param pictureUpdateRequest 图片更新请求
     * @param request 请求
     * @return 更新结果
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Boolean> updatePicture(@RequestBody PictureUpdateRequest pictureUpdateRequest, HttpServletRequest request){
        if (pictureUpdateRequest == null || pictureUpdateRequest.getId() <= 0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        //将实体类和DTO进行转换
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureUpdateRequest, picture);
        //注意 list转成 String
        picture.setTags(JSONUtil.toJsonStr(pictureUpdateRequest.getTags()));
        //数据校验
        pictureService.validPicture(picture);
        Long id = pictureUpdateRequest.getId();
        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);

        //补充审核参数
        User loginUser = userService.getLoginUser(request);
        picture.setSpaceId(oldPicture.getSpaceId());
        pictureService.fillReviewParams(picture, loginUser);

        //操作数据库
        boolean result = pictureService.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        cacheManager.pictureChanged(oldPicture.getSpaceId());
        return ResultUtils.success(true);
    }

    /**
     * 根据 id 获取图片(管理员)
     *
     * @param id 图片 id
     * @param request 请求
     * @return 图片
     */
    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Picture> getPictureById(long id, HttpServletRequest request){
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(picture);
    }

    /**
     * 根据 id 获取图片VO(用户)
     *
     * @param id 图片 id
     * @param request 请求
     * @return 图片VO
     */
    @GetMapping("/get/vo")
    public BaseResponse<PictureVO> getPictureVOById(long id, HttpServletRequest request){
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        User viewer = null;
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(UserConstant.USER_LOGIN_STATE) != null) {
            viewer = userService.getLoginUser(request);
        }
        Space space = picture.getSpaceId() == null ? null : spaceService.getById(picture.getSpaceId());
        List<String> permissionList = spaceUserAuthManager.getPicturePermissions(picture, space, viewer);
        ThrowUtils.throwIf(!permissionList.contains(SpaceUserPermissionConstant.PICTURE_VIEW), ErrorCode.NO_AUTH_ERROR);
        PictureVO pictureVO = pictureService.getPictureVO(picture, request);
        pictureVO.setPermissions(permissionList);
        return ResultUtils.success(pictureVO);
    }

    /**
     * 分页获取图片列表(管理员)
     *
     * @param pictureQueryRequest 图片查询请求
     * @param request 请求
     * @return 图片列表
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Page<Picture>> listPicturePage(PictureQueryRequest pictureQueryRequest, HttpServletRequest request){
        int current = pictureQueryRequest.getCurrent();
        int pageSize = pictureQueryRequest.getPageSize();
        //查询数据库
        Page<Picture> picturePage = pictureService.page(new Page<>(current, pageSize), pictureService.getQueryWrapper(pictureQueryRequest));
        return ResultUtils.success(picturePage);
    }

    /**
     * 分页获取图片列表(用户)
     * @param pictureQueryRequest 图片查询请求
     * @param request 请求
     * @return 图片列表
     */
    @PostMapping("/list/page/user")
    public BaseResponse<Page<PictureVO>> listPicturePageForUser(PictureQueryRequest pictureQueryRequest, HttpServletRequest request){
        Long spaceId = pictureQueryRequest.getSpaceId();
        if (spaceId == null) {
            pictureQueryRequest.setNullSpaceId(true);
            pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        } else {
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            User viewer = userService.getLoginUser(request);
            ThrowUtils.throwIf(!spaceUserAuthManager.getPermissionList(space, viewer)
                    .contains(SpaceUserPermissionConstant.PICTURE_VIEW), ErrorCode.NO_AUTH_ERROR);
            pictureQueryRequest.setNullSpaceId(false);
            pictureQueryRequest.setReviewStatus(null);
        }
        return ResultUtils.success(queryPicturePage(pictureQueryRequest, request));
    }

    /** 按当前会话分页查询本人的公共投稿，退回原因只在作者入口返回。 */
    @PostMapping("/my/submissions")
    public BaseResponse<Page<PictureSubmissionVO>> listMySubmissions(
            @RequestBody PictureSubmissionQueryRequest query, HttpServletRequest request) {
        ThrowUtils.throwIf(query == null || query.getCurrent() < 1 || query.getPageSize() < 1
                || query.getPageSize() > 50, ErrorCode.PARAMS_ERROR);
        Integer status = query.getReviewStatus();
        ThrowUtils.throwIf(status != null && PictureReviewStatusEnum.getEnumByValue(status) == null,
                ErrorCode.PARAMS_ERROR, "审核状态无效");
        User author = userService.getLoginUser(request);
        PictureQueryRequest scope = new PictureQueryRequest();
        scope.setUserId(author.getId());
        scope.setNullSpaceId(true);
        scope.setReviewStatus(status);
        scope.setSortField("updateTime");
        Page<Picture> page = pictureService.page(new Page<>(query.getCurrent(), query.getPageSize()),
                pictureService.getQueryWrapper(scope));
        Page<PictureSubmissionVO> submissions = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        submissions.setRecords(page.getRecords().stream().map(PictureSubmissionVO::from).toList());
        return ResultUtils.success(submissions);
    }

    private Page<PictureVO> queryPicturePage(PictureQueryRequest query, HttpServletRequest request) {
        ThrowUtils.throwIf(query.getCurrent() < 1 || query.getPageSize() < 1, ErrorCode.PARAMS_ERROR);
        Page<Picture> pictures = pictureService.page(new Page<>(query.getCurrent(), query.getPageSize()),
                pictureService.getQueryWrapper(query));
        return pictureService.getPictureVOPage(pictures, request);
    }

    /**
     * 编辑图片
     *
     * @param pictureEditRequest 图片编辑请求
     * @param request 请求
     * @return 编辑结果
     */
    @PostMapping("/edit")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
    public BaseResponse<Boolean> editPicture(@RequestBody PictureEditRequest pictureEditRequest, HttpServletRequest request){
        if (pictureEditRequest == null || pictureEditRequest.getId() <= 0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        pictureService.editPicture(pictureEditRequest, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 获取图片标签分类
     *
     * @return 图片标签分类
     */
    @GetMapping("/tag_category")
    public BaseResponse<PictureTagCategory> listPictureTagCategory() {
        PictureTagCategory pictureTagCategory = new PictureTagCategory();
        List<String> tagList = Arrays.asList("热门", "搞笑", "生活", "高清", "艺术", "校园", "背景", "简历", "创意");
        List<String> categoryList = Arrays.asList("模板", "电商", "表情包", "素材", "海报");
        pictureTagCategory.setTagList(tagList);
        pictureTagCategory.setCategoryList(categoryList);
        return ResultUtils.success(pictureTagCategory);
    }

    /**
     * 图片审核
     *
     * @param pictureReviewRequest 图片审核请求
     * @param request 请求
     * @return 审核结果
     */
    @PostMapping("/review")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Boolean> doPictureReview(@RequestBody PictureReviewRequest pictureReviewRequest, HttpServletRequest request) {
        if (pictureReviewRequest == null || pictureReviewRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        pictureService.doPictureReview(pictureReviewRequest, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 批量上传图片
     *
     * @param pictureUploadByBatchRequest 图片批量上传请求
     * @param request 请求
     * @return 上传结果
     */
    @PostMapping("/upload/batch")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<Integer> uploadPictureBatch(@RequestBody PictureUploadByBatchRequest pictureUploadByBatchRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(pictureUploadByBatchRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        int uploadCount = pictureService.uploadPictureByBatch(pictureUploadByBatchRequest, loginUser);
        return ResultUtils.success(uploadCount);
    }

    /**
     * 图片搜索
     *
      * @param pictureQueryRequest 图片搜索请求
     * @return 图片搜索结果
     */
    @PostMapping("list/page/vo/cache")
    public BaseResponse<Page<PictureVO>> listPictureVOPageCache(PictureQueryRequest pictureQueryRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(pictureQueryRequest.getPageSize() > 20 || pictureQueryRequest.getSpaceId() != null,
                ErrorCode.PARAMS_ERROR);
        pictureQueryRequest.setNullSpaceId(true);
        pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        String hashKey = DigestUtils.md5Hex(JSONUtil.toJsonStr(pictureQueryRequest));
        Cache<String, String> localCache = cacheManager.getLocalCache();
        String cacheKey;
        try {
            cacheKey = cacheManager.publicPageCacheKey(hashKey);
            String cachedPage = localCache.getIfPresent(cacheKey);
            if (cachedPage == null) {
                cachedPage = stringRedisTemplate.opsForValue().get(cacheKey);
                if (cachedPage != null) {
                    localCache.put(cacheKey, cachedPage);
                }
            }
            if (cachedPage != null) {
                return ResultUtils.success(JSONUtil.toBean(cachedPage, new TypeReference<Page<PictureVO>>() {}, false));
            }
        } catch (DataAccessException e) {
            log.warn("无法读取公共图库缓存，直接查询数据库", e);
            return ResultUtils.success(queryPicturePage(pictureQueryRequest, request));
        }
        Page<PictureVO> pictureVOPage = queryPicturePage(pictureQueryRequest, request);
        String cacheValueJson = JSONUtil.toJsonStr(pictureVOPage);
        try {
            stringRedisTemplate.opsForValue().set(cacheKey, cacheValueJson,
                    300 + RandomUtil.randomInt(300), TimeUnit.SECONDS);
            localCache.put(cacheKey, cacheValueJson);
        } catch (DataAccessException e) {
            log.warn("公共图库查询成功，缓存写入失败", e);
        }
        return ResultUtils.success(pictureVOPage);
    }

    /**
     * 以图搜图
     */
    @PostMapping("/search/picture")
    public BaseResponse<List<ImageSearchResult>> searchPictureByPicture(@RequestBody SearchPictureByPictureRequest searchPictureByPictureRequest) {
        ThrowUtils.throwIf(searchPictureByPictureRequest == null, ErrorCode.PARAMS_ERROR);
        Long pictureId = searchPictureByPictureRequest.getPictureId();
        ThrowUtils.throwIf(pictureId == null||pictureId <= 0, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        ThrowUtils.throwIf(!SpaceUserAuthManager.isPublished(picture), ErrorCode.NO_AUTH_ERROR,
                "仅已公开的图片可用于外部搜图");
        List<ImageSearchResult> imageSearchResults = ImageSearchApiFacade.searchImage(picture.getUrl());
        return ResultUtils.success(imageSearchResults);
    }

    /**
     * 图片颜色搜索
     * @param searchPictureByColorRequest 图片颜色搜索请求
     * @param request 请求
     * @return 图片搜索结果
     */
    @PostMapping("/search/color")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_VIEW)
    public BaseResponse<List<PictureVO>> searchPictureByColor(@RequestBody SearchPictureByColorRequest searchPictureByColorRequest
    ,HttpServletRequest request){
        ThrowUtils.throwIf(searchPictureByColorRequest == null, ErrorCode.PARAMS_ERROR);
        String picColor = searchPictureByColorRequest.getPicColor();
        Long spaceId = searchPictureByColorRequest.getSpaceId();
        User loginUser = userService.getLoginUser(request);
        List<PictureVO> result = pictureService.searchPictureByColor(spaceId, picColor, loginUser);
        return ResultUtils.success(result);
    }

    /**
     * 图片批量编辑
     * @param pictureEditByBatchRequest 图片批量编辑请求
     * @param request 请求
     * @return 编辑结果
     */
    @PostMapping("/edit/batch")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
    public BaseResponse<Boolean> editPictureByBatch(@RequestBody PictureEditByBatchRequest pictureEditByBatchRequest,
                                                    HttpServletRequest request){
        ThrowUtils.throwIf(pictureEditByBatchRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        pictureService.editPictureByBatch(pictureEditByBatchRequest, loginUser);

        return ResultUtils.success(true);
    }

    /**
     * 创建 AI 扩图任务
     */
    @PostMapping("/out_painting/create_task")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
    public BaseResponse<CreateOutPaintingTaskResponse> createPictureOutPaintingTask(@RequestBody CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest,
                                                                                    HttpServletRequest request) {
        if (createPictureOutPaintingTaskRequest == null || createPictureOutPaintingTaskRequest.getPictureId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);

        CreateOutPaintingTaskResponse response = pictureService.createPictureOutPaintingTask(createPictureOutPaintingTaskRequest, loginUser);
        return ResultUtils.success(response);
    }

    /**
     * 查询 AI 扩图任务
     */
    @PostMapping("/out_painting/query_task")
    public BaseResponse<GetOutPaintingTaskResponse> getPictureOutPaintingTask(String taskId){
        ThrowUtils.throwIf(taskId == null, ErrorCode.PARAMS_ERROR);
        GetOutPaintingTaskResponse outPaintingTask = aliYunAiApi.getOutPaintingTask(taskId);
        return ResultUtils.success(outPaintingTask);
    }
    
}
