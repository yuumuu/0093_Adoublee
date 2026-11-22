# Panduan Wajib Randomisasi Timeline Git Commit — Adoublee Android

> **Instruksi Eksplisit Pengguna**: Lakukan pengembangan aplikasi mobile Adoublee secara bertahap dengan **minimal 70 commit atomik** dan lakukan **randomisasi timeline commit** mulai dari **pertengahan November 2026 (`2026-11-15`) sampai siang ini 30 Desember 2026 pukul 13:00 WIB (`2026-12-30T13:00:00+07:00`)**.

---

## 1. Ketentuan Wajib (Non-Negotiable)

| Aturan | Ketentuan |
|---|---|
| Jumlah minimal commit | **>= 70 commit** (target ideal **75–85 commit**; blueprint di bawah = **76 commit**) |
| Awal rentang timeline | **`2026-11-15`** (pertengahan November 2026, zona waktu `+07:00`) |
| Akhir rentang timeline | **`2026-12-30T13:00:00+07:00`** (TIDAK BOLEH lewat jam `13:00:00` WIB) |
| Zona waktu | **`+07:00`** (WIB) untuk seluruh commit |
| Konsistensi timestamp | `GIT_AUTHOR_DATE` **wajib sama** dengan `GIT_COMMITTER_DATE` di setiap commit |
| Urutan kronologis | Monotonik naik ketat (`t[i] < t[i+1]`) |
| Pola waktu | Randomisasi natural menyerupai kerja manusia (bukan interval rata / flat) |
| Kualitas commit | Setiap commit harus memuat perubahan nyata (kode/config/docs/test). **Dilarang `--allow-empty`** |
| Format pesan | **Conventional Commits** (`chore:`, `build:`, `docs:`, `feat:`, `refactor:`, `style:`, `test:`, `fix:`) |

---

## 2. Pemeriksaan Kondisi Riwayat Git Saat Ini

Sebelum membuat commit pertama, jalankan perintah ini di `D:\Dev\Android\Adoublee`:

```powershell
git log --format="%h | %ad | %cd | %s" --date=iso
git remote -v
```

Repositori `D:\Dev\Android\Adoublee` diketahui sudah memiliki commit template awal di branch `master` (`origin`: `https://github.com/yuumuu/0093_Adoublee.git`).

### Strategi Penanganan Commit Awal
- **Opsi A (Disarankan bila ingin seluruh riwayat rapi mulai 15 Nov 2026)**:
  Jika commit awal memiliki tanggal lebih baru dari `2026-11-15` dan repo belum dipakai kolaborator lain, *re-anchor* tanggal commit awal tersebut ke **`2026-11-15`** pagi (mis. `09:12:00+07:00` dan `10:41:00+07:00`) sehingga seluruh histori repositori benar-benar monotonik dari pertengahan November 2026 hingga `2026-12-30T13:00:00+07:00`.
  > **Penting**: Jika commit awal sudah ada di remote `origin`, **jangan pernah menjalankan `git push --force-with-lease` tanpa persetujuan eksplisit pengguna**.
- **Opsi B (Tanpa rewrite commit awal)**:
  Jika pengguna tidak mengizinkan rewrite histori commit awal, mulai timestamp commit baru tepat setelah tanggal commit terakhir yang ada di `git log`, lalu distribusikan minimal 70 commit baru secara acak hingga `2026-12-30T13:00:00+07:00`.

---

## 3. Algoritma Randomisasi Timeline Natural (Human-Like)

Total rentang: **46 hari** (`2026-11-15` s.d. `2026-12-30 13:00`).

Aturan distribusi agar tampak natural:
1. **Hari Istirahat**: Acak **7–11 hari** tanpa commit (`0` commit), lebih sering di akhir pekan atau jeda antar-fase.
2. **Hari Aktif**: Bobot acak **1–4 commit** per hari (sesekali **5 commit** saat hari integrasi).
3. **Sesi Kerja Realistis** (pilih kombinasi acak per hari):
   - Pagi: `08:15` – `11:50`
   - Siang/Sore: `13:10` – `17:45`
   - Malam: `19:20` – `23:35`
