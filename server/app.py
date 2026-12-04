"""HAUEJW 轻量后端：反馈接收 + 公告/更新静态数据。

域名：https://hauejw.cxywh.cn（Cloudflare 代理 → 本机 127.0.0.1:8099）

部署：uvicorn app:app --host 127.0.0.1 --port 8099
反向代理：hauejw.nginx.conf（这台机器 80/443 已被现有 nginx 占用，所以走 nginx）
数据：SQLite，默认 /var/lib/hauejw/feedback.db
通知：设置 HAUEJW_TG_TOKEN 与 HAUEJW_TG_CHAT 后，新反馈推到 Telegram。
"""

import json
import os
import sqlite3
import time
import urllib.parse
import urllib.request
from typing import Optional

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

DB_PATH = os.environ.get("HAUEJW_DB", "/var/lib/hauejw/feedback.db")
TG_TOKEN = os.environ.get("HAUEJW_TG_TOKEN", "")
TG_CHAT = os.environ.get("HAUEJW_TG_CHAT", "")

LOG_MAX = 2000          # 单条正文上限
CONTACT_MAX = 100
PER_MINUTE = 3          # 每 IP 每分钟
PER_DAY = 20            # 每 IP 每天

app = FastAPI(title="HAUEJW API", docs_url=None, redoc_url=None)

_hits: dict[str, list[float]] = {}


def _db() -> sqlite3.Connection:
    os.makedirs(os.path.dirname(DB_PATH), exist_ok=True)
    conn = sqlite3.connect(DB_PATH)
    conn.execute(
        """CREATE TABLE IF NOT EXISTS feedback (
               id INTEGER PRIMARY KEY AUTOINCREMENT,
               ts INTEGER NOT NULL,
               kind TEXT NOT NULL,
               body TEXT NOT NULL,
               contact TEXT NOT NULL,
               version_name TEXT,
               version_code INTEGER,
               device TEXT,
               created_at TEXT NOT NULL)"""
    )
    conn.commit()
    return conn


def _rate_ok(ip: str) -> bool:
    now = time.time()
    stamps = [t for t in _hits.get(ip, []) if now - t < 86400]
    if sum(1 for t in stamps if now - t < 60) >= PER_MINUTE:
        return False
    if len(stamps) >= PER_DAY:
        return False
    stamps.append(now)
    _hits[ip] = stamps
    return True


def _notify(row: dict) -> None:
    if not TG_TOKEN or not TG_CHAT:
        return
    text = f"[反馈] {row['kind']} · {row['version_name']}\n{row['body'][:1200]}"
    if row["contact"]:
        text += f"\n联系方式：{row['contact']}"
    text += f"\n设备：{row['device']}"
    data = urllib.parse.urlencode(
        {"chat_id": TG_CHAT, "text": text, "disable_web_page_preview": "true"}
    ).encode()
    try:
        urllib.request.urlopen(
            f"https://api.telegram.org/bot{TG_TOKEN}/sendMessage", data=data, timeout=8
        )
    except Exception:
        pass


@app.get("/api/health")
def health() -> dict:
    return {"ok": True, "ts": int(time.time())}


@app.post("/api/feedback")
async def feedback(request: Request) -> JSONResponse:
    # 站点在 Cloudflare 后面：真实访客 IP 在 CF-Connecting-IP，其次 X-Forwarded-For。
    # 不这么取，所有请求都会算在 Cloudflare 边缘节点的头上，限流就失效了。
    ip = (
        request.headers.get("cf-connecting-ip")
        or (request.headers.get("x-forwarded-for") or "").split(",")[0].strip()
        or (request.client.host if request.client else "?")
    )
    if not _rate_ok(ip):
        return JSONResponse({"ok": False, "error": "too_many"}, status_code=429)

    try:
        payload = await request.json()
    except Exception:
        return JSONResponse({"ok": False, "error": "bad_json"}, status_code=400)
    if not isinstance(payload, dict):
        return JSONResponse({"ok": False, "error": "bad_json"}, status_code=400)

    if str(payload.get("website", "")).strip():
        return JSONResponse({"ok": True})  # 蜜罐命中，静默丢弃

    kind = str(payload.get("type", "other")).strip()
    if kind not in ("bug", "idea", "other"):
        kind = "other"
    body = str(payload.get("body", "")).strip()
    if not body:
        return JSONResponse({"ok": False, "error": "empty"}, status_code=400)
    body = body[:LOG_MAX]
    contact = str(payload.get("contact", "")).strip()[:CONTACT_MAX]
    version_name = str(payload.get("versionName", ""))[:32]
    try:
        version_code = int(payload.get("versionCode") or 0)
    except Exception:
        version_code = 0
    device = str(payload.get("device", ""))[:120]

    now = time.time()
    row = {
        "ts": int(now),
        "kind": kind,
        "body": body,
        "contact": contact,
        "version_name": version_name,
        "version_code": version_code,
        "device": device,
        "created_at": time.strftime("%Y-%m-%d %H:%M:%S", time.localtime(now)),
    }
    with _db() as conn:
        conn.execute(
            "INSERT INTO feedback (ts, kind, body, contact, version_name, version_code, device, created_at)"
            " VALUES (:ts, :kind, :body, :contact, :version_name, :version_code, :device, :created_at)",
            row,
        )
    _notify(row)
    return JSONResponse({"ok": True})
