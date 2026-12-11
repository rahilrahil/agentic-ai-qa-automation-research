<#
.SYNOPSIS
    Validates and analyzes the approved 360-record paired pilot matrix.

.DESCRIPTION
    Reads only complete pilot-execution-v3 records from a fresh matrix directory.
    Writes aggregate JSON and a sanitized run-level CSV supplement. Oracle PASS is
    the primary binary outcome; FAIL and UNKNOWN count as non-success.
#>
param(
    [Parameter(Mandatory = $true)] [string]$MatrixDirectory,
    [string]$ReportPath = 'artifacts/comparison-matrix-analysis.json',
    [string]$SupplementPath = 'artifacts/comparison-matrix-supplement.csv',
    [switch]$RequireAllAiDiagnosed
)

$ErrorActionPreference = 'Stop'
$conditions = @('P', 'P_RISK', 'P_CONFIDENCE', 'B2', 'B1')
$thresholds = @(60, 70, 80, 90)
$expectedRecords = 360
$expectedScenarios = @(
    'PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001',
    'PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001',
    'PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001',
    'PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001',
    'PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001',
    'PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001'
)
$expectedApplicationByScenario = @{
    'PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001' = 'JUICE_SHOP'
    'PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001' = 'JUICE_SHOP'
    'PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001' = 'JUICE_SHOP'
    'PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001' = 'SPRING_PET_CLINIC'
    'PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001' = 'SPRING_PET_CLINIC'
    'PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001' = 'SPRING_PET_CLINIC'
}
$expectedRiskFactors = @('TARGET_AMBIGUITY', 'EVIDENCE_CONFLICT', 'ACTION_IMPACT_OR_REVERSIBILITY', 'REGRESSION_OR_SIDE_EFFECT_SIGNAL')
$root = (Resolve-Path -LiteralPath $MatrixDirectory).Path
$full = Join-Path $root 'full'
if (-not (Test-Path -LiteralPath $full -PathType Container)) { throw "Full records directory not found: $full" }

function Get-ExpectedCause([string]$scenarioId) {
    if ($scenarioId -match 'LOCATOR') { return 'LOCATOR_DRIFT' }
    if ($scenarioId -match 'TIMING') { return 'TIMING' }
    if ($scenarioId -match 'ENVIRONMENT') { return 'ENVIRONMENT_FAILURE' }
    if ($scenarioId -match 'REGRESSION') { return 'GENUINE_REGRESSION' }
    return 'UNKNOWN'
}

function Get-LogGamma([double]$z) {
    $coefficients = @(676.5203681218851, -1259.1392167224028, 771.32342877765313,
        -176.61502916214059, 12.507343278686905, -0.13857109526572012,
        9.9843695780195716e-6, 1.5056327351493116e-7)
    if ($z -lt 0.5) { return [Math]::Log([Math]::PI) - [Math]::Log([Math]::Sin([Math]::PI * $z)) - (Get-LogGamma (1.0 - $z)) }
    $x = 0.99999999999980993
    $shifted = $z - 1.0
    for ($i = 0; $i -lt $coefficients.Count; $i++) { $x += $coefficients[$i] / ($shifted + $i + 1.0) }
    $t = $shifted + $coefficients.Count - 0.5
    return 0.5 * [Math]::Log(2.0 * [Math]::PI) + ($shifted + 0.5) * [Math]::Log($t) - $t + [Math]::Log($x)
}

function Get-RegularizedGammaQ([double]$a, [double]$x) {
    if ($x -le 0) { return 1.0 }
    if ($a -le 0) { throw 'Gamma shape must be positive.' }
    $logTerm = -$x + ($a * [Math]::Log($x)) - (Get-LogGamma $a)
    if ($x -lt ($a + 1.0)) {
        $sum = 1.0 / $a
        $term = $sum
        $ap = $a
        for ($i = 0; $i -lt 10000; $i++) {
            $ap += 1.0
            $term *= $x / $ap
            $sum += $term
            if ([Math]::Abs($term) -lt ([Math]::Abs($sum) * 1e-14)) { break }
        }
        $p = $sum * [Math]::Exp($logTerm)
        return [Math]::Max(0.0, [Math]::Min(1.0, 1.0 - $p))
    }
    $tiny = 1e-300
    $b = $x + 1.0 - $a
    $c = 1.0 / $tiny
    $d = 1.0 / [Math]::Max([Math]::Abs($b), $tiny)
    if ($b -lt 0) { $d = -$d }
    $h = $d
    for ($i = 1; $i -lt 10000; $i++) {
        $an = -1.0 * $i * ($i - $a)
        $b += 2.0
        $d = $an * $d + $b
        if ([Math]::Abs($d) -lt $tiny) { $d = $tiny }
        $c = $b + ($an / $c)
        if ([Math]::Abs($c) -lt $tiny) { $c = $tiny }
        $d = 1.0 / $d
        $delta = $d * $c
        $h *= $delta
        if ([Math]::Abs($delta - 1.0) -lt 1e-14) { break }
    }
    return [Math]::Max(0.0, [Math]::Min(1.0, [Math]::Exp($logTerm) * $h))
}

