$ErrorActionPreference = 'Stop'

$workspace = Join-Path $PSScriptRoot '..\xianmu-web-enterprise'
$workspace = [System.IO.Path]::GetFullPath($workspace)

Write-Host "Building enterprise frontend in $workspace"
Set-Location $workspace
cmd /c npm.cmd run build
