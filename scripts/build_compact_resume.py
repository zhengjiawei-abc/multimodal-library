from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


OUT = Path(r"C:\Users\Lenovo\Desktop\郑嘉伟-AI应用开发-简历_模板优化版.docx")


BLUE = "0F2744"
ACCENT = "1D6FB8"
GRAY = "5A6A7A"


def set_run_font(run, size=9.5, color=BLUE, bold=False):
    run.font.name = "Arial"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "微软雅黑")
    run._element.rPr.rFonts.set(qn("w:ascii"), "Arial")
    run._element.rPr.rFonts.set(qn("w:hAnsi"), "Arial")
    run.font.size = Pt(size)
    run.font.color.rgb = RGBColor.from_string(color)
    run.font.bold = bold


def set_para_spacing(p, before=0, after=1.5, line=1.0):
    p.paragraph_format.space_before = Pt(before)
    p.paragraph_format.space_after = Pt(after)
    p.paragraph_format.line_spacing = line


def add_para(doc, text="", size=9.5, color=BLUE, bold=False, before=0, after=1.5, align=None):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    set_para_spacing(p, before=before, after=after)
    r = p.add_run(text)
    set_run_font(r, size=size, color=color, bold=bold)
    return p


def add_section_title(doc, text):
    p = doc.add_paragraph()
    set_para_spacing(p, before=5, after=2)
    r = p.add_run(text)
    set_run_font(r, size=11, color=BLUE, bold=True)
    p_pr = p._p.get_or_add_pPr()
    border = OxmlElement("w:pBdr")
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), "6")
    bottom.set(qn("w:space"), "1")
    bottom.set(qn("w:color"), ACCENT)
    border.append(bottom)
    p_pr.append(border)
    return p


def add_bullet(doc, text):
    p = doc.add_paragraph()
    set_para_spacing(p, before=0, after=1.1, line=1.0)
    p.paragraph_format.left_indent = Cm(0.28)
    p.paragraph_format.first_line_indent = Cm(-0.18)
    r = p.add_run("▸ " + text)
    set_run_font(r, size=8.7, color=BLUE, bold=False)
    return p


def add_subtitle(doc, text):
    p = doc.add_paragraph()
    set_para_spacing(p, before=1.5, after=1)
    r = p.add_run(text)
    set_run_font(r, size=9.0, color=BLUE, bold=True)
    return p


def add_entry_header(doc, left, right="", size=9.4):
    p = doc.add_paragraph()
    set_para_spacing(p, before=2.5, after=1)
    r1 = p.add_run(left)
    set_run_font(r1, size=size, color=BLUE, bold=True)
    if right:
        r2 = p.add_run("\t" + right)
        set_run_font(r2, size=size, color=BLUE, bold=False)
    return p


