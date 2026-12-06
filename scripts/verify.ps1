param([switch]$CheckJar)
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
$root = Join-Path $project 'src\main\resources\anotherspirerework\localization'
function Assert($condition, $message) { if (-not $condition) { throw $message } }
function Json($path) { Get-Content -LiteralPath $path -Raw -Encoding UTF8 | ConvertFrom-Json }
foreach ($type in @('CardStrings', 'PowerStrings', 'RelicStrings', 'UIStrings')) {
    $eng = Json (Join-Path $root "eng\$type.json")
    $zhs = Json (Join-Path $root "zhs\$type.json")
    Assert (@(Compare-Object @($eng.psobject.Properties.Name) @($zhs.psobject.Properties.Name)).Count -eq 0) "$type language keys differ"
    foreach ($entry in $eng.psobject.Properties) {
        $other = $zhs.psobject.Properties[$entry.Name].Value
        foreach ($field in $entry.Value.psobject.Properties) {
            Assert ($null -ne $other.psobject.Properties[$field.Name]) "Missing Chinese field: $($entry.Name) $($field.Name)"
            $a = @([regex]::Matches((@($field.Value) -join ' '), '!\w+!|\[[A-Z]\]') | ForEach-Object {$_.Value}) -join '|'
            $b = @([regex]::Matches((@($other.psobject.Properties[$field.Name].Value) -join ' '), '!\w+!|\[[A-Z]\]') | ForEach-Object {$_.Value}) -join '|'
            Assert ($a -ceq $b) "Dynamic/energy tokens differ: $($entry.Name) $($field.Name)"
        }
    }
}
# Keywords.json is an array rather than a keyed object, so compare the entry count, each entry's
# field set and the NAMES array length.
$engKeywords = Json (Join-Path $root 'eng\Keywords.json')
$zhsKeywords = Json (Join-Path $root 'zhs\Keywords.json')
Assert (@($engKeywords).Count -eq @($zhsKeywords).Count) 'Keywords entry counts differ'
for ($i = 0; $i -lt @($engKeywords).Count; $i++) {
    $ek = $engKeywords[$i]; $zk = $zhsKeywords[$i]
    Assert (@(Compare-Object @($ek.psobject.Properties.Name) @($zk.psobject.Properties.Name)).Count -eq 0) "Keywords field sets differ at entry $i"
    Assert (@($ek.NAMES).Count -eq @($zk.NAMES).Count) "Keywords NAMES count differ at entry $i"
}
$expectedCards = 147
$patch = Get-Content (Join-Path $project 'src\main\java\anotherspirerework\patches\CardSwapPatch.java') -Raw
$list = @([regex]::Matches($patch, 'new (\w+)\(\)') | ForEach-Object {$_.Groups[1].Value})
Assert ($list.Count -eq $expectedCards) 'Expected 147 replacements'
Assert (@($list | Select-Object -Unique).Count -eq $expectedCards) 'Duplicate replacement'
# README totals must stay in lockstep with the replacement table: a count edit that forgets the
# docs drifts 136↔147 silently.
$readmeZh = Get-Content (Join-Path $project 'README.md') -Raw -Encoding UTF8
$readmeEn = Get-Content (Join-Path $project 'README.en.md') -Raw -Encoding UTF8
$zhTotal = [regex]::Match($readmeZh, '\u5171\u66ff\u6362 \*\*(\d+) \u5f20\*\*').Groups[1].Value
$enTotal = [regex]::Match($readmeEn, 'replaces \*\*(\d+) cards\*\*').Groups[1].Value
Assert ($zhTotal -eq [string]$expectedCards) "README.md declares $zhTotal cards, expected $expectedCards"
Assert ($enTotal -eq [string]$expectedCards) "README.en.md declares $enTotal cards, expected $expectedCards"
$cards = Json (Join-Path $root 'eng\CardStrings.json')
$zhCards = Json (Join-Path $root 'zhs\CardStrings.json')
foreach ($langCards in @($cards, $zhCards)) {
    $berserk = $langCards.psobject.Properties['${modID}:Berserk'].Value
    Assert (-not ($berserk.DESCRIPTION -match 'Vulnerable|\u6613\u4f24')) 'Berserk must not apply Vulnerable'
    $seeing = $langCards.psobject.Properties['${modID}:Seeing Red'].Value
    Assert ([regex]::Matches($seeing.DESCRIPTION, '\[R\]').Count -eq 3) 'Seeing Red must grant 3 energy'
    $concentrate = $langCards.psobject.Properties['${modID}:Concentrate'].Value
    Assert ([regex]::Matches($concentrate.DESCRIPTION, '\[G\]').Count -eq 2) 'Concentrate must grant 2 energy'
    Assert ([regex]::Matches($concentrate.UPGRADE_DESCRIPTION, '\[G\]').Count -eq 3) 'Concentrate+ must grant 3 energy'
    foreach ($id in @('Die Die Die', 'Envenom', 'Cloak And Dagger')) {
        Assert ($langCards.psobject.Properties['${modID}:' + $id].Value.DESCRIPTION -match '\*(Shiv|\u5c0f\u5200)') "Missing Shiv keyword association: $id"
    }
    Assert ($langCards.psobject.Properties['${modID}:ThirdEye'].Value.DESCRIPTION -match '\*(Insight|\u6d1e\u89c1)') 'Missing Insight keyword association'
}
# The buffs added with Die Die Die and Envenom keep the card name as their title, and Reprogram is a
# Power card now, so it must not advertise Exhaust anywhere. Steam Barrier took its Exhaust away, so
# neither level may mention it either.
$byLang = @{ eng = $cards; zhs = $zhCards }
foreach ($lang in @('eng', 'zhs')) {
    $powers = Json (Join-Path $root "$lang\PowerStrings.json")
    $langCards = $byLang[$lang]
    foreach ($pair in @(@('ShivPoison', 'Envenom'), @('ShivAllEnemies', 'Die Die Die'))) {
        $powerName = $powers.psobject.Properties['${modID}:' + $pair[0]].Value.NAME
        $cardName = $langCards.psobject.Properties['${modID}:' + $pair[1]].Value.NAME
        Assert ($powerName -ceq $cardName) "$lang power title must be the card name: $($pair[0])"
    }
    $reprogram = $langCards.psobject.Properties['${modID}:Reprogram'].Value.DESCRIPTION
    Assert (-not ($reprogram -match 'Exhaust|\u6d88\u8017')) "Reprogram must not advertise Exhaust: $lang"
    $steam = $langCards.psobject.Properties['${modID}:Steam'].Value
    Assert (-not ($steam.DESCRIPTION -match 'Exhaust|\u6d88\u8017')) "Steam Barrier must not Exhaust: $lang"
}
# The fourth round moved the free campfire from Regal Pillow to Tiny House: the reverted relic must
# keep the vanilla text (no mod entry at all), and the reworked one must describe the Rest Site.
foreach ($lang in @('eng', 'zhs')) {
    $relics = Json (Join-Path $root "$lang\RelicStrings.json")
    Assert ($null -eq $relics.psobject.Properties['${modID}:Regal Pillow']) "Regal Pillow must keep the vanilla text: $lang"
    $tiny = $relics.psobject.Properties['${modID}:Tiny House'].Value
    Assert ($tiny.DESCRIPTIONS[0] -match 'Rest Site|\u4f11\u606f\u5904') "Tiny House must grant the free campfire: $lang"
    Assert ($tiny.DESCRIPTIONS[0] -match 'Recall|\u56de\u5fc6') "Tiny House must exclude Recall from the free options: $lang"
}
# Every power exposes its strings as a static field named powerStrings: the power list screens read
# that name by reflection, and a power without it shows an unresolved title. Filtering on a direct
# "extends AbstractPower" would miss indirect subclasses (e.g. WaveOfTheHandStancePower extends the
# vanilla WaveOfTheHandPower), so every file in the folder must declare the field — except the
# DrawPileShuffleListener interface, which is not a power.
foreach ($power in Get-ChildItem (Join-Path $project 'src\main\java\anotherspirerework\powers') -Filter '*.java') {
    if ($power.Name -eq 'DrawPileShuffleListener.java') { continue }
    $text = Get-Content $power.FullName -Raw
    Assert ($text -cmatch 'PowerStrings\s+powerStrings') "$($power.Name) must declare a static powerStrings field"
}


