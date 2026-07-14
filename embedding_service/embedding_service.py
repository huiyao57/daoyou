import os
from pathlib import Path
from fastapi import FastAPI
from pydantic import BaseModel
from typing import List
from transformers import AutoTokenizer, AutoModel
import torch

app = FastAPI(title="Embedding Service")

# ✅ 配置你本地的模型路径
MODEL_PATH = "D:/models/text2vec-base-chinese"
MODEL_NAME = "shibing624/text2vec-base-chinese"

print("🔄 正在加载本地 Embedding 模型...")
print(f"📂 模型路径: {MODEL_PATH}")

try:
    tokenizer = AutoTokenizer.from_pretrained(MODEL_PATH)
    model = AutoModel.from_pretrained(MODEL_PATH)
    model.eval()
    print("✅ 本地模型加载成功！")
except Exception as e:
    print(f"❌ 模型加载失败: {e}")
    exit(1)

class EmbeddingRequest(BaseModel):
    texts: List[str]

@app.post("/embedding")
async def get_embeddings(request: EmbeddingRequest):
    """批量生成文本向量"""
    try:
        print(f"📥 收到请求，文本数量: {len(request.texts)}")

        # Tokenize
        inputs = tokenizer(
            request.texts,
            padding=True,
            truncation=True,
            max_length=128,
            return_tensors="pt"
        )

        # Inference
        with torch.no_grad():
            outputs = model(**inputs)
            # 获取 [CLS] 向量
            embeddings = outputs.last_hidden_state[:, 0, :].cpu().numpy().tolist()

        print(f"📤 返回 {len(embeddings)} 个向量，维度: {len(embeddings[0])}")
        return {"embeddings": embeddings}

    except Exception as e:
        print(f"❌ 生成向量失败: {e}")
        return {"error": str(e)}

@app.get("/health")
async def health_check():
    return {"status": "ok", "model": MODEL_NAME}

if __name__ == "__main__":
    import uvicorn
    # ✅ 统一使用 8001 端口
    print("=" * 50)
    print("🚀 启动真实 Embedding 服务")
    print("📡 地址: http://localhost:8001")
    print("=" * 50)
    uvicorn.run(app, host="0.0.0.0", port=8001)
