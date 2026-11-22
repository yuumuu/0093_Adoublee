# Kontrak API Aktual — Adoublee REST API (`/api/v1`)

> Dokumen ini disusun dari inspeksi langsung kode sumber backend Laravel 13 di **`D:\Dev\PHP\Laravel\0093-api-adoublee`** (`routes/api.php`, `app/Http/Controllers/Api/V1/*`, `app/Http/Requests/Api/V1/*`, `app/Http/Resources/Api/V1/*`, `app/Services/*`, `bootstrap/app.php`, `config/adoublee.php`, `config/jwt.php`, migrasi `2026_11_28_*`, dan `tests/Feature/*`).
>
> **Penting**: Terdapat beberapa perbedaan kecil antara `openapi.yaml` dengan implementasi aktual di controller/resource. **Selalu jadikan dokumen ini sebagai sumber kebenaran (*source of truth*) saat menulis DTO dan parser di Android.**

---

## 1. Base URL & Menjalankan Backend Lokal

| Lingkungan | Base URL |
|---|---|
| Host lokal (PC / web) | `http://localhost:8000/api/v1` |
| **Android Emulator** | `http://10.0.2.2:8000/api/v1` |
| Perangkat fisik (LAN) | `http://<IP-LAN-PC>:8000/api/v1` |

Langkah menjalankan backend lokal:
```bash
cd D:\Dev\PHP\Laravel\0093-api-adoublee
php artisan serve
php artisan queue:work
```
> **Wajib**: `php artisan queue:work` harus aktif agar job asinkron `ProcessAnalysis` dapat memproses analisis dari status `queued` -> `processing` -> `done` / `failed`.

Akun seed development default (dari `.env` / README):
- **Email**: `admin@adoublee.test`
- **Password**: `password`
- **Role**: `admin`

Rekomendasi konfigurasi koneksi di Android:
- Definisikan `BuildConfig.DEFAULT_BASE_URL` per build type (debug: `http://10.0.2.2:8000/api/v1/`).
- Sediakan opsi mengubah Server URL di layar Login/Settings (khusus build debug atau dialog developer) agar mudah diuji di emulator maupun perangkat fisik.
- Gunakan `res/xml/network_security_config.xml` (khusus `src/debug/`) yang mengizinkan HTTP cleartext ke `10.0.2.2`, `localhost`, dan `127.0.0.1` — jangan membuka cleartext secara global di build release.

---

## 2. Header Standar, Autentikasi & Keamanan JWT

### Header Request
```http
Accept: application/json
Authorization: Bearer <access_token>
```
*(Sertakan `Authorization` pada seluruh endpoint kecuali `/`, `/auth/register`, `/auth/login`, `/auth/refresh`, dan `/public/shares/{token}`.)*

### Spesifikasi JWT & Token
- **Algoritma**: `HS256` (dikelola oleh `App\Services\JwtService`).
- **Access Token TTL**: `15` menit (`expires_in: 900`, klaim `sub`, `role`, `iat`, `exp`, `jti`).
- **Refresh Token TTL**: `30` hari (disimpan di tabel `refresh_tokens` sebagai hash SHA-256).
- **Single-Use Refresh Token Rotation**:
  - Memanggil `POST /auth/refresh` langsung mencabut (`revoked_at = now()`) refresh token lama dan menerbitkan pasangan `access_token` + `refresh_token` baru.
  - Refresh token lama tidak dapat dipakai lagi (`401`).
  - **Implikasi Mobile**: Gunakan `Mutex` / `synchronized` pada OkHttp `Authenticator` agar dua request paralel yang menerima `401` tidak memicu dua kali refresh dengan token lama yang sama.
- **Logout (`POST /auth/logout` -> `204`)**:
  - Mem-blacklist `jti` access token saat ini di cache (`jwt.blacklist:<jti>`) sampai waktu kedaluwarsanya.
  - Mencabut **seluruh** refresh token milik user (logout dari semua perangkat).
- **Rate Limiting**:
  - `POST /auth/login`: middleware `throttle:auth.login` (**20 req/menit/IP**) **plus** failure counter di `AuthService` (**maksimal 5 gagal login dalam 15 menit per email & per IP** -> `429`).
  - `GET /public/shares/{token}`: middleware `throttle:public.shares` (**60 req/menit/IP** -> `429`).
