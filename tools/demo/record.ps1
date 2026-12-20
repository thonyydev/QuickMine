<#
.SYNOPSIS
    Records QuickMine demo scenes in a dev client and turns the frames into MP4, GIF and Reels videos.

.EXAMPLE
    ./tools/demo/record.ps1 -Scene hero
    ./tools/demo/record.ps1 -Scene all -Captions
    ./tools/demo/record.ps1 -Scene hero -FramesPerTick 3     # 60 fps frames for MP4/Reels (GIF stays <= 20 fps)
    ./tools/demo/record.ps1 -Scene hero -SkipRecord          # re-encode the frames already in build/demo-frames
#>
param(
    [string]$Scene = "all",
    [switch]$Captions,
    [ValidateRange(1, 6)][int]$FramesPerTick = 1,
    [switch]$SkipRecord,
    [int]$TimeoutMinutes = 20,
    [double]$MaxGifMB = 8
)

$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$framesRoot = Join-Path $root "build\demo-frames"
$scenesDir = Join-Path $root "fabric\src\demo\resources\demo\scenes"
$media = Join-Path $root "docs\media"
$work = Join-Path $root "build\demo-encode"
$font = "/Windows/Fonts/segoeuib.ttf"   # drive-relative, so the filter graph has no ':' to escape

if (-not (Get-Command ffmpeg -ErrorAction SilentlyContinue)) {
    throw "ffmpeg is not on PATH (https://www.gyan.dev/ffmpeg/builds/ or winget install Gyan.FFmpeg)"
}

$sceneNames = if ($Scene -eq "all") {
    Get-ChildItem $scenesDir -Filter *.json | Sort-Object Name | ForEach-Object { $_.BaseName }
} else {
    $Scene -split "," | ForEach-Object { $_.Trim() }
}

# ---------- record ----------
if (-not $SkipRecord) {
    $status = Join-Path $framesRoot "status.txt"
    Remove-Item $status -ErrorAction SilentlyContinue
    Write-Host "Recording $($sceneNames -join ', ') at $(20 * $FramesPerTick) fps..."
    New-Item -ItemType Directory -Force $framesRoot | Out-Null
    $log = Join-Path $framesRoot "run.log"
    Write-Host "Game log: $log"
    $gradle = Start-Process -FilePath (Join-Path $root "gradlew.bat") -WorkingDirectory $root -NoNewWindow -PassThru `
        -RedirectStandardOutput $log -RedirectStandardError (Join-Path $framesRoot "run-errors.log") `
        -ArgumentList ":fabric:runDemo", "-PdemoScene=$($sceneNames -join ',')", "-PdemoFramesPerTick=$FramesPerTick"
    if (-not $gradle.WaitForExit($TimeoutMinutes * 60 * 1000)) {
        # The game runs in a JVM forked by Gradle: stop the demo client this script started, then Gradle.
        Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
            Where-Object { $_.CommandLine -like "*quickmine.demo.scenes*" } |
            ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
        Stop-Process -Id $gradle.Id -Force -ErrorAction SilentlyContinue
        throw "The demo client did not finish in $TimeoutMinutes minutes"
    }
    if (-not (Test-Path $status)) { throw "The demo client closed without finishing (no $status); see $log" }
    $result = (Get-Content $status -Raw).Trim()
    if ($result -ne "ok") { throw "Recording failed: $result (see $log)" }
    Select-String -Path $log -Pattern "\[demo\] .*: \d+ frames" | ForEach-Object { "  " + ($_.Line -replace '.*\[demo\] ', '') }
}

# ---------- encode ----------
New-Item -ItemType Directory -Force $media, $work | Out-Null

function Invoke-FFmpeg([string[]]$ArgList) {
    & ffmpeg -hide_banner -loglevel error -y @ArgList
    if ($LASTEXITCODE -ne 0) { throw "ffmpeg failed: $($ArgList -join ' ')" }
}

