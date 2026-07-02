package com.library.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传控制器
 * 目前用于图书封面图片上传
 */
@RestController
@RequestMapping("/upload")
@CrossOrigin(origins = "*")
public class UploadController {

    /** 封面文件存放目录（相对于后端工作目录） */
    private static final Path COVER_DIR = Paths.get("uploads", "covers");

    /** 允许的图片扩展名 */
    private static final java.util.Set<String> ALLOWED_EXT =
            java.util.Set.of("jpg", "jpeg", "png", "gif", "webp");

    /**
     * 上传封面图片
     * 返回可直接用于 coverUrl 的访问路径
     */
    @PostMapping("/cover")
    public ResponseEntity<?> uploadCover(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "文件为空"));
        }

        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            ext = original.substring(dot + 1).toLowerCase();
        }
        if (!ALLOWED_EXT.contains(ext)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "仅支持 jpg/png/gif/webp 格式图片"));
        }

        try {
            Files.createDirectories(COVER_DIR);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = COVER_DIR.resolve(filename);
            file.transferTo(target.toAbsolutePath());

            // 经前端 /api 代理后实际访问路径为 /api/uploads/covers/xxx
            String url = "/api/uploads/covers/" + filename;
            Map<String, String> resp = new HashMap<>();
            resp.put("url", url);
            return ResponseEntity.ok(resp);
        } catch (IOException e) {
            return ResponseEntity.status(500)
                    .body(Map.of("message", "上传失败：" + e.getMessage()));
        }
    }
}