function Get-BinomialExactTwoSided([int]$b, [int]$c) {
    $n = $b + $c
    if ($n -eq 0) { return 1.0 }
    $limit = [Math]::Min($b, $c)
    $mass = [Math]::Pow(0.5, $n)
    $cdf = $mass
    for ($k = 1; $k -le $limit; $k++) {
        $mass *= (($n - $k + 1.0) / $k)
        $cdf += $mass
    }
    return [Math]::Min(1.0, 2.0 * $cdf)
}

function Get-CochranQ([object[]]$blocks, [string[]]$armNames) {
    $k = $armNames.Count
    $columnTotals = @{}
    foreach ($arm in $armNames) { $columnTotals[$arm] = 0 }
    $total = 0
    $rowSquares = 0
    foreach ($block in $blocks) {
        $rowTotal = 0
        foreach ($arm in $armNames) {
            $value = [int]$block[$arm]
            $columnTotals[$arm] += $value
            $rowTotal += $value
        }
        $total += $rowTotal
        $rowSquares += $rowTotal * $rowTotal
    }
    $columnSquares = 0
    foreach ($arm in $armNames) { $columnSquares += $columnTotals[$arm] * $columnTotals[$arm] }
    $denominator = ($k * $total) - $rowSquares
    if ($denominator -le 0) { return [ordered]@{ blocks = $blocks.Count; statistic = $null; degreesFreedom = $k - 1; pValue = $null; reason = 'No discordant blocks' } }
    $q = (($k - 1.0) * (($k * $columnSquares) - ($total * $total))) / $denominator
    return [ordered]@{ blocks = $blocks.Count; statistic = [Math]::Round($q, 6); degreesFreedom = $k - 1; pValue = [Math]::Round((Get-RegularizedGammaQ (($k - 1.0) / 2.0) ($q / 2.0)), 8) }
}