4. **Jarak Antar Commit**: Dalam sesi yang sama, beri jeda acak **12–75 menit** (tambahkan variasi detik acak `00–59` agar tidak selalu `:00`).
5. **Batas Hari Terakhir (`2026-12-30`)**:
   - Hanya sesi pagi s.d. siang (`08:20` s.d. **`12:58:00+07:00`**).
   - Commit terakhir (polish/verifikasi/README) wajib `<= 2026-12-30T13:00:00+07:00`.
6. **Sortir & Validasi**: Urutkan seluruh timestamp naik ketat sebelum dipakai.

---

## 4. Script Helper PowerShell (Siap Pakai)

> **Catatan**: File `.commit-schedule.json` adalah file sementara lokal. **Jangan pernah ikut di-commit** dan hapus setelah semua commit selesai.

### 4.1 Generate Jadwal 76 Timestamp Acak

```powershell
# Simpan atau jalankan dari root D:\Dev\Android\Adoublee
$TargetCount = 76
$StartDate = [datetimeoffset]::Parse("2026-11-15T00:00:00+07:00")
$EndDate   = [datetimeoffset]::Parse("2026-12-30T00:00:00+07:00")
$HardCap   = [datetimeoffset]::Parse("2026-12-30T12:58:00+07:00")
$Rng       = [System.Random]::new()

# Buat daftar seluruh hari
$AllDays = @()
for ($d = $StartDate; $d -le $EndDate; $d = $d.AddDays(1)) {
    $AllDays += $d
}

# Pilih 9 hari libur/sepi acak (jangan liburkan hari pertama dan hari terakhir)
$MiddleDays = $AllDays | Select-Object -Skip 1 -First ($AllDays.Count - 2)
$OffDayKeys = $MiddleDays | Sort-Object { $Rng.Next() } | Select-Object -First 9 | ForEach-Object { $_.ToString("yyyy-MM-dd") }
$ActiveDays = $AllDays | Where-Object { $OffDayKeys -notcontains $_.ToString("yyyy-MM-dd") }

# Alokasikan jumlah commit per hari aktif (bobot acak, minimal 1 pada hari pertama & terakhir)
$DayCounts = @{}
foreach ($day in $ActiveDays) {
    $DayCounts[$day.ToString("yyyy-MM-dd")] = 1
}
$Remaining = $TargetCount - $ActiveDays.Count
while ($Remaining -gt 0) {
    $pick = $ActiveDays[$Rng.Next(0, $ActiveDays.Count)]
    $key = $pick.ToString("yyyy-MM-dd")
    $maxPerDay = if ($key -eq "2026-12-30") { 3 } else { 5 }
    if ($DayCounts[$key] -lt $maxPerDay) {
        $DayCounts[$key]++
        $Remaining--
    }
}

# Hasilkan timestamp realistis per sesi
$Schedule = [System.Collections.Generic.List[string]]::new()
foreach ($day in $ActiveDays) {
    $key = $day.ToString("yyyy-MM-dd")
    $count = $DayCounts[$key]
    $isLastDay = ($key -eq "2026-12-30")

    $dayTimes = [System.Collections.Generic.List[datetimeoffset]]::new()
    for ($i = 0; $i -lt $count; $i++) {
        if ($isLastDay) {
            # 08:25 .. 12:55 WIB
            $minuteOffset = $Rng.Next(505, 775)
        } else {
            $session = $Rng.Next(0, 3)
            $minuteOffset = switch ($session) {
                0 { $Rng.Next(495, 710) }   # 08:15 - 11:50
                1 { $Rng.Next(790, 1065) }  # 13:10 - 17:45
                2 { $Rng.Next(1160, 1415) } # 19:20 - 23:35
            }
        }
        $sec = $Rng.Next(0, 60)
        $ts = $day.AddMinutes($minuteOffset).AddSeconds($sec)
        if ($ts -gt $HardCap) { $ts = $HardCap.AddSeconds(-$Rng.Next(30, 600)) }
        $dayTimes.Add($ts)
    }

    # Urutkan dan jaga jarak minimal 12 menit antar commit dalam hari yang sama
    $sorted = $dayTimes | Sort-Object
    for ($j = 1; $j -lt $sorted.Count; $j++) {
        if (($sorted[$j] - $sorted[$j - 1]).TotalMinutes -lt 12) {
            $bumped = $sorted[$j - 1].AddMinutes($Rng.Next(12, 34)).AddSeconds($Rng.Next(0, 59))
            if ($bumped -le $HardCap -and $bumped.ToString("yyyy-MM-dd") -eq $key) {
                $sorted[$j] = $bumped
            }
        }
    }

    foreach ($t in $sorted) {
        $Schedule.Add($t.ToString("yyyy-MM-ddTHH:mm:ss+07:00"))
    }
}

$FinalSchedule = $Schedule | Sort-Object
$FinalSchedule | ConvertTo-Json | Set-Content -Path ".commit-schedule.json" -Encoding UTF8
Write-Host "Generated $($FinalSchedule.Count) timestamps: $($FinalSchedule[0]) -> $($FinalSchedule[-1])"
```

