from copy import deepcopy
from pathlib import Path
import sys

from docx import Document


def set_paragraph_like(target, source, text):
    target.style = source.style
    if target.runs:
        target.runs[0].text = text
        for run in target.runs[1:]:
            run.text = ""
    else:
        target.add_run(text)

    if source.runs and target.runs:
        target.runs[0]._r.get_or_add_rPr().clear()
        src_rpr = source.runs[0]._r.rPr
        if src_rpr is not None:
            target.runs[0]._r.get_or_add_rPr().extend(deepcopy(src_rpr))

    target._p.get_or_add_pPr().clear()
    src_ppr = source._p.pPr
    if src_ppr is not None:
        target._p.get_or_add_pPr().extend(deepcopy(src_ppr))


def main():
    if len(sys.argv) != 3:
        raise SystemExit("Usage: reorder_resume_experience.py <src.docx> <dst.docx>")

    src = Path(sys.argv[1])
    dst = Path(sys.argv[2])
    doc = Document(src)
    p = doc.paragraphs

    quantum = [p[i].text for i in range(9, 14)]
    library = [p[i].text for i in range(2, 9)]
    ninghao = [p[i].text for i in range(15, 20)]

    # Make the library entry read like work experience under Xindan.
    library[0] = (
        "AI 应用开发工程师 深圳市新旦智能科技有限公司\t2024.10 — 2025.05 "
        "项目：多模态智能图书馆管理系统 技术栈：Java 17 + Spring Boot 3.2 + Spring Data JPA + "
        "SQLite + Redis + JWT + Python FastAPI + OpenAI GPT-4o Vision + Vue3 + Vite + Element Plus + Axios"
    )

    # Keep the Ninghao title as engineer.
    ninghao[0] = (
        "AI 应用开发工程师 深圳市凝浩科技有限公司\t2026.05 — 2026.06 "
        "技术栈：Vue.js 3.x + Element Plus + Pinia + ASP.NET Core 10 + EF Core 10.x + "
        "SQL Server + Serilog + Node.js 反向代理"
    )

    # Reuse existing paragraph slots, but copy styles from matching source roles.
    set_paragraph_like(p[2], p[9], quantum[0])
    for offset, text in enumerate(quantum[1:], start=3):
        set_paragraph_like(p[offset], p[10 + offset - 3], text)

    set_paragraph_like(p[7], p[14], "工作经历")
    set_paragraph_like(p[8], p[15], library[0])
    for offset, text in enumerate(library[1:], start=9):
        set_paragraph_like(p[offset], p[3 + offset - 9], text)

    set_paragraph_like(p[15], p[15], ninghao[0])
    for offset, text in enumerate(ninghao[1:], start=16):
        set_paragraph_like(p[offset], p[16 + offset - 16], text)

    doc.save(dst)


if __name__ == "__main__":
    main()
