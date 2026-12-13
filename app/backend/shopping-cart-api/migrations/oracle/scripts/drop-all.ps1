$ErrorActionPreference = 'Stop'

$confirmation = Read-Host 'This deletes all objects in the five Oracle service schemas. Type DROP ALL to continue'
if ($confirmation -cne 'DROP ALL') {
    Write-Host 'Cancelled.'
    return
}

$profiles = @(
    'auth-service',
    'product-service',
    'inventory-service',
    'order-service',
    'payment-service'
)

$migrationRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$previousLocation = Get-Location
$previousPassword = $env:DB_PASSWORD
$passwords = @{}
$localPasswords = @{}
$localPasswordFile = Join-Path $PSScriptRoot 'dev-db-passwords.local.ps1'

if (Test-Path $localPasswordFile) {
    . $localPasswordFile
    foreach ($entry in $OracleServicePasswords.GetEnumerator()) {
        $localPasswords[$entry.Key] = $entry.Value
    }
    Remove-Variable OracleServicePasswords -ErrorAction SilentlyContinue
}

try {
    Set-Location $migrationRoot

    foreach ($profile in $profiles) {
        if ($localPasswords.ContainsKey($profile)) {
            $passwords[$profile] = ConvertTo-SecureString $localPasswords[$profile] -AsPlainText -Force
        }
        else {
            $passwords[$profile] = Read-Host "Oracle password for $profile" -AsSecureString
        }

        if ($passwords[$profile].Length -eq 0) {
            throw "An Oracle password is required for $profile."
        }
    }
    $localPasswords.Clear()

    foreach ($profile in $profiles) {
        $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $passwords[$profile]).Password
        Write-Host "Dropping Oracle objects for $profile..."
        & mvn "-P$profile" liquibase:dropAll
        if ($LASTEXITCODE -ne 0) {
            throw "Liquibase dropAll failed for $profile (exit code $LASTEXITCODE)."
        }

        Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    }
}
finally {
    foreach ($securePassword in $passwords.Values) {
        $securePassword.Dispose()
    }
    $localPasswords.Clear()
    if ($null -eq $previousPassword) {
        Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    }
    else {
        $env:DB_PASSWORD = $previousPassword
    }
    Set-Location $previousLocation
}
