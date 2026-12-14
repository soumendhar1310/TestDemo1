#!/usr/bin/env bash
# Stops everything start.sh started.
ROOT="$(cd "$(dirname "$0")" && pwd)"
for n in frontend bff backend; do
  f="$ROOT/.run/$n.pid"
  [ -f "$f" ] || continue
  pid="$(cat "$f")"
  pkill -TERM -P "$pid" 2>/dev/null || true
  kill "$pid" 2>/dev/null || true
  rm -f "$f"
done
echo stopped
