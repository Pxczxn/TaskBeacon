#!/usr/bin/env bash
PORT="${TASKBEACON_PORT:-18921}"
TOKEN="${TASKBEACON_TOKEN:-}"
APP="${1:-}"
TASK="${2:-}"
ID="${3:-}"

RAW="$(cat)"

field() {
  printf '%s' "$RAW" | python3 -c '
import json, sys
keys = sys.argv[1].split(",")
try:
    data = json.load(sys.stdin)
except Exception:
    print("")
    sys.exit()
for key in keys:
    value = data.get(key)
    if value not in (None, ""):
        print(str(value))
        break
' "$1" 2>/dev/null
}

if [ -z "$APP" ]; then
  APP="$(field "app,appName,source,application")"
fi
[ -z "$APP" ] && APP="unknown"

if [ -z "$TASK" ]; then
  TASK="$(field "task,message,description,title")"
fi
if [ -z "$TASK" ]; then
  STATUS="$(field "status")"
  if [ -n "$STATUS" ]; then
    PROJECT="$(printf '%s' "$RAW" | python3 -c '
import json, sys
try:
    data = json.load(sys.stdin)
    roots = data.get("workspace_roots") or []
    print(roots[0].rsplit("/", 1)[-1] if roots else "workspace")
except Exception:
    print("workspace")
' 2>/dev/null)"
    TASK="Agent $STATUS - $PROJECT"
  fi
fi
[ -z "$TASK" ] && TASK="$RAW"
[ -z "$TASK" ] && TASK="Task completed"

if [ -z "$ID" ]; then
  ID="$(field "id,eventId,conversation_id,generation_id")"
fi

PAYLOAD="$(python3 -c '
import json, sys
print(json.dumps({"app": sys.argv[1], "task": sys.argv[2], "id": sys.argv[3]}, ensure_ascii=False))
' "$APP" "$TASK" "$ID" 2>/dev/null)"

HEADERS=(-H "Content-Type: application/json; charset=utf-8")
if [ -n "$TOKEN" ]; then
  HEADERS+=(-H "X-TaskBeacon-Token: $TOKEN")
fi

curl -fsS --max-time 3 -X POST "http://127.0.0.1:$PORT/notify" "${HEADERS[@]}" -d "$PAYLOAD" >/dev/null 2>&1 || true
exit 0
