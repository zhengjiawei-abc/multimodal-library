from flask import Flask, request, jsonify
from flask_cors import CORS
import os
from pathlib import Path
import base64
from openai import OpenAI

app = Flask(__name__)
CORS(app)

# OpenAI 客户端
client = OpenAI(api_key=os.getenv("OPENAI_API_KEY"))

# Mock 模式
MOCK_MODE = os.getenv("AI_MOCK_MODE", "true").lower() == "true"

@app.route('/health', methods=['GET'])
def health():
    """健康检查"""
    return jsonify({"status": "ok", "service": "vision-recognition"})

@app.route('/recognize', methods=['POST'])
def recognize_book_cover():
    """
    GPT-4o Vision 图书封面识别
    接收图片，返回识别的书名和作者
    """
    if 'image' not in request.files:
        return jsonify({"error": "未上传图片"}), 400

    image_file = request.files['image']

    if MOCK_MODE:
        # Mock 模式：返回模拟数据
        return jsonify({
            "title": "江南文化小说选读",
            "author": "李明",
            "confidence": "high",
            "raw_text": "江南文化小说选读\n作者：李明"
        })

    try:
        # 读取图片并转换为 base64
        image_data = image_file.read()
        base64_image = base64.b64encode(image_data).decode('utf-8')

        # 调用 GPT-4o Vision API
        response = client.chat.completions.create(
            model="gpt-4o",
            messages=[
                {
                    "role": "system",
                    "content": "你是一个图书封面识别助手。请识别图片中的书名和作者信息。"
                },
                {
                    "role": "user",
                    "content": [
                        {
                            "type": "text",
                            "text": "请识别这个图书封面上的书名和作者，以JSON格式返回：{\"title\": \"书名\", \"author\": \"作者\"}"
                        },
                        {
                            "type": "image_url",
                            "image_url": {
                                "url": f"data:image/jpeg;base64,{base64_image}"
                            }
                        }
                    ]
                }
            ],
            max_tokens=500
        )

        # 解析响应
        result_text = response.choices[0].message.content

        # 尝试解析 JSON
        import json
        try:
            result = json.loads(result_text)
            title = result.get("title", "未识别")
            author = result.get("author", "未识别")
        except:
            # 如果不是JSON，尝试简单解析
            title = "未识别"
            author = "未识别"
            if "书名" in result_text:
                lines = result_text.split('\n')
                for line in lines:
                    if "书名" in line or "title" in line.lower():
                        title = line.split('：')[-1].split(':')[-1].strip()
                    if "作者" in line or "author" in line.lower():
                        author = line.split('：')[-1].split(':')[-1].strip()

        # 计算置信度
        confidence = "high" if title != "未识别" else "low"

        return jsonify({
            "title": title,
            "author": author,
            "confidence": confidence,
            "raw_text": result_text
        })

    except Exception as e:
        return jsonify({
            "error": f"识别失败: {str(e)}",
            "title": "识别失败",
            "author": "未知",
            "confidence": "low"
        }), 500

if __name__ == '__main__':
    port = int(os.getenv("PORT", 5000))
    print(f"========================================")
    print(f"  视觉识别服务启动成功！")
    print(f"  运行模式: {'Mock' if MOCK_MODE else 'GPT-4o Vision'}")
    print(f"  端口: {port}")
    print(f"========================================")
    app.run(host='0.0.0.0', port=port, debug=True)
