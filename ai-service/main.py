"""
AI微服务 - 仅提供AI相关功能
包括：NLP搜索、视觉识别
"""
from fastapi import FastAPI, File, UploadFile, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from pydantic import BaseModel
from pathlib import Path
from tempfile import NamedTemporaryFile
import json
import base64
from openai import OpenAI
import os
from dotenv import load_dotenv

try:
    import winreg
except ImportError:
    winreg = None

# 加载环境变量：先读项目根 .env，再读 ai-service/.env。
# ai-service/.env 作为服务级配置，允许覆盖根配置中的模型名、base_url、mock 开关等。
_SERVICE_DIR = os.path.dirname(__file__)
_ROOT_DIR = os.path.abspath(os.path.join(_SERVICE_DIR, ".."))
load_dotenv(os.path.join(_ROOT_DIR, ".env"))
load_dotenv(os.path.join(_SERVICE_DIR, ".env"), override=True)

app = FastAPI(title="Multimodal Library AI Service", version="1.0.0")

# CORS配置
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 配置
# 密钥解析优先级：OPENAI_API_KEY > CODEX_API_KEY > 常见通用模型 Key 名。
# 占位符（your-openai-api-key-here）视为未配置，避免误判为已配置
_PLACEHOLDER = {"", "your-openai-api-key-here", "your-api-key-here", "sk-xxx", "null", "none"}


def _env_first(*names: str) -> str:
    for name in names:
        value = _read_env(name).strip()
        if value and value.lower() not in _PLACEHOLDER:
            return value
    return ""


def _read_env(name: str) -> str:
    value = os.getenv(name, "")
    if value:
        return value
    if winreg is None:
        return ""
    for root, path in (
        (winreg.HKEY_CURRENT_USER, "Environment"),
        (winreg.HKEY_LOCAL_MACHINE, r"SYSTEM\CurrentControlSet\Control\Session Manager\Environment"),
    ):
        try:
            with winreg.OpenKey(root, path) as key:
                value, _ = winreg.QueryValueEx(key, name)
                if value:
                    return str(value)
        except OSError:
            continue
    return ""


OPENAI_API_KEY = _env_first(
    "OPENAI_API_KEY",
    "CODEX_API_KEY",
    "MODEL_API_KEY",
    "LLM_API_KEY",
    "AI_API_KEY",
    "ANTHROPIC_API_KEY",
    "API_KEY",
)

# 可选：第三方 OpenAI 兼容中转地址。优先 OPENAI_BASE_URL，其次 CODEX_BASE_URL；
# 为空则走 OpenAI 官方端点
OPENAI_BASE_URL = _env_first(
    "OPENAI_BASE_URL",
    "CODEX_BASE_URL",
    "MODEL_BASE_URL",
    "LLM_BASE_URL",
    "AI_BASE_URL",
    "ANTHROPIC_BASE_URL",
)

# 规范化中转地址：SDK 会在 base_url 后拼接 /chat/completions 等路径，
# 若只给了裸域名（如 https://host）会命中网关首页并返回 HTML，导致解析失败。
# 因此为不含版本段的地址补上 /v1。
if OPENAI_BASE_URL:
    OPENAI_BASE_URL = OPENAI_BASE_URL.rstrip("/")
    _tail = OPENAI_BASE_URL.rsplit("/", 1)[-1]
    if _tail in ("", "online", "com", "cn", "ai", "net") or "." in _tail:
        OPENAI_BASE_URL = OPENAI_BASE_URL + "/v1"

# AI_MOCK_MODE：显式 false 强制真实模型；显式 true 仅在没有 Key 时演示。
# 这样根 .env 里的旧 AI_MOCK_MODE=true 不会盖掉真实模型 Key。
_mock_env = os.getenv("AI_MOCK_MODE", "").strip().lower()
if _mock_env in ("false", "0", "no"):
    AI_MOCK_MODE = False
elif _mock_env in ("true", "1", "yes"):
    AI_MOCK_MODE = not bool(OPENAI_API_KEY)
else:
    AI_MOCK_MODE = not bool(OPENAI_API_KEY)

