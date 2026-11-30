package com.ding.yulipicturewisdombackend.util;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.ding.yulipicturewisdombackend.enums.FileUploadBizEnum;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.net.URL;
import java.net.http.HttpRequest;
import java.util.Arrays;
import java.util.List;

/**
 * 文件上传工具类
 *
 * @author yuli
 */
public class FileUploadUtil {

    /**
     * 根据业务枚举统一校验文件
     */
    public static void validateFile(MultipartFile file, FileUploadBizEnum bizEnum){
        // 1.非空校验
        ThrowUtils.throwIf(file.isEmpty()&&bizEnum.getRequired(), ErrorCode.SYSTEM_ERROR, "文件不能为空");
        // 2.大小校验
        ThrowUtils.throwIf(file.getSize() > bizEnum.getMaxSize(), ErrorCode.SYSTEM_ERROR,
                bizEnum.getDesc() + "文件大小不能超过" + bizEnum.getMaxSize());
        // 3.类型校验
        // 2.校验文件后缀
        String fileSuffix = FileUtil.getSuffix(file.getOriginalFilename());

        ThrowUtils.throwIf(!bizEnum.getAllowSuffix().contains(fileSuffix), ErrorCode.PARAMS_ERROR, "文件后缀不合法：" + fileSuffix);
    }
    /**
     * 根据业务枚举统一校验文件(url)
     */
    public static void validateFile(String fileUrl,FileUploadBizEnum bizEnum){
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
        HttpResponse  response = null;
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
                ThrowUtils.throwIf(!bizEnum.getAllowSuffix().contains(contentType), ErrorCode.PARAMS_ERROR, "文件后缀不合法：" + contentType);
            }
            //4.校验文件大小
            String contentLength = response.header("Content-Length");
            if (StrUtil.isNotBlank(contentLength)) {
                try {
                    ThrowUtils.throwIf(Long.parseLong(contentLength) > bizEnum.getMaxSize(),
                            ErrorCode.PARAMS_ERROR, "文件大小不能超过" + bizEnum.getMaxSize());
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
}
