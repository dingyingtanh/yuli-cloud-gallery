package com.ding.yulipicturewisdombackend.manager.upload;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileTypeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.ding.yulipicturewisdombackend.enums.FileUploadBizEnum;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.manager.CosManager;
import com.ding.yulipicturewisdombackend.model.dto.file.UploadPictureResult;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.CIObject;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import com.qcloud.cos.model.ciModel.persistence.ProcessResults;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.Date;
import java.util.List;

@Slf4j
public abstract class PictureUploadTemplate {

    @Resource
    protected CosManager cosManager;

    /**
     * 模板方法，定义上传流程
     */
    public final UploadPictureResult uploadPicture(Object inputSource, FileUploadBizEnum fileUploadBizEnum) {
        // 1. 校验图片
        validPicture(inputSource, fileUploadBizEnum);

        String originFilename = getOriginFilename(inputSource);

        File file = null;
        try {
            // 3. 创建临时文件
            file = File.createTempFile("gallery-upload-", null);
            // 处理文件来源（本地或 URL）
            processFile(inputSource, file);
            if (file.length() > fileUploadBizEnum.getMaxSize()) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片超过大小限制");
            }
            // URL 来源可能没有扩展名，例如通过查询参数返回图片的 CDN。
            String suffix = FileTypeUtil.getType(file);
            if ("apng".equals(suffix)) {
                suffix = "png";
            }
            if (!fileUploadBizEnum.getAllowSuffix().contains(suffix)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片格式不支持");
            }
            String uploadPath = String.format("%s/%s_%s.%s", fileUploadBizEnum.getPath(),
                    DateUtil.formatDate(new Date()), RandomUtil.randomString(16), suffix);

            // 4. 上传图片到对象存储
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);
            // 5. 获取图片信息对象，封装返回结果
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            UploadPictureResult result = buildResult(originFilename, file, uploadPath, imageInfo);
            String previewUrl = result.getUrl();
            ProcessResults processResults = putObjectResult.getCiUploadResult().getProcessResults();
            if (processResults != null) {
                List<CIObject> objects = processResults.getObjectList();
                if (objects != null && !objects.isEmpty() && StrUtil.isNotBlank(objects.get(0).getKey())) {
                    previewUrl = cosManager.getFileUrl(objects.get(0).getKey());
                }
            }
            result.setThumbnailUrl(previewUrl);
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("图片上传到对象存储失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
            // 6. 清理临时文件
            deleteTempFile(file);
        }
    }

    /**
     * 校验输入源（本地文件或 URL）
     */
    protected abstract void validPicture(Object inputSource, FileUploadBizEnum fileUploadBizEnum);

    /**
     * 获取输入源的原始文件名
     */
    protected abstract String getOriginFilename(Object inputSource);

    /**
     * 处理输入源并生成本地临时文件
     */
    protected abstract void processFile(Object inputSource, File file) throws Exception;

    /**
     * 封装返回结果
     *
     * @param originalFilename
     * @param file
     * @param uploadPath
     * @param imageInfo        对象存储返回的图片信息
     * @return
     */
    private UploadPictureResult buildResult(String originalFilename, File file, String uploadPath, ImageInfo imageInfo) {
        // 计算宽高
        int picWidth = imageInfo.getWidth();
        int picHeight = imageInfo.getHeight();
        double picScale = NumberUtil.round(picWidth * 1.0 / picHeight, 2).doubleValue();
        // 封装返回结果
        UploadPictureResult uploadPictureResult = new UploadPictureResult();
        uploadPictureResult.setUrl(cosManager.getFileUrl(uploadPath));
        uploadPictureResult.setPicName(FileUtil.mainName(originalFilename));
        uploadPictureResult.setPicSize(FileUtil.size(file));
        uploadPictureResult.setPicWidth(picWidth);
        uploadPictureResult.setPicHeight(picHeight);
        uploadPictureResult.setPicScale(picScale);
        uploadPictureResult.setPicFormat(imageInfo.getFormat());
        uploadPictureResult.setPicColor(imageInfo.getAve());
        // 返回可访问的地址
        return uploadPictureResult;
    }

    /**
     * 删除临时文件
     */
    public void deleteTempFile(File file) {
        if (file == null) {
            return;
        }
        boolean deleteResult = file.delete();
        if (!deleteResult) {
            log.error("file delete error, filepath = {}", file.getAbsolutePath());
        }
    }
}