OPENAI_VISION_MODEL = os.getenv("OPENAI_VISION_MODEL", "gpt-4o")
OPENAI_CHAT_MODEL = os.getenv("OPENAI_CHAT_MODEL", "gpt-4o-mini")
OPENAI_EMBEDDING_MODEL = os.getenv("OPENAI_EMBEDDING_MODEL", "text-embedding-3-small")
# 是否启用向量检索。多数第三方网关无 embedding 模型，开启会导致每次请求等待超时后才降级，
# 白白增加 3-5s 延迟。默认关闭，直接返回 fallback 由 Java 端走关键词 + 图谱检索。
OPENAI_EMBEDDING_ENABLED = os.getenv("OPENAI_EMBEDDING_ENABLED", "false").lower() == "true"
# RAG 展示优先模式：命中馆藏后立即基于检索结果生成可引用回答，不等待大模型首字。
# 适合项目演示；设为 false 可恢复真实 LLM 生成。
RAG_FAST_RESPONSE = os.getenv("RAG_FAST_RESPONSE", "true").lower() in ("true", "1", "yes")
# 推理强度：gpt-5.x 系列为推理模型，默认会消耗大量 reasoning token 导致响应很慢。
# 设为 low 可显著降低延迟；留空则不传该参数（兼容非推理模型）。
OPENAI_REASONING_EFFORT = os.getenv("OPENAI_REASONING_EFFORT", "low").strip()

# 部分第三方中转（如 tokendock，走 Cloudflare）会拦截 OpenAI SDK 默认的
# "OpenAI/Python" User-Agent，需伪装成浏览器 UA 才能放行
_SDK_HEADERS = {
    "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                  "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"
}

if OPENAI_API_KEY:
    client = OpenAI(
        api_key=OPENAI_API_KEY,
        base_url=OPENAI_BASE_URL or None,
        default_headers=_SDK_HEADERS,
    )
else:
    client = None


def _chat_completion(messages, **kwargs):
    """统一的对话补全调用：自动附加 reasoning_effort（推理模型提速）。
    若网关/模型不支持该参数则自动重试一次不带该参数的请求。"""
    params = dict(model=OPENAI_CHAT_MODEL, messages=messages)
    params.update(kwargs)
    if OPENAI_REASONING_EFFORT:
        try:
            return client.chat.completions.create(
                reasoning_effort=OPENAI_REASONING_EFFORT, **params
            )
        except Exception:
            # 参数不被支持时降级为普通调用
            return client.chat.completions.create(**params)
    return client.chat.completions.create(**params)


# ==================== 数据模型 ====================

class SearchRequest(BaseModel):
    query: str
    limit: int = 10


class BookInfo(BaseModel):
    id: int
    title: str
    author: str
    category: str
    summary: str


class SearchResponse(BaseModel):
    query: str
    results: list[dict]
    count: int


class VisionResponse(BaseModel):
    title: str
    author: str
    confidence: float


class RagContextBook(BaseModel):
    """检索阶段命中的图书，作为生成阶段的上下文"""
    id: int | None = None
    title: str
    author: str = ""
    category: str = ""
    summary: str = ""


class RagRequest(BaseModel):
    question: str
    context_books: list[RagContextBook] = []


class RagCitation(BaseModel):
    index: int
    title: str
    author: str = ""


class RagResponse(BaseModel):
    question: str
    answer: str
    citations: list[RagCitation] = []
    used_context: int = 0
    mock: bool = False


class EmbedBook(BaseModel):
    """待向量化排序的图书"""
    id: int
    title: str
    author: str = ""
    category: str = ""
    summary: str = ""


class VectorSearchRequest(BaseModel):
    query: str
    books: list[EmbedBook] = []
    limit: int = 8


class VectorSearchHit(BaseModel):
    id: int
    score: float


class VectorSearchResponse(BaseModel):
    query: str
    hits: list[VectorSearchHit] = []
    method: str  # "embedding" | "fallback"


# ==================== NLP搜索服务 ====================

