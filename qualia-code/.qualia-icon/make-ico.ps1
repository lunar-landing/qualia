$ErrorActionPreference = "Stop"
$dir = "D:\Projects\qualia-code-master\.qualia-icon"
$sizes = @(256, 48, 32, 16)
$pngs = $sizes | ForEach-Object { [System.IO.File]::ReadAllBytes("$dir\icon-$_.png") }

$ms = New-Object System.IO.MemoryStream
$bw = New-Object System.IO.BinaryWriter($ms)
$bw.Write([uint16]0)      # reserved
$bw.Write([uint16]1)      # type: icon
$bw.Write([uint16]$sizes.Count)

$offset = 6 + 16 * $sizes.Count
for ($i = 0; $i -lt $sizes.Count; $i++) {
    $s = $sizes[$i]
    $bw.Write([byte]$(if ($s -ge 256) { 0 } else { $s }))  # width (0 = 256)
    $bw.Write([byte]$(if ($s -ge 256) { 0 } else { $s }))  # height
    $bw.Write([byte]0)      # palette count
    $bw.Write([byte]0)      # reserved
    $bw.Write([uint16]1)    # color planes
    $bw.Write([uint16]32)   # bits per pixel
    $bw.Write([uint32]$pngs[$i].Length)
    $bw.Write([uint32]$offset)
    $offset += $pngs[$i].Length
}
foreach ($png in $pngs) { $bw.Write($png) }
$bw.Flush()

$out = "D:\Projects\qualia-code-master\qualia-code-desktop\packaging\app.ico"
[System.IO.File]::WriteAllBytes($out, $ms.ToArray())
$bw.Close()
Write-Host ("app.ico written: {0} bytes" -f (Get-Item $out).Length)

# 256px PNG as SWT resource
$dest = "D:\Projects\qualia-code-master\qualia-code-desktop\src\main\resources\cn\lunarlanding\qualia\code\desktop\app-icon.png"
New-Item -ItemType Directory -Path (Split-Path $dest) -Force | Out-Null
Copy-Item "$dir\icon-256.png" $dest -Force
Write-Host "SWT resource written: $dest"
