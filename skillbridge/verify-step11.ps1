# Vérification rapide de l'étape 11 (sans Postman) : 25 contrôles, PASS / FAIL pour chacun.
#
# Usage (PowerShell, application démarrée) :
#   .\verify-step11.ps1 -AdminEmail "admin@..." -AdminPassword "..."
#
# Les accents sont construits avec [char] pour éviter tout problème d'encodage du fichier.

param(
    [string]$Base = "http://localhost:8080/api/v1",
    [string]$AdminEmail = "",
    [string]$AdminPassword = "",
    [string]$UserPassword = "Passw0rd!2026",
    [string]$MentorRole = "MENTOR",
    [string]$StudentRole = "STUDENT"
)

if (-not $AdminEmail)    { $AdminEmail    = Read-Host "Email de l'admin" }
if (-not $AdminPassword) { $AdminPassword = Read-Host "Mot de passe de l'admin" }

$e = [string][char]0xE9                      # é
$Securite      = "S${e}curit${e}"            # Sécurité
$securiteLower = "s${e}curit${e}"            # sécurité
$Cyber         = "Cybers${e}curit${e}"       # Cybersécurité

$script:pass = 0
$script:fail = 0

function Call {
    param([string]$Method, [string]$Path, [string]$Token = "", $Body = $null)
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $p = @{ Uri = "$Base$Path"; Method = $Method; Headers = $headers; UseBasicParsing = $true }
    if ($null -ne $Body) {
        $p["Body"] = [Text.Encoding]::UTF8.GetBytes([string]$Body)
        $p["ContentType"] = "application/json; charset=utf-8"
    }
    $code = 0; $text = ""
    try {
        $r = Invoke-WebRequest @p
        $code = [int]$r.StatusCode
        $text = [string]$r.Content
    } catch {
        $resp = $_.Exception.Response
        if ($null -eq $resp) {
            return @{ Code = 0; Json = $null; Text = $_.Exception.Message }
        }
        $code = [int]$resp.StatusCode
        try {
            $sr = New-Object IO.StreamReader($resp.GetResponseStream(), [Text.Encoding]::UTF8)
            $text = $sr.ReadToEnd()
        } catch { $text = "" }
    }
    $json = $null
    if ($text) { try { $json = $text | ConvertFrom-Json } catch { $json = $null } }
    return @{ Code = $code; Json = $json; Text = $text }
}

function Json($obj) { return ($obj | ConvertTo-Json -Compress) }

function Check {
    param([int]$N, [string]$Desc, $Res, [int]$Expected, [string]$Rule = "")
    if ($Res.Code -eq $Expected) {
        $script:pass++
        Write-Host ("PASS {0,2}  {1}  -> {2}   {3}" -f $N, $Desc, $Res.Code, $Rule) -ForegroundColor Green
    } else {
        $script:fail++
        $snippet = $Res.Text
        if ($snippet -and $snippet.Length -gt 160) { $snippet = $snippet.Substring(0, 160) }
        Write-Host ("FAIL {0,2}  {1}  -> {2} (attendu {3})  {4}" -f $N, $Desc, $Res.Code, $Expected, $Rule) -ForegroundColor Red
        if ($snippet) { Write-Host "         réponse : $snippet" -ForegroundColor DarkGray }
    }
}

function Condition {
    param([int]$N, [string]$Desc, [bool]$Ok, [string]$Rule = "")
    if ($Ok) {
        $script:pass++
        Write-Host ("PASS {0,2}  {1}   {2}" -f $N, $Desc, $Rule) -ForegroundColor Green
    } else {
        $script:fail++
        Write-Host ("FAIL {0,2}  {1}   {2}" -f $N, $Desc, $Rule) -ForegroundColor Red
    }
}

function Get-Token($Res) {
    if ($null -eq $Res.Json) { return "" }
    foreach ($k in @("token", "accessToken", "jwt", "access_token")) {
        $v = $Res.Json.$k
        if ($v) { return [string]$v }
    }
    return ""
}

function Login($Email, $Password) {
    return Call "POST" "/auth/login" "" (Json @{ email = $Email; password = $Password })
}

function Register($Email, $Role) {
    return Call "POST" "/auth/register" "" (Json @{
        firstName = "Test"; lastName = $Role; email = $Email; password = $UserPassword; role = $Role })
}

function AsList($j) { if ($null -eq $j) { return @() } else { return @($j) } }

