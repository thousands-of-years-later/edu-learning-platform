"""智能体运行时配置。

后台“系统管理 -> 智能体管理”保存到 sys_agent_config 后，agent 通过 Java 内部接口
拉取默认配置；拉取失败或未配置时回退到 .env，保证后台升级不会把智能体打挂。
"""
import asyncio
import logging
import time
from typing import Any, Dict

import httpx

from . import config

logger = logging.getLogger(__name__)

_CACHE: Dict[str, Any] = {}
_CACHE_AT = 0.0
_CACHE_TTL = 30.0
_LOCK = asyncio.Lock()


def _fallback() -> Dict[str, Any]:
    return {
        "api_key": config.DEEPSEEK_API_KEY,
        "base_url": config.DEEPSEEK_BASE_URL,
        "model": config.DEEPSEEK_MODEL,
        "context_window": 32768,
        "max_tokens": 1200,
        "source": "env",
    }


async def get_llm_config(force: bool = False) -> Dict[str, Any]:
    """获取当前生效的模型配置；30 秒缓存，后台修改后最迟 30 秒生效。"""
    global _CACHE, _CACHE_AT
    now = time.monotonic()
    if not force and _CACHE and now - _CACHE_AT < _CACHE_TTL:
        return _CACHE

    async with _LOCK:
        now = time.monotonic()
        if not force and _CACHE and now - _CACHE_AT < _CACHE_TTL:
            return _CACHE

        settings = _fallback()
        try:
            url = f"{config.BACKEND_INTERNAL_URL}/internal/agent/config"
            async with httpx.AsyncClient(timeout=3.0) as client:
                response = await client.get(
                    url, headers={"x-internal-token": config.AGENT_INTERNAL_TOKEN}
                )
            if response.status_code == 200:
                data = response.json() or {}
                if data.get("apiKey"):
                    settings["api_key"] = data["apiKey"].strip()
                if data.get("baseUrl"):
                    settings["base_url"] = data["baseUrl"].strip().rstrip("/")
                if data.get("modelName"):
                    settings["model"] = data["modelName"].strip()
                if data.get("contextWindow"):
                    settings["context_window"] = int(data["contextWindow"])
                if data.get("maxTokens"):
                    settings["max_tokens"] = int(data["maxTokens"])
                if data.get("apiKey") or data.get("modelName"):
                    settings["source"] = "database"
            elif response.status_code != 404:
                logger.warning("读取智能体配置失败: HTTP %s", response.status_code)
        except Exception as exc:  # 网络/后端不可用时静默回退，避免影响对话
            logger.warning("读取智能体配置异常，回退环境变量: %s", exc)

        _CACHE = settings
        _CACHE_AT = time.monotonic()
        return settings
