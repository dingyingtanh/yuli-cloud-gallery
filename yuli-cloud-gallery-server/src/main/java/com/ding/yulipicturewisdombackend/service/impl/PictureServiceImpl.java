package com.ding.yulipicturewisdombackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import com.ding.yulipicturewisdombackend.api.aliyunai.AliYunAiApi;
import com.ding.yulipicturewisdombackend.api.aliyunai.model.CreateOutPaintingTaskRequest;
import com.ding.yulipicturewisdombackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.ding.yulipicturewisdombackend.enums.FileUploadBizEnum;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.manager.CosManager;
import com.ding.yulipicturewisdombackend.manager.CacheManager;
import com.ding.yulipicturewisdombackend.manager.FileManager;
import com.ding.yulipicturewisdombackend.manager.auth.SpaceUserAuthManager;
import com.ding.yulipicturewisdombackend.manager.auth.model.SpaceUserPermissionConstant;
import com.ding.yulipicturewisdombackend.manager.upload.FilePictureUpload;
import com.ding.yulipicturewisdombackend.manager.upload.PictureUploadTemplate;
import com.ding.yulipicturewisdombackend.manager.upload.UrlPictureUpload;
import com.ding.yulipicturewisdombackend.mapper.PictureMapper;
import com.ding.yulipicturewisdombackend.model.dto.file.UploadPictureResult;
import com.ding.yulipicturewisdombackend.model.dto.picture.*;
import com.ding.yulipicturewisdombackend.model.dto.user.PictureReviewRequest;
import com.ding.yulipicturewisdombackend.model.entity.Picture;
import com.ding.yulipicturewisdombackend.model.entity.Space;
import com.ding.yulipicturewisdombackend.model.entity.User;
import com.ding.yulipicturewisdombackend.model.enums.PictureReviewStatusEnum;
import com.ding.yulipicturewisdombackend.model.vo.PictureVO;
import com.ding.yulipicturewisdombackend.model.vo.UserVO;
import com.ding.yulipicturewisdombackend.service.PictureService;
import com.ding.yulipicturewisdombackend.service.SpaceService;
import com.ding.yulipicturewisdombackend.service.UserService;
import com.ding.yulipicturewisdombackend.util.ColorSimilarUtils;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.awt.*;
import java.io.IOException;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;