function Read-Meta([string]$Dir) {
    $file = Join-Path $Dir "meta.json"
    if (-not (Test-Path $file)) { throw "No frames in $Dir (missing meta.json); record the scene first" }
    Get-Content $file -Raw | ConvertFrom-Json
}

# drawtext filters for the scene captions (text in files, so nothing needs escaping).
# Captions with "top": true go to $TopY instead, e.g. when the bottom shows the hotbar.
function Get-CaptionFilters($SceneJson, [string]$Dir, [int]$Size, [string]$Y, [string]$TopY) {
    if (-not $Captions -or -not $SceneJson.captions) { return @() }
    $i = 0
    foreach ($caption in $SceneJson.captions) {
        $textFile = "cap$i.txt"
        Set-Content -Path (Join-Path $Dir $textFile) -Value $caption.text -NoNewline -Encoding utf8NoBOM
        $from = $caption.from / 20.0
        $to = $caption.to / 20.0
        $captionY = if ($caption.top) { $TopY } else { $Y }
        "drawtext=fontfile=${font}:textfile=${textFile}:fontsize=${Size}:fontcolor=white:box=1:boxcolor=black@0.55:boxborderw=16:x=(w-text_w)/2:y=${captionY}:enable='between(t,$from,$to)'"
        $i++
    }
}

function Join-Filters([string[]]$Filters) {
    $list = @($Filters | Where-Object { $_ })
    if ($list.Count -eq 0) { return "null" }
    $list -join ","
}

function Write-Gif([string[]]$Inputs, [string]$Graph, [string]$Out, [double]$SourceFps, [int]$Width) {
    # Smaller settings until the GIF fits; frames per second never above the source.
    $ladder = @(@(20, $Width), @(15, $Width)) + @(@(15, 600), @(12, 540), @(10, 480) | Where-Object { $_[1] -lt $Width })
    foreach ($step in $ladder) {
        $fps = [Math]::Min($step[0], $SourceFps)
        $width = $step[1]
        $gif = "$Graph,fps=$fps,scale=${width}:-1:flags=lanczos,split[g0][g1];[g0]palettegen=max_colors=256:stats_mode=diff[pal];[g1][pal]paletteuse=dither=bayer:bayer_scale=4:diff_mode=rectangle"
        Invoke-FFmpeg ($Inputs + @("-filter_complex", $gif, "-loop", "0", $Out))
        $mb = (Get-Item $Out).Length / 1e6   # decimal MB, as upload limits count them
        if ($mb -le $MaxGifMB) {
            Write-Host ("  {0}: {1} fps, {2} px, {3:N2} MB" -f (Split-Path $Out -Leaf), $fps, $width, $mb)
            return
        }
        Write-Host ("  {0} is {1:N2} MB at {2} fps / {3} px, trying smaller" -f (Split-Path $Out -Leaf), $mb, $fps, $width)
    }
    Write-Warning "$Out is still above $MaxGifMB MB"
}