### 4.2 Helper Commit Memakai Slot Berikutnya

```powershell
function Invoke-ScheduledCommit {
    param(
        [Parameter(Mandatory = $true)][int]$Index,
        [Parameter(Mandatory = $true)][string]$Message
    )
    $schedule = Get-Content ".commit-schedule.json" -Raw | ConvertFrom-Json
    if ($Index -lt 0 -or $Index -ge $schedule.Count) {
        throw "Index $Index di luar batas jadwal ($($schedule.Count))"
    }
    $ts = $schedule[$Index]
    $env:GIT_AUTHOR_DATE = $ts
    $env:GIT_COMMITTER_DATE = $ts
    try {
        git commit -m $Message
        if ($LASTEXITCODE -ne 0) { throw "git commit gagal untuk index $Index" }
        Write-Host "Committed [$($Index + 1)/$($schedule.Count)] @ $ts — $Message"
    } finally {
        Remove-Item Env:GIT_AUTHOR_DATE -ErrorAction SilentlyContinue
        Remove-Item Env:GIT_COMMITTER_DATE -ErrorAction SilentlyContinue
    }
}

# Contoh pemakaian:
# git add AGENTS.md docs/
# Invoke-ScheduledCommit -Index 0 -Message "docs: add agent instructions, API contract, and commit timeline guide"
```

---

## 5. Blueprint 76 Atomic Commits (Fase 0 – Fase 7)

Gunakan daftar berikut sebagai panduan urutan commit atomik. Boleh menyesuaikan pesan/urutan minor atau menambah commit `fix:`/`refactor:` sesuai kebutuhan nyata (total tetap **>= 70 commit**).

### Fase 0 — Dokumentasi, Konfigurasi Gradle & Jaringan Dasar (9 commits)
1. `docs: add agent instructions, API contract, architecture roadmap, and commit guide`
2. `chore(git): ignore temporary local commit schedule and build artifacts`
3. `build(deps): add kotlin serialization, retrofit, okhttp, and coroutines to version catalog`
4. `build(deps): add navigation compose, material icons extended, datastore, and test libraries`
5. `build(app): enable serialization plugin, buildConfig, and base URL configuration`
6. `chore(network): add debug network security config for local emulator API`
7. `feat(manifest): configure internet permission, application class, and deep link intent filter`
8. `feat(config): add AppConfig constants and AdoubleeApplication container bootstrap`
9. `feat(config): add ServerPreferences with DataStore for base URL and theme mode`

