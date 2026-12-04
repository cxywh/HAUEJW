"""在服务器上跑：读 feedback.db，输出 JSON（纯 ASCII，避免 ssh 传中文乱码）。

用法（本机）：
    Get-Content -Raw tools/feedback_query.py | ssh root@YOUR_VPS_HOST "python3 -" 20
"""
import json
import os
import sqlite3
import sys

DB = os.environ.get("HAUEJW_DB", "/var/lib/hauejw/feedback.db")
limit = 20
if len(sys.argv) > 1:
    try:
        limit = max(1, min(500, int(sys.argv[1])))
    except ValueError:
        pass

rows = []
err = None
if not os.path.exists(DB):
    err = "db_missing"
else:
    try:
        conn = sqlite3.connect(DB)
        conn.row_factory = sqlite3.Row
        cur = conn.execute(
            "SELECT id, created_at, kind, body, contact, version_name, version_code, device"
            " FROM feedback ORDER BY id DESC LIMIT ?",
            (limit,),
        )
        rows = [dict(r) for r in cur.fetchall()]
        total = conn.execute("SELECT COUNT(*) FROM feedback").fetchone()[0]
        today = conn.execute(
            "SELECT COUNT(*) FROM feedback WHERE date(created_at) = date('now','localtime')"
        ).fetchone()[0]
    except Exception as e:  # noqa: BLE001
        err = "%s: %s" % (type(e).__name__, e)
        total = 0
        today = 0

print(
    json.dumps(
        {"db": DB, "error": err, "total": total if err is None else 0,
         "today": today if err is None else 0, "rows": rows},
        ensure_ascii=True,
    )
)
