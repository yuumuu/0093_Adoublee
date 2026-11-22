# Arsitektur Mobile & Roadmap Pengembangan — Adoublee Android

> Dokumen ini menetapkan arah teknis, desain arsitektur, fitur/UX, dan roadmap bertahap bagi AI Agent untuk membangun aplikasi mobile **Adoublee** di `D:\Dev\Android\Adoublee`.

---

## 1. Baseline Toolchain & Kompatibilitas Dependensi

Proyek saat ini menggunakan toolchain sangat baru:
- **AGP**: `9.5.3`
- **Kotlin**: `2.2.10`
- **Compose BOM**: `2026.02.01` (Material 3)
- **SDK**: `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`
- **Java Compatibility**: `Java 11`

### Rekomendasi Dependensi (`gradle/libs.versions.toml`)
Pilih library yang stabil dan minim risiko konflik annotation processor (KAPT/KSP) pada AGP `9.5.3`:

- **Networking & Serialization**:
  - `com.squareup.retrofit2:retrofit`
  - `com.squareup.retrofit2:converter-kotlinx-serialization`
  - `com.squareup.okhttp3:okhttp`
  - `com.squareup.okhttp3:logging-interceptor`
  - `org.jetbrains.kotlinx:kotlinx-serialization-json`
  - Plugin `org.jetbrains.kotlin.plugin.serialization` (versi mengikuti Kotlin `2.2.10`)
- **Navigasi & UI**:
  - `androidx.navigation:navigation-compose` (gunakan *type-safe routes* berbasis `@Serializable`)
  - `androidx.compose.material:material-icons-extended`
  - `androidx.lifecycle:lifecycle-viewmodel-compose`
  - `androidx.lifecycle:lifecycle-runtime-compose`
- **Async & Penyimpanan**:
  - `org.jetbrains.kotlinx:kotlinx-coroutines-android`
  - `androidx.datastore:datastore-preferences` (dipadukan dengan helper enkripsi **Android Keystore AES-GCM** untuk `access_token` dan `refresh_token`)
- **Dependency Injection (DI)**:
  - **Rekomendasi utama**: Manual `AppContainer` pada custom `AdoubleeApplication` + `ViewModelProvider.Factory`. Paling cepat dikompilasi, nol konflik KSP/Hilt di AGP `9.5.3`, mudah di-override pada unit test.
- **Testing**:
  - `junit:junit` (sudah tersedia)
  - `org.jetbrains.kotlinx:kotlinx-coroutines-test`
  - `com.squareup.okhttp3:mockwebserver`

> **Catatan**: Sebelum menambah versi library baru, selalu cek kompatibilitas rilis terbaru dan pastikan `./gradlew.bat :app:compileDebugKotlin` berhasil sebelum lanjut ke commit berikutnya.

---

## 2. Arsitektur Paket (`com.example.adoublee`)

Gunakan struktur Clean Architecture ringan berbasis fitur + MVVM agar kode rapi, mudah dirawat, dan cocok dipecah ke >= 70 commit atomik:

