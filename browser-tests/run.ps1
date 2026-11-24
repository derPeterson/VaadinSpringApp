param(
    [switch]$Headed,
    [ValidateSet('all', 'fast', 'optimization-pilot', 'responsive-foundation', 'portal-view-layout', 'component-interaction', 'public-account-flows', 'verification-process', 'account-behavior', 'session-behavior', 'user-administration', 'notification-interaction', 'two-factor-and-tickets', 'mail-and-configuration', 'operations-and-maintenance', 'two-factor', 'two-factor-push', 'ticket-browser-details', 'two-factor-setup', 'two-factor-confirmation', 'two-factor-otp', 'two-factor-ticket-filters', 'two-factor-instructions', 'two-factor-ticket-layout', 'two-factor-ticket-panel', 'two-factor-configuration', 'two-factor-recovery-output', 'two-factor-lifecycle', 'external-login', 'external-login-flow', 'external-login-settings', 'follow-up-regressions', 'external-login-layout', 'notifications', 'editor-regression', 'inbox-pagination', 'account-settings', 'account-security', 'session-management', 'sign-in-session-layout', 'cosmos-design', 'cosmos-components', 'aura-fields', 'segmented-selection', 'metric-cards', 'confirmation-dialog', 'avatars', 'profile-form', 'account-forms', 'form-layouts', 'native-cards', 'native-confirmations', 'tab-overflow', 'identity-overflow', 'mobile-confirmation-footers', 'account-action-cards', 'configuration-footers', 'switch-style', 'profile-notification', 'notification-variants', 'duration-custom-field', 'avatar-group', 'component-follow-up', 'cosmos-scrollbars', 'duration-field', 'breadcrumbs', 'form-details', 'login-layout', 'login-checks', 'infrastructure', 'https-night', 'operations', 'mail-queue-resolution', 'queue-cleanup-appearance', 'queue-full-run', 'background-variants', 'authentication', 'login-attempts', 'session-limits', 'session-persistence', 'maintenance', 'registration', 'verification', 'email-verification', 'password-reset', 'public-panels', 'account-lifecycle', 'presentation', 'token-configuration', 'user-management', 'user-filters', 'user-access', 'session-security', 'blocked-links', 'security-journeys', 'remember-me', 'user-status', 'configuration', 'configuration-follow-up', 'configuration-field-help', 'admin-mail', 'token-expiry', 'remaining-coverage', 'remaining-configuration')]
    [string]$Suite = 'all',
    [ValidateSet('de', 'en')]
    [string]$Language = 'de',
    [ValidateRange(1, 4)]
    [int]$Workers = 1,
    [switch]$NoBuild,
    [switch]$Coverage,
    [switch]$FailureProbe,
    [switch]$ReportingTests,
    [switch]$SetupHttps,
    [switch]$RemoveHttps,
    [switch]$Report,
    [string]$ReportPath,
    [string]$RunsDirectory,
    [switch]$InstallBrowsers,
    [string]$Trace
)
$ErrorActionPreference = 'Stop'
if ($SetupHttps -and $RemoveHttps) { throw 'Choose SetupHttps or RemoveHttps, not both.' }
if ($ReportPath) { $Report = $true }
if ($PSBoundParameters.ContainsKey('RunsDirectory') -and [string]::IsNullOrWhiteSpace($RunsDirectory)) {
    throw 'RunsDirectory must not be empty.'
}
$modulePath = $PSScriptRoot
$repoPath = Split-Path $modulePath -Parent
$rootPomPath = Join-Path $repoPath 'pom.xml'
$wrapperPath = Join-Path $repoPath 'mvnw.cmd'
$targetPath = Join-Path $modulePath 'target'
# This file only bootstraps Java. Docker, test execution and reports are handled in Java.
$versionOutput = & $wrapperPath --version
$versionOutput | Write-Output
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
# Maven meldet die tatsächlich verwendete Java-Version am Zeilenanfang; nur Major 25 zulassen.
if (($versionOutput -join "`n") -notmatch '(?m)^Java version: 25(?:[.,\s]|$)') {
    throw 'The browser runner requires Maven with Java 25.'
}
# Der gemeinsame Reactor baut Shared vor dem Browsermodul; app wird nicht ausgewählt.
$reactorArguments = @('-f', $rootPomPath, '-pl', 'browser-tests', '-am')
if ($ReportingTests) {
    & $wrapperPath @reactorArguments test
    exit $LASTEXITCODE
}
& $wrapperPath @reactorArguments package dependency:build-classpath '-DskipTests' "-Dmdep.outputFile=$targetPath/classpath.txt"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$javaPath = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else { 'java' }
$classpath = (Join-Path $targetPath 'test-classes') + ';' + (Get-Content (Join-Path $targetPath 'classpath.txt') -Raw).Trim()
if ($InstallBrowsers) {
    & $javaPath '-cp' $classpath 'com.microsoft.playwright.CLI' 'install' 'chromium'
    exit $LASTEXITCODE
}
if ($Trace) {
    & $javaPath '-cp' $classpath 'com.microsoft.playwright.CLI' 'show-trace' $Trace
    exit $LASTEXITCODE
}
$javaArguments = @('-Dfile.encoding=UTF-8', '-cp', $classpath)
if ($PSBoundParameters.ContainsKey('RunsDirectory')) {
    $javaArguments = @("-Dbrowser.tests.runsDirectory=$RunsDirectory") + $javaArguments
}
if (-not $Report) { $javaArguments += "-javaagent:$targetPath/tools/aspectjweaver.jar" }
$javaArguments += @('de.derpeterson.browsertests.BrowserTestRunner', $modulePath)
if (-not $Report) { $javaArguments += @('--suite', $Suite, '--language', $Language, '--workers', [string]$Workers) }
if ($Headed) { $javaArguments += '--headed' }
if ($NoBuild) { $javaArguments += '--no-build' }
if ($Coverage) { $javaArguments += '--coverage' }
if ($FailureProbe) { $javaArguments += '--failure-probe' }
if ($SetupHttps) { $javaArguments += '--setup-https' }
if ($RemoveHttps) { $javaArguments += '--remove-https' }
if ($Report) { $javaArguments += '--report' }
if ($ReportPath) { $javaArguments += @('--report-path', $ReportPath) }
$previousDownloadSetting = $env:PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD
try {
    $env:PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD = '1'
    & $javaPath @javaArguments
    $runExit = $LASTEXITCODE
} finally {
    $env:PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD = $previousDownloadSetting
}
exit $runExit