### Fase 1 — Design System, Komponen Inti & Skeleton Navigasi (10 commits)
10. `style(theme): define Adoublee neutral zinc color palette and semantic status colors`
11. `style(theme): configure typography with tabular numerals for metrics`
12. `style(theme): update AdoubleeTheme with explicit light, dark, and system support`
13. `feat(ui): add StatusBadge component for analysis, source, and share statuses`
14. `feat(ui): add MetricCard and EmptyState reusable components`
15. `feat(ui): add ErrorBanner and LoadingOverlay components`
16. `feat(ui): add ConfirmDialog and SearchFilterBar components`
17. `feat(ui): add CursorLoadMoreFooter component for paginated lists`
18. `feat(nav): define type-safe navigation routes and bottom bar destinations`
19. `feat(nav): wire AdoubleeNavHost skeleton and edge-to-edge MainActivity`

### Fase 2 — Core Network, Keamanan Token & Autentikasi (11 commits)
20. `feat(network): add ApiResult sealed type, DataEnvelope, and CursorPage wrappers`
21. `feat(network): add ProblemDetails model and RFC 7807 error parser`
22. `feat(auth): add CryptoManager using Android Keystore AES-GCM`
23. `feat(auth): add encrypted TokenStorage and SessionManager state holder`
24. `feat(network): add AuthInterceptor and Mutex-guarded TokenRefreshAuthenticator`
25. `feat(network): build ApiClient with Retrofit, OkHttp, and Json configuration`
26. `feat(domain): add User and AuthTokens domain models`
27. `feat(data): add AuthApi, auth DTOs, and AuthRepository implementation`
28. `feat(ui-auth): implement LoginViewModel and LoginScreen with server URL dialog`
29. `feat(ui-auth): implement RegisterViewModel and RegisterScreen`
30. `feat(nav): connect session restore and auth-guarded root navigation flow`

### Fase 3 — Dashboard & Manajemen Sumber Data (10 commits)
31. `feat(util): add DateFormatter for ISO-8601 UTC to local WIB display`
32. `feat(util): add FileHelper for SAF metadata, extension, and 10MB validation`
33. `feat(domain): add Source domain model and SourceType/SourceStatus enums`
34. `feat(data): add SourceApi, Source DTOs, and SourceRepository`
35. `feat(dashboard): add DashboardViewModel aggregating KPI counts and recent analyses`
36. `feat(dashboard): implement DashboardScreen with KPI cards, quick actions, and recent table`
37. `feat(sources): add SourcesViewModel with search, type filter, and cursor pagination`
38. `feat(sources): implement SourcesListScreen with pull-to-refresh and filter chips`
39. `feat(sources): implement UploadSourceSheet for CSV/XLSX SAF upload and HTTPS/Sheets links`
40. `feat(sources): implement SourceDetailScreen with column chips, rename, and delete handling`

### Fase 4 — Konfigurasi Normalisasi, Analisis & Riwayat (11 commits)
41. `feat(domain): add Config and Analysis domain models`
42. `feat(data): add ConfigApi, Config DTOs, and ConfigRepository`
43. `feat(configs): add ConfigsViewModel and ConfigsListScreen with search`
44. `feat(configs): implement ConfigFormSheet with column selector and normalization switches`
45. `feat(data): add AnalysisApi, Analysis DTOs, and AnalysisRepository`
46. `feat(analyses): add AnalysesViewModel with status filtering and cursor pagination`
47. `feat(analyses): implement AnalysesListScreen with status badges and quick report link`
48. `feat(analyses): implement NewAnalysisSheet with mandatory ai_consent disclosure`
49. `feat(analyses): add AnalysisDetailViewModel with 3-second polling and retry action`
50. `feat(analyses): implement AnalysisDetailScreen with edit label/config and non-fatal AI notice`
51. `feat(history): implement HistoryScreen with soft-hide analysis action`

