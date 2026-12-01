#!/usr/bin/env bash
curl -fsS --max-time 3 -X POST "http://127.0.0.1:18921/notify" \
  -H "Content-Type: application/json; charset=utf-8" \
  -d '{"app":"MyApp","task":"构建完成","id":"build-12345"}'