- **Privasi Kepemilikan (*Ownership Privacy*)**:
  - Akses resource milik user lain oleh user non-admin **selalu mengembalikan `404`** (bukan `403`), lewat `BaseController::scopeOwned()` dan `authorizeOr404()`.
  - Admin (`role === "admin"`) dapat melewati policy check via `Gate::before`.

---

## 3. Format Error — RFC 7807 (`application/problem+json`)

Semua error API dikembalikan melalui `App\Http\Support\ApiProblem` (atau `bootstrap/app.php` exception handler):

```json
{
  "type": "https://adoublee.api/problems/validation-error",
  "title": "Unprocessable Entity",
  "status": 422,
  "detail": "Email telah terdaftar."
}
```

Field:
- `type`: `string` (`"about:blank"` atau URI problem `https://adoublee.api/problems/...`)
- `title`: `string`
- `status`: `int` (`401`, `403`, `404`, `405`, `409`, `422`, `429`, dll.)
- `detail`: `string | null` — **Catatan penting**: untuk error validasi `422` (`ValidationException`), backend hanya mengembalikan **pesan error validasi pertama** di field `detail` (tidak mengembalikan map `errors`).
- `instance`: `string | null`

---

## 4. TABEL KRITIS: Inkonsistensi Response Envelope Aktual

Bagian ini **sangat penting** untuk merancang DTO Retrofit/Kotlinx Serialization di Android karena tidak semua endpoint membungkus respons di dalam `{ "data": ... }`:

| Kategori Envelope | Endpoint | Bentuk JSON Aktual |
|---|---|---|
| **FLAT JSON** (tanpa `data`) | `GET /api/v1/` | `{ "name", "version", "status" }` |
| **FLAT JSON** (tanpa `data`) | `POST /auth/login` (200) | `{ "access_token", "refresh_token", "expires_in", "token_type" }` |
| **FLAT JSON** (tanpa `data`) | `POST /auth/refresh` (200) | `{ "access_token", "refresh_token", "expires_in", "token_type" }` |
| **FLAT JSON** (tanpa `data`) | `POST /auth/register` (201) | `{ "user": User, "access_token", "refresh_token", "expires_in", "token_type" }` |
| **FLAT JSON** (tanpa `data`) | `POST /sources` (201) | Objek `Source` langsung di root JSON |
| **FLAT JSON** (tanpa `data`) | `POST /configs` (201) | Objek `Config` langsung di root JSON |
| **FLAT JSON** (tanpa `data`) | `POST /analyses` (202) | Objek `Analysis` langsung di root JSON |
| **FLAT JSON** (tanpa `data`) | `POST /analyses/{id}/retry` (202) | Objek `Analysis` langsung di root JSON |
| **FLAT JSON** (tanpa `data`) | `POST /shares` (201) | `{ "token", "url", "expires_at", "share": Share }` |
| **FLAT JSON** (tanpa `data`) | `GET /public/shares/{token}` (200) | `{ "title", "summary", "duplicate_group_count", "groups": [...], "notes" }` |
| **FLAT JSON** (tanpa `data`) | `POST /admin/users` (201) | Objek `User` langsung di root JSON |
| **WRAPPED `{ "data": T }`** | `GET /me`, `PATCH /me` | `{ "data": User }` |
| **WRAPPED `{ "data": T }`** | `GET /sources/{id}`, `PATCH /sources/{id}` | `{ "data": Source }` |
| **WRAPPED `{ "data": T }`** | `GET /configs/{id}`, `PATCH /configs/{id}` | `{ "data": Config }` |
| **WRAPPED `{ "data": T }`** | `GET /analyses/{id}`, `PATCH /analyses/{id}` | `{ "data": Analysis }` |
| **WRAPPED `{ "data": T }`** | `GET /reports/{id}`, `PATCH /reports/{id}` | `{ "data": Report }` |
| **WRAPPED `{ "data": T }`** | `GET /shares/{id}`, `PATCH /shares/{id}`, `POST /shares/{id}/revoke` | `{ "data": Share }` |
| **WRAPPED `{ "data": T }`** | `GET/PATCH /admin/users/{id}`, `POST /admin/users/{id}/toggle-active` | `{ "data": User }` |
| **WRAPPED `{ "data": T }`** | `GET/PATCH /admin/sources/{id}` | `{ "data": Source }` |
| **WRAPPED `{ "data": T }`** | `GET/PATCH /admin/analyses/{id}` | `{ "data": Analysis }` |
| **WRAPPED `{ "data": T }`** | `GET/PATCH /admin/reports/{id}` | `{ "data": Report }` |
| **WRAPPED `{ "data": T }`** | `GET/PATCH /admin/shares/{id}`, `POST /admin/shares/{id}/revoke` | `{ "data": Share }` |
| **CURSOR PAGINATOR** | Semua endpoint `GET` list (`/sources`, `/configs`, `/analyses`, `/history`, `/reports`, `/reports/{id}/groups`, `/shares`, `/admin/*`) | Lihat bagian 5 |
| **NON-JSON** | `GET /reports/{id}/export?format=csv` | `text/csv` (header `Content-Disposition: attachment; filename="laporan_{id}.csv"`) |
| **EMPTY BODY** | `POST /auth/logout`, semua `DELETE` | HTTP `204 No Content` |

