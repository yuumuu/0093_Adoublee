# AGENTS.md — Panduan Utama AI Agent (Adoublee Android App)

> Dokumen ini adalah titik masuk wajib (*entry point*) bagi setiap AI Agent yang melanjutkan pengembangan aplikasi mobile **Adoublee** di `D:\Dev\Android\Adoublee`. Baca seluruh dokumen referensi di bawah sebelum menulis kode atau membuat commit pertama.

---

## 1. Identitas & Tujuan Proyek

**Adoublee Android App** adalah aplikasi *client* mobile resmi (Kotlin + Jetpack Compose + Material 3) untuk **Adoublee REST API** (`D:\Dev\PHP\Laravel\0093-api-adoublee`).

Tujuan utama sistem Adoublee:
- Mendeteksi duplikasi data tabular dari unggahan berkas **CSV / XLSX** maupun tautan **HTTPS / Google Sheets**.
- Menyediakan normalisasi kolom kunci (`normalize_case`, `normalize_trim`) melalui konfigurasi yang dapat dipakai ulang (*reusable config*).
- Menjalankan proses analisis duplikasi secara asinkron (*background queue job* `ProcessAnalysis`) dengan opsi ringkasan **AI opsional** (OpenAI / Gemini, maksimal 20 baris sampel, membutuhkan persetujuan eksplisit `ai_consent = true`).
- Menyajikan laporan hasil deteksi duplikasi lengkap (statistik, ringkasan AI, grup baris duplikat, catatan pengguna, dan ekspor **CSV**).
- Memungkinkan berbagi laporan secara aman melalui tautan publik berbasis token sekali tampil (*one-time plain token*, disimpan sebagai hash SHA-256) dengan masa berlaku `1`, `7`, atau `30` hari dan fitur pencabutan (*revoke*).
- Menyediakan panel **Admin** terintegrasi (khusus `role = "admin"`) untuk mengelola pengguna, memantau sumber/analisis/laporan/share lintas pengguna, dan memeriksa *audit log*.

---

## 2. Status Repositori Saat Ini

| Properti | Nilai |
|---|---|
| Direktori Mobile | `D:\Dev\Android\Adoublee` |
| Remote Git (`origin`) | `https://github.com/yuumuu/0093_Adoublee.git` |
| Branch Utama | `master` |
| Identitas Author | `yuumuu <haidar.alhazen93@gmail.com>` |
| Package / Application ID | `com.example.adoublee` |
| Kondisi Kode Awal | Template awal Jetpack Compose (`MainActivity.kt` + `ui/theme/*`) |
| Versi Toolchain | Kotlin `2.2.10`, AGP `9.5.3`, Compose BOM `2026.02.01`, Java `11` |
| SDK Target | `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37` |
| Referensi Backend | `D:\Dev\PHP\Laravel\0093-api-adoublee` (Laravel 13 + Livewire 4 + REST API `/api/v1`) |
| Spesifikasi OpenAPI | `D:\Dev\PHP\Laravel\0093-api-adoublee\openapi.yaml` |

> **Catatan**: Riwayat awal repo saat ini baru berisi commit setup template Jetpack Compose. Sebelum menjalankan strategi commit baru, periksa terlebih dahulu output `git log --format="%h %ad %cd %s" --date=iso`.

---

## 3. Peta Dokumentasi Wajib Baca

Baca ketiga dokumen berikut secara berurutan sebelum mulai mengimplementasikan fitur:

1. [`docs/BACKEND_API_CONTRACT.md`](docs/BACKEND_API_CONTRACT.md)
   Kontrak API `/api/v1` aktual hasil inspeksi langsung kode Laravel (bukan hanya `openapi.yaml`). Memuat perbedaan kritis response *flat JSON* vs `{ "data": ... }` vs *Laravel CursorPaginator*, format error RFC 7807, aturan keamanan JWT & refresh token rotation, batas unggahan, serta daftar lengkap endpoint User & Admin.
2. [`docs/MOBILE_ARCHITECTURE_AND_ROADMAP.md`](docs/MOBILE_ARCHITECTURE_AND_ROADMAP.md)
   Arah arsitektur target (Clean Architecture ringan + MVVM + manual DI `AppContainer` yang stabil di AGP `9.5.3`), rekomendasi dependensi di `libs.versions.toml`, struktur paket, desain sistem UI selaras web Laravel (Light & Dark mode), spesifikasi fitur & alur UX setiap layar, serta roadmap 8 fase.
3. [`docs/GIT_COMMIT_TIMELINE_GUIDE.md`](docs/GIT_COMMIT_TIMELINE_GUIDE.md)
   **Panduan WAJIB** randomisasi timeline Git commit: minimal 70 commit atomik (target blueprint 76 commit) dalam rentang **15 November 2026 (`2026-11-15`) s.d. 30 Desember 2026 pukul 13:00 WIB (`2026-12-30T13:00:00+07:00`)**, lengkap dengan skrip helper PowerShell dan checklist verifikasi akhir.

---

## 4. Aturan Wajib Pengerjaan untuk AI Agent

