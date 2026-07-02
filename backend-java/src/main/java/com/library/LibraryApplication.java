package com.library;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 多模态智能图书馆管理系统
 * 主应用入口
 */
@SpringBootApplication
public class LibraryApplication {
    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
        System.out.println("========================================");
        System.out.println("  多模态智能图书馆管理系统启动成功！");
        System.out.println("  API 文档: http://localhost:8080/swagger-ui.html");
        System.out.println("========================================");
    }
}