```text
app/src/main/java/com/example/adoublee/
├── AdoubleeApplication.kt           # Inisialisasi AppContainer
├── MainActivity.kt                  # Edge-to-edge host + Deep link handler
├── core/
│   ├── config/
│   │   ├── AppConfig.kt             # Konstanta default (base URL, batas file 10MB, dll.)
│   │   └── ServerPreferences.kt     # Override server URL & preferensi tema (DataStore)
│   ├── auth/
│   │   ├── CryptoManager.kt         # Enkripsi/dekripsi AES-GCM via Android Keystore
│   │   ├── TokenStorage.kt          # Persistensi access_token & refresh_token terenkripsi
│   │   └── SessionManager.kt        # StateFlow<AuthState> (Loading, Unauth, Authenticated)
│   ├── network/
│   │   ├── ApiClient.kt             # Builder OkHttp + Retrofit + Json (ignoreUnknownKeys = true)
│   │   ├── ApiResult.kt             # Sealed interface Success / HttpError / NetworkError
│   │   ├── AuthInterceptor.kt       # Sisipkan Header Accept & Authorization Bearer
│   │   ├── TokenRefreshAuthenticator.kt # OkHttp Authenticator + Mutex single-use refresh
│   │   ├── ProblemDetails.kt        # Model & parser RFC 7807 (application/problem+json)
│   │   └── Envelopes.kt             # DataEnvelope<T> & CursorPage<T>
│   ├── ui/
│   │   ├── StatusBadge.kt           # Badge status done/processing/queued/failed/active/revoked
│   │   ├── MetricCard.kt            # Kartu KPI dengan angka tabular (tnum)
│   │   ├── ErrorBanner.kt           # Banner/snackbar error RFC 7807 ramah Indonesia
│   │   ├── EmptyState.kt            # Tampilan data kosong + CTA
│   │   ├── ConfirmDialog.kt         # Dialog konfirmasi aksi destruktif
│   │   ├── SearchFilterBar.kt       # Kolom pencarian + chip filter
│   │   ├── CursorLoadMoreFooter.kt  # Footer pagination kursor (Muat Lebih Banyak / Spinner)
│   │   └── LoadingOverlay.kt        # Indikator loading seragam
│   └── util/
│       ├── DateFormatter.kt         # Parse ISO-8601 UTC -> tampilan WIB lokal
│       ├── FileHelper.kt            # Validasi ekstensi/ukuran SAF + salin ke RequestBody
│       └── CsvExporter.kt           # Simpan CSV via FileProvider / MediaStore + Share Sheet
├── data/
│   ├── remote/
│   │   ├── api/                     # Interface Retrofit (Auth, Source, Config, Analysis, Report, Share, PublicShare, Admin)
│   │   └── dto/                     # @Serializable DTO sesuai kontrak aktual backend
│   └── repository/                  # Implementasi Repository + mapping DTO -> Domain + ApiResult
├── domain/
│   └── model/                       # Model domain bersih (User, Source, Config, Analysis, Report, ReportGroup, Share, AuditLog)
└── ui/
    ├── theme/                       # Color.kt, Type.kt, Theme.kt (Zinc/Neutral + Semantic colors)
    ├── navigation/                  # Routes.kt, AdoubleeNavHost.kt, BottomBarDestination.kt
    └── screens/
        ├── auth/                    # LoginScreen, RegisterScreen, ServerConfigDialog
        ├── dashboard/               # DashboardScreen & ViewModel
        ├── sources/                 # SourcesListScreen, SourceDetailScreen, UploadSourceSheet
        ├── configs/                 # ConfigsListScreen, ConfigFormSheet
        ├── analyses/                # AnalysesListScreen, NewAnalysisSheet, AnalysisDetailScreen
        ├── reports/                 # ReportsListScreen, ReportDetailScreen (groups + notes + export)
        ├── shares/                  # SharesListScreen, CreateShareSheet, OneTimeTokenDialog, PublicShareScreen
        ├── history/                 # HistoryScreen
        ├── profile/                 # ProfileScreen (edit nama, tema, server URL, logout)
        └── admin/                   # AdminDashboardScreen, AdminUsersScreen, AdminResourcesScreen, AdminAuditLogsScreen
```

---

## 3. Desain Sistem Visual (Selaras Web Laravel Adoublee)

Aplikasi web Adoublee menggunakan gaya minimalis modern berbasis palet netral **Zinc** dengan dukungan **Light & Dark mode** penuh (`resources/css/app.css` + Livewire Flux):

- **Light Mode**:
  - Background: `#FAFAFA` (Zinc 50)
  - Surface / Card: `#FFFFFF` dengan border halus `1.dp` `#E5E5E5` (Zinc 200)
  - Primary Accent: `#262626` (Neutral 800) dengan teks `#FFFFFF`
  - Text Primary / Secondary: `#171717` (Zinc 900) / `#525252` (Zinc 600)
