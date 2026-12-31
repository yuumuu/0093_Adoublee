<div align="center">
  <img src="docs/assets/favicon.png" width="64" alt="Logo Adoublee" />
  <h1>Adoublee — Android App</h1>
  <p>
    Klien mobile resmi (Kotlin + Jetpack Compose Material 3) untuk <strong>Adoublee REST API</strong> (`/api/v1/`).<br/>
    Mendeteksi baris duplikat pada data tabular (CSV, XLSX, dan tautan Google Sheets publik) dengan ringkasan AI opsional, ekspor CSV offline, dan berbagi laporan aman melalui tautan sekali tampil.
  </p>
</div>

---

## 1. Fitur Utama (12 Layar & 5 CRUDS Penuh)

| No | Layar | Peran | Ringkasan Fitur |
|---:|---|---|---|
| 1 | **Selamat Datang** | Publik | Logo Adoublee, tombol Masuk/Daftar, dan input tautan/token Tamu (`adoublee://share/{token}`). |
| 2 | **Masuk & Daftar** | Publik | Autentikasi JWT (`access_token` + `refresh_token`), validasi klien (email, kata sandi min. 8, konfirmasi cocok), dan tampilan error RFC 7807. |
| 3 | **Beranda** | Pengguna | Ringkasan sumber data & laporan terbaru, pintasan menu (Konfigurasi, Bagikan, Histori), dan aksi cepat Tambah Analisis. |
| 4 | **Sumber Data (CRUDS)** | Pengguna | Daftar dengan pencarian, filter jenis (`Berkas`/`Tautan`), unggah CSV/XLSX (maks. 5 MB via *file picker*) atau tautan HTTPS/Google Sheets publik, detail kolom dinamis, ubah nama, dan hapus dengan konfirmasi. |
| 5 | **Konfigurasi (CRUDS)** | Pengguna | Daftar dengan pencarian nama, pilih kolom kunci dari kolom sumber maupun manual, aturan normalisasi (`normalize_case`, `normalize_trim`), ubah, dan hapus. |
| 6 | **Analisis Baru** | Pengguna | Pilih sumber data & konfigurasi, serta **dialog persetujuan AI wajib** (`ai_consent = true`, menjelaskan maks. 20 baris contoh yang dikirim ke AI). |
| 7 | **Status Analisis (CRUDS)** | Pengguna | Polling otomatis `GET /analyses/{id}` setiap **3 detik** (sadar *lifecycle*, berhenti saat layar ditutup), status deteksi & AI terpisah, tombol **Coba Lagi** (`retry`) saat gagal, ubah label/konfigurasi, dan hapus. |
| 8 | **Laporan (CRUDS) & CSV Offline** | Pengguna | Metrik kelompok duplikat & baris terdampak, ringkasan AI + disclaimer, paginasi kelompok duplikat (*cursor*), ubah judul/catatan, hapus, **ekspor CSV ke penyimpanan internal** (dapat dibaca ulang tanpa internet), dan bagikan lewat *share sheet*. |
| 9 | **Tautan Bagikan (CRUDS)** | Pengguna | Filter status (`Aktif`/`Kedaluwarsa`/`Dicabut`), pencarian judul laporan, buat tautan masa berlaku **1, 7, atau 30 hari**, modal **token sekali tampil** (*one-time token*), salin papan klip, ubah masa berlaku, dan cabut tautan. |
| 10 | **Histori** | Pengguna | Pencarian label/status di sisi klien, filter tanggal (`Semua`, `7 Hari`, `30 Hari`, `Rentang Tanggal YYYY-MM-DD`), paginasi *cursor*, dan sembunyikan item histori (*laporan tidak ikut terhapus*). |
| 11 | **Profil** | Pengguna | Identitas pengguna, ubah nama (`PATCH /me`), ganti kata sandi (`POST /me/password` dengan `current_refresh_token`), pilihan tema **Sistem / Terang / Gelap** (DataStore), dialog Panduan & Privasi, keluar, serta hapus akun (`DELETE /me`). |
| 12 | **Penampil Tamu** | Tamu (Tanpa Akun) | Dibuka lewat *deep link* `adoublee://share/{token}` atau input manual. Mode **hanya-baca** (tanpa ubah/hapus/ekspor/bagikan), paginasi kelompok duplikat, dan layar seragam **`Tautan tidak tersedia`** saat `404`. |

