Set-StrictMode -Version Latest

function Get-SelectedResearchApplications {
    param(
        [Parameter(Mandatory)]
        [string]$MasterConfigPath
    )

    if (-not (Test-Path -LiteralPath $MasterConfigPath -PathType Leaf)) {
        throw "Master framework configuration was not found: $MasterConfigPath"
    }

    $rawSelection = $env:RESEARCH_APPLICATIONS
    if ([string]::IsNullOrWhiteSpace($rawSelection)) {
        $selectionLine = Get-Content -LiteralPath $MasterConfigPath |
            Where-Object { $_ -match '^\s*execution\.applications\s*=' } |
            Select-Object -First 1
        if ($null -eq $selectionLine) {
            throw "execution.applications is required in $MasterConfigPath"
        }
        $rawSelection = ($selectionLine -split '=', 2)[1].Trim()
    }
    if ([string]::IsNullOrWhiteSpace($rawSelection)) {
        throw 'execution.applications must select at least one application.'
    }

    $validApplications = @('ORANGE_HRM', 'JUICE_SHOP', 'SPRING_PET_CLINIC')
    $selectedApplications = @(
        $rawSelection.Split(',') |
            ForEach-Object {
                $candidate = $_.Trim().ToUpperInvariant()
                if ([string]::IsNullOrWhiteSpace($candidate)) {
                    throw 'execution.applications must not contain an empty application value.'
                }
                $candidate
            } |
            Select-Object -Unique
    )

    if ($selectedApplications.Count -eq 0) {
        throw 'execution.applications must select at least one application.'
    }

    $unsupported = $selectedApplications | Where-Object { $_ -notin $validApplications }
    if ($unsupported) {
        throw "execution.applications contains unsupported value(s): $($unsupported -join ', ')"
    }

    return $selectedApplications
}