# ---------- Connexions ----------
Write-Host "== Connexions ==" -ForegroundColor Cyan
$admin = Login $AdminEmail $AdminPassword
$adminTok = Get-Token $admin
if (-not $adminTok) { Write-Host "Connexion admin impossible ($($admin.Code)) : $($admin.Text)" -ForegroundColor Red; exit 1 }

$suffix = [guid]::NewGuid().ToString("N").Substring(0, 8)
$mentorEmail  = "mentor-$suffix@test.local"
$studentEmail = "student-$suffix@test.local"
$r1 = Register $mentorEmail $MentorRole
$r2 = Register $studentEmail $StudentRole
if ($r1.Code -ge 400 -or $r2.Code -ge 400) {
    Write-Host "Inscription : mentor $($r1.Code), student $($r2.Code). Corps : $($r1.Text) $($r2.Text)" -ForegroundColor Yellow
    Write-Host "(Adaptez Register : champs ou valeurs de rôle différents ?)" -ForegroundColor Yellow
}
$mentorTok  = Get-Token (Login $mentorEmail  $UserPassword)
$studentTok = Get-Token (Login $studentEmail $UserPassword)
if (-not $mentorTok -or -not $studentTok) { Write-Host "Connexion mentor/student impossible." -ForegroundColor Red; exit 1 }

# ---------- Nettoyage pour pouvoir relancer le script ----------
foreach ($c in (AsList (Call "GET" "/categories").Json)) {
    if ($c.name -in @($Securite, $Cyber)) { [void](Call "DELETE" "/admin/categories/$($c.id)" $adminTok) }
}
foreach ($s in (AsList (Call "GET" "/skills").Json)) {
    if ($s.name -in @("Kotlin", "Rust")) { [void](Call "DELETE" "/admin/skills/$($s.id)" $adminTok) }
}

# ---------- Lecture publique ----------
Write-Host "== Lecture publique ==" -ForegroundColor Cyan
$cats = Call "GET" "/categories"
Check 1 "GET /categories sans jeton" $cats 200 "R-CAT-05"
$names = @(AsList $cats.Json | ForEach-Object { $_.name })
$sorted = @($names | Sort-Object { $_.ToLower() })
Condition 1 "  liste non vide et triée par nom" (($names.Count -gt 0) -and (($names -join "|").ToLower() -eq ($sorted -join "|").ToLower())) "R-CAT-05"
$backend = AsList $cats.Json | Where-Object { $_.name -eq "Backend" } | Select-Object -First 1
$mobile  = AsList $cats.Json | Where-Object { $_.name -eq "Mobile" }  | Select-Object -First 1
if (-not $backend -or -not $mobile) { Write-Host "Catégories Backend/Mobile introuvables (migration V20 appliquée ?)" -ForegroundColor Red; exit 1 }

$skills = Call "GET" "/skills"
Check 2 "GET /skills sans jeton" $skills 200 "R-CAT-05"
$first = AsList $skills.Json | Select-Object -First 1
Condition 2 "  chaque compétence a categoryName" (($null -ne $first) -and ($null -ne $first.PSObject.Properties["categoryName"])) "R-CAT-05"

$byCat = Call "GET" "/skills?categoryId=$($backend.id)"
Check 3 "GET /skills?categoryId=<Backend>" $byCat 200
$onlyBackend = (AsList $byCat.Json | Where-Object { $_.categoryName -ne "Backend" }).Count -eq 0
Condition 3 "  seulement des compétences Backend" ($onlyBackend -and ((AsList $byCat.Json).Count -gt 0))

# ---------- Catégories (écriture) ----------
Write-Host "== Catégories : droits et règles ==" -ForegroundColor Cyan
$body = Json @{ name = $Securite }
Check 4 "POST /admin/categories sans jeton" (Call "POST" "/admin/categories" "" $body) 401 "R-CAT-05"
Check 5 "  avec jeton Student" (Call "POST" "/admin/categories" $studentTok $body) 403 "R-CAT-05"
Check 6 "  avec jeton Mentor"  (Call "POST" "/admin/categories" $mentorTok  $body) 403 "R-CAT-05"
$created = Call "POST" "/admin/categories" $adminTok $body
Check 7 "  avec jeton Admin" $created 201 "R-CAT-05"
$newId = $null
if ($created.Json) { $newId = $created.Json.id }
Condition 7 "  réponse avec id et name" (($null -ne $newId) -and ($created.Json.name -eq $Securite)) "R-CAT-05"

