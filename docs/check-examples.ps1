param(
    [string]$Compiler,
    [ValidateSet('none', 'speed')][string]$Optimization = 'none'
)

# Compile the actual Markdown fences, not separately maintained copies.
# Context annotations supply only imports, an entry point, or preceding code.
$ErrorActionPreference = 'Stop'
$repo = Split-Path $PSScriptRoot -Parent
if (-not $Compiler) { $Compiler = Join-Path $repo 'bin/rain.exe' }
$Compiler = (Resolve-Path -LiteralPath $Compiler).Path
$output = Join-Path $repo 'build/documentation-examples'
New-Item -ItemType Directory -Force -Path $output | Out-Null
# (the line that says a program's rain, which most fences leave out: hello.rain's)
$declaration = [IO.File]::ReadAllLines((Join-Path $PSScriptRoot 'examples/hello.rain'))[0]
$utf8 = [Text.UTF8Encoding]::new($false)
$pattern = '(?m)(?:^<!-- rain-example: ([\w-]+) -->\n)?^```rain\n([\s\S]*?)^```[ \t]*$'
# (a release's AGENTS.md, which the repository keeps in tools/release)
$agents = Join-Path $repo 'tools/release/AGENTS.md'
if (-not (Test-Path $agents)) { $agents = Join-Path $repo 'AGENTS.md' }
$markdown = @(Get-Item (Join-Path $repo 'README.md')) + @(Get-Item $agents) +
    @(Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.md' -Recurse | Sort-Object FullName)
$failures = [Collections.Generic.List[string]]::new()
$compiled = 0
$testPrograms = 0
$language = [IO.File]::ReadAllText((Join-Path $PSScriptRoot 'language.md'))
$divide = [regex]::Matches($language, $pattern) |
    Where-Object { $_.Groups[2].Value -match '^divide ::' } |
    Select-Object -First 1
if (-not $divide) { throw 'Missing divide declaration used by the failure-handling fragment' }
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'examples/message.txt') -Destination $output -Force

function Indent-Body([string]$body) {
    $lines = $body.TrimEnd("`n") -split "`n"
    return (($lines | ForEach-Object { if ($_.Length -gt 0) { "    $_" } else { "" } }) -join "`n") + "`n"
}

function Invoke-ExampleCompile([string]$source, [string]$label, [string[]]$extra = @()) {
    $executable = [IO.Path]::ChangeExtension($source, '.exe')
    $arguments = @("-fixes:given", "-optimization:$Optimization", "-out:$executable") + $extra + @($source)
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $diagnostics = & $Compiler @arguments 2>&1
    $code = $LASTEXITCODE
    $ErrorActionPreference = $prev
    if ($code -ne 0) {
        $failures.Add($label)
        Write-Host "FAIL $label"
        $diagnostics | ForEach-Object { Write-Host $_ }
        return
    }
    $script:compiled++
    if ([IO.File]::ReadAllText($source) -match '#test\b') {
        $ErrorActionPreference = 'Continue'
        $diagnostics = & $Compiler "-optimization:$Optimization" "-test:$source" 2>&1
        $code = $LASTEXITCODE
        $ErrorActionPreference = $prev
        if ($code -ne 0) {
            $failures.Add("$label tests")
            Write-Host "FAIL $label tests"
            $diagnostics | ForEach-Object { Write-Host $_ }
        } else {
            $script:testPrograms++
        }
    }
}

Push-Location $repo
try {
    foreach ($file in $markdown) {
        $content = [IO.File]::ReadAllText($file.FullName)
        $blocks = [regex]::Matches($content, $pattern)
        $fenceCount = [regex]::Matches($content, '(?m)^```rain[ \t]*\r?$').Count
        if ($fenceCount -ne $blocks.Count) { throw "Malformed or non-LF rain fence in $($file.FullName)" }
        $index = 0
        foreach ($block in $blocks) {
            $index++
            $mode = $block.Groups[1].Value
            $code = $block.Groups[2].Value
            $label = "$($file.Name) example $index"
            $stem = ($file.FullName.Substring($repo.Length + 1) -replace '[^a-zA-Z0-9]', '-') + "-$index"
            $source = Join-Path $output "$stem.rain"
            $extra = @()
            switch ($mode) {
                'program' { }
                'body' { $code = "#import Console`n`nmain :: () {`n" + (Indent-Body $code) + "}`n" }
                'declarations' { $code += "`nmain :: () { }`n" }
                'generics' {
                    $code += "`nmain :: () {`n    assert(identity(42) == 42)`n    pair: Pair⟨i64⟩ = ⦃1, 2⦄`n    assert(pair.second == 2)`n}`n"
                }
                'divide-body' {
                    $code = "#import Console`n`n" + $divide.Groups[2].Value + "`nmain :: () {`n" + (Indent-Body $code) + "}`n"
                }
                'ledger-tests' {
                    $program = $blocks | Where-Object {
                        $_.Groups[2].Value -match '(?m)^Ledger :: program'
                    } | Select-Object -First 1
                    if (-not $program) { throw 'Missing ledger program for tutorial tests' }
                    $progText = $program.Groups[2].Value
                    $mainPos = $progText.IndexOf("main ::")
                    if ($mainPos -ge 0) {
                        $code = $progText.Substring(0, $mainPos) + $code + "`n" + $progText.Substring($mainPos)
                    } else {
                        $code = $progText + "`n" + $code
                    }
                }
                'module-Vector' {
                    $moduleRoot = Join-Path $output 'modules'
                    $moduleDir = Join-Path $moduleRoot 'Vector'
                    New-Item -ItemType Directory -Force -Path $moduleDir | Out-Null
                    [IO.File]::WriteAllText((Join-Path $moduleDir 'Vector.rain'), $code, $utf8)
                    $code = "#import Vector`n`nmain :: () { assert(Vector.length_squared(⦃3, 4⦄) == 25) }`n"
                    $extra = @("-modules:$moduleRoot")
                }
                default { throw "Missing or unknown example context '$mode': $label" }
            }
            if ($code -notmatch '(?m)^(\w+ :: )?(#libc )?program \{') { $code = "$declaration`n`n`n" + $code }
            [IO.File]::WriteAllText($source, $code, $utf8)
            Invoke-ExampleCompile $source $label $extra
        }
    }
    foreach ($file in Get-ChildItem (Join-Path $PSScriptRoot 'examples') -Filter '*.rain') {
        # Keep source-relative #data paths working; direct outputs to build/.
        $executable = Join-Path $output "$($file.BaseName).exe"
        $diagnostics = & $Compiler "-fixes:given" "-optimization:$Optimization" "-out:$executable" $file.FullName 2>&1
        if ($LASTEXITCODE -ne 0) {
            $failures.Add($file.Name)
            $diagnostics | ForEach-Object { Write-Host $_ }
        } else { $compiled++ }
        if ([IO.File]::ReadAllText($file.FullName) -match '#test\b') {
            $diagnostics = & $Compiler "-test:$($file.FullName)" "-optimization:$Optimization" 2>&1
            if ($LASTEXITCODE -ne 0) {
                $failures.Add("$($file.Name) tests")
                $diagnostics | ForEach-Object { Write-Host $_ }
            } else { $testPrograms++ }
        }
    }
} finally { Pop-Location }

Write-Host "$compiled examples compiled; $testPrograms test programs passed; $($failures.Count) failures."
if ($failures.Count) { exit 1 }
