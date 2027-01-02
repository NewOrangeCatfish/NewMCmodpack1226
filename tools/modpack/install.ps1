# Better Than Catfish playtest installer (Windows PowerShell 5.1 or PowerShell 7).
# Does: finds Java, installs Forge 1.20.1 into the official launcher folder, copies the btcf and OAT mod jars
# (and optionally JEI) into its OWN game folder, and adds a launcher profile "Better Than Catfish (playtest)".
# Never touches your other profiles, worlds or mods. Never accepts the Minecraft EULA: the launcher does that
# when you log in. Written for the btcf project; MIT.
param(
    [string]$McDir = "",          # official launcher data folder (default %APPDATA%\.minecraft)
    [string]$GameDir = "",        # playtest game folder (default %APPDATA%\btcf-playtest)
    [string]$JavaExe = "",        # force a java executable
    [switch]$NoJei,               # do not download JEI
    [switch]$NoJade,              # do not download Jade (the look-at box that names the needed pickaxe)
    [switch]$NoTechTree,          # do not download Tinkers' Construct, Mantle, Create and Mekanism (the tech tree mods, on by default)
    [switch]$NoIceAndFire,        # do not download Ice and Fire CE and its libraries (on by default, with the End fight trial for new worlds)
    [switch]$IceAndFire,          # kept so old instructions still work: Ice and Fire is part of every install now
    [int]$WindowWidth = 1600,     # game window size written into the launcher profile (vanilla default is a small 854x480)
    [int]$WindowHeight = 900,
    [switch]$NoPause,             # do not wait for Enter (tests)
    [string]$ForgeMavenBase = "https://maven.minecraftforge.net"
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
try { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12 } catch { }

$MC_VERSION    = '1.20.1'
$FORGE_VERSION = '47.4.29'
$FORGE_ID      = "$MC_VERSION-forge-$FORGE_VERSION"
$PROFILE_KEY   = 'btcf-playtest'
$PROFILE_NAME  = 'Better Than Catfish (playtest)'
$UA            = 'btcf-playtest-installer'

$here = Split-Path -Parent $MyInvocation.MyCommand.Path
if (-not $McDir)   { $McDir   = Join-Path $env:APPDATA '.minecraft' }
if (-not $GameDir) { $GameDir = Join-Path $env:APPDATA 'btcf-playtest' }
$work = Join-Path $here 'work'
New-Item -ItemType Directory -Force -Path $work | Out-Null
try { Start-Transcript -Path (Join-Path $here 'install-log.txt') -Force | Out-Null } catch { }

function Say($m)  { Write-Host "[btcf] $m" }
function Warn($m) { Write-Host "[btcf] WARNING: $m" -ForegroundColor Yellow }

function Download($url, $dest) {
    for ($i = 1; $i -le 3; $i++) {
        try {
            Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $dest -UserAgent $UA
            return
        } catch {
            if ($i -eq 3) { throw "Download failed: $url ($($_.Exception.Message))" }
            Start-Sleep -Seconds (2 * $i)
        }
    }
}

function Get-JavaMajor($exe) {
    # Runs "java -version" without PowerShell turning stderr into an error.
    try {
        $psi = New-Object System.Diagnostics.ProcessStartInfo
        $psi.FileName = $exe
        $psi.Arguments = '-version'
        $psi.RedirectStandardError = $true
        $psi.RedirectStandardOutput = $true
        $psi.UseShellExecute = $false
        $psi.CreateNoWindow = $true
        $p = [System.Diagnostics.Process]::Start($psi)
        $err = $p.StandardError.ReadToEnd()
        $p.WaitForExit()
        if ($err -match 'version "(\d+)(?:\.(\d+))?') {
            $major = [int]$Matches[1]
            if ($major -eq 1 -and $Matches[2]) { $major = [int]$Matches[2] }
            return $major
        }
    } catch { }
    return 0
}

function Find-Java {
    if ($JavaExe) { return $JavaExe }
    $cands = @()
    $roots = @()
    if ($McDir) { $roots += (Join-Path $McDir 'runtime') }
    if ($env:LOCALAPPDATA) { $roots += (Join-Path $env:LOCALAPPDATA 'Packages\Microsoft.4297127D64EC6_8wekyb3d8bbwe\LocalCache\Local\runtime') }
    if (${env:ProgramFiles(x86)}) { $roots += (Join-Path ${env:ProgramFiles(x86)} 'Minecraft Launcher\runtime') }
    foreach ($r in $roots) {
        if (Test-Path $r) {
            $cands += Get-ChildItem -Path $r -Recurse -Filter java.exe -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
        }
    }
    if ($env:JAVA_HOME) { $cands += (Join-Path $env:JAVA_HOME 'bin\java.exe') }
    $onPath = Get-Command java -ErrorAction SilentlyContinue
    if ($onPath) { $cands += $onPath.Source }
    foreach ($c in $cands) {
        if ((Test-Path $c) -and ((Get-JavaMajor $c) -ge 17)) { return $c }
    }
    return $null
}

function Install-PortableJava {
    # Azul Zulu, one pinned build, checked against Azul's published SHA-256 before anything in it is run.
    $javaUrl = 'https://cdn.azul.com/zulu/bin/zulu17.70.201-ca-jre17.0.21.1-win_x64.zip'
    $javaSha256 = '7ac4b62ed405c724dfd5731442f77a655d0bfc8dd3e92921702292280aa75f55'
    Say 'No Java 17 found. Downloading a portable Java 17 (Azul Zulu JRE 17.0.21.1, about 45 MB)...'
    $zip = Join-Path $work 'zulu17.zip'
    Download $javaUrl $zip
    $got = (Get-FileHash -Algorithm SHA256 -LiteralPath $zip).Hash
    if ($got -ne $javaSha256) {
        Remove-Item -Force -LiteralPath $zip
        throw "The Java download has the wrong SHA-256 (got $got, expected $javaSha256). Nothing was run. Install Java 17 yourself and start the installer again."
    }
    $dest = Join-Path $work 'java17'
    if (Test-Path $dest) { Remove-Item -Recurse -Force $dest }
    Expand-Archive -Path $zip -DestinationPath $dest -Force
    $j = Get-ChildItem -Path $dest -Recurse -Filter java.exe | Select-Object -First 1
    if (-not $j) { throw 'Portable Java download did not contain java.exe' }
    return $j.FullName
}

try {
    Say "Better Than Catfish playtest installer"
    Say "Launcher folder: $McDir"
    Say "Playtest game folder: $GameDir"

    # 0. The launcher must not be running: it rewrites launcher_profiles.json when it closes.
    if (Get-Process -Name 'MinecraftLauncher' -ErrorAction SilentlyContinue) {
        Warn 'The Minecraft Launcher is open. Close it (the installer edits its profile list).'
        if (-not $NoPause) { Read-Host 'Close the launcher, then press Enter' | Out-Null }
    }

    # 1. Launcher folder + profile file
    New-Item -ItemType Directory -Force -Path $McDir | Out-Null
    $profFile = Join-Path $McDir 'launcher_profiles.json'
    if (-not (Test-Path $profFile)) {
        Warn 'No launcher_profiles.json: the official Minecraft Launcher has never run here. Creating an empty one.'
        Warn 'Install the launcher from minecraft.net if you have not, then log in once after this script.'
        [System.IO.File]::WriteAllText($profFile, '{"profiles":{},"settings":{},"version":3}', (New-Object System.Text.UTF8Encoding($false)))
    }

    # 2. Java
    $java = Find-Java
    if (-not $java) { $java = Install-PortableJava }
    Say "Java: $java (Java $(Get-JavaMajor $java))"

    # 3. Forge
    $forgeVerJson = Join-Path $McDir "versions\$FORGE_ID\$FORGE_ID.json"
    if (Test-Path $forgeVerJson) {
        Say "Forge $FORGE_VERSION already installed. Skipping."
    } else {
        $name = "forge-$MC_VERSION-$FORGE_VERSION-installer.jar"
        $url  = "$ForgeMavenBase/net/minecraftforge/forge/$MC_VERSION-$FORGE_VERSION/$name"
        $inst = Join-Path $work $name
        Say "Downloading Forge installer ($url)"
        Download $url $inst
        try {
            $sha1File = Join-Path $work "$name.sha1"
            Download "$url.sha1" $sha1File
            $want = ((Get-Content $sha1File -Raw).Trim() -split '\s+')[0].ToLower()
            $got  = (Get-FileHash -Algorithm SHA1 $inst).Hash.ToLower()
            if ($want -ne $got) { throw "Forge installer checksum mismatch (want $want, got $got)" }
            Say 'Forge installer checksum OK.'
        } catch {
            if ($_.Exception.Message -like 'Forge installer checksum*') { throw }
            Warn "Could not check the Forge checksum: $($_.Exception.Message)"
        }
        Say 'Installing Forge into the launcher (downloads Minecraft 1.20.1 libraries, a few minutes)...'
        $log = Join-Path $work 'forge-installer-stdout.txt'
        $p = Start-Process -FilePath $java -ArgumentList @('-jar', "`"$inst`"", '--installClient', "`"$McDir`"") `
             -NoNewWindow -Wait -PassThru -RedirectStandardOutput $log -RedirectStandardError (Join-Path $work 'forge-installer-stderr.txt')
        if ($p.ExitCode -ne 0 -or -not (Test-Path $forgeVerJson)) {
            Get-Content $log -Tail 30 -ErrorAction SilentlyContinue | ForEach-Object { Write-Host $_ }
            throw "Forge installer failed (exit code $($p.ExitCode)). See $log"
        }
        Say 'Forge installed.'
    }

    # 4. Mods folder (own game folder, so your normal Minecraft is untouched)
    $mods = Join-Path $GameDir 'mods'
    New-Item -ItemType Directory -Force -Path $mods | Out-Null
    # Old copies of our own two mods go first, so two versions never sit side by side.
    foreach ($old in 'btcf-*.jar', 'oat-*.jar') { Get-ChildItem -Path $mods -Filter $old -ErrorAction SilentlyContinue | Remove-Item -Force }
    $jars = @(Get-ChildItem -Path (Join-Path $here 'mods') -Filter '*.jar' -ErrorAction SilentlyContinue)
    if ($jars.Count -eq 0) { throw "No mod jar found in $(Join-Path $here 'mods'). Was the zip extracted completely?" }
    foreach ($j in $jars) { Copy-Item -Force $j.FullName $mods; Say "Mod installed: $($j.Name)" }

    # 4b. Playtest defaults: Nightmare Mode on for NEW worlds (Forge copies defaultconfigs into each new world).
    $defCfg = Join-Path $GameDir 'defaultconfigs'
    New-Item -ItemType Directory -Force -Path $defCfg | Out-Null
    $srcCfg = Join-Path (Join-Path $here 'defaultconfigs') 'btcf-server.toml'
    if (Test-Path $srcCfg) { Copy-Item -Force $srcCfg $defCfg; Say 'Nightmare Mode is ON for new worlds (defaultconfigs\btcf-server.toml).' }

    # 5. JEI (optional, from Modrinth, hash checked). Failure is not fatal.
    if (-not $NoJei) {
        try {
            function Get-ModrinthLatest($project) {
                $q = '?game_versions=' + [uri]::EscapeDataString('["1.20.1"]') + '&loaders=' + [uri]::EscapeDataString('["forge"]')
                $v = Invoke-RestMethod -UseBasicParsing -Uri "https://api.modrinth.com/v2/project/$project/version$q" -UserAgent $UA
                if (-not $v) { throw "No Modrinth version of $project for $MC_VERSION forge" }
                return @($v)[0]
            }
            function Install-ModrinthVersion($ver, $depth) {
                $f = @($ver.files | Where-Object { $_.primary })[0]
                if (-not $f) { $f = @($ver.files)[0] }
                $dest = Join-Path $mods $f.filename
                if (-not (Test-Path $dest)) {
                    Download $f.url $dest
                    $got = (Get-FileHash -Algorithm SHA512 $dest).Hash.ToLower()
                    if ($got -ne $f.hashes.sha512.ToLower()) { Remove-Item -Force $dest; throw "Checksum mismatch for $($f.filename)" }
                }
                Say "Mod installed: $($f.filename)"
                if ($depth -lt 2) {
                    foreach ($d in @($ver.dependencies | Where-Object { $_.dependency_type -eq 'required' -and $_.project_id })) {
                        Install-ModrinthVersion (Get-ModrinthLatest $d.project_id) ($depth + 1)
                    }
                }
            }
            Get-ChildItem -Path $mods -Filter 'jei-*.jar' -ErrorAction SilentlyContinue | Remove-Item -Force
            Install-ModrinthVersion (Get-ModrinthLatest 'jei') 0
        } catch {
            Warn "JEI download failed, continuing without it: $($_.Exception.Message)"
        }
    } else {
        Say 'JEI skipped (-NoJei).'
    }

    # 5b. Pinned Modrinth versions (hash checked, no "latest"): the tech tree mods and Ice and Fire CE, all by default.
    #     Failure is not fatal. Pins are Modrinth VERSION ids (api.modrinth.com/v2/version/<id>).
    function Install-PinnedMods($ids) {
        foreach ($id in $ids) {
            $ver = Invoke-RestMethod -UseBasicParsing -Uri "https://api.modrinth.com/v2/version/$id" -UserAgent $UA
            $f = @($ver.files | Where-Object { $_.primary })[0]
            if (-not $f) { $f = @($ver.files)[0] }
            $dest = Join-Path $mods $f.filename
            # A file left over from a broken download fails the hash check and is fetched again.
            if ((Test-Path $dest) -and (Get-FileHash -Algorithm SHA512 $dest).Hash.ToLower() -ne $f.hashes.sha512.ToLower()) { Remove-Item -Force $dest }
            if (-not (Test-Path $dest)) {
                Download $f.url $dest
                $got = (Get-FileHash -Algorithm SHA512 $dest).Hash.ToLower()
                if ($got -ne $f.hashes.sha512.ToLower()) { Remove-Item -Force $dest; throw "Checksum mismatch for $($f.filename)" }
            }
            Say "Mod installed: $($f.filename)"
        }
    }
    if (-not $NoJade) {
        try {
            Get-ChildItem -Path $mods -Filter 'Jade-*.jar' -ErrorAction SilentlyContinue | Remove-Item -Force
            Install-PinnedMods @('Fsg63VLw')  # Jade 11.13.4 by Snownee (CC BY-NC-SA 4.0)
        } catch {
            Warn "Jade download failed, continuing without it: $($_.Exception.Message)"
        }
    } else {
        Say 'Jade skipped (-NoJade).'
    }
    if (-not $NoTechTree) {
        try {
            # Mantle 1.11.128 (Tinkers' library, first), Tinkers' Construct 3.12.1.231, Create 6.0.8 (bundles Flywheel/Ponder/Registrate), Mekanism 10.4.16.80 and its Generators
            Install-PinnedMods @('WWRIIbP8', 'Fv0zTUuh', '8amzvn9x', 'uxe1WQp4', 'Th4Czz4N')
            Say 'Tech tree mods installed: Tinkers, Mantle, Create, Mekanism and Mekanism Generators.'
        } catch {
            Warn "Tech tree mod download failed, continuing without them: $($_.Exception.Message)"
        }
    } else {
        Say 'Tech tree mods skipped (-NoTechTree).'
    }

    if (-not $NoIceAndFire) {
        try {
            # The libraries first and Ice and Fire last: a failed download never leaves it without them (the game would not start).
            Install-PinnedMods @('py0cld87', 'm0j5CMqc', 'XDxq18VI', '1MKTLiiG', 'er2PNtdp')  # Uranus, Jupiter, Cloth Config, Architectury, Ice and Fire CE 1.2.7
            $cfg = Join-Path $defCfg 'btcf-server.toml'
            if ((Test-Path $cfg) -and -not (Select-String -Path $cfg -Pattern '^\[endfight\]' -Quiet)) {
                Add-Content -Path $cfg -Value "`r`n[endfight]`r`n`telemental-trial = true`r`n`temperor-rules = true`r`n"
            }
            Say 'Ice and Fire installed; End fight trial is ON for NEW worlds.'
            # Ice and Fire's bestiary-book main menu is off (the mod itself also switches it off at run time). Keep other settings if the file exists.
            $iafDir = Join-Path (Join-Path $GameDir 'config') 'iceandfire'
            $iafCfg = Join-Path $iafDir 'iaf-client.json'
            New-Item -ItemType Directory -Force -Path $iafDir | Out-Null
            $iafJson = $null
            if (Test-Path $iafCfg) { try { $iafJson = Get-Content $iafCfg -Raw | ConvertFrom-Json } catch { $iafJson = $null } }
            if ($null -eq $iafJson) { $iafJson = [pscustomobject]@{} }
            if (-not ($iafJson.PSObject.Properties.Name -contains 'client') -or $null -eq $iafJson.client) { $iafJson | Add-Member -NotePropertyName 'client' -NotePropertyValue ([pscustomobject]@{}) -Force }
            $iafJson.client | Add-Member -NotePropertyName 'customMainMenu' -NotePropertyValue $false -Force
            [System.IO.File]::WriteAllText($iafCfg, ($iafJson | ConvertTo-Json -Depth 10), (New-Object System.Text.UTF8Encoding($false)))
            Say 'Ice and Fire custom main menu is OFF (config\iceandfire\iaf-client.json).'
        } catch {
            Warn "Ice and Fire download failed, continuing without it (no dragons, no silver): $($_.Exception.Message)"
            Warn 'Run the installer again to get it.'
        }
    } else {
        Say 'Ice and Fire skipped (-NoIceAndFire).'
    }

    # 6. Launcher profile
    $backup = Join-Path $McDir 'launcher_profiles.json.btcf-backup'
    if (-not (Test-Path $backup)) { Copy-Item -Force $profFile $backup }
    $json = Get-Content $profFile -Raw | ConvertFrom-Json
    if (-not ($json.PSObject.Properties.Name -contains 'profiles') -or $null -eq $json.profiles) {
        $json | Add-Member -NotePropertyName 'profiles' -NotePropertyValue (New-Object PSObject) -Force
    }
    $now = (Get-Date).ToUniversalTime().ToString("yyyy-MM-dd'T'HH:mm:ss.000'Z'")
    # Memory: Create + Mekanism + Tinkers + Ice and Fire are heavy. Half of the PC's RAM, at least 3 GB, at most 6 GB; 4 GB if unknown.
    $xmx = 4
    try {
        $ramGb = [math]::Floor((Get-CimInstance Win32_ComputerSystem).TotalPhysicalMemory / 1GB)
        $xmx = [int][math]::Min(6, [math]::Max(3, [math]::Floor($ramGb / 2)))
    } catch { }
    Say "Game memory: -Xmx${xmx}G"
    $prof = [ordered]@{
        created       = $now
        gameDir       = $GameDir
        icon          = 'Furnace'
        javaArgs      = "-Xmx${xmx}G -Xms1G"
        lastUsed      = $now
        lastVersionId = $FORGE_ID
        name          = $PROFILE_NAME
        resolution    = [ordered]@{ width = $WindowWidth; height = $WindowHeight }
        type          = 'custom'
    }
    $json.profiles | Add-Member -NotePropertyName $PROFILE_KEY -NotePropertyValue ([pscustomobject]$prof) -Force
    $text = $json | ConvertTo-Json -Depth 30
    [System.IO.File]::WriteAllText($profFile, $text, (New-Object System.Text.UTF8Encoding($false)))
    Say "Launcher profile added: $PROFILE_NAME"

    Write-Host ''
    Write-Host '==================================================================' -ForegroundColor Green
    Write-Host ' DONE.' -ForegroundColor Green
    Write-Host ' 1. Open the Minecraft Launcher and log in with your own account.'
    Write-Host '    (The launcher shows the Minecraft EULA itself. Accepting it is your choice.)'
    Write-Host " 2. Pick the profile  $PROFILE_NAME  and press Play."
    Write-Host ' 3. First start downloads game files: it takes a few minutes.'
    Write-Host '==================================================================' -ForegroundColor Green
    Write-Host " Game folder (worlds, screenshots, logs): $GameDir"
    $exit = 0
} catch {
    Write-Host ''
    Write-Host "[btcf] FAILED: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host "[btcf] Send the file install-log.txt (next to this installer) to the project thread."
    $exit = 1
}
try { Stop-Transcript | Out-Null } catch { }
exit $exit
