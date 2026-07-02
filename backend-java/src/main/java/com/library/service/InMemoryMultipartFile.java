package com.library.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 用内存字节数组包装成 MultipartFile，
 * 让 Agent 收到的 base64 图片可以复用 AIServiceClient 现有的封面识别接口。
 */
public class InMemoryMultipartFile implements MultipartFile {

    private final byte[] content;
    private final String filename;
    private final String contentType;

    public InMemoryMultipartFile(byte[] content, String filename, String contentType) {
        this.content = content == null ? new byte[0] : content;
        this.filename = filename;
        this.contentType = contentType;
    }

    @Override
    public String getName() {
        return "image";
    }

    @Override
    public String getOriginalFilename() {
        return filename;
    }

    @Override
    public String getContentType() {
        return contentType;
    }

    @Override
    public boolean isEmpty() {
        return content.length == 0;
    }

    @Override
    public long getSize() {
        return content.length;
    }

    @Override
    public byte[] getBytes() {
        return content;
    }

    @Override
    public InputStream getInputStream() {
        return new ByteArrayInputStream(content);
    }

    @Override
    public void transferTo(Path dest) throws IOException {
        Files.write(dest, content);
    }

    @Override
    public void transferTo(java.io.File dest) throws IOException {
        try (OutputStream os = Files.newOutputStream(dest.toPath())) {
            os.write(content);
        }
    }
}