Check 8 "Admin : même nom, autre casse" (Call "POST" "/admin/categories" $adminTok (Json @{ name = $securiteLower })) 409 "R-CAT-01"
Check 9 "Admin : nom vide" (Call "POST" "/admin/categories" $adminTok (Json @{ name = "" })) 400
$upd = Call "PUT" "/admin/categories/$newId" $adminTok (Json @{ name = $Cyber })
Check 10 "Admin : PUT renomme en Cybersécurité" $upd 200
Condition 10 "  nom changé" (($upd.Json) -and ($upd.Json.name -eq $Cyber))
Check 11 "Admin : PUT avec le nom Backend" (Call "PUT" "/admin/categories/$newId" $adminTok (Json @{ name = "Backend" })) 409 "R-CAT-01"
Check 12 "Admin : DELETE Backend (non vide)" (Call "DELETE" "/admin/categories/$($backend.id)" $adminTok) 409 "R-CAT-04"
Check 13 "Admin : DELETE catégorie vide" (Call "DELETE" "/admin/categories/$newId" $adminTok) 204 "R-CAT-04"
Check 13 "  la redemander donne 404" (Call "GET" "/categories/$newId") 404 "R-CAT-04"

# ---------- Compétences (écriture) ----------
Write-Host "== Compétences : règles ==" -ForegroundColor Cyan
Check 14 "Admin : POST Kotlin (Mobile)" (Call "POST" "/admin/skills" $adminTok (Json @{ name = "Kotlin"; categoryId = $mobile.id })) 201
Check 15 "Admin : catégorie inconnue" (Call "POST" "/admin/skills" $adminTok (Json @{ name = "Rust"; categoryId = 999999 })) 404 "R-CAT-03"
Check 16 "Admin : sans catégorie" (Call "POST" "/admin/skills" $adminTok (Json @{ name = "Rust" })) 400 "R-CAT-03"
Check 17 "Admin : doublon java (casse)" (Call "POST" "/admin/skills" $adminTok (Json @{ name = "java"; categoryId = $backend.id })) 409 "R-CAT-02"

# ---------- Compétences d'un Mentor ----------
Write-Host "== Mentor ==" -ForegroundColor Cyan
$javaSkill = AsList (Call "GET" "/skills").Json | Where-Object { $_.name -eq "Java" } | Select-Object -First 1
if (-not $javaSkill) { Write-Host "Compétence Java introuvable." -ForegroundColor Red; exit 1 }
$jid = $javaSkill.id
Check 18 "Mentor : POST /mentor/skills/<Java>" (Call "POST" "/mentor/skills/$jid" $mentorTok) 201 "R-CAT-07"
Check 19 "Mentor : même requête une 2e fois" (Call "POST" "/mentor/skills/$jid" $mentorTok) 409 "R-CAT-07"
$mine = Call "GET" "/mentor/skills" $mentorTok
Check 20 "Mentor : GET /mentor/skills" $mine 200 "R-CAT-07"
Condition 20 "  contient Java" (@(AsList $mine.Json | Where-Object { $_.name -eq "Java" }).Count -eq 1) "R-CAT-07"
Check 21 "Student : POST /mentor/skills/<Java>" (Call "POST" "/mentor/skills/$jid" $studentTok) 403 "R-CAT-07"
Check 22 "Admin : DELETE Java (portée par le Mentor)" (Call "DELETE" "/admin/skills/$jid" $adminTok) 409 "R-CAT-06"
Check 23 "Mentor : DELETE /mentor/skills/<Java>" (Call "DELETE" "/mentor/skills/$jid" $mentorTok) 204 "R-CAT-07"
Check 24 "Mentor : même suppression une 2e fois" (Call "DELETE" "/mentor/skills/$jid" $mentorTok) 404 "R-CAT-07"

$me = Call "GET" "/me" $mentorTok
Check 25 "Mentor : GET /me" $me 200 "R-AUTH-03"
Condition 25 "  pas de champ password" (($me.Json) -and ($null -eq $me.Json.PSObject.Properties["password"])) "R-AUTH-03"

# ---------- Résumé ----------
Write-Host ""
$color = "Green"; if ($script:fail -gt 0) { $color = "Red" }
Write-Host ("Résultat : {0} PASS, {1} FAIL" -f $script:pass, $script:fail) -ForegroundColor $color
Write-Host "À vérifier à la main : dans les logs (show-sql), GET /skills doit produire UNE requête avec un join sur categories." -ForegroundColor Yellow
if ($script:fail -gt 0) { exit 1 }
