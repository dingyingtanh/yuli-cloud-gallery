package com.ding.yulipicturewisdombackend.manager.upload;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.ding.yulipicturewisdombackend.enums.FileUploadBizEnum;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
@Service
public class UrlPictureUpload extends PictureUploadTemplate{
    @Override
    protected void validPicture(Object inputSource, FileUploadBizEnum fileUploadBizEnum) {
        String fileUrl = (String) inputSource;
        // 1.非空校验
        ThrowUtils.throwIf(StrUtil.isBlank(fileUrl), ErrorCode.SYSTEM_ERROR, "文件不能为空");
        try {
            //1.url校验
            new URL(fileUrl); // 验证是否是合法url
        } catch (MalformedURLException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件url不合法");
        }
        ThrowUtils.throwIf(!(fileUrl.startsWith("http://")||fileUrl.startsWith("https://")), ErrorCode.PARAMS_ERROR, "文件url不合法");

        //3.发送 HEAD 请求
        HttpResponse response = null;
        try {
            response = HttpUtil.createRequest(Method.HEAD, fileUrl).execute();
            //未正常返回，无需执行其他判断
            if (response.getStatus() != HttpStatus.HTTP_OK) {
                return;
            }
            //4.校验文件类型
            String contentType = response.header("Content-Type");
            if (StrUtil.isNotBlank(contentType)) {
                //允许的图片类型
                ThrowUtils.throwIf(!fileUploadBizEnum.getAllowContentType().contains(contentType), ErrorCode.PARAMS_ERROR, "文件后缀不合法：" + contentType);
            }
            //4.校验文件大小
            String contentLength = response.header("Content-Length");
            if (StrUtil.isNotBlank(contentLength)) {
                try {
                    ThrowUtils.throwIf(Long.parseLong(contentLength) > fileUploadBizEnum.getMaxSize(),
                            ErrorCode.PARAMS_ERROR, "文件大小不能超过" + fileUploadBizEnum.getMaxSize());
                } catch (NumberFormatException e) {
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件大小格式错误");
                }
            }
        }finally {
            if (response != null) {
                response.close();
            }
        }
    }

    @Override
    protected String getOriginFilename(Object inputSource) {
        String fileUrl = (String) inputSource;
        return StrUtil.blankToDefault(FileUtil.getName(URLUtil.url(fileUrl).getPath()), "图片");
    }

    @Override
    protected void processFile(Object inputSource, File file) throws Exception {
        String fileUrl = (String) inputSource;
        // 下载文件到临时目录
        HttpUtil.downloadFile(fileUrl, file);
    }
}