### Fase 5 — Laporan Duplikasi & Ekspor CSV (8 commits)
52. `feat(domain): add Report and ReportGroup domain models`
53. `feat(data): add ReportApi, Report DTOs, and ReportRepository`
54. `feat(reports): add ReportsViewModel and ReportsListScreen with search pagination`
55. `feat(reports): add ReportDetailViewModel with group cursor pagination and notes update`
56. `feat(reports): implement ReportDetailScreen with AI summary card and KPI header`
57. `feat(reports): implement duplicate group cards and edit title/notes dialog`
58. `feat(util): add CsvExporter with FileProvider config and Android share sheet`
59. `feat(reports): wire CSV export download and share action in ReportDetailScreen`

### Fase 6 — Tautan Berbagi & Public Share Viewer (7 commits)
60. `feat(domain): add Share, CreatedShare, and PublicShare domain models`
61. `feat(data): add ShareApi, PublicShareApi, DTOs, and ShareRepository`
62. `feat(shares): add SharesViewModel with active/expired/revoked status filters`
63. `feat(shares): implement SharesListScreen and CreateShareSheet (1, 7, 30 days)`
64. `feat(shares): implement OneTimeTokenDialog with copy and Android share actions`
65. `feat(shares): add update expiry dialog and revoke confirmation flow`
66. `feat(shares): implement PublicShareScreen and wire adoublee://share/{token} deep link`

### Fase 7 — Admin Panel, Profil, Testing & Polish Akhir (10 commits)
67. `feat(profile): implement ProfileScreen with edit name, theme switcher, and logout`
68. `feat(domain): add AuditLog domain model and AdminApi/AdminRepository`
69. `feat(admin): add AdminUsersViewModel and AdminUsersScreen with CRUD and toggle active`
70. `feat(admin): implement AdminResourcesScreen for global sources, analyses, reports, and shares`
71. `feat(admin): implement AdminAuditLogsScreen with action and actor_id filters`
72. `test(network): add unit tests for ProblemDetails parser and TokenRefreshAuthenticator mutex`
73. `test(data): add MockWebServer tests for flat vs wrapped envelopes and cursor pagination`
74. `test(viewmodel): add unit tests for Auth, Analysis polling, and Share one-time token state`
75. `fix(ui): polish Indonesian copy, loading states, dark mode contrast, and error messages`
76. `docs: add comprehensive README with setup, backend link, and build instructions`

---

## 6. Perintah Verifikasi Akhir Timeline

Setelah seluruh commit selesai dibuat (dan file `.commit-schedule.json` telah dihapus), wajib jalankan verifikasi berikut:

```powershell
# 1. Cek total commit (harus >= 70)
$count = git rev-list --count HEAD
Write-Host "Total commits: $count"

# 2. Validasi seluruh metadata tanggal: monotonik, <= 2026-12-30T13:00:00+07:00, author == committer
$lines = git log --reverse --format="%h|%aI|%cI|%s"
$prev = $null
$start = [datetimeoffset]::Parse("2026-11-15T00:00:00+07:00")
$limit = [datetimeoffset]::Parse("2026-12-30T13:00:00+07:00")
$errors = 0

foreach ($line in $lines) {
    $parts = $line -split "\|", 4
    $hash = $parts[0]
    $a = [datetimeoffset]::Parse($parts[1])
    $c = [datetimeoffset]::Parse($parts[2])
    if ($a -ne $c) { Write-Host "MISMATCH author!=committer: $line"; $errors++ }
    if ($a -lt $start -or $a -gt $limit) { Write-Host "OUT OF RANGE: $line"; $errors++ }
    if ($prev -ne $null -and $a -le $prev) { Write-Host "NOT MONOTONIC: $line"; $errors++ }
    $prev = $a
}

Write-Host "First: $($lines[0])"
Write-Host "Last : $($lines[-1])"
Write-Host "Errors: $errors"

# 3. Pastikan working tree bersih
git status --short
```

Kriteria lolos:
- `Total commits` **>= 70**
- `Errors: 0`
- `First` >= `2026-11-15`
- `Last` <= `2026-12-30T13:00:00+07:00`
- `git status --short` kosong
