package com.library.controller;

import com.library.dto.VisionReturnRequest;
import com.library.dto.VisionReturnResponse;
import com.library.service.VisionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 视觉识别控制器
 */
@RestController
@RequestMapping("/vision")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class VisionController {

    private final VisionService visionService;

    /**
     * GPT-4o Vision 封面识别归还
     * 调用 Python 微服务进行图像识别
     */
    @PostMapping(value = "/cover-return", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VisionReturnResponse coverReturn(
            @RequestParam("user_id") Long userId,
            @RequestParam("image") MultipartFile image
    ) {
        return visionService.recognizeAndReturn(userId, image);
    }
}
