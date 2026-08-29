# Auto-reload script for Maktabi Android app
$env:ANDROID_HOME = "C:\Users\tomy-\AppData\Local\Android\Sdk"
$projectPath = "C:\Users\tomy-\Maktabi"

Write-Host "Starting auto-reload for Maktabi app..." -ForegroundColor Green
Write-Host "Watching for changes in: $projectPath\app\src" -ForegroundColor Cyan
Write-Host "Press Ctrl+C to stop" -ForegroundColor Yellow
Write-Host ""

# Initial build and install
Write-Host "Building and installing initial version..." -ForegroundColor Magenta
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager" --licenses 2>&1 | Out-Null
cd $projectPath

# Create Gradle wrapper if it doesn't exist
if (-not (Test-Path "gradlew.bat")) {
    Write-Host "Setting up Gradle wrapper..." -ForegroundColor Yellow
    & gradle wrapper --gradle-version 8.7 2>&1
}

# Build and install
& ".\gradlew.bat" installDebug

# Watch for file changes
$watcher = New-Object System.IO.FileSystemWatcher
$watcher.Path = "$projectPath\app\src"
$watcher.IncludeSubdirectories = $true
$watcher.EnableRaisingEvents = $true
$watcher.NotifyFilter = [System.IO.NotifyFilters]::LastWrite -bor [System.IO.NotifyFilters]::FileName

$lastBuild = Get-Date

$action = {
    $global:lastBuild
    $now = Get-Date
    
    # Debounce: only rebuild if 2 seconds have passed since last build
    if (($now - $global:lastBuild).TotalSeconds -gt 2) {
        $path = $Event.SourceEventArgs.FullPath
        $changeType = $Event.SourceEventArgs.ChangeType
        
        Write-Host ""
        Write-Host "Change detected: $changeType - $path" -ForegroundColor Cyan
        Write-Host "Rebuilding and installing..." -ForegroundColor Magenta
        
        & ".\gradlew.bat" installDebug
        
        Write-Host "App reloaded on device!" -ForegroundColor Green
        Write-Host "Waiting for changes..." -ForegroundColor Yellow
        
        $global:lastBuild = Get-Date
    }
}

Register-ObjectEvent $watcher "Changed" -Action $action | Out-Null
Register-ObjectEvent $watcher "Created" -Action $action | Out-Null
Register-ObjectEvent $watcher "Renamed" -Action $action | Out-Null

Write-Host "Watching for changes... Make edits to see them on your phone!" -ForegroundColor Green

# Keep script running
try {
    while ($true) {
        Start-Sleep -Seconds 1
    }
} finally {
    $watcher.Dispose()
}