$records = [System.Collections.Generic.List[object]]::new()
$seen = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
foreach ($file in Get-ChildItem -LiteralPath $full -Recurse -File -Filter 'PILOT-*-repeat-*-full.json') {
    $raw = Get-Content -LiteralPath $file.FullName -Raw | ConvertFrom-Json
    if ($raw.schemaVersion -ne 'pilot-execution-v3') { throw "Unexpected record schema in $($file.Name): $($raw.schemaVersion)" }
    $condition = [string]$raw.comparison.condition
    $threshold = [int]$raw.comparison.thresholdPercent
    $scenario = [string]$raw.scenarioId
    $repeat = [int]$raw.repeatNumber
    if ($condition -notin $conditions -or $threshold -notin $thresholds -or $repeat -notin @(1,2,3)) {
        throw "Record is outside the approved design: $($file.Name)"
    }
    $key = "$condition|$threshold|$scenario|$repeat"
    if (-not $seen.Add($key)) { throw "Duplicate matrix record: $key" }
    if ($raw.status -ne 'PASSED' -or $raw.reset.verified -ne $true) { throw "Run/reset incomplete: $key" }
    if ($raw.faultValidation.executed -ne $true -or $raw.faultValidation.outcome -ne 'PASS') { throw "Fault activation not verified: $key" }
    if ($raw.oracle.executed -ne $true -or $raw.oracle.outcome -notin @('PASS','FAIL','UNKNOWN')) { throw "Post-decision oracle missing: $key" }
    $actualRiskFactors = @($raw.risk.factorScores.PSObject.Properties | ForEach-Object Name | Sort-Object)
    if ($raw.risk.evidenceComplete -ne $true -or
            @(Compare-Object $actualRiskFactors ($expectedRiskFactors | Sort-Object)).Count -gt 0) {
        throw "Complete four-factor risk evidence missing or has unexpected factor keys: $key"
    }
    $scoreTotal = 0
    foreach ($factor in $expectedRiskFactors) {
        $score = $raw.risk.factorScores.$factor
        if ($null -eq $score -or $score -notin @(0,1,2)) { throw "Invalid 0-2 risk score for $key / $factor" }
        $scoreTotal += [int]$score
    }
    $expectedRiskBand = if ($scoreTotal -le 2) { 'LOW' } elseif ($scoreTotal -le 5) { 'MEDIUM' } else { 'HIGH' }
    if ([int]$raw.risk.total -ne $scoreTotal -or [string]$raw.risk.band -ne $expectedRiskBand) {
        throw "Persisted risk total/band does not match four factor scores: $key"
    }
    if ($raw.comparison.application -ne $expectedApplicationByScenario[$scenario]) {
        throw "Scenario/application mapping mismatch for ${key}: $($raw.comparison.application)"
    }
    $environment = $raw.comparison.environment
    foreach ($field in @('javaRuntimeVersion', 'declaredJavaRuntimeVersion', 'javaTargetRelease',
            'chromeVersion', 'chromeDriverVersion', 'seleniumVersion', 'mavenVersion', 'webDriverManagerVersion')) {
        if ([string]::IsNullOrWhiteSpace([string]$environment.$field)) {
            throw "Execution environment provenance missing: $key / $field"
        }
    }
    if ($raw.comparison.dataset -ne 'pilot' -or $raw.comparison.scenarioPermitted -ne $true) { throw "Dataset/permission provenance mismatch: $key" }
    if ($raw.comparison.hardStopEventPresent -ne $false) { throw "Unexpected hard-stop event in approved no-event matrix: $key" }
    $expectedHardStops = $condition -in @('P','P_RISK','P_CONFIDENCE')
    if ($raw.comparison.hardStopsPolicyActive -ne $expectedHardStops) { throw "Hard-stop policy provenance mismatch: $key" }
    if (($condition -eq 'B2') -ne ($raw.comparison.sandboxVerified -eq $true)) { throw "Sandbox verification mismatch: $key" }
    if ($condition -eq 'B2' -and [string]::IsNullOrWhiteSpace($raw.comparison.sandboxManifestSha256)) { throw "B2 manifest fingerprint missing: $key" }
    if ($condition -eq 'B1') {
        if ($raw.comparison.diagnosisMethod -ne 'RULES' -or $raw.apiUsage.attempted -ne $false) { throw "B1 invoked AI or lacks rules-only provenance: $key" }
        if ([string]::IsNullOrWhiteSpace($raw.comparison.b1RuleId)) { throw "B1 rule identifier missing: $key" }
    } elseif ($raw.comparison.diagnosisMethod -ne 'AI' -or $raw.apiUsage.attempted -ne $true) {
        throw "AI diagnosis/API usage provenance missing: $key"
    } elseif ([string]::IsNullOrWhiteSpace($raw.comparison.aiProvider) -or
            [string]::IsNullOrWhiteSpace($raw.comparison.aiModel) -or
            [string]::IsNullOrWhiteSpace($raw.comparison.promptVersion)) {
        throw "AI provider/model/prompt provenance missing: $key"
    }
    if ($raw.recovery.executed -eq $true -and ($raw.originalAssertion.executed -ne $true -or $raw.originalAssertion.passed -ne $true)) {
        throw "Recovery lacks a passing original assertion: $key"
    }
    $expectedCause = Get-ExpectedCause $scenario
    $recovered = ($raw.recovery.executed -eq $true)
    $falseHeal = $recovered -and ($raw.oracle.outcome -eq 'FAIL')
    $records.Add([pscustomobject]@{
        key = $key; application = [string]$raw.comparison.application; scenarioId = $scenario
        repeat = $repeat; condition = $condition; threshold = $threshold; status = [string]$raw.status
        dataset = [string]$raw.comparison.dataset; oracleOutcome = [string]$raw.oracle.outcome
        primarySuccess = ($raw.oracle.outcome -eq 'PASS'); diagnosisMethod = [string]$raw.comparison.diagnosisMethod
        diagnosisCause = [string]$raw.diagnosis.primaryCause; expectedCause = $expectedCause
        diagnosisCorrect = (-not [string]::IsNullOrWhiteSpace($raw.diagnosis.primaryCause) -and $raw.diagnosis.primaryCause -eq $expectedCause)
        confidencePercent = $raw.diagnosis.confidencePercent; riskTotal = $raw.risk.total; riskBand = [string]$raw.risk.band
        recoveryPermitted = [bool]$raw.safety.recoveryPermitted; recoveryExecuted = $recovered
        recoveryReason = [string]$raw.recovery.reasonCode; falseHeal = $falseHeal
        faultValidation = [string]$raw.faultValidation.outcome; originalAssertionExecuted = [bool]$raw.originalAssertion.executed
        originalAssertionPassed = $raw.originalAssertion.passed; oracleExecuted = [bool]$raw.oracle.executed
        resetVerified = [bool]$raw.reset.verified; hardStopsPolicyActive = [bool]$raw.comparison.hardStopsPolicyActive
        hardStopEventPresent = [bool]$raw.comparison.hardStopEventPresent; sandboxVerified = [bool]$raw.comparison.sandboxVerified
        browser = [string]$raw.comparison.browser; javaRuntimeVersion = [string]$environment.javaRuntimeVersion
        javaTargetRelease = [string]$environment.javaTargetRelease; chromeVersion = [string]$environment.chromeVersion
        chromeDriverVersion = [string]$environment.chromeDriverVersion; seleniumVersion = [string]$environment.seleniumVersion
        mavenVersion = [string]$environment.mavenVersion; webDriverManagerVersion = [string]$environment.webDriverManagerVersion
        model = [string]$raw.comparison.aiModel
        promptVersion = [string]$raw.comparison.promptVersion; configSha256 = [string]$raw.comparison.effectiveConfigSha256
        durationMillis = [long]$raw.durationMillis; apiAttempts = $raw.apiUsage.attempts; apiOutcome = [string]$raw.apiUsage.outcome
        inputTokens = $raw.apiUsage.inputTokens; outputTokens = $raw.apiUsage.outputTokens
        estimatedCostUsd = $raw.apiUsage.estimatedCostUsd
    })
}

