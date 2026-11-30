package com.ding.yulipicturewisdombackend.manager.upload;

import com.ding.yulipicturewisdombackend.config.CosClientConfig;
import com.ding.yulipicturewisdombackend.enums.FileUploadBizEnum;
import com.ding.yulipicturewisdombackend.manager.CosManager;
import com.ding.yulipicturewisdombackend.model.dto.file.UploadPictureResult;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PictureUploadTest {
    @ParameterizedTest
    @ValueSource(ints = {32, 1200})
    void preservesOriginalAndUsesPreviewOnlyWhenGenerated(int width) throws Exception {
        BufferedImage image = new BufferedImage(width, width / 2, BufferedImage.TYPE_INT_RGB);
        Random random = new Random(1);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, random.nextInt());
            }
        }
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        ImageIO.write(image, "jpeg", stream);
        byte[] bytes = stream.toByteArray();
        boolean hasPreview = width == 1200;
        COSClient client = mock(COSClient.class);
        CosClientConfig config = new CosClientConfig();
        config.setHost("https://gallery.example/");
        CosManager manager = new CosManager();
        ReflectionTestUtils.setField(manager, "cosClientConfig", config);
        ReflectionTestUtils.setField(manager, "cosClient", client);
        when(client.putObject(any(PutObjectRequest.class))).thenAnswer(invocation -> {
            PutObjectRequest request = invocation.getArgument(0);
            assertArrayEquals(bytes, Files.readAllBytes(request.getFile().toPath()));
            assertEquals("image/jpeg", request.getMetadata().getContentType());
            ImageInfo info = new ImageInfo();
            info.setWidth(width);
            info.setHeight(image.getHeight());
            info.setFormat("JPEG");
            OriginalInfo original = new OriginalInfo();
            original.setImageInfo(info);
            CIUploadResult ciResult = new CIUploadResult();
            ciResult.setOriginalInfo(original);
            List<PicOperations.Rule> rules = request.getPicOperations().getRules();
            if (hasPreview) {
                assertEquals(1, rules.size());
                assertEquals("imageMogr2/thumbnail/768x768>/format/webp/quality/88", rules.get(0).getRule());
                assertTrue(rules.get(0).getFileId().endsWith("_thumb_768.webp"));
                CIObject preview = new CIObject();
                preview.setKey("cloudVault/image/" + rules.get(0).getFileId());
                ProcessResults processed = new ProcessResults();
                processed.setObjectList(List.of(preview));
                ciResult.setProcessResults(processed);
            } else {
                assertTrue(rules == null || rules.isEmpty());
            }
            PutObjectResult result = new PutObjectResult();
            result.setCiUploadResult(ciResult);
            return result;
        });
        FilePictureUpload upload = new FilePictureUpload();
        upload.cosManager = manager;
        UploadPictureResult result = upload.uploadPicture(
                new MockMultipartFile("file", "camera.JPG", "image/jpeg", bytes), FileUploadBizEnum.IMAGE);
        assertTrue(result.getUrl().startsWith("https://gallery.example/cloudVault/image/"));
        assertTrue(result.getUrl().endsWith(".jpg"));
        assertEquals(bytes.length, result.getPicSize());
        assertEquals(width, result.getPicWidth());
        assertEquals(image.getHeight(), result.getPicHeight());
        assertEquals("JPEG", result.getPicFormat());
        assertEquals(hasPreview ? result.getUrl().replace(".jpg", "_thumb_768.webp") : result.getUrl(),
                result.getThumbnailUrl());
        assertNotNull(manager.getPictureKey(result.getUrl()));
        assertNotNull(manager.getPictureKey(result.getThumbnailUrl()));
    }

    @Test
    void recognizesOnlyOwnedUploadObjectsForCleanup() {
        CosClientConfig config = new CosClientConfig();
        config.setHost("https://gallery.example");
        CosManager manager = new CosManager();
        ReflectionTestUtils.setField(manager, "cosClientConfig", config);
        String key = "space/private/image/2026-11-30_0123456789abcdef_thumbnail.png";
        assertEquals(key, manager.getPictureKey("https://gallery.example//" + key));
        assertNull(manager.getPictureKey("https://external.example/" + key));
        assertNull(manager.getPictureKey("https://gallery.example/user/avatar/file.jpg"));
    }
}