---

## 5. Format Cursor Pagination

Semua endpoint list menerima query parameter:
- `cursor` (`string`, opsional) — nilai dari `next_cursor` respons sebelumnya.
- `per_page` (`int`, `1..50`, default `20`).

Bentuk respons JSON (Laravel `CursorPaginator` top-level):
```json
{
  "data": [ /* array item */ ],
  "path": "http://localhost:8000/api/v1/sources",
  "per_page": 20,
  "next_cursor": "eyJpZCI6MTUsIl9wb2ludHNUb05leHRJdGVtcyI6dHJ1ZX0",
  "next_page_url": "http://localhost:8000/api/v1/sources?cursor=...",
  "prev_cursor": null,
  "prev_page_url": null
}
```

---

## 6. Batas Sistem & Konfigurasi (`config/adoublee.php`)

| Batas | Default | Keterangan |
|---|---|---|
| `max_upload_size_kb` | `10240` (10 MB) | Ukuran maksimum file CSV/XLSX & respons unduhan link |
| `max_rows` | `10000` | Maksimum baris data (di luar header) |
| `max_columns` | `50` | Maksimum kolom pada header |
| `ai_sample_rows` | `20` | Maksimum baris sampel yang dikirim ke penyedia AI |
| `ai_requests_per_user_per_day` | `20` | Kuota request ringkasan AI per user per hari |
| `max_share_groups` | `500` | Maksimum grup duplikat yang dikembalikan di public share |
| `ai_provider` | `openai` / `gemini` / `fake` | Mendukung OpenAI (`gpt-4o-mini`) & Gemini (`gemini-2.5-flash` via OpenAI-compatible endpoint) |
| `login_failure_limit` | `5` | Batas gagal login per email & IP sebelum `429` |
| `login_failure_decay_minutes` | `15` | Durasi lockout gagal login |

---

## 7. Spesifikasi Detail Per Domain & Schema Aktual

### 7.1 Auth & Profil (`/auth/*`, `/me`)

**Schema `User` (`UserResource`)**
> Catatan: `UserResource` **tidak** mengembalikan `created_at` / `updated_at` (berbeda dari `openapi.yaml`).
```json
{
  "id": 1,
  "name": "Rina Test",
  "email": "rina@example.com",
  "role": "user",
  "is_active": true
}
```
Nilai `role`: `"user"` | `"admin"`.

**Endpoints**
- `POST /auth/register` (publik, `201` flat)
  Body: `{ "name": string, "email": string, "password": string (min 8), "password_confirmation": string }`
  Response: `{ user, access_token, refresh_token, expires_in, token_type }`
- `POST /auth/login` (publik, `200` flat, rate limit)
  Body: `{ "email": string, "password": string }`
  Response: `{ access_token, refresh_token, expires_in, token_type }`
  Error: `401` (salah kredensial atau `is_active == false`), `429` (limit gagal login tercapai).
- `POST /auth/refresh` (publik, `200` flat)
  Body: `{ "refresh_token": string }`
  Response: `{ access_token, refresh_token, expires_in, token_type }`
  Error: `401` (token tidak valid / dicabut / akun tidak aktif).
