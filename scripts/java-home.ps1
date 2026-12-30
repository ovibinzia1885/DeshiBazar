# Sets JAVA_HOME for this window only, when it does not already point to a JDK 25 or newer.
function Test-Jdk($path) {
    if (-not $path -or -not (Test-Path "$path\bin\javac.exe")) { return $false }
    $text = (& "$path\bin\javac.exe" -version) -join ' '
    return ($text -match 'javac (\d+)') -and ([int]$Matches[1] -ge 25)
}
$candidates = @($env:JAVA_HOME) +
    @(Get-ChildItem 'C:\Program Files\Eclipse Adoptium', 'C:\Program Files\Java', 'C:\Program Files\Microsoft' -Directory -Filter 'jdk*' -ErrorAction SilentlyContinue | ForEach-Object FullName) +
    @('C:\Program Files\Android\Android Studio\jbr')
$jdk = $candidates | Where-Object { Test-Jdk $_ } | Select-Object -First 1
if (-not $jdk) { Write-Host 'No JDK 25 or newer was found. Install one and set JAVA_HOME.'; exit 1 }
$env:JAVA_HOME = $jdk
Write-Host "Using JDK: $jdk"
