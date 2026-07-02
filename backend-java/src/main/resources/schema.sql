-- 创建数据库
CREATE DATABASE IF NOT EXISTS library CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE library;

-- 图书表
CREATE TABLE IF NOT EXISTS books (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    isbn VARCHAR(20) UNIQUE NOT NULL,
    title VARCHAR(200) NOT NULL,
    author VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    summary TEXT,
    total_copies INT NOT NULL DEFAULT 1,
    available_copies INT NOT NULL DEFAULT 1,
    borrow_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category (category),
    INDEX idx_title (title),
    INDEX idx_borrow_count (borrow_count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 借阅记录表
CREATE TABLE IF NOT EXISTS borrow_records (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    book_id BIGINT NOT NULL,
    borrow_date DATETIME NOT NULL,
    due_date DATETIME NOT NULL,
    return_date DATETIME,
    status VARCHAR(20) NOT NULL DEFAULT 'BORROWED',
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (book_id) REFERENCES books(id),
    INDEX idx_user_id (user_id),
    INDEX idx_book_id (book_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入示例图书数据
INSERT INTO books (isbn, title, author, category, summary, total_copies, available_copies, borrow_count) VALUES
('978-demo-001', '江南文化小说选读', '李明', '文学', '精选江南地区文化背景的经典小说作品', 5, 3, 12),
('978-demo-002', '人工智能导论', '张伟', '计算机', '系统介绍人工智能的基本概念、算法和应用', 8, 5, 25),
('978-demo-003', '数据结构与算法分析', '王芳', '计算机', 'Java语言描述的数据结构与算法教程', 10, 7, 30),
('978-demo-004', '红楼梦', '曹雪芹', '文学', '中国古典文学四大名著之一', 3, 1, 45),
('978-demo-005', '深度学习入门', '刘强', '计算机', '面向初学者的深度学习教程', 6, 4, 18),
('978-demo-006', '苏州园林艺术', '陈建', '艺术', '介绍苏州园林的历史与艺术价值', 4, 2, 8),
('978-demo-007', 'Python编程从入门到实践', '赵敏', '计算机', 'Python语言全面教程', 12, 8, 35),
('978-demo-008', '图书馆管理信息系统', '刘然', '管理', '图书馆信息化管理理论与实践', 5, 3, 6);

-- 插入示例用户数据
INSERT INTO users (username, password, email, role) VALUES
('librarian', '$2a$10$abcdefghijklmnopqrstuv', 'librarian@library.com', 'ADMIN'),
('demo', '$2a$10$abcdefghijklmnopqrstuv', 'demo@library.com', 'USER'),
('student01', '$2a$10$abcdefghijklmnopqrstuv', 'student01@library.com', 'USER');
