# Starts the database and the shop: http://localhost:8080
. "$PSScriptRoot\java-home.ps1"
& "$PSScriptRoot\db.ps1" start
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Set-Location (Split-Path $PSScriptRoot -Parent)
& .\mvnw.cmd spring-boot:run
