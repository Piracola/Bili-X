# 启用仓库内的提交护栏：把 core.hooksPath 指向 scripts/git-hooks。
$ErrorActionPreference = 'Stop'

$repo = git rev-parse --show-toplevel
if ($LASTEXITCODE -ne 0) { throw '当前目录不在 git 仓库里。' }

$hooks = Join-Path $repo 'scripts\git-hooks'
if (-not (Test-Path $hooks)) { throw "找不到 $hooks，请在仓库根目录运行。" }

git -C $repo config core.hooksPath 'scripts/git-hooks'
if ($LASTEXITCODE -ne 0) { throw '设置 core.hooksPath 失败。' }

Write-Host "已启用：core.hooksPath = $(git -C $repo config --get core.hooksPath)"
Write-Host '护栏：pre-commit、commit-msg、pre-push'
Write-Host '绕过：git commit --no-verify / git push --no-verify'