---

## 2. Arsitektur, Stack & Keputusan Teknis

### Alur Arsitektur (MVVM + Manual DI)
```text
UI (Jetpack Compose + Material 3)
        │  collectAsStateWithLifecycle()
        ▼
ViewModel (StateFlow + UiState sealed interface)
        │
        ▼
Repository (ApiResult + RFC 7807 ProblemDetailsParser)
        │
        ├── Retrofit + OkHttp (AuthInterceptor + Mutex TokenRefreshAuthenticator)
        ├── PublicShareApi (OkHttpClient polos tanpa header Authorization)
        ├── EncryptedTokenStorage (Android Keystore AES-256-GCM + DataStore)
        ├── DataStoreAppPreferences (ThemeMode: SYSTEM / LIGHT / DARK)
        └── LocalCsvStorage + FileProvider (penyimpanan berkas CSV offline)
```

### Keputusan Teknis Utama
- **Serialisasi JSON — `kotlinx.serialization`**: Dipilih karena terintegrasi langsung dengan compiler Kotlin (tanpa refleksi runtime), aman terhadap *nullability*, cepat, dan ringan untuk perangkat Android.
- **Tanpa Room (Sesuai Ketentuan)**: Aplikasi tidak memakai basis data lokal Room. Preferensi aplikasi & token terenkripsi disimpan di **DataStore Preferences**, sedangkan berkas ekspor laporan CSV disimpan di penyimpanan internal aplikasi (`LocalCsvStorage`) agar dapat dibaca ulang saat offline.
- **Tanpa Pustaka Parsing XLSX**: Seluruh pembacaan dan deteksi duplikasi CSV/XLSX dilakukan oleh backend Laravel; aplikasi Android hanya memvalidasi ekstensi/ukuran (maks. 5 MB) lalu mengunggah berkas via *multipart*.
- **Keamanan Token**: `access_token` dan `refresh_token` dienkripsi memakai **Android Keystore (AES-256-GCM)**. Rotasi *refresh token* dilindungi `Mutex` (*single-flight*) di `TokenRefreshAuthenticator` agar permintaan `401` paralel hanya memicu satu kali `POST /auth/refresh`.
- **Komunikasi Kontrak API Aktual**: Menangani perbedaan *envelope* backend secara akurat:
  - *Flat JSON* untuk `POST /auth/*`, `POST /sources`, `POST /configs`, `POST /analyses`, `POST /shares`, dan `GET /public/shares/{token}`.
  - *Wrapped `{ "data": ... }`* untuk endpoint satuan `GET/PATCH` dan `POST /shares/{id}/revoke`.
  - *Laravel CursorPaginator* (`data`, `next_cursor`, `per_page`) untuk seluruh daftar.
  - *Error RFC 7807* (`application/problem+json`) termasuk `204 No Content` via `safeVoidApiCall`.
- **Sistem Desain — Adoublee Presisi (60-30-10)**: Selaras dengan web Laravel (`60%` Pure Neutral, `30%` Deep Forest `#14532D` / `#22C55E` sebagai *primary*, `10%` Honey Amber `#F38F02` untuk logo, FAB, dan *warning/disclaimer AI*), mendukung **Light & Dark Mode**.

### Struktur Paket (`com.example.adoublee`)
```text
├── data/
│   ├── api/          # ApiClient, AuthInterceptor, TokenRefreshAuthenticator, ProblemDetails, *Api
│   ├── dto/          # Envelopes, Auth, Source, Config, Analysis, Report, Share DTOs
│   ├── repository/   # Auth, Source, Config, Analysis, Report, Share, History repositories
│   └── storage/      # CryptoManager, EncryptedTokenStorage, SessionManager, AppPreferences, LocalCsvStorage
├── di/               # AppContainer (Manual DI)
├── navigation/       # AdoubleeRoutes, MainBottomBar, AdoubleeNavHost, *NavGraph
├── ui/               # theme/, components/, auth/, home/, sources/, configs/, analyses/, reports/, shares/, history/, profile/, guest/
├── util/             # DateFormatter (WIB), FileHelper (5 MB check), ShareHelper (FileProvider)
└── viewmodel/        # UiState + seluruh ViewModel fitur
```

---

