# ============================================================================
# sync-smoke.ps1 - end-to-end regression test for Supabase sync.
#
# Creates its own throwaway parent + child, runs the full cycle and cleans up.
# Never touches real users or profiles.
#
# Covered:
#   1. parent sign-up (service role) + sign-in
#   2. child registration from an anonymous session (register_child_profile)
#   3. parent approval (approve_child_profile)
#   4. child push to cloud (save_profile_state)  -> must succeed
#   5. CHILD RE-LOGIN from a NEW anonymous session (claim_child_profile)
#      then push again -> must succeed
#      (regression: auth_user_id used to stay bound to the old session, so
#       every write after re-login was rejected as a "version conflict")
#   6. parent reads the child row and sees the pushed balance
#   7. cleanup: child/profile/parent removed
#
# Exit code 0 = all checks passed, 1 = regression.
#
# NOTE: keep this file ASCII-only (PowerShell 5.1 reads .ps1 as ANSI).
# ============================================================================
param(
    [string]$KeepData = 'no'
)

$ErrorActionPreference = 'Stop'

# --- Credentials from local.properties --------------------------------------
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$localPropsPath = Join-Path $root 'local.properties'
if (-not (Test-Path $localPropsPath)) { throw "local.properties not found: $localPropsPath" }

$props = @{}
foreach ($line in Get-Content $localPropsPath -Encoding UTF8) {
    $t = $line.Trim()
    if ($t -eq '' -or $t.StartsWith('#')) { continue }
    $i = $t.IndexOf('=')
    if ($i -lt 1) { continue }
    $props[$t.Substring(0, $i).Trim()] = $t.Substring($i + 1).Trim()
}

$url = $props['SUPABASE_URL']
$anon = $props['SUPABASE_ANON_KEY']
$accessToken = $props['SUPABASE_ACCESS_TOKEN']
if (-not $url) { throw 'SUPABASE_URL is missing in local.properties' }
if (-not $anon) { throw 'SUPABASE_ANON_KEY is missing in local.properties' }
if (-not $accessToken) { throw 'SUPABASE_ACCESS_TOKEN is missing in local.properties' }

$projectRef = ([Uri]$url).Host.Split('.')[0]

function Get-ServiceKey {
    try {
        $keys = Invoke-RestMethod -Method Get `
            -Uri "https://api.supabase.com/v1/projects/$projectRef/api-keys" `
            -Headers @{ Authorization = "Bearer $accessToken" } -TimeoutSec 30
    }
    catch {
        $status = 0
        if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
        if ($status -eq 401 -or $status -eq 403) {
            throw ('SUPABASE_ACCESS_TOKEN is invalid or was revoked. ' +
                'Create a new token in Dashboard -> Account -> Access Tokens, ' +
                'then put it into local.properties as SUPABASE_ACCESS_TOKEN.')
        }
        throw
    }
    $sr = $keys | Where-Object { $_.name -eq 'service_role' } | Select-Object -First 1
    if (-not $sr) { $sr = $keys | Where-Object { $_.type -eq 'secret' } | Select-Object -First 1 }
    if (-not $sr) { throw 'service_role / secret key not found' }
    return $sr.api_key
}

$service = Get-ServiceKey

function Post-Json($uri, $headers, $obj) {
    $json = $obj | ConvertTo-Json -Depth 10 -Compress
    try {
        return Invoke-RestMethod -Method Post -Uri $uri -Headers $headers `
            -ContentType 'application/json; charset=utf-8' `
            -Body ([System.Text.Encoding]::UTF8.GetBytes($json)) -TimeoutSec 60
    }
    catch {
        throw "POST $uri -> $($_.ErrorDetails.Message)"
    }
}

function Sha256Hex([string]$value) {
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        $bytes = $sha.ComputeHash([System.Text.Encoding]::UTF8.GetBytes($value))
        return ($bytes | ForEach-Object { $_.ToString('x2') }) -join ''
    }
    finally { $sha.Dispose() }
}

function AnonSignIn {
    $s = Post-Json "$url/auth/v1/signup" @{ apikey = $anon } @{ data = @{} }
    return @{ token = $s.access_token; uid = $s.user.id }
}

function Rest-Hdr([string]$token) {
    return @{ apikey = $anon; Authorization = "Bearer $token" }
}

# --- Test data ---------------------------------------------------------------
$stamp = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
$parentEmail = "smoke-parent-$stamp@example.com"
$parentPass = "Smoke-" + [Guid]::NewGuid().ToString('N').Substring(0, 12)
$childId = "smoke-child-$stamp"
$pinSalt = 'smoke-salt'
$pin = '5555'
$pinStored = "$pinSalt" + ':' + (Sha256Hex "$pinSalt`:$pin")

$failures = New-Object System.Collections.Generic.List[string]
function Check([string]$name, [bool]$ok, [string]$detail = '') {
    if ($ok) { Write-Host "  PASS  $name" -ForegroundColor Green }
    else {
        Write-Host "  FAIL  $name $detail" -ForegroundColor Red
        $failures.Add($name)
    }
}

$parentUid = $null
$childAuthUid = $null