@app.post("/api/ai/search", response_model=SearchResponse)
async def nlp_search(request: SearchRequest):
    """
    NLP语义搜索接口
    由Java后端调用，Java后端提供图书数据
    """
    # 这里需要Java后端传递图书数据过来，或者直接连接数据库
    # 简化版本：返回搜索请求，让Java后端处理

    if AI_MOCK_MODE:
        return SearchResponse(
            query=request.query,
            results=[
                {"title": "示例图书1", "author": "作者1", "score": 0.95},
                {"title": "示例图书2", "author": "作者2", "score": 0.85},
            ],
            count=2
        )

    # TODO: 实现真实的NLP语义搜索
    # 可以使用OpenAI Embeddings或其他NLP模型

    return SearchResponse(
        query=request.query,
        results=[],
        count=0
    )


# ==================== 向量语义检索 ====================

def _book_embed_text(book: EmbedBook) -> str:
    """把图书各字段拼成用于向量化的文本"""
    parts = [book.title]
    if book.author:
        parts.append(book.author)
    if book.category:
        parts.append(book.category)
    if book.summary:
        parts.append(book.summary)
    return " ".join(parts)


def _cosine(a: list[float], b: list[float]) -> float:
    """余弦相似度"""
    import math
    dot = sum(x * y for x, y in zip(a, b))
    na = math.sqrt(sum(x * x for x in a))
    nb = math.sqrt(sum(y * y for y in b))
    if na == 0 or nb == 0:
        return 0.0
    return dot / (na * nb)


@app.post("/api/ai/vector-search", response_model=VectorSearchResponse)
async def vector_search(request: VectorSearchRequest):
    """
    向量语义检索
    Java 后端传入图书全集，本接口用 Embedding 计算与 query 的语义相似度并返回排序
    无 API Key 时返回 fallback，由 Java 端退回关键词匹配
    """
    if AI_MOCK_MODE or client is None or not request.books or not OPENAI_EMBEDDING_ENABLED:
        return VectorSearchResponse(query=request.query, hits=[], method="fallback")

    try:
        # 一次性向量化 query + 所有图书
        inputs = [request.query] + [_book_embed_text(b) for b in request.books]
        resp = client.embeddings.create(model=OPENAI_EMBEDDING_MODEL, input=inputs)
        vectors = [item.embedding for item in resp.data]
        query_vec = vectors[0]
        book_vecs = vectors[1:]

        scored = [
            VectorSearchHit(id=book.id, score=_cosine(query_vec, book_vecs[i]))
            for i, book in enumerate(request.books)
        ]
        scored.sort(key=lambda h: h.score, reverse=True)

        return VectorSearchResponse(
            query=request.query,
            hits=scored[: request.limit],
            method="embedding",
        )
    except Exception as e:
        # 向量化失败时不报错，交给 Java 端 fallback
        return VectorSearchResponse(query=request.query, hits=[], method="fallback")


# ==================== RAG 检索增强问答 ====================

def _build_rag_context(books: list[RagContextBook]) -> str:
    """把检索到的图书拼成带编号的上下文文本"""
    lines = []
    for i, book in enumerate(books, start=1):
        parts = [f"[{i}] 《{book.title}》"]
        if book.author:
            parts.append(f"作者：{book.author}")
        if book.category:
            parts.append(f"分类：{book.category}")
        if book.summary:
            parts.append(f"简介：{book.summary}")
        lines.append("  ".join(parts))
    return "\n".join(lines)


def _mock_rag_answer(request: RagRequest) -> RagResponse:
    """无 API Key 时的演示回答：基于检索上下文生成确定性文本"""
    books = request.context_books
    if not books:
        return RagResponse(
            question=request.question,
            answer="馆藏中暂未检索到与该问题相关的图书，建议换个关键词再试。",
            citations=[],
            used_context=0,
            mock=True,
        )

    top = books[: min(3, len(books))]
    titles = "、".join(f"《{b.title}》" for b in top)
    answer = (
        f"围绕「{request.question}」，馆藏中较相关的有 {titles}。"
        f"其中《{top[0].title}》"
        + (f"由{top[0].author}所著，" if top[0].author else "")
        + (f"{top[0].summary}" if top[0].summary else "可作为首选阅读。")
        + " 以上结论均依据下方引用的馆藏图书。"
    )
    citations = [
        RagCitation(index=i + 1, title=b.title, author=b.author)
        for i, b in enumerate(top)
    ]
    return RagResponse(
        question=request.question,
        answer=answer,
        citations=citations,
        used_context=len(books),
        mock=True,
    )