## 3. Cara Menjalankan Aplikasi & Base URL Emulator

### Prasyarat
- **Android Studio** terbaru (mendukung AGP `9.5.3`, Kotlin `2.2.10`, JDK `11+`).
- **Android SDK**: `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`.
- **Backend Laravel** (`0093-api-adoublee`) berjalan lokal:
  ```bash
  php artisan serve --port=8000
  php artisan queue:work
  ```
  *(Worker antrean `queue:work` wajib aktif agar proses analisis duplikasi berpindah dari `queued` → `processing` → `done`.)*

### Konfigurasi Base URL & Deteksi Server Otomatis (`app/build.gradle.kts`)
| Mode / Build Type | URL Tujuan | Keterangan |
|---|---|---|
| **Otomatis (`AUTO`, default)** | Lokal → `https://adoublee.wasmer.app/api/v1/` | Pada build *debug*, `ServerEndpointManager` mendeteksi server lokal (`10.0.2.2:8000` di emulator / `127.0.0.1:8000` di HP via ADB reverse) dengan probe TCP cepat (`450ms`). Jika server lokal aktif → otomatis pakai lokal; jika tidak → otomatis beralih ke **Wasmer Edge**. Pada build *release*, langsung memakai HTTPS Wasmer Edge. |
| **Online (`CLOUD`)** | `https://adoublee.wasmer.app/api/v1/` | Selalu terhubung ke backend produksi Wasmer Edge `v0.1.1`. |
| **Lokal (`LOCAL`)** | `http://10.0.2.2:8000/api/v1/` atau `http://127.0.0.1:8000/api/v1/` | Selalu terhubung ke server Laravel lokal. Cleartext HTTP hanya diizinkan pada build debug melalui `app/src/debug/res/xml/network_security_config.xml`. |

Pengguna juga dapat memantau server yang sedang aktif dan menggantinya secara manual (**Otomatis / Online / Lokal**) langsung dari layar **Selamat Datang** (indikator server di bagian bawah) maupun layar **Profil** (*kartu Server API*). Mengganti server otomatis melakukan *logout* sesi sebelumnya agar token JWT tidak bentrok antar server.

> **Catatan Build Kustom**: URL default tetap dapat ditimpa via properti Gradle `-PcloudBaseUrl=...`, `-PdebugBaseUrl=...`, atau `-PreleaseBaseUrl=...` bila diperlukan.

### Perintah Build, Tes & Uji Deep Link
```powershell
# Kompilasi Kotlin + jalankan seluruh unit test & tes integrasi MockWebServer
.\gradlew.bat :app:compileDebugKotlin testDebugUnitTest

# Uji membuka layar Penampil Tamu lewat deep link di Emulator (ADB)
adb shell am start -a android.intent.action.VIEW -d "adoublee://share/<TOKEN_SHARE>"
```

---

## 4. Progress Mingguan (Weekly Progress)

Berikut adalah linimasa pengembangan proyek **Adoublee Android App** yang direkonstruksi secara riil berdasarkan riwayat git commit:

📅 **Minggu 1 (14 November 2026 – 21 November 2026)**
- **Inisialisasi Proyek & Lingkungan** (`3f7db43`, `2bde638`): Setup awal template Jetpack Compose Material 3, konfigurasi default JDK, dan pengaturan Gradle wrapper.

📅 **Minggu 2 (22 November 2026 – 28 November 2026)**
- **Dokumentasi, Dependensi & Jaringan Debug** (`fd7eef0`, `edd7e08`, `deb0d8a`, `4e6e666`, `d211419`, `9962866`): Dokumentasi kontrak API & roadmap, pembaruan `.gitignore`, registrasi dependensi `kotlinx.serialization`, Retrofit, OkHttp, Navigation Compose, Lifecycle, DataStore, `BuildConfig.BASE_URL`, izin internet, *network security config* debug, dan *intent-filter* deep link `adoublee://share`.
- **Tema, Komponen Global & Autentikasi Awal** (`89b6a55`, `ba027ac`, `2f3ca61`, `a62eb48`, `c60b580`, `faf62b7`, `9524641`): Palet warna awal, tipografi, dimensi, string Bahasa Indonesia, komponen global *reusable*, `UiState`, Manual DI `AppContainer`, layar *Welcome* (dengan logo Adoublee & aksen oranye), *Login*, *Register*, serta kerangka `AdoubleeNavHost`.
- **Spesifikasi SRS & Fondasi Error Handling** (`93d3c14`, `609ee1d`): Pembaruan `SRS_MOBILE_APP.md` beserta aset logo/favicon, `ApiResult`, `DataEnvelope`, `CursorPageDto`, dan parser error RFC 7807 `ProblemDetails`.