- **Dark Mode**:
  - Background: `#0A0A0A` (Zinc 950)
  - Surface / Card: `#171717` (Zinc 900) dengan border `#404040` (Zinc 700)
  - Primary Accent: `#FFFFFF` dengan teks `#262626`
  - Text Primary / Secondary: `#F5F5F5` (Zinc 100) / `#A3A3A3` (Zinc 400)
- **Semantic Status Colors** (konsisten dengan `dashboard.blade.php`):
  - `done` / `ready` / `active`: Hijau (emerald/green)
  - `processing`: Kuning/Amber
  - `failed` / `revoked`: Merah
  - `queued` / `expired` / `new`: Netral Zinc
- **Tipografi**:
  - Gunakan `fontFeatureSettings = "tnum"` (*tabular numerals*) pada seluruh angka statistik/KPI, jumlah baris, dan nomor baris duplikat agar sejajar rapi.
- **Konfigurasi Tema**:
  - Nonaktifkan dynamic color default jika perlu agar identitas visual Zinc Adoublee konsisten (atau sediakan opsi *System / Light / Dark* di layar Profil).

---

## 4. Arsitektur Navigasi

1. **Auth Graph** (jika `Unauthenticated`):
   - `LoginRoute` (dilengkapi tombol kecil ikon gear untuk ubah Server URL saat dev + tombol akses cepat "Buka Tautan Share Publik")
   - `RegisterRoute`
   - `PublicShareRoute(token?)` *(juga dapat diakses tanpa login via Deep Link `adoublee://share/{token}`)*
2. **Main Graph** (jika `Authenticated`, Bottom Navigation 5 Tab):
   - **Beranda** (`DashboardRoute`)
   - **Sumber** (`SourcesRoute` -> `SourceDetailRoute(id)`)
   - **Analisis** (`AnalysesRoute` -> `AnalysisDetailRoute(id)`)
   - **Laporan** (`ReportsRoute` -> `ReportDetailRoute(id)`)
   - **Lainnya / Profil** (`ProfileRoute`):
     - Konfigurasi Kolom (`ConfigsRoute`)
     - Tautan Berbagi (`SharesRoute`)
     - Riwayat Analisis (`HistoryRoute`)
     - Buka Tautan Publik (`PublicShareRoute`)
     - **Panel Admin** (`AdminRoute` -> hanya tampil jika `user.role == "admin"`): Pengguna, Sumber/Analisis/Laporan/Share global, Audit Logs.

---

## 5. Daftar Fitur & Alur UX Lengkap

### 5.1 Autentikasi & Sesi
- Form Login & Register dengan validasi sisi klien dan pesan error Bahasa Indonesia dari RFC 7807 (`detail`).
- Tangani `429 Too Many Requests` dengan pesan jelas ("Terlalu banyak percobaan login gagal. Coba lagi dalam beberapa menit.").
- *Auto-restore session* saat aplikasi dibuka: cek keberadaan token di `TokenStorage` -> panggil `GET /me`.
- *Transparent refresh*: `TokenRefreshAuthenticator` (berbasis `Mutex` / `synchronized`) me-refresh token otomatis saat mendapat `401`. Jika refresh gagal (`401`), bersihkan token dan arahkan pengguna ke layar Login dengan pesan sesi berakhir.
- Hindari infinite loop: jangan jalankan authenticator pada endpoint `/auth/login`, `/auth/refresh`, `/auth/register`, dan batasi maksimal 1 percobaan retry per request.

### 5.2 Dashboard
- 5 kartu KPI ringkas (Sources, Configs, Analyses, Reports, Active Shares).
  - Karena backend API belum menyediakan endpoint agregasi `/dashboard/stats`, hitung ringkasan dari query ringan (`per_page=1` / fetch halaman pertama) atau tampilkan metrik jumlah item yang dimuat dengan tombol tarik-untuk-segarkan (*pull-to-refresh*).
- Daftar 6 analisis terbaru dengan badge status dan tombol cepat menuju Detail atau Laporan.
- Tombol aksi cepat: **Unggah Sumber** dan **Jalankan Analisis**.

