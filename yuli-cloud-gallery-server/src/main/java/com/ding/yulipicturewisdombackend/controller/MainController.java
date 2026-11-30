package com.ding.yulipicturewisdombackend.controller;

import com.ding.yulipicturewisdombackend.annotation.AuthCheck;
import com.ding.yulipicturewisdombackend.common.BaseResponse;
import com.ding.yulipicturewisdombackend.common.ResultUtils;
import com.ding.yulipicturewisdombackend.exception.BusinessException;
import com.ding.yulipicturewisdombackend.exception.ErrorCode;
import com.ding.yulipicturewisdombackend.manager.CosManager;
import com.ding.yulipicturewisdombackend.model.constant.UserConstant;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.COSObjectInputStream;
import com.qcloud.cos.utils.IOUtils;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@Slf4j
@RestController
@RequestMapping("/")
public class MainController {

    private final CosManager cosManager;

    public MainController(CosManager cosManager) {
        this.cosManager = cosManager;
    }

    /**
     * 测试接口
     */
    @GetMapping("/health")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<String> health() {
        return ResultUtils.success("ok");
    }

    @PostMapping("/test/upload")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public BaseResponse<String> testUploadFile(@RequestPart("file") MultipartFile multipartFile){
        // 文件目录
        String filename = multipartFile.getOriginalFilename();
        String filepath = String.format("/test/%s", filename);
        File file = null;
        try {
            // 上传文件
            file = File.createTempFile(filepath, null);
            multipartFile.transferTo(file);
            cosManager.putObject(filepath, file);
            // 返回文件路径
            return ResultUtils.success(filepath);
        } catch (Exception e) {
            log.error("file upload error,filepath ={}", filepath,e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件上传失败");
        }finally {
            if (file != null){
                //删除临时文件
                boolean delete = file.delete();
                if (!delete){
                    log.error("file delete error,filepath ={}", filepath);
                }
            }
        }
    }

    @GetMapping("/test/download")
    @AuthCheck(mustRole = UserConstant.USER_ROLE_ADMIN)
    public void testDownloadFile(@RequestParam String filepath, HttpServletResponse response) throws IOException {
        COSObjectInputStream cosObjectInputStream = null;
        try {
            COSObject cosObject = cosManager.getObject(filepath);
            cosObjectInputStream = cosObject.getObjectContent();
            // 处理下载文件的流
            byte[] bytes = IOUtils.toByteArray(cosObjectInputStream);
            // 设置响应头
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment;filename=" + filepath);
            // 写入响应流
            response.getOutputStream().write(bytes);
            response.getOutputStream().flush();
        } catch (Exception e) {
            log.error("file download error,filepath ={}", filepath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件下载失败");
        }finally {
            if (cosObjectInputStream != null) {
                cosObjectInputStream.close();
            }
        }
    }

}