📅 **Minggu 3 (29 November 2026 – 5 Desember 2026)**
- **Keamanan Token & Autentikasi JWT** (`4d122b3`, `a4897bb`, `89290d0`, `f153253`, `436e2be`, `5eaaf23`, `c20f39e`, `2bce15f`): `CryptoManager` (Android Keystore AES-256-GCM), `EncryptedTokenStorage` (DataStore), `SessionManager`, `AuthInterceptor`, `TokenRefreshAuthenticator` berbasis `Mutex` (*single-flight*), `AuthApi`, `ApiClient`, `AuthRepository`, `AuthViewModel`, proteksi sesi di `NavHost`, dan unit test autentikasi.
- **Pondasi Sumber Data & Laporan** (`185e74c`, `f6d1f36`, `2185040`, `5028630`): `DateFormatter` (WIB), `FileHelper` (validasi 5 MB & ekstensi CSV/XLSX), `safeVoidApiCall`, DTO `Source` & `Report`, `SourceApi`, `ReportApi`, dan `SourceRepository`.

📅 **Minggu 4 (8 Desember 2026 – 14 Desember 2026)**
- **Beranda & Manajemen Sumber Data (CRUDS)** (`c9f1ea4`, `c946fb3`, `9167e58`, `4b0aa67`, `636195c`): Komponen `SearchBarField`, `LoadMoreFooter`, `AdoubleeCard`, `MainBottomBar`, `HomeScreen` + `HomeViewModel`, serta CRUDS Sumber Data lengkap (*file picker*, tautan HTTPS/Google Sheets, detail kolom dinamis, ubah nama, hapus) beserta unit test.
- **Konfigurasi Analisis (CRUDS)** (`ff7d465`, `4261395`, `f077da0`, `d7287a4`, `c1a0eb1`, `e6de0de`): DTO, `ConfigApi`, `ConfigRepository`, `ConfigsViewModel`, `ConfigsListScreen`, `ConfigFormScreen` dengan pemilihan kolom dinamis, navigasi, dan unit test.
- **Audit Kualitas & Sistem Desain 60-30-10** (`42dc145`, `9a1a164`, `20a1c36`, `cefbed0`): Adopsi palet **Adoublee Presisi (60-30-10)** selaras web Laravel, perbaikan *launch request* sebelum login (`autoLoad = false`), perbaikan *back stack* deep link & `onNewIntent`, pemecahan `AdoubleeNavHost` menjadi `*NavGraph.kt` modular, dan pengetatan validasi URL tamu.
- **Fondasi Analisis Duplikasi** (`5f1b686`, `ac4e253`, `be86a3c`, `5523c3c`): DTO `Analysis` lengkap status AI, `AnalysisApi`, `AnalysisRepository`, dan `AnalysesViewModel` dengan filter, paginasi, serta polling otomatis 3 detik.

📅 **Minggu 5 (16 Desember 2026 – 21 Desember 2026)**
- **Layar Analisis & Persetujuan AI (CRUDS)** (`d6d24a6`, `2b50870`, `17257ce`): `AnalysesListScreen`, `NewAnalysisScreen` (dialog `ai_consent` wajib), `AnalysisDetailScreen` (polling sadar *lifecycle*, `retry`, ubah label/konfigurasi, hapus), `AnalysesNavGraph`, dan unit test polling.
- **Laporan (CRUDS) & Ekspor CSV Offline** (`8e51e16`, `07acc3a`, `2e975b0`, `f92cdbc`, `76d0955`, `168a50c`, `ae9c5dd`): `LocalCsvStorage`, `FileProvider` & `ShareHelper`, `ReportRepository`, `ReportsViewModel`, `ReportsListScreen`, `ReportDetailScreen` (ringkasan AI, paginasi kelompok duplikat, edit judul/catatan, ekspor CSV), `OfflineCsvViewerScreen` (baca ulang tanpa internet), `ReportsNavGraph`, dan unit test.
- **DTO Tautan Bagikan** (`cd77553`): `ShareDto`, `CreateShareRequestDto`, `UpdateShareRequestDto`, `CreatedShareResponseDto` (*flat* one-time token), dan `PublicShareDto`.

