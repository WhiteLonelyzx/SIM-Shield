$ErrorActionPreference = 'Continue'
# SIM Shield LSPosed module build (ASCII only)
$PROJ = $PSScriptRoot
$SDK  = Join-Path $env:LOCALAPPDATA 'Android/Sdk'
$BT   = Join-Path $SDK 'build-tools/34.0.0'
$AJ   = Join-Path $SDK 'platforms/android-34/android.jar'
$JDK  = 'D:/dsh-toolchains/jdk21/jdk-21.0.12.1+1/bin'

foreach ($need in @((Join-Path $BT 'aapt2.exe'), (Join-Path $JDK 'javac.exe'), $AJ)) {
  if (-not (Test-Path $need)) { Write-Host "MISSING $need"; exit 1 }
}

$clip    = Join-Path $PROJ 'build/classes'
$stubCls = Join-Path $PROJ 'build/stubs'
$dex     = Join-Path $PROJ 'build/dex'
Remove-Item -Recurse -Force $clip,$stubCls,$dex -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $clip,$stubCls,$dex | Out-Null

$srcs  = @(Get-ChildItem (Join-Path $PROJ 'src')   -Recurse -Filter *.java | ForEach-Object { $_.FullName })
$stubs = @(Get-ChildItem (Join-Path $PROJ 'stubs') -Recurse -Filter *.java | ForEach-Object { $_.FullName })

& (Join-Path $JDK 'javac.exe') -encoding UTF-8 -nowarn -source 8 -target 8 -cp $AJ -d $clip @($srcs + $stubs) 2>&1 | Select-Object -First 20
& (Join-Path $JDK 'javac.exe') -encoding UTF-8 -nowarn -source 8 -target 8 -d $stubCls @stubs 2>&1 | Select-Object -First 5
if (-not (Test-Path (Join-Path $clip 'com/lonix/simshield/Hook.class'))) { Write-Host 'JAVAC FAILED'; exit 1 }
Write-Host 'javac OK'

$jar = Join-Path $PROJ 'build/xposed-stubs.jar'
if (Test-Path $jar) { Remove-Item $jar }
& (Join-Path $JDK 'jar.exe') cf $jar -C $stubCls .
if (-not (Test-Path $jar)) { Write-Host 'STUB JAR FAILED'; exit 1 }
Write-Host 'stub jar OK'

Get-ChildItem $clip -Recurse -Directory | Where-Object { $_.FullName -match 'xposed|callbacks' } | ForEach-Object { Remove-Item -Recurse -Force $_.FullName }
$our = @(Get-ChildItem $clip -Recurse -Filter *.class | ForEach-Object { $_.FullName })
& (Join-Path $JDK 'java.exe') -cp (Join-Path $BT 'lib/d8.jar') com.android.tools.r8.D8 --release --lib $AJ --classpath $jar --min-api 29 --output $dex @our 2>&1 | Select-Object -First 15
if (-not (Test-Path (Join-Path $dex 'classes.dex'))) { Write-Host 'DEX FAILED'; exit 1 }
Write-Host 'd8 OK'

$base = Join-Path $PROJ 'build/base.apk'
if (Test-Path $base) { Remove-Item $base }
& (Join-Path $BT 'aapt2.exe') link -o $base -I $AJ --manifest (Join-Path $PROJ 'AndroidManifest.xml') --min-sdk-version 29 --target-sdk-version 34 2>&1 | Select-Object -First 8
if (-not (Test-Path $base)) { Write-Host 'AAPT2 FAILED'; exit 1 }

Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($base, 'Update')
foreach ($pair in @(@((Join-Path $dex 'classes.dex'), 'classes.dex'), @((Join-Path $PROJ 'assets/xposed_init'), 'assets/xposed_init'))) {
  $name = $pair[1]
  $old = $zip.Entries | Where-Object { $_.FullName -eq $name }
  if ($old) { $old.Delete() }
  [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $pair[0], $name) | Out-Null
}
$zip.Dispose()

$aligned = Join-Path $PROJ 'build/aligned.apk'
if (Test-Path $aligned) { Remove-Item $aligned }
& (Join-Path $BT 'zipalign.exe') -p -f 4 $base $aligned
$out = Join-Path $PROJ 'simshield.apk'
if (Test-Path $out) { Remove-Item $out }
& (Join-Path $BT 'apksigner.bat') sign --ks (Join-Path $PROJ 'key.jks') --ks-pass pass:plf110 --key-pass pass:plf110 --v3-signing-enabled true --out $out $aligned
if (Test-Path $out) {
  $kb = [math]::Round((Get-Item $out).Length/1KB,1)
  Write-Host ""
  Write-Host "BUILD OK -> $out ($kb KB)"
  Write-Host ("SHA256 = " + (Get-FileHash $out -Algorithm SHA256).Hash)
} else { Write-Host 'SIGN FAILED' }
