CREATE DATABASE IF NOT EXISTS multimodal_library CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE multimodal_library;

CREATE TABLE IF NOT EXISTS books (
  id INT PRIMARY KEY AUTO_INCREMENT,
  isbn VARCHAR(32) NOT NULL UNIQUE,
  title VARCHAR(255) NOT NULL,
  author VARCHAR(255) NOT NULL,
  category VARCHAR(120) NOT NULL,
  summary TEXT NOT NULL,
  cover_url VARCHAR(500),
  total_copies INT NOT NULL DEFAULT 1,
  available_copies INT NOT NULL DEFAULT 1,
  borrow_count INT NOT NULL DEFAULT 0,
  INDEX idx_books_title (title),
  INDEX idx_books_author (author),
  INDEX idx_books_category (category),
  INDEX idx_books_borrow_count (borrow_count)
);

CREATE TABLE IF NOT EXISTS users (
  id INT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(80) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(40) NOT NULL DEFAULT 'reader'
);

CREATE TABLE IF NOT EXISTS borrow_records (
  id INT PRIMARY KEY AUTO_INCREMENT,
  user_id INT NOT NULL,
  book_id INT NOT NULL,
  status VARCHAR(40) NOT NULL DEFAULT 'borrowed',
  borrowed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  returned_at DATETIME NULL,
  INDEX idx_borrow_user (user_id),
  INDEX idx_borrow_book (book_id),
  INDEX idx_borrow_status (status),
  CONSTRAINT fk_borrow_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_borrow_book FOREIGN KEY (book_id) REFERENCES books(id)
);