📅 **Minggu 6 (22 Desember 2026 – 28 Desember 2026)**
- **Tautan Bagikan (CRUDS) & API Publik** (`9e518ef`, `500bea5`, `a0d5dbd`, `9daa08a`, `c3bff67`): `ShareApi`, `PublicShareApi` (tanpa header `Authorization`), `ShareRepository`, `SharesViewModel`, `SharesListScreen` & `ShareDialogs` (modal token sekali tampil, salin papan klip, ubah masa berlaku 1/7/30 hari, cabut), `SharesNavGraph`, dan unit test.
- **Histori, Profil & Penampil Tamu** (`6a88728`, `accc67b`, `01b0dd4`, `b53aeac`, `a80f106`, `2edf31a`): `HistoryApi`, `HistoryRepository`, `AppPreferences` (`ThemeMode`), metode `updateProfile`/`changePassword`/`deleteAccount` pada `AuthRepository`, `HistoryViewModel`, `ProfileViewModel`, `PublicShareViewModel`, `HistoryScreen`, `ProfileScreen`, `GuestReportScreen` (*read-only*, `Tautan tidak tersedia`), `HistoryProfileNavGraph`, tema reaktif di `MainActivity`, penghapusan seluruh placeholder, dan unit test Fase 8.
- **Tes Integrasi Envelope API** (`4cedd65`): Pengujian `MockWebServer` untuk *flat JSON* vs *wrapped `{ "data" }`*, `CursorPaginator`, *public share* tanpa `Bearer` & tanpa refresh loop pada `404`, serta respons `204`/`409`.

📅 **Minggu 7 (29 Desember 2026 – 30 Desember 2026)**
- **Polish Akhir, Audit & Dokumentasi** (`3fbf272`, `3cbbb08`, `e8257ce`, `70e0149`, `9527994`, `3f89e2f`): Penyempurnaan KDoc `AppContainer`, `DateFormatterTest`, penyusunan `README.md` beserta *Progress Mingguan*, sinkronisasi `StatusBadge` & *system bars* dengan `ThemeMode` manual, navigasi langsung analisis → laporan, pratinjau CSV offline asinkron ber-*horizontal scroll*, sinkronisasi filter status Tautan Bagikan, `.verticalScroll` + `.imePadding()` pada dialog input, serta unit test hasil audit.
- **Uji Perangkat Fisik, Perbaikan Serialisasi & Format Laporan** (`a399b67`, `6ae1d04`, `126d916`): Dukungan override `-PdebugBaseUrl`, pengaktifan `encodeDefaults = true` pada `ApiClient.defaultJson` agar `ai_consent` dan boolean konfigurasi selalu terkirim, serta renderer Markdown sederhana (`FormattedSummaryText`) dan kartu grup duplikat *collapsible* (`DuplicateGroupCard`).
- **Konteks Analisis AI, Lencana Kemiripan & Ikon Aplikasi** (`0955aa1`, `4202dc0`): Input opsional **Konteks Analisis AI** di `NewAnalysisScreen`, tampilan kembali konteks di `AnalysisDetailScreen`, lencana **Mirip (AI)** + kotak alasan AI di `DuplicateGroupCard`, penggantian ikon launcher bawaan Android ke logo resmi Adoublee (adaptive + round + mipmap), serta penyesuaian timeout OkHttp (`readTimeout = 90s`) untuk deployment serverless.

📅 **Minggu 8 (31 Desember 2026)**
- **Deteksi Otomatis Localhost / Wasmer Edge & Switcher Server** (`9f3c65d`): Penambahan `ServerMode` (`AUTO` / `CLOUD` / `LOCAL`) di DataStore, `ServerEndpointManager` + `DynamicBaseUrlInterceptor` untuk deteksi otomatis server lokal vs produksi `https://adoublee.wasmer.app/api/v1/`, indikator & pemilih server di layar *Selamat Datang* dan *Profil* (logout otomatis saat berpindah server), serta unit test `ServerEndpointManagerTest` (`MockWebServer`).
