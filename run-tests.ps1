$env:JAVA_HOME = "C:\Users\bjb-24040210\.auto-coder\jdk-11"
$env:MAVEN_OPTS = "-Xmx512m"

Write-Host "Running tests..." -ForegroundColor Green

.\mvnw.cmd clean test -Dtest="*ServiceTest" 2>&1 | Tee-Object -FilePath "test-output.txt"

Write-Host "Test execution completed. Checking results..." -ForegroundColor Green

$reports = Get-ChildItem -Path ".\target\surefire-reports" -Filter "*.txt" -ErrorAction SilentlyContinue
if ($reports) {
    foreach ($report in $reports) {
        Write-Host "`n=== $($report.Name) ===" -ForegroundColor Yellow
        Get-Content $report.FullName
    }
} else {
    Write-Host "No test reports found in surefire-reports." -ForegroundColor Red
}