### 5.3 Sources (CSV, XLSX, HTTPS / Google Sheets)
- Filter tab/chip: Semua, Berkas (`file`), Tautan (`link`), plus pencarian nama.
- **Upload Berkas**: Gunakan Android SAF `ActivityResultContracts.OpenDocument` (MIME `text/csv`, `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`). Validasi ekstensi (`.csv` / `.xlsx`) dan ukuran maksimum **10 MB** sebelum dikirim sebagai `MultipartBody.Part`.
- **Tambah Tautan**: Form `source_url` wajib diawali `https://`. Tampilkan helper singkat bahwa URL Google Sheets didukung secara otomatis.
- **Detail Source**: Daftar kolom (`columns`) ditampilkan sebagai *FlowRow* chip, jumlah baris (`row_count`), status, rename dialog (`PATCH /sources/{id}`), dan hapus (`DELETE /sources/{id}` — tampilkan pesan konflik ramah bila server mengembalikan `409`).

### 5.4 Configs (Aturan Normalisasi)
- List + search + tombol buat/edit/hapus.
- Form `Config`:
  - Nama konfigurasi.
  - Pilih **Kolom Kunci** (`key_columns`): dukung memilih langsung dari `columns` milik salah satu Source yang dipilih *dropdown*, atau tambah kolom manual sebagai chip.
  - Switch `normalize_case` ("Abaikan huruf besar/kecil") dan `normalize_trim` ("Hapus spasi di awal/akhir").

### 5.5 Analyses & Auto-Polling
- List dengan filter status (`queued`, `processing`, `done`, `failed`) dan pagination kursor.
- Sheet **Jalankan Analisis Baru**:
  - Pilih `Source` dan `Config`.
  - **Checkbox/Switch wajib `ai_consent`** dengan keterangan transparan: *"Saya menyetujui maksimal 20 baris sampel data dikirim ke penyedia AI untuk ringkasan otomatis."* Tombol kirim nonaktif jika belum dicentang.
  - Catatan: backend selalu menggunakan `config.name` sebagai label awal; sediakan opsi edit label di layar Detail setelah analisis dibuat.
- **Detail Analysis**:
  - Auto-polling `GET /analyses/{id}` setiap **3 detik** selama status `queued` atau `processing` (berhenti otomatis saat layar di background/paused atau status menjadi `done`/`failed`).
  - Tampilkan peringatan non-fatal bila `status == "done"` namun `error_message != null` (mis. kuota AI harian habis atau AI timeout).
  - Tombol **Ulangi (Retry)** muncul jika `status == "failed"`.
  - Tombol **Edit Label / Konfigurasi** (peringatan bahwa mengganti `config_id` akan mengantrekan ulang analisis).
  - Tombol **Hapus** (nonaktif / tangani `409` jika `processing`).
  - Tombol **Lihat Laporan** muncul langsung saat `status == "done"`.

### 5.6 Reports & Ekspor CSV
- List dengan pencarian judul + cursor pagination.
- **Detail Report**:
  - Statistik utama: `duplicate_group_count` & `affected_row_count`.
  - Kartu **Ringkasan AI** dengan badge `ai_model` (atau keterangan kosong bila AI tidak aktif/gagal).
  - Dialog edit `title` dan `notes` (`PATCH /reports/{id}`).
  - Daftar **Grup Duplikat** (`GET /reports/{id}/groups`) dengan cursor pagination (*Muat Lebih Banyak* / infinite scroll), menampilkan `key_value`, `row_count`, dan chip `row_numbers`.
  - Tombol **Ekspor CSV**: unduh `GET /reports/{id}/export?format=csv`, simpan ke cache/Downloads via `FileProvider` atau `MediaStore`, lalu tawarkan buka/bagikan melalui Android `Intent.ACTION_SEND`.
  - Tombol **Bagikan Laporan** (langsung membuka `CreateShareSheet`).

