#!/usr/bin/env bash
# Starts backend (Spring Boot), BFF (Apollo) and frontend (Vite dev server). Stop with ./stop.sh.
# Env overrides: BACKEND_PORT (8080), BFF_PORT (4000), FRONTEND_PORT (5173), START_FRONTEND=0 to skip the UI.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
RUN="$ROOT/.run"
mkdir -p "$RUN"
BACKEND_PORT="${BACKEND_PORT:-8080}"
BFF_PORT="${BFF_PORT:-4000}"
FRONTEND_PORT="${FRONTEND_PORT:-5173}"

wait_http() { # url, seconds, pidfile
  if [ -n "${3:-}" ] && [ -z "$(cat "$3" 2>/dev/null)" ]; then
    echo "No process was recorded in $3; skipping wait for $1" >&2
    return 0
  fi
  if [ -n "${3:-}" ] && [ ! -f "${3%.pid}.log" ]; then
    echo "No ${3%.pid}.log: server was not launched; skipping wait for $1" >&2
    return 0
  fi
  for _ in $(seq 1 "$2"); do
    if curl -fsS -o /dev/null "$1" 2>/dev/null; then return 0; fi
    if [ -n "${3:-}" ] && [ -f "$3" ] && ! kill -0 "$(cat "$3")" 2>/dev/null; then
      echo "Process exited while waiting for $1 (see $RUN/*.log)" >&2
      return 1
    fi
    sleep 1
  done
  echo "Timed out waiting for $1" >&2
  return 1
}

# --- backend ---
cd "$ROOT/backend"
[ -f .env ] || cp dev.env .env
if [ ! -f target/onboarding-backend.jar ]; then ./mvnw -B -ntp -DskipTests package; fi
set -a; . ./.env; set +a
SERVER_PORT="$BACKEND_PORT"
export SERVER_PORT
nohup java -jar target/onboarding-backend.jar > "$RUN/backend.log" 2>&1 &
echo $! > "$RUN/backend.pid"
wait_http "http://localhost:$BACKEND_PORT/actuator/health/readiness" 180 "$RUN/backend.pid"
echo "backend ready on :$BACKEND_PORT"

# --- BFF ---
if [ -d "$ROOT/bff" ]; then
  cd "$ROOT/bff"
  [ -d node_modules ] || npm install
  [ -f dist/index.js ] || npm run build
  BACKEND_URL="http://localhost:$BACKEND_PORT" PORT="$BFF_PORT" nohup node dist/index.js > "$RUN/bff.log" 2>&1 &
  echo $! > "$RUN/bff.pid"
  wait_http "http://localhost:$BFF_PORT/health/ready" 60 "$RUN/bff.pid"
  echo "bff ready on :$BFF_PORT"
fi

# --- frontend ---
if [ "${START_FRONTEND:-1}" = "1" ] && [ -d "$ROOT/frontend" ]; then
  cd "$ROOT/frontend"
  [ -d node_modules ] || npm install
  BFF_PORT="$BFF_PORT" nohup npx vite --port "$FRONTEND_PORT" --strictPort > "$RUN/frontend.log" 2>&1 &
  echo $! > "$RUN/frontend.pid"
  wait_http "http://localhost:$FRONTEND_PORT/" 60 "$RUN/frontend.pid"
  echo "frontend ready on :$FRONTEND_PORT"
fi
