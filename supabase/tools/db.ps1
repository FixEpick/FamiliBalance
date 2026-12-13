# ============================================================================
# db.ps1 - direct Supabase access through the Management API (no CLI, no psql).
#
# Credentials come from local.properties (gitignored), so nothing secret
# ends up in the repository.
#
# NOTE: keep this file ASCII-only. Windows PowerShell 5.1 reads .ps1 as ANSI
# and mangles non-ASCII characters, which breaks the parser.
#
# Usage:
#   ./supabase/tools/db.ps1 -Action dump
#   ./supabase/tools/db.ps1 -Action users
#   ./supabase/tools/db.ps1 -Action tables
#   ./supabase/tools/db.ps1 -Action profiles
#   ./supabase/tools/db.ps1 -Action rpc
#   ./supabase/tools/db.ps1 -Action keys
#   ./supabase/tools/db.ps1 -Action sql -Sql "select count(*) from public.family_profiles"
# ============================================================================
param(
    [Parameter(Mandatory = $true)]
    [ValidateSet('sql', 'users', 'tables', 'profiles', 'dump', 'keys', 'rpc',
                 'wipe', 'create-admin', 'test-login', 'admin-users', 'delete-user', 'migrate')]
    [string]$Action,

    [string]$Sql = '',

    [string]$Path = '',

    [string]$Out = '',

    [string]$Email = '',

    [string]$Password = '',

    [string]$Id = ''
)

$ErrorActionPreference = 'Stop'

# --- Read local.properties ---------------------------------------------------
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$localPropsPath = Join-Path $root 'local.properties'

if (-not (Test-Path $localPropsPath)) {
    throw "local.properties not found: $localPropsPath"
}

$props = @{}
foreach ($line in Get-Content $localPropsPath -Encoding UTF8) {
    $trimmed = $line.Trim()
    if ($trimmed -eq '' -or $trimmed.StartsWith('#')) { continue }
    $idx = $trimmed.IndexOf('=')
    if ($idx -lt 1) { continue }
    $props[$trimmed.Substring(0, $idx).Trim()] = $trimmed.Substring($idx + 1).Trim()
}

$token = $props['SUPABASE_ACCESS_TOKEN']
$supabaseUrl = $props['SUPABASE_URL']

if ([string]::IsNullOrWhiteSpace($token)) {
    throw 'SUPABASE_ACCESS_TOKEN is missing in local.properties (Dashboard -> Account -> Access Tokens).'
}
if ([string]::IsNullOrWhiteSpace($supabaseUrl)) {
    throw 'SUPABASE_URL is missing in local.properties.'
}

# https://<ref>.supabase.co -> <ref>
$projectRef = ([Uri]$supabaseUrl).Host.Split('.')[0]

$apiBase = 'https://api.supabase.com/v1'
$headers = @{ Authorization = "Bearer $token" }

# --- Helpers -----------------------------------------------------------------
# --- Helpers -----------------------------------------------------------------
# Friendly diagnostics for an invalid / revoked Management API token: without
# this the script dies with a raw PowerShell stack trace.
function Get-HttpStatus($errorRecord) {
    $resp = $errorRecord.Exception.Response
    if ($null -eq $resp) { return 0 }
    return [int]$resp.StatusCode
}

function Assert-TokenValid([int]$status) {
    if ($status -eq 401 -or $status -eq 403) {
        throw ('SUPABASE_ACCESS_TOKEN is invalid or was revoked. ' +
            'Create a new token in Dashboard -> Account -> Access Tokens, ' +
            'then put it into local.properties as SUPABASE_ACCESS_TOKEN.')
    }
}