### 5.7 Shares & Public Share Viewer
- List dengan filter multi-status (`active`, `expired`, `revoked`).
- **Buat Tautan Share**: pilih `Report` + durasi masa berlaku (`1`, `7`, atau `30` hari).
- **One-Time Token Dialog**: segera setelah `POST /shares` sukses, tampilkan `token` plain dan `url` dengan tombol **Salin Token**, **Salin Tautan**, dan **Bagikan** (`ACTION_SEND`), disertai peringatan bahwa token hanya ditampilkan satu kali.
- Aksi **Perbarui Masa Berlaku** (`PATCH /shares/{id}` dengan `1|7|30` hari) dan **Cabut Tautan** (`POST /shares/{id}/revoke` dengan konfirmasi).
- **Public Share Viewer** (dapat diakses tanpa login + mendukung Deep Link `adoublee://share/{token}`): input token -> panggil `GET /public/shares/{token}`, tampilkan judul, ringkasan, catatan, statistik, dan daftar grup duplikat.

### 5.8 History & Profile
- **Profil**: tampilkan info user, dialog edit nama (`PATCH /me`), toggle Tema (Sistem / Terang / Gelap), info/editor Server URL (debug), dan tombol Logout.
- **Riwayat**: daftar `GET /history` dengan aksi **"Sembunyikan dari Riwayat"** (`DELETE /history/{analysis}` — dengan penjelasan bahwa data tidak dihapus permanen, hanya disembunyikan dari riwayat).

### 5.9 Admin Panel (Khusus `role == "admin"`)
- Tab **Pengguna**: list + filter `search`/`role`/`is_active`, tambah/edit/hapus user, toggle aktif/nonaktif. Nonaktifkan tombol hapus & toggle aktif pada akun admin yang sedang login (selaras aturan `409` server).
- Tab **Resource Global**: switcher antara Sources, Analyses, Reports, Shares lintas pengguna dengan filter `user_id` serta aksi edit/revoke/delete.
- Tab **Audit Logs**: daftar `GET /admin/audit-logs` dengan filter `action` dan `actor_id`.

---

## 6. Roadmap Pengembangan 8 Fase

Seluruh fase di bawah terhubung langsung dengan blueprint **76 atomic commits** di [`GIT_COMMIT_TIMELINE_GUIDE.md`](GIT_COMMIT_TIMELINE_GUIDE.md):

| Fase | Fokus Utama | Kriteria Selesai |
|---|---|---|
| **Fase 0** | Setup Repo, Gradle Version Catalog, Network Security Config, Manifest, `AppConfig` | Project sync & compile bersih dengan seluruh dependensi terpasang |
| **Fase 1** | Design System Adoublee (Zinc Light/Dark), Typography `tnum`, Core UI Components, Skeleton Navigasi | Preview komponen utama & Bottom Navigation berfungsi |
| **Fase 2** | Core Network (`ApiResult`, `Envelopes`, RFC 7807), Keystore AES-GCM `TokenStorage`, `TokenRefreshAuthenticator` (Mutex), Auth Flow (Login/Register/Session) | Login, Register, auto-refresh token, & logout teruji |
| **Fase 3** | Dashboard & Sources (List, Filter, SAF File Upload CSV/XLSX, Link HTTPS/Google Sheets, Detail, Rename, Delete) | User dapat mengunggah sumber & melihat kolom terdeteksi |
| **Fase 4** | Configs (CRUD + pemilih kolom), Analyses (CRUD + `ai_consent` + auto-polling 3s + retry), History | User dapat menjalankan analisis end-to-end hingga status `done` |
| **Fase 5** | Reports (List, Detail, Ringkasan AI, Edit title/notes, Groups cursor pagination, Export CSV + Share Sheet) | Laporan lengkap dapat dibaca & diekspor ke CSV |
| **Fase 6** | Shares (One-Time Token Dialog, Update Expiry, Revoke) & Public Share Viewer + Deep Link | Alur share publik end-to-end berfungsi tanpa auth |
| **Fase 7** | Admin Panel (Users, Resources, Audit Logs), Profile & Theme Switcher, Unit Tests (MockWebServer/ViewModel), Polish & README | `./gradlew.bat testDebugUnitTest` lulus, >= 70 commit terverifikasi |