- `POST /auth/logout` (auth, `204`)
- `GET /me` (auth, `200` wrapped `data`)
- `PATCH /me` (auth, `200` wrapped `data`)
  Body: `{ "name": string }` (max 255)

---

### 7.2 Sources (`/sources`)

**Schema `Source` (`SourceResource`)**
```json
{
  "id": 1,
  "type": "file",
  "name": "data_pelanggan",
  "original_name": "data_pelanggan.csv",
  "storage_path": "sources/users/1/abc123_data_pelanggan.csv",
  "source_url": null,
  "sheet_gid": null,
  "columns": ["id", "nama", "email"],
  "row_count": 250,
  "status": "ready",
  "created_at": "2026-11-28T10:00:00.000000Z",
  "updated_at": "2026-11-28T10:00:00.000000Z"
}
```
Nilai `type`: `"file"` | `"link"`.
Nilai `status`: `"new"` | `"ready"` | `"failed"`.

**Endpoints**
- `GET /sources` (auth, cursor paginated)
  Query filters: `search`, `type` (`file`|`link`), `from` (`YYYY-MM-DD`), `to` (`YYYY-MM-DD`), `cursor`, `per_page`.
- `POST /sources` (auth, `201` flat)
  - Opsi 1 (Multipart Upload): field `file` (`.csv` atau `.xlsx`, maks `10240 KB` / 10 MB).
  - Opsi 2 (Link): field `source_url` (wajib `https://`). Mendukung tautan **Google Sheets** (`docs.google.com/spreadsheets/d/{id}...`) yang otomatis dikonversi ke export CSV beserta ekstraksi `gid`.
  - Proteksi keamanan server: **SSRF guard** memblokir skema non-HTTPS, IP privat/loopback/link-local IPv4 & IPv6, serta maksimal 3 redirect.
  - Error: `422` jika ekstensi tidak diizinkan, melebihi 10 MB / 10.000 baris / 50 kolom, file kosong, atau URL ditolak SSRF guard.
- `GET /sources/{source}` (auth, `200` wrapped `data`; `404` jika milik user lain)
- `PATCH /sources/{source}` (auth, `200` wrapped `data`)
  Body: `{ "name": string }` (required, max 255)
- `DELETE /sources/{source}` (auth, `204`)
  Error: **`409 Conflict`** jika masih ada analisis berstatus `queued` atau `processing` yang menggunakan source ini.

---

### 7.3 Configs (`/configs`)

**Schema `Config` (`ConfigResource`)**
```json
{
  "id": 1,
  "name": "Cek Email Duplikat",
  "key_columns": ["email"],
  "normalize_case": true,
  "normalize_trim": true,
  "created_at": "2026-11-28T10:05:00.000000Z",
  "updated_at": "2026-11-28T10:05:00.000000Z"
}
```

**Endpoints**
- `GET /configs` (auth, cursor paginated). Query filter: `search`, `cursor`, `per_page`.
- `POST /configs` (auth, `201` flat)
  Body: `{ "name": string, "key_columns": string[] (min 1), "normalize_case"?: bool, "normalize_trim"?: bool }`
- `GET /configs/{config}` (auth, `200` wrapped `data`)
- `PATCH /configs/{config}` (auth, `200` wrapped `data`) — semua field opsional (`sometimes`).
- `DELETE /configs/{config}` (auth, `204`)

---

### 7.4 Analyses & History (`/analyses`, `/history`)

**Schema `Analysis` (`AnalysisResource`)**
```json
{
  "id": 1,
  "source_id": 1,
  "config_id": 1,
  "label": "Cek Email Duplikat",
  "status": "done",
  "ai_consent_at": "2026-11-28T10:10:00.000000Z",
  "error_message": null,
  "hidden_at": null,
  "started_at": "2026-11-28T10:10:02.000000Z",
  "finished_at": "2026-11-28T10:10:05.000000Z",
  "created_at": "2026-11-28T10:10:00.000000Z",
  "updated_at": "2026-11-28T10:10:05.000000Z"
}
```
Nilai `status`: `"queued"` | `"processing"` | `"done"` | `"failed"`.

