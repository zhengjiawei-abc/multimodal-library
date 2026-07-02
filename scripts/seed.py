from app.db.init_db import init_db
from app.db.session import SessionLocal
from app.models.borrow_record import BorrowRecord
from app.repositories.user_repository import UserRepository
from app.schemas.book import BookCreate
from app.services.auth_service import AuthService
from app.services.book_service import BookService


BOOKS = [
    BookCreate(isbn="978-demo-001", title="\u6c5f\u5357\u6587\u5316\u5c0f\u8bf4\u9009\u8bfb", author="\u793a\u4f8b\u4f5c\u8005", category="\u6587\u5b66", summary="\u6536\u5f55\u6c5f\u5357\u5730\u57df\u6587\u5316\u3001\u53e4\u9547\u751f\u6d3b\u548c\u5bb6\u65cf\u8bb0\u5fc6\u76f8\u5173\u5c0f\u8bf4\uff0c\u9002\u5408\u60f3\u4e86\u89e3\u6c5f\u5357\u6587\u5316\u7684\u8bfb\u8005\u3002", total_copies=5),
    BookCreate(isbn="978-demo-002", title="Python Web \u5f00\u53d1\u5b9e\u6218", author="\u738b\u660e", category="\u8ba1\u7b97\u673a", summary="\u56f4\u7ed5 FastAPI\u3001\u6570\u636e\u5e93\u5efa\u6a21\u3001\u63a5\u53e3\u8bbe\u8ba1\u548c\u90e8\u7f72\u5b9e\u8df5\u5c55\u5f00\u7684 Python Web \u5165\u95e8\u4e66\u3002", total_copies=3),
    BookCreate(isbn="978-demo-003", title="\u4eba\u5de5\u667a\u80fd\u5e94\u7528\u5de5\u7a0b", author="\u674e\u9752", category="\u4eba\u5de5\u667a\u80fd", summary="\u4ecb\u7ecd\u5927\u6a21\u578b API\u3001\u68c0\u7d22\u589e\u5f3a\u3001\u89c6\u89c9\u8bc6\u522b\u548c\u4e1a\u52a1\u7cfb\u7edf\u96c6\u6210\u7684\u5de5\u7a0b\u5316\u65b9\u6cd5\u3002", total_copies=4),
    BookCreate(isbn="978-demo-004", title="\u6570\u636e\u5e93\u7cfb\u7edf\u8bbe\u8ba1", author="\u5468\u5b81", category="\u8ba1\u7b97\u673a", summary="\u8bb2\u89e3 MySQL \u7d22\u5f15\u3001\u4e8b\u52a1\u3001\u8868\u7ed3\u6784\u8bbe\u8ba1\u548c\u6162\u67e5\u8be2\u4f18\u5316\u3002", total_copies=6),
    BookCreate(isbn="978-demo-005", title="\u4e2d\u56fd\u53e4\u9547\u6587\u5316\u5730\u56fe", author="\u9648\u6eaa", category="\u4eba\u6587", summary="\u4ee5\u53e4\u9547\u3001\u6c34\u4e61\u3001\u5730\u57df\u6587\u5316\u4e3a\u4e3b\u7ebf\uff0c\u5448\u73b0\u6c5f\u5357\u751f\u6d3b\u65b9\u5f0f\u3002", total_copies=2),
    BookCreate(isbn="978-demo-006", title="Redis \u7f13\u5b58\u5b9e\u6218", author="\u8d75\u5cf0", category="\u8ba1\u7b97\u673a", summary="\u5305\u542b\u70ed\u70b9\u6570\u636e\u7f13\u5b58\u3001TTL\u3001Token \u5b58\u50a8\u548c\u7f13\u5b58\u7a7f\u900f\u5e94\u5bf9\u3002", total_copies=4),
    BookCreate(isbn="978-demo-007", title="LangChain \u5e94\u7528\u5f00\u53d1", author="\u6797\u822a", category="\u4eba\u5de5\u667a\u80fd", summary="\u4ecb\u7ecd\u68c0\u7d22\u94fe\u8def\u3001\u5de5\u5177\u8c03\u7528\u3001RAG \u548c\u667a\u80fd\u5e94\u7528\u539f\u578b\u5f00\u53d1\u3002", total_copies=3),
    BookCreate(isbn="978-demo-008", title="\u56fe\u4e66\u9986\u7ba1\u7406\u4fe1\u606f\u7cfb\u7edf", author="\u5218\u7136", category="\u7ba1\u7406", summary="\u8986\u76d6\u9986\u85cf\u7ba1\u7406\u3001\u501f\u9605\u6d41\u7a0b\u3001\u5e93\u5b58\u76d8\u70b9\u548c\u8bfb\u8005\u670d\u52a1\u3002", total_copies=5),
]


def main() -> None:
    init_db()
    db = SessionLocal()
    try:
        auth = AuthService(db)
        users = UserRepository(db)
        for username, role in [("demo", "reader"), ("librarian", "admin"), ("student01", "reader")]:
            if not users.get_by_username(username):
                users.create(username, auth.hash_password("demo123"), role=role)

        book_service = BookService(db)
        existing_isbns = {book.isbn for book in book_service.list_books(limit=500)}
        for book in BOOKS:
            if book.isbn not in existing_isbns:
                book_service.create_book(book)

        if db.query(BorrowRecord).count() == 0:
            book1 = book_service.list_books(limit=20)[-1]
            db.add(BorrowRecord(user_id=1, book_id=book1.id, status="borrowed"))
            book1.available_copies = max(0, book1.available_copies - 1)
            book1.borrow_count += 1
            db.commit()
        print("Seed data ready. demo/demo123")
    finally:
        db.close()


if __name__ == "__main__":
    main()
