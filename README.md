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

### Konfigurasi Base URL (`app/build.gradle.kts`)
| Build Type | `BuildConfig.BASE_URL` | Keterangan |
|---|---|---|
| **Debug** | `http://10.0.2.2:8000/api/v1/` | Alamat *localhost* host komputer dari Android Emulator. Cleartext HTTP hanya diizinkan pada build debug melalui `app/src/debug/res/xml/network_security_config.xml`. |
| **Release** | `https://api.adoublee.example/api/v1/` | Wajib menggunakan HTTPS; dapat disesuaikan saat rilis produksi tanpa mengubah kode UI. |

> **Catatan Perangkat Fisik**: Jika menguji menggunakan HP fisik dalam satu jaringan Wi-Fi, jalankan backend dengan `php artisan serve --host=0.0.0.0 --port=8000` dan arahkan sementara `BASE_URL` debug ke `http://<IP-LAN-KOMPUTER>:8000/api/v1/` (pastikan domain/IP tersebut terdaftar di `network_security_config.xml` debug).

### Perintah Build, Tes & Uji Deep Link
```powershell
# Kompilasi Kotlin + jalankan seluruh unit test & tes integrasi MockWebServer
.\gradlew.bat :app:compileDebugKotlin testDebugUnitTest

# Uji membuka layar Penampil Tamu lewat deep link di Emulator (ADB)
adb shell am start -a android.intent.action.VIEW -d "adoublee://share/<TOKEN_SHARE>"
```

---