**Catatan Penting Perilaku Server**:
- Saat `POST /analyses`, field `label` **tidak** divalidasi di `StoreAnalysisRequest`, sehingga backend selalu memakai `config->name` sebagai `label` awal. Jika user ingin memberi label kustom, lakukan `PATCH /analyses/{id}` setelah analisis dibuat (tidak sedang `processing`).
- `ai_consent` **wajib bernilai `true` / accepted** (`['required', 'accepted']`), jika tidak -> `422`.
- Saat job AI gagal atau kuota harian AI (`20 req/user/hari`) habis, **analisis tetap berstatus `done`** dengan `report.summary = null` dan pesan penyebab dicatat pada `analysis.error_message`.

**Endpoints**
- `GET /analyses` (auth, cursor paginated; hanya yang `hidden_at == null`).
  Query filters: `status`, `source_id`, `from`, `to`, `cursor`, `per_page`.
- `POST /analyses` (auth, **`202 Accepted`**, flat)
  Body: `{ "source_id": int, "config_id": int, "ai_consent": true }`
- `GET /analyses/{analysis}` (auth, `200` wrapped `data`)
- `PATCH /analyses/{analysis}` (auth, `200` wrapped `data`)
  Body: `{ "label"?: string, "config_id"?: int }`.
  Jika `config_id` berubah -> status kembali `queued` dan job `ProcessAnalysis` diantrekan ulang.
  Error: **`409 Conflict`** jika status saat ini `processing`.
- `DELETE /analyses/{analysis}` (auth, `204`)
  Error: **`409 Conflict`** jika status `processing`. Menghapus analisis akan men-cascade report & groups.
- `POST /analyses/{analysis}/retry` (auth, **`202 Accepted`**, flat)
  Hanya diizinkan jika status `failed`; selain itu -> **`409 Conflict`**.
- `GET /history` (auth, cursor paginated; hanya `hidden_at == null`).
  Query filters: `source_id`, `from`, `to`, `cursor`, `per_page`.
- `DELETE /history/{analysis}` (auth, `204`) — soft-hide dari riwayat dengan mengisi `hidden_at = now()` (tidak menghapus report/analisis dari DB).

---

### 7.5 Reports (`/reports`)

**Schema `Report` (`ReportResource`)**
```json
{
  "id": 1,
  "analysis_id": 1,
  "title": "Cek Email Duplikat",
  "notes": "Perlu dibersihkan tim CS",
  "summary": "Ditemukan 3 kelompok duplikasi yang melibatkan 7 baris.",
  "duplicate_group_count": 3,
  "affected_row_count": 7,
  "ai_model": "gemini-2.5-flash",
  "created_at": "2026-11-28T10:10:05.000000Z",
  "updated_at": "2026-11-28T10:12:00.000000Z"
}
```
> Catatan: `notes` ada di `ReportResource` aktual dan bisa diubah via `PATCH /reports/{id}`.

**Schema `ReportGroup` (`ReportGroupResource`)**
```json
{
  "id": 10,
  "key_value": "budi@example.com",
  "row_numbers": [2, 14, 29],
  "row_count": 3
}
```

**Endpoints**
- `GET /reports` (auth, cursor paginated). Query filters: `search`, `from`, `to`, `cursor`, `per_page`.
- `GET /reports/{report}` (auth, `200` wrapped `data`).
- `PATCH /reports/{report}` (auth, `200` wrapped `data`).
  Body: `{ "title"?: string, "notes"?: string | null }`.
- `DELETE /reports/{report}` (auth, `204`).
- `GET /reports/{report}/groups` (auth, cursor paginated). Query params: `cursor`, `per_page`.
- `GET /reports/{report}/export?format=csv` (auth, `200 text/csv`).
  Header CSV: `key_value,row_count,row_numbers`.
  Error `422` jika `format` selain `csv`.

---

### 7.6 Shares & Public Share (`/shares`, `/public/shares/{token}`)

**Schema `Share` (`ShareResource`)**
```json
{
  "id": 1,
  "report_id": 1,
  "token_hash": null,
  "expires_at": "2026-12-05T10:15:00.000000Z",
  "revoked_at": null,
  "is_active": true,
  "created_at": "2026-11-28T10:15:00.000000Z",
  "updated_at": "2026-11-28T10:15:00.000000Z"
}
```