try {
    Write-Host "Sync smoke test: $url"

    # 1. Parent --------------------------------------------------------------
    $adminHdr = @{ apikey = $service; Authorization = "Bearer $service" }
    $created = Post-Json "$url/auth/v1/admin/users" $adminHdr @{
        email         = $parentEmail
        password      = $parentPass
        email_confirm = $true
    }
    $parentUid = $created.id
    Check 'parent created' ([bool]$parentUid)

    $signIn = Post-Json "$url/auth/v1/token?grant_type=password" @{ apikey = $anon } @{
        email = $parentEmail; password = $parentPass
    }
    $parentToken = $signIn.access_token
    Check 'parent sign-in' ([bool]$parentToken)

    # 2. Child registers from an anonymous session ---------------------------
    $child1 = AnonSignIn
    $childAuthUid = $child1.uid
    $state0 = '{"name":"smoke","pinCode":"' + $pinStored + '","parentEmail":"' + $parentEmail + '","stateVersion":0,"balance":0}'

    Post-Json "$url/rest/v1/rpc/register_child_profile" (Rest-Hdr $child1.token) @{
        p_user_id = $childId; p_name = 'smoke'; p_parent_email = $parentEmail; p_state_json = $state0
    } | Out-Null
    Check 'register_child_profile' $true

    # 3. Parent approves ----------------------------------------------------
    $approved = Post-Json "$url/rest/v1/rpc/approve_child_profile" (Rest-Hdr $parentToken) @{
        p_target_user_id = $childId
    }
    Check 'approve_child_profile' ([bool]$approved)

    # 4. Child pushes state -------------------------------------------------
    $state1 = '{"name":"smoke","pinCode":"' + $pinStored + '","parentEmail":"' + $parentEmail + '","stateVersion":1,"balance":10}'
    $push1 = Post-Json "$url/rest/v1/rpc/save_profile_state" (Rest-Hdr $child1.token) @{
        p_user_id = $childId; p_new_state = $state1; p_expected_version = 0
    }
    Check 'child push (first session)' ($push1.success -eq $true) "(success=$($push1.success))"

    # 5. REGRESSION: child re-login from a NEW anonymous session ------------
    $child2 = AnonSignIn
    Check 're-login creates a new session' ($child2.uid -ne $child1.uid)

    $claimed = Post-Json "$url/rest/v1/rpc/claim_child_profile" (Rest-Hdr $child2.token) @{
        p_child_id = $childId; p_parent_email = $parentEmail; p_pin = $pin
    }
    Check 'claim_child_profile rebinds session' ([bool]$claimed)

    $state2 = '{"name":"smoke","pinCode":"' + $pinStored + '","parentEmail":"' + $parentEmail + '","stateVersion":2,"balance":20}'
    $push2 = Post-Json "$url/rest/v1/rpc/save_profile_state" (Rest-Hdr $child2.token) @{
        p_user_id = $childId; p_new_state = $state2; p_expected_version = 1
    }
    Check 'child push after re-login' ($push2.success -eq $true) "(success=$($push2.success))"
    Check 'state_version advanced' ([int]$push2.current_version -eq 2) "(version=$($push2.current_version))"

    # 6. Parent sees the fresh state ----------------------------------------
    $rows = Invoke-RestMethod -Method Get -Headers (Rest-Hdr $parentToken) `
        -Uri "$url/rest/v1/family_profiles?select=state_json,state_version&user_id=eq.$childId" -TimeoutSec 30
    $row = @($rows)[0]
    Check 'parent reads child row' ($null -ne $row)
    if ($row) {
        Check 'parent sees pushed balance' ($row.state_json -match '"balance":20') ''
        Check 'parent sees version 2' ([int]$row.state_version -eq 2) "(version=$($row.state_version))"
    }

    # 7. Account deletion must remove the child's OWN row ----------------------
    # Раньше delete_my_account удалял только строки, где пользователь родитель,
    # а профиль ребёнка оставался в облаке «сиротой».
    Post-Json "$url/rest/v1/rpc/delete_my_account" (Rest-Hdr $child2.token) @{} | Out-Null
    Start-Sleep -Seconds 1
    $left = Invoke-RestMethod -Method Get -Headers $adminHdr `
        -Uri "$url/rest/v1/family_profiles?select=user_id&user_id=eq.$childId" -TimeoutSec 30
    Check 'delete_my_account removes child profile' (@($left).Count -eq 0) "(left=$(@($left).Count))"
}
catch {
    Write-Host "  ERROR $($_.Exception.Message)" -ForegroundColor Red
    $failures.Add('exception')
}
finally {
    # 7. Cleanup ------------------------------------------------------------
    if ($KeepData -ne 'yes') {
        try {
            $adminHdr = @{ apikey = $service; Authorization = "Bearer $service" }
            Invoke-RestMethod -Method Delete -Headers $adminHdr `
                -Uri "$url/rest/v1/family_profiles?user_id=eq.$childId" -TimeoutSec 30 | Out-Null
            if ($parentUid) {
                Invoke-RestMethod -Method Delete -Headers $adminHdr `
                    -Uri "$url/auth/v1/admin/users/$parentUid" -TimeoutSec 30 | Out-Null
            }
            Write-Host '  clean up done'
        }
        catch {
            Write-Host "  cleanup warning: $($_.Exception.Message)" -ForegroundColor Yellow
        }
    }
}

if ($failures.Count -gt 0) {
    Write-Host "SYNC SMOKE FAILED: $($failures.Count) check(s)" -ForegroundColor Red
    exit 1
}
Write-Host 'SYNC SMOKE PASSED' -ForegroundColor Green
exit 0