$mp4 = @("-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "18", "-preset", "veryfast", "-movflags", "+faststart")

foreach ($name in $sceneNames) {
    $sceneJson = Get-Content (Join-Path $scenesDir "$name.json") -Raw | ConvertFrom-Json
    $dir = Join-Path $work $name
    New-Item -ItemType Directory -Force $dir | Out-Null
    Push-Location $dir
    try {
        $variants = @($sceneJson.variants)
        $gifWidth = if ($sceneJson.gifWidth) { [int]$sceneJson.gifWidth } else { 720 }
        if ($variants.Count -eq 2) {
            # Side by side: same scene recorded twice, padded to the same length, labelled.
            $metas = $variants | ForEach-Object { Read-Meta (Join-Path $framesRoot "$name-$_") }
            $fps = $metas[0].fps
            $longest = ($metas | Measure-Object -Property frames -Maximum).Maximum
            $inputs = @()
            $labels = @()
            # "sideBySideCrop": keep only the centre of each recording, so the pair stays 1280 wide.
            $crop = if ($sceneJson.sideBySideCrop) { "crop=$($sceneJson.sideBySideCrop):ih:(iw-$($sceneJson.sideBySideCrop))/2:0," } else { "" }
            for ($i = 0; $i -lt 2; $i++) {
                $inputs += @("-framerate", "$fps", "-i", (Join-Path $framesRoot "$name-$($variants[$i])\%05d.png"))
                $pad = ($longest - $metas[$i].frames) / $fps
                $label = if ($variants[$i] -eq "vanilla") { "Vanilla" } elseif ($variants[$i] -eq "quickmine") { "QuickMine" } else { $variants[$i] }
                Set-Content -Path "label$i.txt" -Value $label -NoNewline -Encoding utf8NoBOM
                $labels += "[${i}:v]tpad=stop_mode=clone:stop_duration=$pad,${crop}drawtext=fontfile=${font}:textfile=label$i.txt:fontsize=48:fontcolor=white:box=1:boxcolor=black@0.55:boxborderw=14:x=(w-text_w)/2:y=36[v$i]"
            }
            $pair = ($labels -join ";") + ";[v0][v1]hstack=inputs=2"
            $wide = "$pair," + (Join-Filters (Get-CaptionFilters $sceneJson $dir 48 "h-text_h-48" "110"))
            Invoke-FFmpeg ($inputs + @("-filter_complex", $wide) + $mp4 + @((Join-Path $media "$name.mp4")))
            Write-Gif $inputs $wide (Join-Path $media "$name.gif") $fps $gifWidth
            $stacked = if ($crop) { "[v0][v1]vstack=inputs=2,scale=-2:1600[fg]" } else { "[v0]scale=1080:-2[t];[v1]scale=1080:-2[b];[t][b]vstack=inputs=2[fg]" }
            $stack = ($labels -join ";") + ";$stacked;[0:v]scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920,boxblur=30:2,eq=brightness=-0.1[bg];[bg][fg]overlay=(W-w)/2:(H-h)/2"
            $reels = "$stack," + (Join-Filters (Get-CaptionFilters $sceneJson $dir 64 "h*0.88" "h*0.06"))
            Invoke-FFmpeg ($inputs + @("-filter_complex", $reels, "-shortest") + $mp4 + @((Join-Path $media "$name-reels.mp4")))
        } else {
            $meta = Read-Meta (Join-Path $framesRoot $name)
            $fps = $meta.fps
            $inputs = @("-framerate", "$fps", "-i", (Join-Path $framesRoot "$name\%05d.png"))
            # "zoom": from that tick on, cut to a crop of the frame scaled back to 1280x720 (pixel-sharp).
            $core = "[0:v]null"
            if ($sceneJson.zoom) {
                $z = $sceneJson.zoom
                $cut = $z.from / 20.0
                $core = "[0:v]split[za][zb];[za]trim=end=$cut,setpts=PTS-STARTPTS[z1];[zb]trim=start=$cut,setpts=PTS-STARTPTS,crop=$($z.w):$($z.h):$($z.x):$($z.y),scale=1280:720:flags=neighbor[z2];[z1][z2]concat=n=2:v=1:a=0"
            }
            $base = "$core," + (Join-Filters (Get-CaptionFilters $sceneJson $dir 44 "h-text_h-56" "48"))
            Invoke-FFmpeg ($inputs + @("-filter_complex", $base) + $mp4 + @((Join-Path $media "$name.mp4")))
            Write-Gif $inputs $base (Join-Path $media "$name.gif") $fps $gifWidth
            $reels = "$core,split=2[a][b];[a]scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920,boxblur=30:2,eq=brightness=-0.1[bg];[b]scale=1080:-2[fg];[bg][fg]overlay=(W-w)/2:(H-h)/2," + (Join-Filters (Get-CaptionFilters $sceneJson $dir 64 "h*0.72" "h*0.24"))
            Invoke-FFmpeg ($inputs + @("-filter_complex", $reels) + $mp4 + @((Join-Path $media "$name-reels.mp4")))
        }
        Write-Host "  $name -> docs/media/$name.{mp4,gif} and $name-reels.mp4"
    } finally {
        Pop-Location
    }
}
