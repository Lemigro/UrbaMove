#!/usr/bin/env bash
set -euo pipefail

aqui="$(cd "$(dirname "$0")" && pwd)"
cd "$aqui"

if [ ! -d node_modules ]; then
  echo "Instalando dependencias do frontend..."
  npm install
fi

exec npm run dev