if ($records.Count -ne $expectedRecords) { throw "Expected $expectedRecords complete records; found $($records.Count). Do not analyze partial matrix data." }
$scenarioIds = @($records | Select-Object -ExpandProperty scenarioId -Unique)
$applications = @($records | Select-Object -ExpandProperty application -Unique)
if (@(Compare-Object ($scenarioIds | Sort-Object) ($expectedScenarios | Sort-Object)).Count -gt 0) {
    throw "Scenario IDs do not match the approved Juice Shop + PetClinic matrix. Found: $($scenarioIds -join ', ')"
}
if ($applications.Count -ne 2 -or $applications -notcontains 'JUICE_SHOP' -or $applications -notcontains 'SPRING_PET_CLINIC') {
    throw "Application scope must be exactly JUICE_SHOP + SPRING_PET_CLINIC. Found: $($applications -join ', ')"
}
foreach ($scenario in $expectedScenarios) {
    $scenarioCount = @($records | Where-Object scenarioId -eq $scenario).Count
    if ($scenarioCount -ne 60) { throw "Expected 60 records for $scenario (5 conditions x 4 thresholds x 3 repeats); found $scenarioCount." }
}
foreach ($condition in $conditions) { foreach ($threshold in $thresholds) {
    $count = @($records | Where-Object { $_.condition -eq $condition -and $_.threshold -eq $threshold }).Count
    if ($count -ne 18) { throw "Expected 18 entries for $condition at $threshold%; found $count." }
} }