$sources = Get-ChildItem (Join-Path $project 'src\main\java') -Recurse -Filter '*.java'
$required = @('ModTheSpire.json', 'anotherspirerework/AnotherSpireRework.class')
foreach ($name in $list) {
    $file = @($sources | Where-Object {$_.BaseName -ceq $name -and $_.FullName -match '\\cards\\'})
    Assert ($file.Count -eq 1) "Missing/ambiguous card source: $name"
    $text = Get-Content $file[0].FullName -Raw
    $id = [regex]::Match($text, 'String ID = "([^"]+)"').Groups[1].Value
    Assert ($null -ne $cards.psobject.Properties['${modID}:' + $id]) "Missing strings: $id"
}
foreach ($file in $sources) {
    $text = Get-Content $file.FullName -Raw
    Assert (-not ($text -match '\banotherspire\.|\bAnotherSpire\b')) "Stale package: $($file.FullName)"
    # The old relic implementation (wrapper + in-place patches) is gone; no source may point at it.
    Assert (-not ($text -match 'RelicReworkPatch|NewRelicFixes|RareRelicFixes|ReportedRelicFixes|TurnRelicFixes|StrangeSpoonExhaust|TinyHouseCampfirePatch|ReworkedRelic')) "Stale relic implementation reference: $($file.FullName)"
    $relative = $file.FullName.Substring((Join-Path $project 'src\main\java').Length + 1).Replace('\', '/')
    $required += $relative.Replace('.java', '.class')
}
Get-ChildItem (Join-Path $project 'src\main\resources') -Recurse -Filter '*.json' | ForEach-Object {$null = Json $_.FullName}
# A card that swaps in its upgraded text must actually have that text, in both languages:
# a missing UPGRADE_DESCRIPTION would blank the card the moment it is upgraded. Comments are stripped
# first so a card that merely talks about the field is not mistaken for one that reads it.
foreach ($cardSource in Get-ChildItem (Join-Path $project 'src\main\java\anotherspirerework\cards') -Recurse -Filter '*.java') {
    $cardText = (Get-Content $cardSource.FullName -Raw) -replace '(?s)/\*.*?\*/', '' -replace '(?m)//.*$', ''
    if ($cardText -notmatch 'UPGRADE_DESCRIPTION') { continue }
    $upgradeId = [regex]::Match($cardText, 'String ID = "([^"]+)"').Groups[1].Value
    if (-not $upgradeId) { continue }
    foreach ($langCards in @($cards, $zhCards)) {
        $upgradeEntry = $langCards.psobject.Properties['${modID}:' + $upgradeId].Value
        Assert ($null -ne $upgradeEntry -and $null -ne $upgradeEntry.UPGRADE_DESCRIPTION) "Missing UPGRADE_DESCRIPTION: $upgradeId"
    }
}
# A postfix that returns a value is handed the original result as its FIRST parameter, by position
# rather than by name. Declaring the instance first makes the hook return the source object instead
# of the copy, which makes combat cards share their object with the master deck.
foreach ($source in (Get-ChildItem (Join-Path $project 'src\main\java') -Recurse -Filter '*.java')) {
    $sourceText = Get-Content $source.FullName -Raw
    foreach ($hook in [regex]::Matches($sourceText, '@SpirePostfixPatch\s+public\s+static\s+([\w\.<>\[\]]+)\s+(\w+)\s*\(([^)]*)\)')) {
        if ($hook.Groups[1].Value -eq 'void') { continue }
        $firstParam = ($hook.Groups[3].Value -split ',')[0].Trim()
        $paramName = ($firstParam -split '\s+')[-1]
        Assert ($paramName -eq '__result') "$($source.Name): a value returning postfix must declare __result first, found '$firstParam'"
    }
}
# Tiny House leaves Recall out: using it ends the visit, using anything else locks it. The free
# Rest Site lives in the relic class itself now, so the campsite code moved with it.
$tinyHouse = Get-Content (Join-Path $project 'src\main\java\anotherspirerework\relics\TinyHouse.java') -Raw
Assert ($tinyHouse -match 'instanceof RecallOption') 'Tiny House must recognise the Recall option'
Assert ($tinyHouse -match 'recallOption\.usable = false') 'Tiny House must lock Recall once another option is used'
Assert ($tinyHouse -match 'recallOption\.usable = true') 'Tiny House must hand Recall back when the pick is cancelled'
# Astrolabe adds the picked cards to the deck outside combat, so a HEALING card is a valid offer:
# the picker must not filter on that tag (the base game's getAnyColorCard does not filter it either).
$picker = Get-Content (Join-Path $project 'src\main\java\anotherspirerework\effects\ChooseDeckCardsEffect.java') -Raw
Assert ($picker -notmatch 'CardTags\.HEALING') 'Astrolabe must not exclude HEALING cards'

# One class per reworked relic: RelicSwapPatch lists the replacements, and each of them is its own
# file extending the vanilla relic class with its own makeCopy.
$relicSwap = Get-Content (Join-Path $project 'src\main\java\anotherspirerework\patches\RelicSwapPatch.java') -Raw
$relicList = @([regex]::Matches($relicSwap, 'new (\w+)\(\)') | ForEach-Object {$_.Groups[1].Value})
Assert ($relicList.Count -eq 45) 'Expected 45 relic replacements'
Assert (@($relicList | Select-Object -Unique).Count -eq 45) 'Duplicate relic replacement'
$relicSources = Get-ChildItem (Join-Path $project 'src\main\java\anotherspirerework\relics') -Filter '*.java'
foreach ($name in $relicList) {
    $file = @($relicSources | Where-Object {$_.BaseName -ceq $name})
    Assert ($file.Count -eq 1) "Missing/ambiguous relic source: $name"
    $text = Get-Content $file[0].FullName -Raw
    Assert ($text -match 'extends\s+com\.megacrit\.cardcrawl\.relics\.') "$name must extend its vanilla relic class"
    Assert ($text -cmatch 'AbstractRelic\s+makeCopy\s*\(') "$name must override makeCopy"
}

# The reworked content whose hooks are gated on one of the mod's own switches. A file that loses its
# gate silently stops obeying the switch: the player turns the rework off and the hooks keep acting
# on the vanilla object they key on, because they test a vanilla ID or replace a vanilla method
# unconditionally. So every switch keeps an allowlist of source files that must name it, and a new
# hook or a new file belongs in the matching group. The list only proves the reference exists - where
# it sits is what PatchContractTest's call assertions and the in-game checks are for.
$gated = [ordered]@{
    'cards' = @('patches\CardSwapPatch.java', 'patches\BitePatch.java', 'patches\BurnEtherealPatch.java',
            'patches\CardArtLoaderPatch.java', 'patches\CardRarityPatch.java', 'patches\EnergySpentPatch.java',
            'patches\ExhaustTracker.java', 'patches\FlurryOfBlowsPatch.java', 'patches\FreeSkillCardPatch.java',
            'patches\OrbTrackerPatch.java', 'patches\PerfectedStrikePatch.java', 'patches\PowerArtLoaderPatch.java')
    'relics' = @('patches\RelicSwapPatch.java', 'patches\ShopRelicPatch.java', 'patches\RelicTierPatch.java',
            'util\RelicChecks.java', 'relics\FrozenEye.java', 'relics\TinyHouse.java',
            'relics\HandDrill.java', 'relics\GoldenEye.java', 'relics\BustedCrown.java',
            'relics\PrayerWheel.java', 'relics\CallingBell.java', 'relics\MedicalKit.java',
            'relics\BlueCandle.java', 'relics\BlackStar.java', 'relics\Sozu.java',
            'relics\NlothsGift.java', 'relics\Courier.java', 'relics\PrismaticShard.java',
            'relics\SneckoEye.java', 'relics\StrangeSpoon.java')
    'bugFixes' = @('patches\RetainedCardFadeInPatch.java', 'patches\SmoothReturnToHandPatch.java',
            'patches\ColorlessSkipPatch.java', 'patches\IndignationStancePatch.java')
    'caps' = @('patches\NoBlockCapPatch.java', 'patches\NoEnergyCapPatch.java',
            'patches\NoPowerCapPatch.java', 'patches\TriplePoisonSaturatePatch.java')
    'shopPrice' = @('patches\ShopPricePatch.java')
    'actFourBlock' = @('patches\ActFourRelicBlockPatch.java')
    'neow' = @('patches\NeowRewardPatch.java')
    'content' = @('patches\SlyPatch.java', 'patches\ShivPatch.java', 'patches\ShivMasteryPatch.java',
            'patches\ShivCreationPatch.java', 'patches\ShivDescriptionPatch.java',
            'patches\MarkAttackPatch.java', 'patches\SadisticNaturePatch.java',
            'patches\ShuffleTriggerPatch.java')
}
# The entry point carries more than one switch: its per-frame pass ticks the relic hooks, the card
# half and the derived content pair, and the post-draw pass serves both halves. One file, several
# expected keys - each of them has to be there.
$gatedMany = [ordered]@{
    'AnotherSpireRework.java' = @('relics', 'cards', 'content')
}
$gatedFiles = @{}
foreach ($key in $gated.Keys) {
    foreach ($relative in $gated[$key]) {
        $path = Join-Path $project "src\main\java\anotherspirerework\$relative"
        Assert (Test-Path -LiteralPath $path) "Missing gated source: $relative (it must gate on Config.$key())"
        $gatedText = Get-Content -LiteralPath $path -Raw
        Assert ($gatedText -cmatch ('Config\.' + $key + '\(\)')) "$relative must gate on Config.$key(), otherwise the switch does nothing for it"
        $gatedFiles[$relative] = $true
    }
}
foreach ($relative in $gatedMany.Keys) {
    $path = Join-Path $project "src\main\java\anotherspirerework\$relative"
    Assert (Test-Path -LiteralPath $path) "Missing gated source: $relative"
    $gatedText = Get-Content -LiteralPath $path -Raw
    foreach ($key in $gatedMany[$relative]) {
        Assert ($gatedText -cmatch ('Config\.' + $key + '\(\)')) "$relative must gate on Config.$key(), otherwise the switch does nothing for it"
    }
    $gatedFiles[$relative] = $true
}
Write-Output "Switch gating: $($gated.Keys.Count) switches, $($gatedFiles.Count) files reference their own switch"

# The Neow relics: the catalog is the single source of both the ids and the factories, so the strings
# and the icons are checked against it instead of against a second hand-written list.
$neowCatalog = Get-Content (Join-Path $project 'src\main\java\anotherspirerework\relics\neow\NeowRelicCatalog.java') -Raw
$neowRelicIds = @([regex]::Matches($neowCatalog, 'public static final String \w+ = "(neow_[a-z_]+)";') | ForEach-Object {$_.Groups[1].Value})
Assert ($neowRelicIds.Count -eq 21) "Expected 21 Neow relic ids, found $($neowRelicIds.Count)"
Assert (@($neowRelicIds | Select-Object -Unique).Count -eq 21) 'Duplicate Neow relic id'
Assert (@([regex]::Matches($neowCatalog, 'FACTORIES\.put\(')).Count -eq 21) 'Every Neow relic id needs a factory entry'
foreach ($lang in @('eng', 'zhs')) {
    $langRelics = Json (Join-Path $root "$lang\RelicStrings.json")
    foreach ($neowId in $neowRelicIds) {
        $neowEntry = $langRelics.psobject.Properties['${modID}:' + $neowId]
        Assert ($null -ne $neowEntry) "Missing Neow relic strings: $neowId ($lang)"
        Assert (-not [string]::IsNullOrWhiteSpace(@($neowEntry.Value.DESCRIPTIONS)[0])) "Empty Neow relic description: $neowId ($lang)"
    }
    $flaskLines = @($langRelics.psobject.Properties['${modID}:neow_pos_flasks'].Value.DESCRIPTIONS)
    Assert ($flaskLines.Count -ge 2 -and -not [string]::IsNullOrWhiteSpace($flaskLines[1])) "neow_pos_flasks needs a second description line as its reward-screen header ($lang)"
}
Write-Output "Neow relics: $($neowRelicIds.Count) ids, RelicStrings present in both languages, potion header present"

# Card art must be one of the two sizes the game draws in: the 250x190 face and the 500x380
# zoomed view. Anything else would be stretched in a way the artist did not intend.
Add-Type -AssemblyName System.Drawing
$artRoot = Join-Path $project 'src\main\resources\anotherspirerework\images'
$knownArtNames = @{}
foreach ($cardSource in Get-ChildItem (Join-Path $project 'src\main\java\anotherspirerework\cards') -Recurse -Filter '*.java') {
    $cardText = Get-Content $cardSource.FullName -Raw
    $cardId = [regex]::Match($cardText, 'String ID = "([^"]+)"').Groups[1].Value
    $asset = [regex]::Match($cardText, 'super\([^,]+,[^,]+, *"([^"]+)"').Groups[1].Value
    if (-not $cardId -or -not $asset) { continue }
    foreach ($alias in @($cardId.Replace(' ', ''), $asset.Replace('/', '_'), ($asset -split '/')[-1])) {
        $knownArtNames[$alias] = $cardSource.BaseName
    }
}
foreach ($image in Get-ChildItem $artRoot -Recurse -Filter '*.png') {
    # Not card faces: the badge/missing fallbacks and the 64x64 Omega reward icon (ART_ASSETS.md).
    if ($image.BaseName -in @('badge', 'missing', 'omega_reward')) { continue }
    # Power icons live in their own sub folder and have their own size rules below.
    if ($image.DirectoryName -like '*\powers') { continue }
    # Relic icons live under images\relics and have their own size rule below.
    if ($image.DirectoryName -like '*\images\relics' -or $image.DirectoryName -like '*\images\relics\*') { continue }
    $bitmap = [System.Drawing.Image]::FromFile($image.FullName)
    try {
        $size = "$($bitmap.Width)x$($bitmap.Height)"
        Assert ($size -eq '250x190' -or $size -eq '500x380') "Card art must be 250x190 or 500x380: $($image.Name) is $size"
    } finally { $bitmap.Dispose() }
    $alias = $image.BaseName -replace '_p$', ''
    if (-not $knownArtNames.ContainsKey($alias)) {
        Write-Warning "Card art is ignored, no card in this mod looks for '$alias': $($image.Name)"
    } elseif ($knownArtNames.Count -gt 0) {
        Write-Output "Card art '$($image.Name)' -> $($knownArtNames[$alias])"
    }
}
# Power icons: dropped into images/powers as <power>_48.png and <power>_128.png. The prefix has to
# name one of this mod's own powers, and the file size has to match the suffix, because the game
# draws each of the two icons at a fixed scale.
$powerNames = @{}
foreach ($powerSource in Get-ChildItem (Join-Path $project 'src\main\java\anotherspirerework\powers') -Filter '*.java') {
    $powerText = Get-Content $powerSource.FullName -Raw
    foreach ($match in [regex]::Matches($powerText, 'makeID\("([^"]+)"\)')) { $powerNames[$match.Groups[1].Value] = $powerSource.BaseName }
    if ($powerText -match 'POWER_ID') { $powerNames[$powerSource.BaseName] = $powerSource.BaseName }
}
$powerArtRoot = Join-Path $artRoot 'powers'
if (Test-Path $powerArtRoot) {
    foreach ($image in Get-ChildItem $powerArtRoot -Filter '*.png') {
        $bitmap = [System.Drawing.Image]::FromFile($image.FullName)
        try {
            Assert ($bitmap.Width -eq $bitmap.Height) "Power art must be square: $($image.Name)"
            if ($image.BaseName -notmatch '^(?<name>.+)_(?<size>48|128)$') {
                Write-Warning "Power art is ignored, the name must end in _48 or _128: $($image.Name)"
                continue
            }
            Assert ($bitmap.Width -eq [int]$Matches['size']) "Power art size must match its name: $($image.Name)"
            if (-not $powerNames.ContainsKey($Matches['name'])) {
                Write-Warning "Power art is ignored, no power in this mod is called '$($Matches['name'])': $($image.Name)"
            } else {
                Write-Output "Power art '$($image.Name)' -> $($powerNames[$Matches['name']])"
            }
        } finally { $bitmap.Dispose() }
    }
}
# Relic icons: one 128x128 png per Neow relic, named after its local id, plus the placeholder the
# game falls back to when a relic icon is missing. The list of ids comes from the catalog above, and
# the game draws the icons square at that size.
$relicArtRoot = Join-Path $artRoot 'relics\neow'
if (Test-Path $relicArtRoot) {
    foreach ($image in Get-ChildItem $relicArtRoot -Filter '*.png') {
        $bitmap = [System.Drawing.Image]::FromFile($image.FullName)
        try {
            Assert ($bitmap.Width -eq 128 -and $bitmap.Height -eq 128) "Relic art must be 128x128: $($image.Name) is $($bitmap.Width)x$($bitmap.Height)"
        } finally { $bitmap.Dispose() }
        if ($image.BaseName -ne 'placeholder' -and $neowRelicIds -notcontains $image.BaseName) {
            Write-Warning "Relic art is ignored, no Neow relic is called '$($image.BaseName)': $($image.Name)"
        }
    }
}
if ($CheckJar) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $jar = [IO.Compression.ZipFile]::OpenRead((Join-Path $project 'target\anotherspire.jar'))
    try {
        $names = @($jar.Entries | ForEach-Object {$_.FullName})
        foreach ($entry in $required) { Assert ($names -contains $entry) "Missing JAR entry: $entry" }
        foreach ($entry in ($jar.Entries | Where-Object {$_.FullName.EndsWith('.json')})) {
            $reader = New-Object IO.StreamReader($entry.Open())
            try {
                $text = $reader.ReadToEnd()
                Assert (-not ($text.Contains('${') -or $text.Contains('!(project.description)'))) "Unfiltered JSON: $($entry.FullName)"
                $null = $text | ConvertFrom-Json
            } finally { $reader.Dispose() }
        }
    } finally { $jar.Dispose() }
}
if ($CheckJar) {
    Write-Output 'PASS: JSON, bilingual fields/tokens, 147 unique replacements, localization coverage, source references and JAR checks.'
} else {
    Write-Output 'PASS: JSON, bilingual fields/tokens, 147 unique replacements, localization coverage and source references.'
}