from docx import Document


DOCX = "郑嘉伟-AI应用开发-简历_20260624_图书馆项目更新.docx"


def set_paragraph_text(paragraph, text):
    """Replace text while keeping the first run's formatting."""
    if paragraph.runs:
        first = paragraph.runs[0]
        first.text = text
        for run in paragraph.runs[1:]:
            run.text = ""
    else:
        paragraph.add_run(text)


def delete_paragraph(paragraph):
    p = paragraph._element
    p.getparent().remove(p)
    paragraph._p = paragraph._element = None


doc = Document(DOCX)

project_updates = {
    2: "多模态智能图书馆管理系统 个人项目· 后端开发 2024.10 — 2025.05 技术栈：Java 17 + Spring Boot 3.2 + Spring Data JPA + SQLite + Redis + JWT + Python FastAPI + OpenAI GPT-4o Vision + Vue3 + Vite + Element Plus + Axios",
    3: "▸ 基于 Spring Boot 构建 Java 业务后端，采用 Controller / Service / Repository 分层架构，完成用户认证、图书管理、借阅归还、热门榜单、自然语言检索、封面识别归还等 REST 接口。",
    4: "▸ 设计 Java 业务服务 + Python FastAPI AI 微服务架构：Java 侧通过 RestTemplate 调用 AI 服务，Python 侧封装 GPT-4o Vision 与 Mock 模式，实现业务逻辑、数据持久化与模型调用解耦。",
    5: "▸ 集成 OpenAI GPT-4o Vision 实现《封面识别归还》：接收 MultipartFile 封面上传，识别书名/作者/置信度，基于馆藏标题相似度匹配借阅记录，自动更新归还时间与可借库存。",
    6: "▸ 使用 Spring Data JPA + SQLite 完成图书、用户、借阅记录建模与持久化，围绕 ISBN、分类、借阅量等查询场景封装 Repository，支撑图书 CRUD、热门 Top10 与借阅记录查询。",
    7: "▸ 引入 Redis 缓存热门图书 Top10，采用 JSON 序列化 + 2 小时 TTL + 数据变更主动失效策略；缓存异常时降级回源数据库，保证核心借还流程不受影响。",
    8: "▸ 前端基于 Vue3 + Vite + Element Plus + Axios 实现登录、图书列表/详情、我的借阅、自然语言搜索、拍照归还、系统信息等页面，完成前后端分离联调。",
}

for idx, text in project_updates.items():
    set_paragraph_text(doc.paragraphs[idx], text)

self_eval_updates = {
    21: "具备 Python + Java 双语言开发基础，同时有完整工程化落地项目经验，能将 AI 技术落地为可用产品。在多模态项目中实践了图像内容识别、自然语言图书检索等实用 AI 能力；",
    22: "机器学习课程学习过半，正将所学应用于实际项目。工程背景使我比纯前端同学更注重系统稳定性与可维护性；熟练运用",
}

for idx, text in self_eval_updates.items():
    set_paragraph_text(doc.paragraphs[idx], text)

if len(doc.tables) > 1:
    skills = doc.tables[1]
    skills.rows[2].cells[1].text = "GPT-4o / Claude / Gemini Vision 多模态 API 调用；提示工程；OpenAI API 集成；图像内容识别与业务流程联动"
    skills.rows[3].cells[1].text = "Spring Boot / FastAPI RESTful 接口；SQLite / MySQL 基础；Redis 缓存策略；JWT 认证；Git 分支管理"
    skills.rows[4].cells[1].text = "Spring Boot / Spring Data JPA / Maven；Controller-Service-Repository 分层；DTO 封装；具备完整工程化落地经验（差异化优势）"
    skills.rows[5].cells[1].text = "IDEA / VS Code / Jupyter；Maven & pip；Linux 服务器部署；Docker 基础；Vite / Vue3 前端工程化"

doc.save(DOCX)
