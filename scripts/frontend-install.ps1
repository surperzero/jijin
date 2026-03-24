$ErrorActionPreference = 'Stop'

$workspace = Join-Path $PSScriptRoot '..\xianmu-web-enterprise'
$workspace = [System.IO.Path]::GetFullPath($workspace)

Write-Host "Installing frontend dependencies in $workspace"
Set-Location $workspace
cmd /c npm.cmd ci