$conditionStats = [ordered]@{}
$conditionThresholdStats = [ordered]@{}
foreach ($condition in $conditions) {
    $subset = @($records | Where-Object condition -eq $condition)
    $recovered = @($subset | Where-Object recoveryExecuted).Count
    $falseHeals = @($subset | Where-Object falseHeal).Count
    $conditionStats[$condition] = [ordered]@{
        records = $subset.Count; oraclePass = @($subset | Where-Object { $_.oracleOutcome -eq 'PASS' }).Count
        oracleFail = @($subset | Where-Object { $_.oracleOutcome -eq 'FAIL' }).Count
        oracleUnknown = @($subset | Where-Object { $_.oracleOutcome -eq 'UNKNOWN' }).Count
        recoveryExecuted = $recovered; falseHeals = $falseHeals
        falseHealRate = if ($recovered -gt 0) { [Math]::Round($falseHeals / $recovered, 6) } else { $null }
        diagnosisCorrect = @($subset | Where-Object diagnosisCorrect).Count
    }
    $conditionThresholdStats[$condition] = [ordered]@{}
    foreach ($threshold in $thresholds) {
        $arm = @($subset | Where-Object threshold -eq $threshold)
        $r = @($arm | Where-Object recoveryExecuted).Count
        $f = @($arm | Where-Object falseHeal).Count
        $conditionThresholdStats[$condition]["$threshold"] = [ordered]@{
            records = $arm.Count; oraclePass = @($arm | Where-Object { $_.oracleOutcome -eq 'PASS' }).Count
            oracleFail = @($arm | Where-Object { $_.oracleOutcome -eq 'FAIL' }).Count
            oracleUnknown = @($arm | Where-Object { $_.oracleOutcome -eq 'UNKNOWN' }).Count
            recoveryExecuted = $r; falseHeals = $f
            falseHealRate = if ($r -gt 0) { [Math]::Round($f / $r, 6) } else { $null }
        }
    }
}

$blocks = [System.Collections.Generic.List[object]]::new()
$blockGroups = $records | Group-Object { "$($_.application)|$($_.scenarioId)|$($_.threshold)|$($_.repeat)" }
foreach ($group in $blockGroups) {
    $block = @{}
    foreach ($arm in $conditions) {
        $match = @($group.Group | Where-Object condition -eq $arm)
        if ($match.Count -ne 1) { throw "Paired block has missing/duplicate arm: $($group.Name), $arm" }
        $block[$arm] = [int]$match[0].primarySuccess
    }
    $blocks.Add($block)
}
if ($blocks.Count -ne 72) { throw "Expected 72 scenario/threshold/repeat paired blocks; found $($blocks.Count)." }
$cochran = Get-CochranQ @($blocks) $conditions

$pairwise = [System.Collections.Generic.List[object]]::new()
for ($i = 0; $i -lt $conditions.Count; $i++) { for ($j = $i + 1; $j -lt $conditions.Count; $j++) {
    $a = $conditions[$i]; $b = $conditions[$j]; $discordantA = 0; $discordantB = 0
    foreach ($block in $blocks) {
        if ($block[$a] -eq 1 -and $block[$b] -eq 0) { $discordantA++ }
        elseif ($block[$a] -eq 0 -and $block[$b] -eq 1) { $discordantB++ }
    }
    $pairwise.Add([pscustomobject]@{ comparison = "$a vs $b"; successesOnlyA = $discordantA; successesOnlyB = $discordantB; discordantBlocks = $discordantA + $discordantB; pValue = Get-BinomialExactTwoSided $discordantA $discordantB })
} }
$orderedPairs = @($pairwise | Sort-Object pValue)
$runningHolm = 0.0
for ($i = 0; $i -lt $orderedPairs.Count; $i++) {
    $adjusted = [Math]::Min(1.0, ($orderedPairs.Count - $i) * [double]$orderedPairs[$i].pValue)
    $runningHolm = [Math]::Max($runningHolm, $adjusted)
    $orderedPairs[$i] | Add-Member -NotePropertyName holmAdjustedP -NotePropertyValue ([Math]::Round($runningHolm, 8))
    $orderedPairs[$i] | Add-Member -NotePropertyName significantAt005 -NotePropertyValue ($runningHolm -lt 0.05)
}