**Endpoints**
- `GET /shares` (auth, cursor paginated).
  Query filters: `search` (judul report), `status` (dipisah koma: `active`, `expired`, `revoked`), `cursor`, `per_page`.
- `POST /shares` (auth, **`201 Created`**, flat)
  Body: `{ "report_id": int, "expires_in_days": 1 | 7 | 30 }` *(selain 1, 7, atau 30 -> `422`)*.
  Response:
  ```json
  {
    "token": "<64-char-plain-token-hanya-muncul-sekali>",
    "url": "http://localhost:8000/api/v1/public/shares/<token>",
    "expires_at": "2026-12-05T10:15:00.000000Z",
    "share": { /* Share */ }
  }
  ```
- `GET /shares/{share}` (auth, `200` wrapped `data`) — `token` plain tidak pernah dikembalikan lagi; `token_hash` selalu `null`.
- `PATCH /shares/{share}` (auth, `200` wrapped `data`).
  Body: `{ "expires_in_days": 1 | 7 | 30 }`.
- `POST /shares/{share}/revoke` (auth, `200` wrapped `data`).
- `GET /public/shares/{token}` (publik, tanpa auth, rate limit 60/menit/IP, flat JSON):
  ```json
  {
    "title": "Cek Email Duplikat",
    "summary": "Ditemukan 3 kelompok duplikasi...",
    "duplicate_group_count": 3,
    "groups": [
      {
        "key_value": "budi@example.com",
        "row_numbers": [2, 14, 29],
        "row_count": 3
      }
    ],
    "notes": "Perlu dibersihkan tim CS"
  }
  ```
  Maksimal `500` grup. Jika token tidak ditemukan, kedaluwarsa, atau sudah dicabut -> selalu **`404`** dengan bentuk error identik.

---

### 7.7 Admin Endpoints (`/admin/*`, butuh `role == "admin"`)

Non-admin selalu menerima **`403 Forbidden`**.

| Endpoint | Method | Filter Query / Body | Response |
|---|---|---|---|
| `/admin/users` | `GET` | `search`, `role`, `is_active`, `cursor`, `per_page` | Cursor paginated `User` |
| `/admin/users` | `POST` | `name`, `email`, `password` (min 8), `role?` (`admin`\|`user`), `is_active?` | `201` flat `User` |
| `/admin/users/{user}` | `GET`/`PATCH`/`DELETE` | `PATCH`: `name?`, `email?`, `password?`, `role?`, `is_active?` | Wrapped `User` / `204` (`409` jika hapus diri sendiri) |
| `/admin/users/{user}/toggle-active` | `POST` | — | Wrapped `User` (`409` jika akun sendiri) |
| `/admin/sources` | `GET` | `user_id`, `search`, `type`, `from`, `to`, `cursor`, `per_page` | Cursor paginated `Source` |
| `/admin/sources/{source}` | `GET`/`PATCH`/`DELETE` | `PATCH`: `name` | Wrapped `Source` / `204` (`409` jika ada analisis aktif) |
| `/admin/analyses` | `GET` | `user_id`, `status`, `source_id`, `from`, `to`, `cursor`, `per_page` | Cursor paginated `Analysis` |
| `/admin/analyses/{analysis}` | `GET`/`PATCH`/`DELETE` | `PATCH`: `label?`, `config_id?` | Wrapped `Analysis` / `204` (`409` jika `processing`) |
| `/admin/reports` | `GET` | `user_id`, `search`, `from`, `to`, `cursor`, `per_page` | Cursor paginated `Report` |
| `/admin/reports/{report}` | `GET`/`PATCH`/`DELETE` | `PATCH`: `title?`, `notes?` | Wrapped `Report` / `204` |
| `/admin/shares` | `GET` | `user_id`, `search`, `status`, `cursor`, `per_page` | Cursor paginated `Share` |
| `/admin/shares/{share}` | `GET`/`PATCH`/`DELETE` | `PATCH`: `expires_in_days` (`1\|7\|30`) | Wrapped `Share` / `204` |
| `/admin/shares/{share}/revoke` | `POST` | — | Wrapped `Share` |
| `/admin/audit-logs` | `GET` | `action`, `actor_id`, `cursor`, `per_page` | Cursor paginated `AuditLog` (`id`, `actor_id`, `action`, `target_type`, `target_id`, `ip`, `created_at`) |