/**
* @author Administrator
* @description 针对表【picture(图片)】的数据库操作Service实现
* @createDate 2026-05-26 17:43:28
*/
@Slf4j
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
    implements PictureService {

    private static final Set<String> SORT_FIELDS = Set.of(
            "id", "url", "thumbnailUrl", "name", "introduction", "category", "tags", "picSize",
            "picWidth", "picHeight", "picScale", "picFormat", "picColor", "userId", "spaceId",
            "createTime", "editTime", "updateTime", "reviewStatus", "reviewTime", "reviewerId", "reviewMessage");

    @Resource
    private CacheManager cacheManager;

    @Resource
    public FileManager fileManager;

    @Resource
    public UserService userService;

    @Resource
    public FilePictureUpload filePictureUpload;

    @Resource
    private UrlPictureUpload urlPictureUpload;

    @Resource
    private CosManager cosManager;

    @Resource
    private SpaceService spaceService;

    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private AliYunAiApi aliYunAiApi;

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    @Override
    public PictureVO uploadPicture(Object inputSource, PictureUploadRequest pictureUploadRequest, User loginUser) {
        ThrowUtils.throwIf(inputSource == null,ErrorCode.PARAMS_ERROR,"图片为空");

        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        // 空间权限校验
        Long spaceId = pictureUploadRequest == null ? null : pictureUploadRequest.getSpaceId();

        // 用户判断是新增还是更新图片
        Long pictureId = pictureUploadRequest == null ? null : pictureUploadRequest.getId();
        Picture oldPicture = pictureId == null ? null : this.getById(pictureId);

        // 如果是更新图片，需要校验图片是否存在
        if (pictureId != null){
            ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
            //校验空间是否一致
            //没传 spaceId, 则复用原有图片的 spaceId
            if (spaceId == null){
                if (oldPicture.getSpaceId() != null) {
                    spaceId = oldPicture.getSpaceId();
                }
            }else{
                // 传了 spaceId, 则校验空间是否一致
                if (ObjUtil.notEqual(spaceId, oldPicture.getSpaceId())){
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间id不一致");
                }
            }
        }

        // 根据最终确定的 spaceId 做空间权限校验（无论 spaceId 来自请求还是旧图片）
        if (spaceId != null) {
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            // 使用 SpaceUserAuthManager 校验上传权限（支持团队空间角色权限）
            List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
            if (!permissionList.contains(SpaceUserPermissionConstant.PICTURE_UPLOAD)) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间上传权限");
            }
            // 校验额度
            if (oldPicture == null && space.getTotalCount() >= space.getMaxCount()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间条数不足");
            }
            if (oldPicture == null && space.getTotalSize() >= space.getMaxSize()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间大小不足");
            }
        } else {
            // 个人图片：只有上传者自己或管理员能更新
            if (pictureId != null) {
                if (!oldPicture.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
                    throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
                }
            }
        }
        // 上传图片，得到信息
        // 按照用户 id 划分目录 => 按照空间划分目录
        FileUploadBizEnum uploadPathPrefix;
        if (spaceId == null) {
            uploadPathPrefix = FileUploadBizEnum.IMAGE;
        } else {
            uploadPathPrefix = FileUploadBizEnum.PRIVATE_SPACE_IMAGE;
        }
//        String uploadPathPrefix = String.format("public/%s/", loginUser.getId());
//        UploadPictureResult uploadPictureResult = fileManager.uploadPicture(multipartFile, uploadPathPrefix);
        PictureUploadTemplate pictureUploadTemplate = filePictureUpload;
        if (inputSource instanceof String){
            pictureUploadTemplate = urlPictureUpload;
        }


        UploadPictureResult uploadPictureResult = pictureUploadTemplate.uploadPicture(inputSource, uploadPathPrefix);
//        UploadPictureResult uploadPictureResult = fileManager.uploadPicture(multipartFile, FileUploadBizEnum.IMAGE);

        //构造要入库的图片对象
        Picture picture = new Picture();
        //支持外层传递图片名称
        String picName = uploadPictureResult.getPicName();
        if (pictureUploadRequest != null && StrUtil.isNotBlank(pictureUploadRequest.getPicName())) {
            picName = pictureUploadRequest.getPicName();
        }

        picture.setName(picName);
        picture.setUrl(uploadPictureResult.getUrl());
        picture.setThumbnailUrl(uploadPictureResult.getThumbnailUrl());
        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicScale(uploadPictureResult.getPicScale());
        picture.setPicFormat(uploadPictureResult.getPicFormat());
        picture.setPicColor(uploadPictureResult.getPicColor());
        picture.setUserId(oldPicture == null ? loginUser.getId() : oldPicture.getUserId());
        // 补充设置 spaceId
        picture.setSpaceId(spaceId);
        //补充审计参数
        fillReviewParams(picture,loginUser);
        // 如果pictureId不为空，则是更新图片 否则就是新增图片
        if (pictureId != null){
            // 如果是更新 需要补充id和编辑时间
            picture.setId(pictureId);
            picture.setEditTime(new Date());
        }
        // 开始事务
        Long finalSpaceId = spaceId;
        try {
            transactionTemplate.executeWithoutResult(status -> {
                boolean saved;
                if (oldPicture == null) {
                    saved = this.save(picture);
                } else {
                    // 并发替换或删除后，旧文件大小不能再次用于抵扣空间额度。
                    saved = this.update(picture, revisionUpdate(picture)
                            .eq(Picture::getUrl, oldPicture.getUrl()));
                }
                ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_ERROR, "图片保存失败，请刷新后重试");
                if (finalSpaceId != null) {
                    long previousSize = oldPicture == null || oldPicture.getPicSize() == null ? 0 : oldPicture.getPicSize();
                    updateUploadQuota(finalSpaceId, picture.getPicSize() - previousSize, oldPicture == null);
                }
            });
        } catch (RuntimeException e) {
            clearPictureFile(picture);
            throw e;
        }
        cacheManager.pictureChanged(spaceId);
        return PictureVO.objToVo(picture);
    }

    /** 投稿重新送审时清除上一轮审核意见和审核者，提交与图片修订共用一次更新。 */
    private LambdaUpdateWrapper<Picture> revisionUpdate(Picture picture) {
        LambdaUpdateWrapper<Picture> update = Wrappers.<Picture>lambdaUpdate().eq(Picture::getId, picture.getId());
        if (picture.getSpaceId() == null
                && Integer.valueOf(PictureReviewStatusEnum.REVIEWING.getValue()).equals(picture.getReviewStatus())) {
            update.set(Picture::getReviewMessage, null)
                    .set(Picture::getReviewerId, null)
                    .set(Picture::getReviewTime, null);
        }
        return update;
    }

    private void updateUploadQuota(long spaceId, long sizeDelta, boolean newPicture) {
        if (sizeDelta == 0 && !newPicture) {
            return;
        }
        boolean updated = spaceService.lambdaUpdate()
                .eq(Space::getId, spaceId)
                .apply(newPicture, "totalCount < maxCount")
                .apply(sizeDelta > 0, "totalSize + {0} <= maxSize", sizeDelta)
                .setSql("totalSize = GREATEST(0, totalSize + {0})", sizeDelta)
                .setSql(newPicture, "totalCount = totalCount + 1")
                .update();
        ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR, "空间剩余容量或图片数量不足");
    }

    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (pictureQueryRequest == null){
            return queryWrapper;
        }
        // 从对象中取值
        Long id = pictureQueryRequest.getId(); // 图片id
        String name = pictureQueryRequest.getName(); // 图片名
        String introduction = pictureQueryRequest.getIntroduction(); // 图片介绍
        String category = pictureQueryRequest.getCategory(); // 图片类别
        List<String> tags = pictureQueryRequest.getTags(); // 图片标签
        Long picSize = pictureQueryRequest.getPicSize(); // 图片大小
        Integer picWidth = pictureQueryRequest.getPicWidth(); // 图片宽度
        Integer picHeight = pictureQueryRequest.getPicHeight(); // 图片高度
        Double picScale = pictureQueryRequest.getPicScale(); // 图片比例
        String picFormat = pictureQueryRequest.getPicFormat(); // 图片格式
        String searchText = pictureQueryRequest.getSearchText(); // 搜索文本
        Long userId = pictureQueryRequest.getUserId(); // 用户id
        Integer reviewStatus = pictureQueryRequest.getReviewStatus(); // 状态：0-待审核; 1-通过; 2-拒绝
        String reviewMessage = pictureQueryRequest.getReviewMessage(); // 审核信息
        Long reviewerId = pictureQueryRequest.getReviewerId(); // 审核人 id
        String sortField = pictureQueryRequest.getSortField(); // 排序字段
        String sortOrder = pictureQueryRequest.getSortOrder(); // 排序顺序
        Long spaceId = pictureQueryRequest.getSpaceId(); // 空间id
        boolean nullSpaceId = pictureQueryRequest.isNullSpaceId();  // 空间id是否为空
        String startEditTime = pictureQueryRequest.getStartEditTime(); // 开始编辑时间
        String endEditTime = pictureQueryRequest.getEndEditTime(); // 结束编辑时间

        // 从多字段中搜索
        if (StrUtil.isNotBlank(searchText)){
            queryWrapper.and(qw -> qw.like("name", searchText)
                    .or()
                    .like("introduction", searchText));
        }
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);
        queryWrapper.like(StrUtil.isNotBlank(picFormat), "picFormat", picFormat);
        queryWrapper.like(StrUtil.isNotBlank(category), "category", category);
        queryWrapper.eq(ObjUtil.isNotEmpty(picWidth), "picWidth", picWidth);
        queryWrapper.eq(ObjUtil.isNotEmpty(picHeight), "picHeight", picHeight);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewStatus),"reviewStatus",reviewStatus);
        queryWrapper.like(StrUtil.isNotBlank(reviewMessage),"reviewMessage",reviewMessage);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewerId),"reviewerId",reviewerId);
        queryWrapper.eq(ObjUtil.isNotEmpty(picSize), "picSize", picSize);
        queryWrapper.eq(ObjUtil.isNotEmpty(picScale), "picScale", picScale);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceId), "spaceId", spaceId);
        queryWrapper.isNull(nullSpaceId, "spaceId");
        queryWrapper.ge(ObjUtil.isNotEmpty(startEditTime), "editTime", startEditTime);
        queryWrapper.lt(ObjUtil.isNotEmpty(endEditTime), "editTime", endEditTime);

        // JSON 数组查询
        if (CollUtil.isNotEmpty(tags)){
            for (String tag : tags){
                // tags 是 JSON 数组文本。无效的历史值视作空数组，按 JSON 字符串精确匹配。
                queryWrapper.apply("JSON_CONTAINS(CASE WHEN JSON_VALID(tags) THEN tags ELSE '[]' END, JSON_QUOTE({0}))", tag);
            }
        }
        // 排序
        String orderColumn = StrUtil.blankToDefault(sortField, "createTime");
        ThrowUtils.throwIf(!SORT_FIELDS.contains(orderColumn), ErrorCode.PARAMS_ERROR, "排序字段不支持");
        boolean ascending = "asc".equalsIgnoreCase(sortOrder) || "ascend".equalsIgnoreCase(sortOrder);
        queryWrapper.orderBy(true, ascending, orderColumn)
                .orderBy(!"id".equals(orderColumn), ascending, "id");
        return queryWrapper;
    }

    @Override
    public PictureVO getPictureVO(Picture picture, HttpServletRequest request) {
        //对象转封装类
        PictureVO pictureVO = PictureVO.objToVo(picture);
        // 关联查询用户信息
        Long userId = picture.getUserId();
        if (userId != null && userId > 0){
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            pictureVO.setUserVO(userVO);
        }
        return pictureVO;
    }

    /**
     * 根据图片分页获取图片封装信息
     * @param picturePage 图片分页
     * @param request 请求
     * @return
     */
    @Override
    public Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request) {
        List<Picture> pictureList = picturePage.getRecords();
        Page<PictureVO> pictureVOPage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
        if (CollUtil.isEmpty(pictureList)){
            return pictureVOPage;
        }
        // 对象列表 => 封装对象列表
        List<PictureVO> pictureVOList = pictureList.stream().map(PictureVO::objToVo).
                collect(Collectors.toList());
        //1.关联查询用户信息
        Set<Long> userIdSet = pictureList.stream().map(Picture::getUserId).
                collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream().
                collect(Collectors.groupingBy(User::getId));

        //补充信息
        pictureVOList.forEach(pictureVO -> {
            Long userId = pictureVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            pictureVO.setUserVO(userService.getUserVO(user));
        });
        pictureVOPage.setRecords(pictureVOList);
        return pictureVOPage;
    }

    @Override
    public void validPicture(Picture picture) {
        ThrowUtils.throwIf(picture == null, ErrorCode.PARAMS_ERROR);
        // 从对象中取值
        Long id = picture.getId();
        String url = picture.getUrl();
        String introduction = picture.getIntroduction();
        // 修改数据时，id 不能为空，有参数则校验
        ThrowUtils.throwIf(ObjUtil.isNull(id), ErrorCode.PARAMS_ERROR, "id 不能为空");
        if (StrUtil.isNotBlank(url)) {
            ThrowUtils.throwIf(url.length() > 1024, ErrorCode.PARAMS_ERROR, "url 过长");
        }
        if (StrUtil.isNotBlank(introduction)) {
            ThrowUtils.throwIf(introduction.length() > 800, ErrorCode.PARAMS_ERROR, "简介过长");
        }
    }

    @Override
    public void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser) {
        Long id = pictureReviewRequest.getId();
        Integer reviewStatus = pictureReviewRequest.getReviewStatus();
        PictureReviewStatusEnum reviewStatusEnum = PictureReviewStatusEnum.getEnumByValue(reviewStatus);
        if (id == null || reviewStatusEnum == null || PictureReviewStatusEnum.REVIEWING.equals(reviewStatusEnum)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 判断是否存在
        Picture oldPicture = this.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        ThrowUtils.throwIf(oldPicture.getSpaceId() != null, ErrorCode.PARAMS_ERROR, "空间图片无需公共投稿审核");
        String reviewMessage = StrUtil.trim(pictureReviewRequest.getReviewMessage());
        ThrowUtils.throwIf(reviewStatusEnum == PictureReviewStatusEnum.REJECT && StrUtil.isBlank(reviewMessage),
                ErrorCode.PARAMS_ERROR, "退回时请填写原因");
        ThrowUtils.throwIf(StrUtil.length(reviewMessage) > 512, ErrorCode.PARAMS_ERROR, "审核说明最多 512 字");
        //已是该状态
        if (oldPicture.getReviewStatus().equals(reviewStatus)){
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "已是该状态");
        }
        // 更新图片审核状态
        Picture updatePicture = new Picture();
        BeanUtils.copyProperties(pictureReviewRequest, updatePicture);
        updatePicture.setReviewMessage(StrUtil.blankToDefault(reviewMessage, ""));
        updatePicture.setReviewerId(loginUser.getId());
        updatePicture.setReviewTime(new Date());
        boolean result = this.updateById(updatePicture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "图片审核失败");
        cacheManager.pictureChanged(oldPicture.getSpaceId());
    }


    @Override
    public void fillReviewParams(Picture picture, User loginUser) {
        if (picture.getSpaceId() != null) {
            // 空间内发布由成员权限决定，公共查询仍始终限定 spaceId 为空。
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            return;
        }
        if (userService.isAdmin(loginUser)) {
            // 管理员自动过审
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewerId(loginUser.getId());
            picture.setReviewMessage("管理员自动过审");
            picture.setReviewTime(new Date());
        } else {
            // 非管理员，创建或编辑都要改为待审核
            picture.setReviewStatus(PictureReviewStatusEnum.REVIEWING.getValue());
        }
    }

    @Override
    public Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser) {
        String searchText = pictureUploadByBatchRequest.getSearchText();
        // 格式化数量
        Integer count = pictureUploadByBatchRequest.getCount();
        String namePrefix = pictureUploadByBatchRequest.getNamePrefix();
        if (StrUtil.isNotBlank(namePrefix)) {
            namePrefix = searchText;
        }
        ThrowUtils.throwIf(count>30,ErrorCode.PARAMS_ERROR,"最多30条");
        //要抓取的地址
        String fetchUrl = String.format("https://www.bing.com/images/async?q=%s&mmasync=1&cc=cn", searchText);
        Document document;
        try {
            document = Jsoup.connect(fetchUrl).get();
            Thread.sleep(2000);
        } catch (IOException e) {
            log.error("获取图片失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取图片失败");
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        Element div = document.getElementsByClass("dgControl").first();
        if (ObjUtil.isNull(div)){
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "获取元素失败");
        }
        Elements imgElementsList = div.select("img.mimg");
        int uploadCount = 0;
        for (Element imgElement : imgElementsList){
            String fileUrl = imgElement.attr("src");
            if (StrUtil.isBlank(fileUrl)) {
                log.info("图片地址为空,已经跳过{}", fileUrl);
                continue;
            }
            //处理图片上传地址，防止出现转义问题
            int questionMarkIndex = fileUrl.indexOf("?");
            if (questionMarkIndex != -1) {
                fileUrl = fileUrl.substring(0, questionMarkIndex);
            }
            //上传图片
            PictureUploadRequest pictureUploadRequest = new PictureUploadRequest();
            try{
                // 设置图片名称前缀
                if (StrUtil.isBlank(namePrefix)) {
                    pictureUploadRequest.setPicName(namePrefix+(uploadCount+1));
                }
                PictureVO pictureVO = this.uploadPicture(fileUrl, pictureUploadRequest, loginUser);
                log.info("上传图片成功，图片信息{}", pictureVO.getId());
                uploadCount++;
            }catch (Exception e){
                log.error("上传图片失败", e);
                continue;
            }
            if (uploadCount>=count){
                break;
            }
        }
        return uploadCount;
    }

    @Async
    @Override
    public void clearPictureFile(Picture oldPicture) {
        Set<String> urls = new HashSet<>(Arrays.asList(oldPicture.getUrl(), oldPicture.getThumbnailUrl()));
        for (String url : urls) {
            String key = cosManager.getPictureKey(url);
            if (key == null) {
                continue;
            }
            try {
                // 旧数据可能在域名和对象键之间多存了一个斜杠。
                List<String> aliases = List.of(cosManager.getFileUrl(key), cosManager.getFileUrl("") + "/" + key);
                if (!this.lambdaQuery().in(Picture::getUrl, aliases).or().in(Picture::getThumbnailUrl, aliases).exists()) {
                    cosManager.deleteObject(key);
                }
            } catch (RuntimeException e) {
                log.warn("清理图片对象失败，key={}", key, e);
            }
        }
    }

    @Override
    public void deletePicture(long pictureId, User loginUser) {
        ThrowUtils.throwIf(pictureId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        // 判断是否存在
        Picture oldPicture = this.getById(pictureId);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);
        // 校验权限
        checkPicturePermission(loginUser, oldPicture, SpaceUserPermissionConstant.PICTURE_DELETE);
        // 开启事务
        transactionTemplate.execute(status -> {
            // 操作数据库
            boolean result = this.remove(Wrappers.<Picture>lambdaQuery()
                    .eq(Picture::getId, pictureId)
                    .eq(Picture::getUrl, oldPicture.getUrl()));
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
            // 释放额度
            Long spaceId = oldPicture.getSpaceId();
            if (spaceId != null){
                boolean update = spaceService.lambdaUpdate()
                        .eq(Space::getId, spaceId)
                        .setSql("totalSize = totalSize -" + oldPicture.getPicSize())
                        .setSql("totalCount = totalCount - 1")
                        .update();
                ThrowUtils.throwIf(!update,ErrorCode.OPERATION_ERROR,"释放额度失败");
            }
            return true;
        });
        // 异步清理文件
        cacheManager.pictureChanged(oldPicture.getSpaceId());
        this.clearPictureFile(oldPicture);
    }

    @Override
    public void checkPictureAuth(User loginUser, Picture picture) {
        checkPicturePermission(loginUser, picture, SpaceUserPermissionConstant.PICTURE_EDIT);
    }

    private void checkPicturePermission(User loginUser, Picture picture, String permission) {
        Space space = picture.getSpaceId() == null ? null : spaceService.getById(picture.getSpaceId());
        List<String> permissions = spaceUserAuthManager.getPicturePermissions(picture, space, loginUser);
        ThrowUtils.throwIf(!permissions.contains(permission), ErrorCode.NO_AUTH_ERROR);
    }

    @Override
    public void editPicture(PictureEditRequest pictureEditRequest, User loginUser) {
        // 在此处将实体类和 DTO 进行转换
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureEditRequest, picture);
        // 注意将 list 转为 string
        picture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        // 设置编辑时间
        picture.setEditTime(new Date());
        // 数据校验
        this.validPicture(picture);
        // 判断是否存在
        long id = pictureEditRequest.getId();
        Picture oldPicture = this.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);
        // 校验权限
        checkPictureAuth(loginUser, oldPicture);
        // 补充审核参数
        picture.setSpaceId(oldPicture.getSpaceId());
        this.fillReviewParams(picture, loginUser);
        // 操作数据库
        boolean result = this.update(picture, revisionUpdate(picture));
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        cacheManager.pictureChanged(oldPicture.getSpaceId());
    }

    @Override
    public List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser) {
        // 1. 校验参数
        ThrowUtils.throwIf(spaceId == null || StrUtil.isBlank(picColor), ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        // 2. 校验空间权限
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
        if (!permissionList.contains(SpaceUserPermissionConstant.PICTURE_VIEW)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间访问权限");
        }
        // 3. 查询该空间下所有图片（必须有主色调）
        List<Picture> pictureList = this.lambdaQuery()
                .eq(Picture::getSpaceId, spaceId)
                .isNotNull(Picture::getPicColor)
                .list();
        // 如果没有图片，直接返回空列表
        if (CollUtil.isEmpty(pictureList)) {
            return Collections.emptyList();
        }
        // 将目标颜色转为 Color 对象
        Color targetColor = Color.decode(picColor);
        // 4. 计算相似度并排序
        List<Picture> sortedPictures = pictureList.stream()
                .sorted(Comparator.comparingDouble(picture -> {
                    // 提取图片主色调
                    String hexColor = picture.getPicColor();
                    // 没有主色调的图片放到最后
                    if (StrUtil.isBlank(hexColor)) {
                        return Double.MAX_VALUE;
                    }
                    Color pictureColor = Color.decode(hexColor);
                    // 越大越相似
                    return -ColorSimilarUtils.calculateSimilarity(targetColor, pictureColor);
                }))
                // 取前 12 个
                .limit(12)
                .collect(Collectors.toList());

        // 转换为 PictureVO
        return sortedPictures.stream()
                .map(PictureVO::objToVo)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser) {
        List<Long> pictureIdList = pictureEditByBatchRequest.getPictureIdList();
        Long spaceId = pictureEditByBatchRequest.getSpaceId();
        String category = pictureEditByBatchRequest.getCategory();
        List<String> tags = pictureEditByBatchRequest.getTags();


        // 1. 校验参数
        ThrowUtils.throwIf(spaceId == null || CollUtil.isEmpty(pictureIdList), ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);

        // 2. 校验空间权限
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
        if (!permissionList.contains(SpaceUserPermissionConstant.PICTURE_EDIT)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间编辑权限");
        }

        //查询指定图片，仅选择需要的字段
        List<Picture> pictureList = this.lambdaQuery()
                .select(Picture::getId, Picture::getSpaceId)
                .eq(Picture::getSpaceId, spaceId)
                .in(Picture::getId, pictureIdList)
                .orderByAsc(Picture::getId)
                .last("FOR UPDATE")
                .list();

        // 勾选后图片可能被其他成员删除。整批核对并锁定后再更新，避免部分成功。
        ThrowUtils.throwIf(pictureList.size() != new HashSet<>(pictureIdList).size(),
                ErrorCode.OPERATION_ERROR, "部分图片已不可用，请刷新后重新选择");
        //4. 更新分类和标签
        pictureList.forEach(picture -> {
            if (StrUtil.isNotBlank(category)){
                picture.setCategory(category);
            }
            if (CollUtil.isNotEmpty(tags)){
                picture.setTags(JSONUtil.toJsonStr(tags));
            }
        });
        // 批量重命名
        String nameRule = pictureEditByBatchRequest.getNameRule();
        fillPictureWithNameRule(pictureList, nameRule);

        //5. 批量更新
        boolean result = this.updateBatchById(pictureList);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser) {
        // 获取图片信息
        Long pictureId = createPictureOutPaintingTaskRequest.getPictureId();
        Picture picture = Optional.ofNullable(this.getById(pictureId))
                .orElseThrow(()-> new BusinessException(ErrorCode.NOT_FOUND_ERROR, "图片不存在"));
        // 校验权限，已经改为使用注解鉴权
//        checkPictureAuth(loginUser, picture);
        // 创建扩图任务
        CreateOutPaintingTaskRequest createOutPaintingTaskRequest = new CreateOutPaintingTaskRequest();
        CreateOutPaintingTaskRequest.Input input = new CreateOutPaintingTaskRequest.Input();
        input.setImageUrl(picture.getUrl());
        createOutPaintingTaskRequest.setInput(input);
        createOutPaintingTaskRequest.setParameters(createPictureOutPaintingTaskRequest.getParameters());
        
        //创建任务
        return aliYunAiApi.createOutPaintingTask(createOutPaintingTaskRequest);
    }

    /**
     * nameRule 格式：电风扇
     * 生成规则：第一张图片使用原名称，第二张开始添加序号（电风扇1，电风扇2...）
     *
     * @param pictureList 图片列表
     * @param nameRule 名称规则
     */
    private void fillPictureWithNameRule(List<Picture> pictureList, String nameRule) {
        if (CollUtil.isEmpty(pictureList) || StrUtil.isBlank(nameRule)) {
            return;
        }
        long count = 0;
        try {
            for (Picture picture : pictureList) {
                String pictureName = count == 0 ? nameRule : nameRule + count;
                count++;
                picture.setName(pictureName);
            }
        } catch (Exception e) {
            log.error("名称解析错误", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "名称解析错误");
        }
    }

}




