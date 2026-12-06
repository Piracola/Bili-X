#!/usr/bin/env bash
# 启用仓库内的提交护栏：把 core.hooksPath 指向 scripts/git-hooks。
# Windows 上请用 scripts/install-git-hooks.ps1，或在 Git Bash 里运行本脚本
# （PowerShell 里直接调 bash 可能命中未安装的 WSL）。
set -euo pipefail

repo=$(git rev-parse --show-toplevel)
cd "$repo"

if [[ ! -d scripts/git-hooks ]]; then
  printf "找不到 scripts/git-hooks，请在仓库根目录运行。\n" >&2
  exit 1
fi

for h in pre-commit commit-msg pre-push; do
  chmod +x "scripts/git-hooks/$h"
done

git config core.hooksPath scripts/git-hooks
printf "已启用：core.hooksPath = %s\n" "$(git config --get core.hooksPath)"
printf "护栏：pre-commit、commit-msg、pre-push\n"
printf "绕过：git commit --no-verify / git push --no-verify\n"
