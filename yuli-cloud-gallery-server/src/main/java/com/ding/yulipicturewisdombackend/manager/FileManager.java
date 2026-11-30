package com.ding.yulipicturewisdombackend.manager;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.http.HttpUtil;
import com.ding.yulipicturewisdombackend.config.CosClientConfig;
import com.ding.yulipicturewisdombackend.enums.FileUploadBizEnum;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import com.ding.yulipicturewisdombackend.model.dto.file.UploadPictureResult;
import com.ding.yulipicturewisdombackend.util.FileUploadUtil;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import io.swagger.v3.oas.annotations.servers.Server;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.List;
/**
 * 文件服务
 * @deprecated 已废弃，改为使用 upload 包的模板方法优化
 */
@Deprecated

@Component
@Slf4j
public class FileManager {

    @Resource
    private CosClientConfig cosClientConfig;

    @Resource
    private CosManager cosManager;


    /**
     * 上传图片（公共处理方法）
     *
     * @param file             本地临时文件
     * @param originalFilename 原始文件名
     * @return 上传结果
     */
    private UploadPictureResult processPictureUpload(File file, String originalFilename,FileUploadBizEnum fileUploadBizEnum) {
        try {
            // 生成上传路径
            String uuid = RandomUtil.randomString(16);
            String uploadFileName = String.format("%s_%s.%s",
                    DateUtil.formatDate(new Date()),
                    uuid,
                    FileUtil.getSuffix(originalFilename));
            String uploadPath = String.format("%s/%s",
                    fileUploadBizEnum.getPath(),
                    uploadFileName);

            // 上传图片到COS
            PutObjectResult putObjectRequest = cosManager.putPictureObject(uploadPath, file);
            ImageInfo imageInfo = putObjectRequest.getCiUploadResult().getOriginalInfo().getImageInfo();

            // 封装返回结果
            UploadPictureResult uploadPictureResult = new UploadPictureResult();
            int picWidth = imageInfo.getWidth();
            int picHeight = imageInfo.getHeight();
            double picScale = NumberUtil.round(picWidth * 1.0 / picHeight, 2).doubleValue();

            uploadPictureResult.setPicName(FileUtil.mainName(originalFilename));
            uploadPictureResult.setPicWidth(picWidth);
            uploadPictureResult.setPicHeight(picHeight);
            uploadPictureResult.setPicScale(picScale);
            uploadPictureResult.setPicFormat(imageInfo.getFormat());
            uploadPictureResult.setPicSize(FileUtil.size(file));
            uploadPictureResult.setUrl(cosClientConfig.getHost() + "/" + uploadPath);

            return uploadPictureResult;
        } catch (Exception e) {
            log.error("图片上传到对象存储失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
            this.deleteTempFile(file);
        }
    }
    /**
     * 上传图片
     * @param multipartFile multipart 文件
     * uploadPathPrefix 上传路径前缀仅支持图片格式
     */
    public UploadPictureResult uploadPicture(MultipartFile multipartFile, FileUploadBizEnum fileUploadBizEnum){
//    public UploadPictureResult uploadPicture(MultipartFile multipartFile, String uploadPathPrefix){
        // 校验图片
        FileUploadUtil.validateFile(multipartFile, fileUploadBizEnum);
//        validatePicture(multipartFile);
        // 创建临时文件
        File file = null;
        try {
            String originalFilename = multipartFile.getOriginalFilename();
            file = File.createTempFile("upload", null);
            multipartFile.transferTo(file);
            return  processPictureUpload(file, originalFilename,fileUploadBizEnum);
        } catch (Exception e) {
            log.error("图片上传到对象存储失败");
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        }
    }

    /**
     * 上传图片url
     *
     * @param fileUrl 图片fileUrl
     * @return 上传结果
     */
    public UploadPictureResult uploadPictureByUrl(String fileUrl, FileUploadBizEnum fileUploadBizEnum) {
        //校验图片
        FileUploadUtil.validateFile(fileUrl, fileUploadBizEnum);

        // 下载文件并处理上传
        File file = null;
        try {
            String originalFilename = FileUtil.mainName(fileUrl);
            String suffix = FileUtil.getSuffix(fileUrl);
            file = File.createTempFile("upload_", "." + suffix);
            HttpUtil.downloadFile(fileUrl, file);

            // 调用公共处理方法
            return processPictureUpload(file, originalFilename + "." + suffix,fileUploadBizEnum);
        } catch (IOException e) {
            log.error("下载文件失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件下载失败");
        }
    }

    /**
     * 校验文件
     *
     * @param multipartFile multipart 文件
     */
/*    private void validatePicture(MultipartFile multipartFile) {
        ThrowUtils.throwIf(multipartFile == null, ErrorCode.PARAMS_ERROR, "文件不能为空");
        // 1.校验文件大小
        long fileSize = multipartFile.getSize();
        final long ONE_M = 1024 * 1024L;
        ThrowUtils.throwIf(fileSize > 2*ONE_M,ErrorCode.PARAMS_ERROR, "文件大小不能超过2M");
        // 2.校验文件后缀
        String fileSuffix = FileUtil.getSuffix(multipartFile.getOriginalFilename());
        //允许上传的文件后缀
        final List<String> ALLOWED_FILE_SUFFIX = List.of("png", "jpg", "jpeg", "webp");
        ThrowUtils.throwIf(!ALLOWED_FILE_SUFFIX.contains(fileSuffix), ErrorCode.PARAMS_ERROR, "文件后缀不合法");
    }*/

    /**
     * 上传头像
     * @param multipartFile 头像文件
     * @return 上传后的文件路径
     */
    public String uploadAvatar(MultipartFile multipartFile){
        FileUploadUtil.validateFile(multipartFile, FileUploadBizEnum.USER_AVATAR);

        String uuid = RandomUtil.randomString(16); // 16位随机字符串
        String originalFilename = multipartFile.getOriginalFilename(); // 文件名
        String uploadFileName = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, FileUtil.getSuffix(originalFilename));
        String uploadPath = String.format("%s/%s", FileUploadBizEnum.USER_AVATAR.getPath(), uploadFileName); // 文件上传路径
        File file = null;
        try {
            file = File.createTempFile(uploadPath, null);
            multipartFile.transferTo(file);
            cosManager.putObject(uploadPath, file);
        } catch (IOException e) {
            log.error("头像上传到对象存储失败");
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        }
        return cosManager.getFileUrl(uploadPath);
    }

    /**
     * 删除临时文件
     */
    public void deleteTempFile(File file ){
        if (file == null){
            return;
        }
        //删除临时文件
        boolean deleteResult = file.delete();
        if (!deleteResult){
            log.error("file delete error,filepath ={}", file.getAbsolutePath());
        }
    }


}
