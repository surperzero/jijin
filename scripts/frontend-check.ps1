$ErrorActionPreference = 'Stop'

$workspace = Join-Path $PSScriptRoot '..\xianmu-web-enterprise'
$workspace = [System.IO.Path]::GetFullPath($workspace)

Write-Host "Running enterprise frontend checks in $workspace"
Set-Location $workspace
cmd /c npm.cmd run check