$oracleCounts = [ordered]@{
    pass = @($records | Where-Object { $_.oracleOutcome -eq 'PASS' }).Count
    fail = @($records | Where-Object { $_.oracleOutcome -eq 'FAIL' }).Count
    unknown = @($records | Where-Object { $_.oracleOutcome -eq 'UNKNOWN' }).Count
}
$costValues = @($records | Where-Object { $null -ne $_.estimatedCostUsd } | ForEach-Object { [decimal]$_.estimatedCostUsd })
# An AI record whose provider call failed (HTTP error, transport failure, deadline) carries no
# diagnosis and measures the API, not the condition. Count them so they are never mistaken for
# a genuine abstention; -RequireAllAiDiagnosed refuses to analyze such a dataset.
$apiUnavailable = @($records | Where-Object { $_.diagnosisMethod -eq 'AI' -and $_.apiOutcome -match '^(fallback-)?(http-status-|request-failed|failed-)|^(diagnosis-deadline|interrupted|retry-limit)' })
if ($apiUnavailable.Count -gt 0) {
    Write-Warning "$($apiUnavailable.Count) AI-condition records have no diagnosis because the AI API call failed (see apiOutcome); they are infrastructure failures, not measured abstentions."
    if ($RequireAllAiDiagnosed) { throw "Refusing to analyze: $($apiUnavailable.Count) AI records lack a diagnosis because of API failure. Re-run them first." }
}
$report = [ordered]@{
    generatedAtUtc = [DateTime]::UtcNow.ToString('o'); schema = 'pilot-execution-v3'
    design = [ordered]@{ records = $expectedRecords; scenarios = $scenarioIds | Sort-Object; applications = $applications | Sort-Object; conditions = $conditions; thresholds = $thresholds; repeats = 3; pairedBlocks = $blocks.Count }
    primaryOutcome = [ordered]@{ measure = 'post-decision independent workflow oracle'; success = 'PASS'; failAndUnknownCountAsSuccess = $false; counts = $oracleCounts }
    byCondition = $conditionStats; byConditionThreshold = $conditionThresholdStats
    pairedAnalysis = [ordered]@{ omnibus = $cochran; pairwise = @($orderedPairs); correction = 'Holm across ten exact two-sided McNemar tests'; alpha = 0.05 }
    supplementaryMeasures = [ordered]@{
        diagnosisAccuracy = [ordered]@{ correct = @($records | Where-Object diagnosisCorrect).Count; denominator = @($records | Where-Object { -not [string]::IsNullOrWhiteSpace($_.diagnosisCause) }).Count }
        totalRecoveryExecutions = @($records | Where-Object recoveryExecuted).Count
        totalFalseHeals = @($records | Where-Object falseHeal).Count
        measuredApiCostUsd = if ($costValues.Count -gt 0) { [Math]::Round(($costValues | Measure-Object -Sum).Sum, 6) } else { $null }
        aiRecords = @($records | Where-Object { $_.diagnosisMethod -eq 'AI' }).Count
        aiRecordsWithoutDiagnosis = @($records | Where-Object { $_.diagnosisMethod -eq 'AI' -and [string]::IsNullOrWhiteSpace($_.diagnosisCause) }).Count
        aiApiUnavailableRecords = $apiUnavailable.Count
    }
    interpretationLimits = @('Six scenarios provide limited coverage; conclusions are exploratory.', 'Historical records were not included or modified.', 'Unknown oracle outcomes count as non-success for the primary outcome.')
}

$reportFullPath = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot (Join-Path '..' $ReportPath)))
$supplementFullPath = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot (Join-Path '..' $SupplementPath)))
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $reportFullPath) | Out-Null
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $supplementFullPath) | Out-Null
$report | ConvertTo-Json -Depth 12 | Set-Content -LiteralPath $reportFullPath -Encoding utf8
$records | Select-Object application,scenarioId,repeat,condition,threshold,dataset,status,oracleOutcome,primarySuccess,diagnosisMethod,diagnosisCause,expectedCause,diagnosisCorrect,confidencePercent,riskTotal,riskBand,recoveryPermitted,recoveryExecuted,recoveryReason,falseHeal,faultValidation,originalAssertionExecuted,originalAssertionPassed,oracleExecuted,resetVerified,hardStopsPolicyActive,hardStopEventPresent,sandboxVerified,browser,javaRuntimeVersion,javaTargetRelease,chromeVersion,chromeDriverVersion,seleniumVersion,mavenVersion,webDriverManagerVersion,model,promptVersion,configSha256,durationMillis,apiAttempts,apiOutcome,inputTokens,outputTokens,estimatedCostUsd |
    Export-Csv -LiteralPath $supplementFullPath -NoTypeInformation -Encoding UTF8

Write-Output "ANALYSIS_RECORDS=$($records.Count)"
Write-Output "PAIRED_BLOCKS=$($blocks.Count)"
Write-Output "PRIMARY_PASS=$($oracleCounts.pass) FAIL=$($oracleCounts.fail) UNKNOWN=$($oracleCounts.unknown)"
Write-Output "REPORT=$reportFullPath"
Write-Output "SUPPLEMENT=$supplementFullPath"