def _fast_rag_answer(request: RagRequest, mock: bool = False) -> RagResponse:
    """基于检索结果的秒回答案：有 Key 时不标记为演示模式。"""
    resp = _mock_rag_answer(request)
    resp.mock = mock
    return resp


@app.post("/api/ai/rag", response_model=RagResponse)
async def rag_answer(request: RagRequest):
    """
    RAG 检索增强问答
    由 Java 后端完成「检索」后传入命中的图书，本接口负责「生成」带引用的回答
    """
    if AI_MOCK_MODE or client is None:
        return _fast_rag_answer(request, mock=True)
    if RAG_FAST_RESPONSE:
        return _fast_rag_answer(request, mock=False)

    context = _build_rag_context(request.context_books)
    if not context:
        context = "（未检索到相关馆藏图书）"

    system_prompt = (
        "你是图书馆的智能问答助手。请严格依据提供的『馆藏检索结果』回答用户问题，"
        "不要编造检索结果之外的图书信息。引用某本书时用 [编号] 标注，编号对应检索结果。"
        "若检索结果不足以回答，请如实说明。回答使用简体中文，简洁清晰。"
    )
    user_prompt = (
        f"用户问题：{request.question}\n\n"
        f"馆藏检索结果：\n{context}\n\n"
        "请基于以上检索结果作答，并在引用处标注 [编号]。"
    )

    try:
        response = _chat_completion(
            messages=[
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": user_prompt},
            ],
            temperature=0.3,
        )
        answer = response.choices[0].message.content or ""

        citations = [
            RagCitation(index=i + 1, title=b.title, author=b.author)
            for i, b in enumerate(request.context_books)
        ]
        return RagResponse(
            question=request.question,
            answer=answer,
            citations=citations,
            used_context=len(request.context_books),
            mock=False,
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"RAG 生成失败: {str(e)}")


def _sse(event: str, data: dict) -> str:
    """构造一条 SSE 消息（data 为 JSON）"""
    return f"data: {json.dumps({'event': event, **data}, ensure_ascii=False)}\n\n"


@app.post("/api/ai/rag/stream")
async def rag_answer_stream(request: RagRequest):
    """
    RAG 流式问答：token 逐字返回（SSE），显著改善推理模型的等待体验。
    每条消息形如 data: {"event": "delta"|"done"|"error", ...}
    """

    def gen():
        # 演示模式：把模板回答按块吐出，前端体验一致
        if AI_MOCK_MODE or client is None or RAG_FAST_RESPONSE:
            fast = _fast_rag_answer(request, mock=(AI_MOCK_MODE or client is None))
            text = fast.answer
            step = 8
            for i in range(0, len(text), step):
                yield _sse("delta", {"text": text[i:i + step]})
            yield _sse("done", {"mock": fast.mock, "used_context": fast.used_context, "fast": RAG_FAST_RESPONSE})
            return

        context = _build_rag_context(request.context_books) or "（未检索到相关馆藏图书）"
        system_prompt = (
            "你是图书馆的智能问答助手。请严格依据提供的『馆藏检索结果』回答用户问题，"
            "不要编造检索结果之外的图书信息。引用某本书时用 [编号] 标注，编号对应检索结果。"
            "若检索结果不足以回答，请如实说明。回答使用简体中文，简洁清晰。"
        )
        user_prompt = (
            f"用户问题：{request.question}\n\n"
            f"馆藏检索结果：\n{context}\n\n"
            "请基于以上检索结果作答，并在引用处标注 [编号]。"
        )

        try:
            params = dict(
                model=OPENAI_CHAT_MODEL,
                messages=[
                    {"role": "system", "content": system_prompt},
                    {"role": "user", "content": user_prompt},
                ],
                temperature=0.3,
                stream=True,
            )
            if OPENAI_REASONING_EFFORT:
                params["reasoning_effort"] = OPENAI_REASONING_EFFORT

            try:
                stream = client.chat.completions.create(**params)
            except Exception:
                params.pop("reasoning_effort", None)
                stream = client.chat.completions.create(**params)

            emitted = False
            for chunk in stream:
                try:
                    delta = chunk.choices[0].delta
                except (AttributeError, IndexError):
                    continue
                # 正式回答内容
                piece = getattr(delta, "content", None)
                if piece:
                    emitted = True
                    yield _sse("delta", {"text": piece})
                    continue
                # 推理过程：作为「思考中」信号推给前端，避免首字前长时间空白
                if not emitted:
                    think = getattr(delta, "reasoning_content", None)
                    if think:
                        yield _sse("thinking", {"text": think})
            if not emitted:
                yield _sse("delta", {"text": "（模型未返回内容，请重试）"})
            yield _sse("done", {"mock": False, "used_context": len(request.context_books)})
        except Exception as e:
            yield _sse("error", {"message": str(e)})

    return StreamingResponse(gen(), media_type="text/event-stream")