function Invoke-Query {
    param([Parameter(Mandatory = $true)][string]$Query)
    $body = @{ query = $Query } | ConvertTo-Json -Depth 5 -Compress
    try {
        return Invoke-RestMethod -Method Post `
            -Uri "$apiBase/projects/$projectRef/database/query" `
            -Headers $headers `
            -ContentType 'application/json; charset=utf-8' `
            -Body ([System.Text.Encoding]::UTF8.GetBytes($body)) `
            -TimeoutSec 60
    }
    catch {
        Assert-TokenValid (Get-HttpStatus $_)
        throw
    }
}

# Returns the service_role (legacy JWT) or secret (sb_secret_...) key.
# The value is never printed - it is only used inside this process.
function Get-AdminKey {
    try {
        $keys = Invoke-RestMethod -Method Get -Uri "$apiBase/projects/$projectRef/api-keys" -Headers $headers -TimeoutSec 30
    }
    catch {
        Assert-TokenValid (Get-HttpStatus $_)
        throw
    }
    $sr = $keys | Where-Object { $_.name -eq 'service_role' } | Select-Object -First 1
    if ($null -eq $sr) {
        $sr = $keys | Where-Object { $_.type -eq 'secret' } | Select-Object -First 1
    }
    if ($null -eq $sr) { throw 'service_role / secret key not found for this project.' }
    return $sr.api_key
}

# Calls the Auth (GoTrue) admin API with the service key.
function Invoke-AuthAdmin {
    param(
        [ValidateSet('GET', 'POST', 'PUT', 'DELETE')][string]$Method,
        [Parameter(Mandatory = $true)][string]$Path,
        $Body = $null
    )
    $adminKey = Get-AdminKey
    $h = @{ apikey = $adminKey; Authorization = "Bearer $adminKey" }
    $params = @{
        Method      = $Method
        Uri         = "$supabaseUrl/auth/v1$Path"
        Headers     = $h
        TimeoutSec  = 60
        ErrorAction = 'Stop'
    }
    if ($null -ne $Body) {
        $json = $Body | ConvertTo-Json -Depth 10 -Compress
        $params.ContentType = 'application/json; charset=utf-8'
        $params.Body = [System.Text.Encoding]::UTF8.GetBytes($json)
    }
    return Invoke-RestMethod @params
}

function Write-Table {
    param($Rows, [string]$Title)
    if ($null -eq $Rows) {
        Write-Host "[$Title] (empty)"
        return
    }
    $list = @($Rows)
    if ($list.Count -eq 0) {
        Write-Host "[$Title] (empty)"
        return
    }
    Write-Host "[$Title] rows: $($list.Count)"
    $list | Format-Table -AutoSize | Out-String -Width 240 | Write-Host
}

# --- Actions -----------------------------------------------------------------
switch ($Action) {

    'sql' {
        if ([string]::IsNullOrWhiteSpace($Sql)) { throw 'For -Action sql pass -Sql "<query>".' }
        Write-Table -Rows (Invoke-Query -Query $Sql) -Title 'SQL'
    }

    'users' {
        $q = @'
select id,
       email,
       (email_confirmed_at is not null) as confirmed,
       (encrypted_password is not null and encrypted_password <> '') as has_password,
       banned_until,
       last_sign_in_at,
       created_at,
       raw_app_meta_data ->> 'provider' as provider,
       (select count(*) from auth.identities i where i.user_id = u.id) as identities
from auth.users u
order by created_at
'@
        Write-Table -Rows (Invoke-Query -Query $q) -Title 'auth.users'
    }

    'tables' {
        $q = @'
select t.table_schema, t.table_name,
       (select count(*) from information_schema.columns c
         where c.table_schema = t.table_schema and c.table_name = t.table_name) as columns
from information_schema.tables t
where t.table_schema in ('public', 'auth', 'storage')
  and t.table_type = 'BASE TABLE'
order by t.table_schema, t.table_name
'@
        Write-Table -Rows (Invoke-Query -Query $q) -Title 'Tables'
    }

    'profiles' {
        $q = @'
select user_id, status, parent_user_id, parent_email, auth_user_id,
       length(state_json) as state_len, state_version, updated_at
from public.family_profiles
order by updated_at desc
'@
        Write-Table -Rows (Invoke-Query -Query $q) -Title 'family_profiles'
    }

    'rpc' {
        $q = @'
select n.nspname as schema, p.proname as name,
       pg_get_function_identity_arguments(p.oid) as args,
       pg_get_function_result(p.oid) as returns
from pg_proc p
join pg_namespace n on n.oid = p.pronamespace
where n.nspname = 'public'
order by p.proname
'@
        Write-Table -Rows (Invoke-Query -Query $q) -Title 'RPC in public'
    }

    'keys' {
        $keys = Invoke-RestMethod -Method Get -Uri "$apiBase/projects/$projectRef/api-keys" -Headers $headers -TimeoutSec 30
        $keys | ForEach-Object {
            $val = $_.api_key
            $masked = '(none)'
            if ($val -and $val.Length -gt 14) { $masked = $val.Substring(0, 14) + '...' }
            Write-Host ("{0,-12} {1,-24} {2,-20} {3}" -f $_.type, $_.name, $masked, $_.id)
        }
    }

    'wipe' {
        # Deleting auth.users cascades to auth.identities / sessions / refresh_tokens.
        $r1 = Invoke-Query -Query 'delete from auth.users'
        $r2 = Invoke-Query -Query 'truncate table public.family_profiles, public.device_tokens'
        Write-Host 'wipe: auth.users deleted, family_profiles + device_tokens truncated'
    }

    'create-admin' {
        if ([string]::IsNullOrWhiteSpace($Email) -or [string]::IsNullOrWhiteSpace($Password)) {
            throw 'create-admin requires -Email and -Password.'
        }
        $body = @{
            email         = $Email.Trim().ToLower()
            password      = $Password
            email_confirm = $true
            user_metadata = @{ role = 'parent' }
        }
        $created = Invoke-AuthAdmin -Method POST -Path '/admin/users' -Body $body
        Write-Host ("created user: id={0} email={1} confirmed={2}" -f $created.id, $created.email, $created.email_confirmed_at)
    }

    'delete-user' {
        if ([string]::IsNullOrWhiteSpace($Id)) { throw 'delete-user requires -Id <uuid>.' }
        Invoke-AuthAdmin -Method DELETE -Path "/admin/users/$Id" | Out-Null
        Write-Host "deleted user $Id"
    }

    'admin-users' {
        $res = Invoke-AuthAdmin -Method GET -Path '/admin/users?per_page=200'
        $list = @($res.users)
        Write-Host "[auth admin] users: $($list.Count)"
        $list | Select-Object id, email, created_at, last_sign_in_at,
            @{ n = 'confirmed'; e = { $null -ne $_.email_confirmed_at } } |
            Format-Table -AutoSize | Out-String -Width 240 | Write-Host
    }

    'test-login' {
        if ([string]::IsNullOrWhiteSpace($Email) -or [string]::IsNullOrWhiteSpace($Password)) {
            throw 'test-login requires -Email and -Password.'
        }
        $anonKey = $props['SUPABASE_ANON_KEY']
        if ([string]::IsNullOrWhiteSpace($anonKey)) { throw 'SUPABASE_ANON_KEY is missing in local.properties.' }
        $body = @{ email = $Email.Trim().ToLower(); password = $Password } | ConvertTo-Json -Compress
        try {
            $r = Invoke-RestMethod -Method Post -Uri "$supabaseUrl/auth/v1/token?grant_type=password" `
                -Headers @{ apikey = $anonKey } -ContentType 'application/json' `
                -Body ([System.Text.Encoding]::UTF8.GetBytes($body)) -TimeoutSec 30
            Write-Host 'LOGIN OK'
            Write-Host ("  user_id      = {0}" -f $r.user.id)
            Write-Host ("  email        = {0}" -f $r.user.email)
            Write-Host ("  role         = {0}" -f $r.user.role)
            Write-Host ("  expires_in   = {0}" -f $r.expires_in)
        }
        catch {
            $resp = $_.Exception.Response
            if ($resp) {
                $sr = New-Object System.IO.StreamReader($resp.GetResponseStream())
                Write-Host "LOGIN FAILED: HTTP $([int]$resp.StatusCode) $($sr.ReadToEnd())"
            }
            else {
                Write-Host "LOGIN FAILED: $($_.Exception.Message)"
            }
        }
    }

    'migrate' {
        if ([string]::IsNullOrWhiteSpace($Path)) { throw 'migrate requires -Path <file.sql>.' }
        $full = if ([System.IO.Path]::IsPathRooted($Path)) { $Path } else { Join-Path $root $Path }
        if (-not (Test-Path $full)) { throw "SQL file not found: $full" }
        $script = Get-Content $full -Raw -Encoding UTF8
        $script = $script -replace "`r`n", "`n"
        Invoke-Query -Query $script | Out-Null
        Write-Host "migrate: applied $full"
    }

    'dump' {
        $stamp = Get-Date -Format 'yyyyMMdd_HHmmss'
        $dir = $Out
        if ([string]::IsNullOrWhiteSpace($dir)) {
            $dir = Join-Path $root "supabase/backups/$stamp"
        }
        New-Item -ItemType Directory -Force -Path $dir | Out-Null

        $sections = [ordered]@{
            'auth_users'      = "select id, email, encrypted_password, email_confirmed_at, created_at, last_sign_in_at, raw_app_meta_data, raw_user_meta_data, aud, role from auth.users"
            'auth_identities' = "select provider_id, user_id, provider, identity_data, created_at from auth.identities"
            'family_profiles' = "select * from public.family_profiles"
            'device_tokens'   = "select * from public.device_tokens"
        }

        foreach ($name in $sections.Keys) {
            try {
                $rows = Invoke-Query -Query $sections[$name]
                $path = Join-Path $dir "$name.json"
                if ($null -eq $rows) {
                    '[]' | Set-Content -Path $path -Encoding UTF8
                    $count = 0
                }
                else {
                    $json = ConvertTo-Json -InputObject @($rows) -Depth 10
                    Set-Content -Path $path -Value $json -Encoding UTF8
                    $count = @($rows).Count
                }
                Write-Host ("  {0,-16} {1,5} rows -> {2}" -f $name, $count, $path)
            }
            catch {
                Write-Host ("  {0,-16} ERROR: {1}" -f $name, $_.Exception.Message)
            }
        }
        Write-Host "Backup written to: $dir"
    }
}
