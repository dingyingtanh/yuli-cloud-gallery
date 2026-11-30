package com.ding.yulipicturewisdombackend.manager;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.ding.yulipicturewisdombackend.config.CosClientConfig;
import com.ding.yulipicturewisdombackend.enums.FileUploadBizEnum;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.GetObjectRequest;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.PicOperations;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;

/**
 * @author ding
 * @description 阿里云OSS管理类 (测试用)
 * @date 2023/5/26 14:23
 */
@Component
public class CosManager {

    @Resource
    private CosClientConfig cosClientConfig;

    @Resource
    private COSClient cosClient;

    /**
     * 上传对象
     *
     * @param key  唯一键
     * @param file 文件
     */
    public PutObjectResult putObject(String key, File file) {
        PutObjectRequest putObjectRequest = new PutObjectRequest(cosClientConfig.getBucket(), key,
                file);
        return cosClient.putObject(putObjectRequest);
    }
    /**
     * 获取对象
     *
     * @param key 唯一键
     */
    public COSObject getObject(String key){
        GetObjectRequest getObjectRequest = new GetObjectRequest(cosClientConfig.getBucket(), key);
        return cosClient.getObject(getObjectRequest);
    }

    /**
     * 上传对象（附带图片信息）
     *
     * @param key  唯一键
     * @param file 文件
     */
    public PutObjectResult putPictureObject(String key, File file) {
        PutObjectRequest putObjectRequest = new PutObjectRequest(cosClientConfig.getBucket(), key,
                file);
        String suffix = FileUtil.getSuffix(key);
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType("image/" + ("jpg".equalsIgnoreCase(suffix) ? "jpeg" : suffix));
        putObjectRequest.setMetadata(metadata);
        // 对图片进行处理（获取基本信息也被视作为一种处理）
        PicOperations picOperations = new PicOperations();
        // 1 表示返回原图信息
        picOperations.setIsPicInfo(1);
        // 详情和下载使用原始对象；小文件可直接用于列表。
        if (file.length() > 20 * 1024) {
            PicOperations.Rule thumbnailRule = new PicOperations.Rule();
            thumbnailRule.setBucket(cosClientConfig.getBucket());
            thumbnailRule.setFileId(FileUtil.mainName(key) + "_thumb_768.webp");
            thumbnailRule.setRule("imageMogr2/thumbnail/768x768>/format/webp/quality/88");
            picOperations.setRules(List.of(thumbnailRule));
        }
        putObjectRequest.setPicOperations(picOperations);
        return cosClient.putObject(putObjectRequest);
    }

    /**
     * 删除对象
     * @param key 唯一键
     */
    public void deleteObject(String key) throws CosClientException {
        cosClient.deleteObject(cosClientConfig.getBucket(), key);
    }

    /**
     * 获取文件访问 URL
     *
     * @param key 文件唯一键（路径）
     * @return 文件访问 URL
     */
    public String getFileUrl(String key) {
        return StrUtil.removeSuffix(cosClientConfig.getHost(), "/") + "/" + StrUtil.removePrefix(key, "/");
    }

    /** 仅识别此图床两个上传目录下由上传流程创建的对象。 */
    public String getPictureKey(String url) {
        String prefix = getFileUrl("");
        if (url == null || !url.startsWith(prefix)) {
            return null;
        }
        String key = StrUtil.removePrefix(url.substring(prefix.length()), "/");
        String directory = StrUtil.subBefore(key, "/", true);
        if (!FileUploadBizEnum.IMAGE.getPath().equals(directory)
                && !FileUploadBizEnum.PRIVATE_SPACE_IMAGE.getPath().equals(directory)) {
            return null;
        }
        String filename = StrUtil.subAfter(key, "/", true);
        return filename.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}_[a-zA-Z0-9]{16}(_thumbnail|_thumb_768)?\\.[a-zA-Z0-9]+")
                ? key : null;
    }

}
