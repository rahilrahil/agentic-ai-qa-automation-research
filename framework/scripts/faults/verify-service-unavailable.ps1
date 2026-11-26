param(
    [Parameter(Mandatory)] [ValidateSet('ORANGE_HRM', 'JUICE_SHOP')] [string]$Application
)
$ErrorActionPreference = 'Stop'
$Url = if ($Application -eq 'ORANGE_HRM') {
    'http://localhost:8080/orangehrm/web/index.php/auth/login'
} else {
    'http://localhost:3000/'
}
try {
    $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 2
    throw "$Application remained reachable with HTTP $($response.StatusCode)"
} catch [System.Net.WebException] {
    Write-Output "$Application service unavailable as expected: $Url"
}