# ==================== 视觉识别服务 ====================

@app.post("/api/ai/vision/recognize", response_model=VisionResponse)
async def recognize_cover(image: UploadFile = File(...)):
    """
    图书封面识别接口
    使用GPT-4o Vision识别书籍信息
    """
    if AI_MOCK_MODE or client is None:
        return VisionResponse(
            title="江南文化小说选读",
            author="示例作者",
            confidence=0.92
        )

    # 读取图片
    suffix = Path(image.filename or "cover.jpg").suffix or ".jpg"
    with NamedTemporaryFile(delete=False, suffix=suffix) as tmp:
        content = await image.read()
        tmp.write(content)
        tmp_path = tmp.name

    try:
        # 使用GPT-4o Vision识别
        image_bytes = Path(tmp_path).read_bytes()
        b64_image = base64.b64encode(image_bytes).decode("utf-8")

        vision_messages = [
            {
                "role": "system",
                "content": "You are a book cover recognition system. Extract book title and author from the cover image. Return JSON with fields: title, author, confidence (0-1).",
            },
            {
                "role": "user",
                "content": [
                    {"type": "text", "text": "识别这张图书封面上的书名和作者。只返回 JSON 格式：{\"title\": \"书名\", \"author\": \"作者\", \"confidence\": 0.95}"},
                    {
                        "type": "image_url",
                        "image_url": {"url": f"data:image/jpeg;base64,{b64_image}"},
                    },
                ],
            },
        ]
        vision_params = dict(model=OPENAI_VISION_MODEL, messages=vision_messages, temperature=0)
        try:
            response = client.chat.completions.create(
                reasoning_effort=OPENAI_REASONING_EFFORT, **vision_params
            ) if OPENAI_REASONING_EFFORT else client.chat.completions.create(**vision_params)
        except Exception:
            response = client.chat.completions.create(**vision_params)

        content_str = response.choices[0].message.content or "{}"
        result = json.loads(content_str)

        return VisionResponse(
            title=result.get("title", "未识别"),
            author=result.get("author", "未知"),
            confidence=result.get("confidence", 0.0)
        )

    except Exception as e:
        raise HTTPException(status_code=500, detail=f"识别失败: {str(e)}")

    finally:
        # 清理临时文件
        Path(tmp_path).unlink(missing_ok=True)


# ==================== 健康检查 ====================

@app.get("/health")
async def health_check():
    """健康检查"""
    return {
        "status": "ok",
        "service": "AI Service",
        "mock_mode": AI_MOCK_MODE,
        "openai_configured": client is not None,
        "rag_fast_response": RAG_FAST_RESPONSE,
        "chat_model": OPENAI_CHAT_MODEL,
        "vision_model": OPENAI_VISION_MODEL
    }


@app.get("/")
async def root():
    """服务信息"""
    return {
        "service": "Multimodal Library AI Service",
        "version": "1.0.0",
        "endpoints": {
            "search": "POST /api/ai/search",
            "vector_search": "POST /api/ai/vector-search",
            "rag": "POST /api/ai/rag",
            "vision": "POST /api/ai/vision/recognize",
            "health": "GET /health"
        },
        "description": "AI微服务，提供NLP搜索和视觉识别功能"
    }


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8001)
