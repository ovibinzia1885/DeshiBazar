# Builds the project and runs all tests. No PostgreSQL is needed.
. "$PSScriptRoot\java-home.ps1"
Set-Location (Split-Path $PSScriptRoot -Parent)
& .\mvnw.cmd clean verify
exit $LASTEXITCODE
