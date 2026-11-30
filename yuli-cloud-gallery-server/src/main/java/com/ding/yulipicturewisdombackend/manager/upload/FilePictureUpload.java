package com.ding.yulipicturewisdombackend.manager.upload;

import cn.hutool.core.io.FileUtil;
import com.ding.yulipicturewisdombackend.enums.FileUploadBizEnum;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.exception.ThrowUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.Locale;
@Service
public class FilePictureUpload extends PictureUploadTemplate{

    @Override
    protected void validPicture(Object inputSource, FileUploadBizEnum fileUploadBizEnum) {
        MultipartFile file = (MultipartFile) inputSource;
        // 1.非空校验
        ThrowUtils.throwIf(file.isEmpty()&&fileUploadBizEnum.getRequired(), ErrorCode.SYSTEM_ERROR, "文件不能为空");
        // 2.大小校验
        ThrowUtils.throwIf(file.getSize() > fileUploadBizEnum.getMaxSize(), ErrorCode.SYSTEM_ERROR,
                fileUploadBizEnum.getDesc() + "文件大小不能超过" + fileUploadBizEnum.getMaxSize());
        // 3.类型校验
        // 2.校验文件后缀
        String fileSuffix = FileUtil.getSuffix(file.getOriginalFilename());

        ThrowUtils.throwIf(fileSuffix == null || !fileUploadBizEnum.getAllowSuffix().contains(fileSuffix.toLowerCase(Locale.ROOT)),
                ErrorCode.PARAMS_ERROR, "文件后缀不合法：" + fileSuffix);
    }

    @Override
    protected String getOriginFilename(Object inputSource) {
        MultipartFile multipartFile = (MultipartFile) inputSource;
        return multipartFile.getOriginalFilename();
    }

    @Override
    protected void processFile(Object inputSource, File file) throws Exception {
        MultipartFile multipartFile = (MultipartFile) inputSource;
        multipartFile.transferTo(file);
    }
}
