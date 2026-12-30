# Starts or stops the project's PostgreSQL database on port 5434.
# Uses Docker when it is available. Otherwise it runs a private database from an installed
# PostgreSQL, with its data in .localdb. An existing PostgreSQL service is never touched.
param([ValidateSet('start', 'stop', 'status')][string]$Action = 'start')

$root = Split-Path $PSScriptRoot -Parent
if (Get-Command docker -ErrorAction SilentlyContinue) {
    Push-Location $root
    switch ($Action) {
        'start' { docker compose up -d --wait }
        'stop' { docker compose stop }
        'status' { docker compose ps }
    }
    $code = $LASTEXITCODE
    Pop-Location
    exit $code
}

$bin = Get-ChildItem 'C:\Program Files\PostgreSQL\*\bin\initdb.exe' -ErrorAction SilentlyContinue |
    Where-Object { [int]($_.Directory.Parent.Name -replace '\D') -ge 16 } |
    Sort-Object { [int]($_.Directory.Parent.Name -replace '\D') } | Select-Object -First 1 -ExpandProperty DirectoryName
if (-not $bin) { Write-Host 'Neither Docker nor PostgreSQL was found. See README.md.'; exit 1 }
$data = Join-Path $root '.localdb'
# Outside the data folder: an open log file in there delays recovery after a crash by 30 seconds.
$log = Join-Path $root 'localdb.log'

if (Test-Path "$data\PG_VERSION") {
    $version = (Get-Content "$data\PG_VERSION").Trim()
    $match = "C:\Program Files\PostgreSQL\$version\bin"
    if (Test-Path "$match\pg_ctl.exe") { $bin = $match }
}
if ($Action -eq 'status') { & "$bin\pg_ctl.exe" status -D $data; exit $LASTEXITCODE }
if ($Action -eq 'stop') { & "$bin\pg_ctl.exe" stop -D $data -m fast; exit $LASTEXITCODE }

$env:PGPASSWORD = 'shop123'
if (-not (Test-Path "$data\PG_VERSION")) {
    $pw = New-TemporaryFile
    [IO.File]::WriteAllText($pw, 'shop123')
    & "$bin\initdb.exe" -D $data -U shop -A scram-sha-256 -E UTF8 --locale=C "--pwfile=$pw"
    $code = $LASTEXITCODE
    Remove-Item $pw
    if ($code -ne 0) { exit $code }
    Add-Content "$data\postgresql.conf" "`nport = 5434`nlisten_addresses = 'localhost'" -Encoding ascii
}
& "$bin\pg_ctl.exe" status -D $data | Out-Null
if ($LASTEXITCODE -ne 0) {
    # A hidden process of its own, so the database keeps running after this window closes.
    Start-Process "$bin\pg_ctl.exe" -ArgumentList 'start', '-D', "`"$data`"", '-l', "`"$log`"" -WindowStyle Hidden
}
# After the PC was switched off, the database first repairs itself, which can take a while.
for ($i = 0; $i -lt 180; $i++) {
    if ($i -eq 10) { Write-Host 'Waiting for the database...' }
    # Both checks are needed: another server could be answering on this port.
    & "$bin\pg_ctl.exe" status -D $data | Out-Null
    $ours = $LASTEXITCODE -eq 0
    & "$bin\pg_isready.exe" -q -h localhost -p 5434
    $ready = $ours -and $LASTEXITCODE -eq 0
    if ($ready) { break }
    Start-Sleep -Milliseconds 500
}
if (-not $ready) { Write-Host "The database did not start. See $log"; exit 1 }
$found = & "$bin\psql.exe" -h localhost -p 5434 -U shop -d postgres -tAc "select 1 from pg_database where datname='shopdb'"
if ($found -ne '1') { & "$bin\createdb.exe" -h localhost -p 5434 -U shop shopdb; if ($LASTEXITCODE -ne 0) { exit 1 } }
Write-Host 'Database ready: localhost:5434/shopdb'