### A. Kontrak API & Keamanan
1. **Patuhi kontrak API aktual**, bukan asumsi OpenAPI. Perhatikan khusus:
   - Endpoint `POST /sources`, `POST /configs`, `POST /analyses`, `POST /analyses/{id}/retry`, `POST /shares`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/register`, `GET /public/shares/{token}`, dan `POST /admin/users` mengembalikan **flat JSON** (tanpa wrapper `data`).
   - Endpoint `GET/PATCH` satuan (dan `revoke`/`toggle-active`) mengembalikan **wrapped `{ "data": ... }`**.
   - Semua endpoint *list* menggunakan struktur **Laravel `CursorPaginator`** di top-level (`data`, `next_cursor`, `prev_cursor`, `per_page`, dll.).
2. **Lindungi rotasi refresh token (*single-use*)** dengan `Mutex` atau `synchronized` lock di OkHttp `Authenticator`. Jika beberapa permintaan API menerima `401` secara bersamaan, hanya **satu** panggilan `POST /auth/refresh` yang boleh dieksekusi; permintaan lain harus memakai access token hasil refresh terbaru agar refresh token tidak hangus.
3. **Wajib tangani error RFC 7807** (`application/problem+json`) dengan membaca `detail` (fallback ke `title`).
4. **Simpan token secara aman** (DataStore terenkripsi AES-GCM berbasis Android Keystore), jangan pernah log token JWT atau refresh token pada build produksi.
5. **Tutup risiko kepemilikan & AI consent**:
   - Pada form pembuatan analisis, tampilkan *consent* eksplisit (`ai_consent`) dengan penjelasan bahwa maksimal 20 baris sampel dikirim ke penyedia AI. Backend menolak request dengan `422` jika `ai_consent` tidak bernilai `true`.
   - Pada layar pembuatan share, tampilkan token/URL *one-time* dalam modal/bottom sheet khusus karena backend hanya mengembalikan `token` plain sekali saat `POST /shares`.

### B. Bahasa, UX & Kualitas Kode
1. **Seluruh teks UI, label, empty state, dan pesan error pengguna wajib menggunakan Bahasa Indonesia** yang ramah, jelas, dan konsisten dengan aplikasi web Adoublee.
2. **Jangan mengubah kode di repo backend** (`D:\Dev\PHP\Laravel\0093-api-adoublee`) kecuali diminta secara eksplisit oleh pengguna.
3. **Pastikan proyek selalu bisa dikompilasi dan diuji** secara berkala di akhir setiap fase:
   - `./gradlew.bat :app:compileDebugKotlin`
   - `./gradlew.bat testDebugUnitTest`
4. Gunakan *preview* Compose (`@Preview`) dan pemisahan layar *stateless* + `UiState` + `ViewModel` untuk menjaga keterbacaan dan kemudahan pengujian.

### C. ATURAN WAJIB: Randomisasi Timeline Git Commit (>= 70 Commit)
> **Instruksi Eksplisit Pengguna (WAJIB DIPATUHI)**:
> - Kerjakan pengembangan secara bertahap dalam **minimal 70 commit atomik** (target ideal **75–85 commit**, blueprint tersedia **76 commit** di [`docs/GIT_COMMIT_TIMELINE_GUIDE.md`](docs/GIT_COMMIT_TIMELINE_GUIDE.md)).
> - **DILARANG** membuat *empty commit* (`--allow-empty`) atau memecah file secara tidak masuk akal hanya demi mengejar angka. Setiap commit harus mewakili perubahan kode/dokumen/tes yang nyata dan memakai format **Conventional Commits** (`chore:`, `build:`, `docs:`, `feat:`, `refactor:`, `style:`, `test:`, `fix:`).
> - **WAJIB melakukan randomisasi timeline commit** pada rentang:
>   - **Mulai**: pertengahan November 2026 (`2026-11-15`, zona waktu `+07:00`).
>   - **Akhir**: siang ini **30 Desember 2026 pukul 13:00 WIB** (`2026-12-30T13:00:00+07:00`).
> - Untuk setiap commit, **`GIT_AUTHOR_DATE` dan `GIT_COMMITTER_DATE` harus identik** (format ISO-8601 dengan offset `+07:00`), urutan timestamp **monotonik naik**, mengikuti pola kerja manusia yang natural (variasi pagi/siang/malam, ada beberapa hari libur/0 commit, hari aktif 1–4 commit atau sesekali 5 commit, jarak antar commit tidak seragam), dan **commit terakhir tidak boleh melewati `2026-12-30T13:00:00+07:00`**.
> - Sebelum memulai commit pertama, ikuti prosedur pemeriksaan riwayat awal dan skrip generator jadwal di [`docs/GIT_COMMIT_TIMELINE_GUIDE.md`](docs/GIT_COMMIT_TIMELINE_GUIDE.md).
> - **Jangan melakukan `git push --force` / `--force-with-lease`** ke remote tanpa verifikasi/izin pengguna jika terdapat rewrite history pada commit awal yang sudah ada di remote.

---

## 5. Checklist Ringkas Sebelum Selesai

- [ ] Seluruh fase 0–7 pada roadmap terimplementasi dan berjalan sesuai kontrak API aktual.
- [ ] `./gradlew.bat :app:compileDebugKotlin` dan `./gradlew.bat testDebugUnitTest` lulus tanpa error.
- [ ] Jumlah commit `git rev-list --count HEAD` **>= 70**.
- [ ] Seluruh commit berada dalam rentang `2026-11-15` s.d. `2026-12-30T13:00:00+07:00`, terurut monotonik naik, dengan `author_date == committer_date`.
- [ ] File jadwal sementara (`.commit-schedule.json`, dll.) sudah dihapus dan tidak ikut ter-commit.
- [ ] `git status` bersih.
