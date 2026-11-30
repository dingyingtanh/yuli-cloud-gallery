package com.ding.yulipicturewisdombackend.api.imagesearch;

import com.ding.yulipicturewisdombackend.api.imagesearch.model.ImageSearchResult;
import com.ding.yulipicturewisdombackend.api.imagesearch.sub.GetImageFirstUrlApi;
import com.ding.yulipicturewisdombackend.api.imagesearch.sub.GetImageListApi;
import com.ding.yulipicturewisdombackend.api.imagesearch.sub.GetImagePageUrlApi;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public class ImageSearchApiFacade {

    /**
     * 搜索图片
     * @param imageUrl 图片url
     * @return 图片搜索结果
     */
    public static List<ImageSearchResult> searchImage(String imageUrl){
        String imagePageUrl = GetImagePageUrlApi.getImagePageUrl(imageUrl);
        String imageFirstUrl = GetImageFirstUrlApi.getImageFirstUrl(imagePageUrl);
        List<ImageSearchResult> imageList = GetImageListApi.getImageList(imageFirstUrl);
        return imageList;
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("请传入本次测试使用的图片或检索地址");
        }
        List<ImageSearchResult> imageList = searchImage(args[0]);
        log.info("搜索结果：{}", imageList);
    }

}