def main():
    doc = Document()
    sec = doc.sections[0]
    sec.top_margin = Cm(1.0)
    sec.bottom_margin = Cm(1.0)
    sec.left_margin = Cm(1.25)
    sec.right_margin = Cm(1.25)

    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Arial"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "微软雅黑")
    normal.font.size = Pt(9.5)

    name = add_para(doc, "郑嘉伟", size=18, bold=True, after=1, align=WD_ALIGN_PARAGRAPH.CENTER)
    add_para(doc, "求职意向：AI 应用开发工程师 / Python 后端开发 | 深圳 | 全职 | 随时到岗", size=9.3, color=BLUE, after=0.5, align=WD_ALIGN_PARAGRAPH.CENTER)
    add_para(
        doc,
        "15013742889 | 1103493759@qq.com | 深圳南山区",
        size=9.0,
        color=GRAY,
        after=3,
        align=WD_ALIGN_PARAGRAPH.CENTER,
    )

    add_section_title(doc, "教育背景")
    add_entry_header(
        doc,
        "广州科技职业技术大学 | 本科",
        "2021.09 - 2025.06",
    )
    add_para(doc, "方向：AI 应用开发 / Python 后端 / 多模态应用；持续补充机器学习、神经网络架构与模型训练流程。", size=8.7, after=0.8)

    add_section_title(doc, "专业技能")
    add_para(
        doc,
        "开发基础：Python / Java / Spring Boot / FastAPI / Vue3 / SQL / Redis / JWT / Git；熟悉分层架构、RESTful API、前后端联调与接口文档。",
        size=8.6,
        after=1,
    )
    add_para(
        doc,
        "AI 能力：GPT-4o / Claude / Gemini Vision API、提示工程、OpenAI API 集成；机器学习基础：scikit-learn、CNN / RNN / Transformer、OpenCV。",
        size=8.6,
        after=1,
    )

    add_section_title(doc, "工作经历")
    add_entry_header(
        doc,
        "2024.10 - 2025.05 | 深圳市新旦智能科技有限公司 | AI 应用开发工程师",
    )
    add_subtitle(doc, "1. 多模态智能图书馆管理系统")
    add_bullet(doc, "基于 Spring Boot 构建 Java 业务后端，采用 Controller / Service / Repository 分层架构，完成用户认证、图书管理、借阅归还、热门榜单、自然语言检索、封面识别归还等 REST 接口。")
    add_bullet(doc, "设计 Java 业务服务 + Python FastAPI AI 微服务架构：Java 侧通过 RestTemplate 调用 AI 服务，Python 侧封装 GPT-4o Vision 与 Mock 模式，实现业务逻辑、数据持久化与模型调用解耦。")
    add_bullet(doc, "集成 GPT-4o Vision 实现封面识别归还：接收 MultipartFile 封面上传，识别书名/作者/置信度，基于馆藏标题相似度匹配借阅记录，自动更新归还时间与可借库存。")
    add_bullet(doc, "使用 Spring Data JPA + SQLite 完成图书、用户、借阅记录建模与持久化；引入 Redis 缓存热门图书 Top10，并在缓存异常时降级回源数据库，保证核心借还流程可用。")
    add_bullet(doc, "前端基于 Vue3 + Vite + Element Plus + Axios 实现登录、图书列表/详情、我的借阅、自然语言搜索、拍照归还、系统信息等页面，完成前后端分离联调。")

    add_entry_header(
        doc,
        "2026.05 - 2026.06 | 深圳市凝浩科技有限公司 | AI 应用开发工程师",
    )
    add_subtitle(doc, "1. OA / HR / BOM 系统开发与接口联调")
    add_bullet(doc, "参与企业 OA 系统人事入职/离职模块开发，负责前端页面、审批表单、部门架构展示及后端接口联调，覆盖申请提交、人事审批、状态流转到流程归档的完整业务闭环。")
    add_bullet(doc, "对接 OA 系统、HQ-HR 人事主数据系统与企业微信（WeCom），实现审批通过后的员工信息同步、账号开通/禁用与驳回原因回写，减少人事多系统重复录入。")
    add_bullet(doc, "参与 BOM 物料清单管理系统接口开发，完成导入解析、多条件查询、版本升版/回退、差异对比及审批流相关接口，处理历史物料编码缺失场景下的数据匹配与规则兼容。")
    add_bullet(doc, "搭建 Node.js 反向代理实现 HTTPS 加密与接口转发，结合 Serilog 输出结构化日志；使用 Claude / ChatGPT 辅助接口文档、异常排查和代码生成，提升开发与文档交付效率。")

    add_section_title(doc, "项目经历")
    add_entry_header(
        doc,
        "2026.04 - 至今 | QuantumFlow - 多智能体协同开发平台 | 个人开源项目",
    )
    add_bullet(doc, "设计多智能体协同开发平台：以 Claude 担任 Master Node 负责任务拆解、逻辑仲裁与验收，调度 Codex、Gemini 等节点在隔离沙箱中并行生成代码。")
    add_bullet(doc, "基于 WebSocket 实现像素风作战室可视化界面，将各智能体任务流、执行状态与协作进度实时呈现，提升多 Agent 协同过程的可观测性。")
    add_bullet(doc, "规划指令异步分发与冲突消解机制，通过消息队列对子任务削峰分发，结合共享状态机做写入前检测，降低并发写文件时的覆盖冲突风险。")

    add_section_title(doc, "校园经历")
    add_bullet(doc, "本科阶段持续学习机器学习与神经网络架构，围绕 CNN / RNN / Transformer、模型训练流程和 OpenCV 图像处理补充 AI 基础。")
    add_bullet(doc, "结合个人项目进行工程化实践，能使用 Claude / ChatGPT / Gemini 辅助代码生成、接口文档撰写、问题定位与方案验证。")

    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()
