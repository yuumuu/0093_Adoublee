  
**Spesifikasi Kebutuhan Perangkat Lunak**   
**Dokumen** 

**Adoublee:** Aplikasi Android Analisis Duplikasi Data Berbasis AI

Haidar Yahya Mudhofar

| ID Dokumen | SRS-ADOUBLEE-v0.1 |
| :---- | :---- |
| Nomor Versi | 0.1 |
| Tanggal Terbit | 28 November 2026 |
| Klasifikasi | Publik |

**Pemberitahuan Hak Cipta**

© Adoublee, 2026

Hak Cipta Dilindungi

Informasi dalam dokumen ini merupakan milik Adoublee. Tidak ada bagian dari dokumen ini yang boleh direproduksi, disimpan dalam sistem pencarian, atau dikirimkan dalam bentuk dan dengan cara apa pun, baik mekanis, fotokopi, rekaman, maupun lainnya, tanpa izin tertulis dari Adoublee. Menurut hukum, penyalinan termasuk menerjemahkan ke bahasa atau format lain. Tindakan hukum akan diambil terhadap setiap pelanggaran.

Informasi dalam dokumen ini dapat berubah sewaktu-waktu tanpa pemberitahuan dan tidak menimbulkan kewajiban kontraktual bagi Adoublee. Adoublee berhak melakukan perubahan pada produk atau layanan yang dijelaskan dalam dokumen ini kapan saja tanpa pemberitahuan. Adoublee tidak bertanggung jawab atas konsekuensi langsung maupun tidak langsung dari penggunaan informasi yang terkandung dalam dokumen ini.

**Riwayat Revisi**

| Tanggal | Versi | Deskripsi  | Penulis |
| :---- | :---- | :---- | :---- |
| 28/11/2026 | 0.1 | Perancangan ulang. Alur diproses AI, input tautan spreadsheet, tamu sebagai penampil hasil, dan penyesuaian dengan Pedoman Project Akhir PAM 2026\. | Haidar Yahya Mudhofar |

| Ditinjau Oleh (Dosen) | Signature | Date |
| :---- | :---- | :---- |
|  |  |  |

**Tanda tangan peninjau menandakan rekomendasi penerimaan dokumen ini.**

**Pengesahan** 

| Prepared By | Acknowledged By |
| :---- | :---- |
|   |  |
| Haidar Yahya Mudhofar — Pengembang | \<Name\> |
| Pengembang | Title: \<Position\> |
| Adoublee | Adoublee |
| Date: | Date:  |

| Accepted By | Accepted By |
| :---- | :---- |
|   |  |
| \<Name\> | \<Name\> |
| Title: \<Position\> | Title: \<Position\> |
| Adoublee | Adoublee |
| Date: | Date:  |

**Daftar Isi**

**[1 Pendahuluan	7](#1-pendahuluan)**

[1.1 Tujuan	7](#1.1-tujuan)

[1.2 Konvensi Dokumen	7](#1.2-konvensi-dokumen)

[1.3 Audiens dan Saran Membaca	7](#1.3-audiens-dan-saran-membaca)

[1.4 Ruang Lingkup Proyek	7](#1.4-ruang-lingkup-proyek)

[1.5 Referensi	8](#1.5-referensi)

[1.6 Akronim dan Singkatan	8](#1.6-akronim-dan-singkatan)

[**2 Deskripsi Umum	9**](#2-deskripsi-umum)

[2.1 Perspektif Produk	9](#2.1-perspektif-produk)

[2.2 Fitur Produk	9](#2.2-fitur-produk)

[2.3 Kelas Pengguna dan Karakteristik	10](#2.3-kelas-pengguna-dan-karakteristik)

[2.4 Lingkungan Operasi	10](#2.4-lingkungan-operasi)

[2.5 Batasan Desain dan Implementasi	10](#2.5-batasan-desain-dan-implementasi)

[2.6 Dokumentasi Pengguna	11](#2.6-dokumentasi-pengguna)

[2.7 Asumsi dan Ketergantungan	11](#2.7-asumsi-dan-ketergantungan)

[**3 Fitur Sistem	11**](#3-fitur-sistem)

[3.1 Autentikasi dan Peran	11](#3.1-autentikasi-dan-peran)

[3.1.1 Deskripsi dan Prioritas	11](#3.1.1-deskripsi-dan-prioritas)

[3.1.2 Urutan Stimulus dan Respons	12](#3.1.2-urutan-stimulus-dan-respons)

[3.1.3 Kebutuhan Fungsional	12](#3.1.3-kebutuhan-fungsional)

[3.2 Sumber Data (Berkas dan Tautan)	12](#3.2-sumber-data-\(berkas-dan-tautan\))

[3.2.1 Deskripsi dan Prioritas	12](#3.2.1-deskripsi-dan-prioritas)

[3.2.2 Urutan Stimulus dan Respons	12](#3.2.2-urutan-stimulus-dan-respons)

[3.2.3 Kebutuhan Fungsional	13](#3.2.3-kebutuhan-fungsional)

[3.3 Analisis Duplikasi	13](#3.3-analisis-duplikasi)

[3.3.1 Deskripsi dan Prioritas	13](#3.3.1-deskripsi-dan-prioritas)

[3.3.2 Urutan Stimulus dan Respons	13](#3.3.2-urutan-stimulus-dan-respons)

[3.3.3 Kebutuhan Fungsional	14](#3.3.3-kebutuhan-fungsional)

[3.4 Laporan dan Dokumen	15](#3.4-laporan-dan-dokumen)

[3.4.1 Deskripsi dan Prioritas	15](#3.4.1-deskripsi-dan-prioritas)

[3.4.2 Urutan Stimulus dan Respons	15](#3.4.2-urutan-stimulus-dan-respons)

[3.4.3 Kebutuhan Fungsional	15](#3.4.3-kebutuhan-fungsional)

[3.5 Tautan Bagikan	15](#3.5-tautan-bagikan)

[3.5.1 Deskripsi dan Prioritas	15](#3.5.1-deskripsi-dan-prioritas)

[3.5.2 Urutan Stimulus dan Respons	16](#3.5.2-urutan-stimulus-dan-respons)

[3.5.3 Kebutuhan Fungsional	16](#3.5.3-kebutuhan-fungsional)

[3.6 Konfigurasi Analisis	16](#3.6-konfigurasi-analisis)

[3.6.1 Deskripsi dan Prioritas	16](#3.6.1-deskripsi-dan-prioritas)

[3.6.2 Urutan Stimulus dan Respons	16](#3.6.2-urutan-stimulus-dan-respons)

[3.6.3 Kebutuhan Fungsional	16](#3.6.3-kebutuhan-fungsional)

[3.7 Histori dan Profil	17](#3.7-histori-dan-profil)

[3.7.1 Deskripsi dan Prioritas	17](#3.7.1-deskripsi-dan-prioritas)

[3.7.2 Urutan Stimulus dan Respons	17](#3.7.2-urutan-stimulus-dan-respons)

[3.7.3 Kebutuhan Fungsional	17](#3.7.3-kebutuhan-fungsional)

[3.8 Penampil Tamu	17](#3.8-penampil-tamu)

[3.8.1 Deskripsi dan Prioritas	17](#3.8.1-deskripsi-dan-prioritas)

[3.8.2 Urutan Stimulus dan Respons	18](#3.8.2-urutan-stimulus-dan-respons)

[3.8.3 Kebutuhan Fungsional	18](#3.8.3-kebutuhan-fungsional)

[3.9 Navigasi dan Alur Cepat	18](#3.9-navigasi-dan-alur-cepat)

[3.9.1 Deskripsi dan Prioritas	18](#3.9.1-deskripsi-dan-prioritas)

[3.9.2 Urutan Stimulus dan Respons	18](#3.9.2-urutan-stimulus-dan-respons)

[3.9.3 Kebutuhan Fungsional	18](#3.9.3-kebutuhan-fungsional)

[**4 Kebutuhan Antarmuka Eksternal	19**](#4-kebutuhan-antarmuka-eksternal)

[4.1 Antarmuka Pengguna	19](#4.1-antarmuka-pengguna)

[4.2 Antarmuka Perangkat Keras	19](#4.2-antarmuka-perangkat-keras)

[4.3 Antarmuka Perangkat Lunak	19](#4.3-antarmuka-perangkat-lunak)

[4.4 Antarmuka Komunikasi	20](#4.4-antarmuka-komunikasi)

[**5 Kebutuhan Nonfungsional Lainnya	20**](#5-kebutuhan-nonfungsional-lainnya)

[5.1 Kebutuhan Kinerja	20](#5.1-kebutuhan-kinerja)

[5.2 Kebutuhan Keselamatan	21](#5.2-kebutuhan-keselamatan)

[5.3 Kebutuhan Keamanan dan Privasi	21](#5.3-kebutuhan-keamanan-dan-privasi)

[5.4 Atribut Kualitas Perangkat Lunak	22](#5.4-atribut-kualitas-perangkat-lunak)

[**6 Kebutuhan Lainnya	22**](#6-kebutuhan-lainnya)

[**Lampiran A: Glosarium	23**](#lampiran-a:-glosarium)

[**Lampiran B: Pemetaan Pedoman Project Akhir PAM 2026	23**](#lampiran-b:-pemetaan-pedoman-project-akhir-pam-2026)

# 

# **1 Pendahuluan** {#1-pendahuluan}

## *1.1 Tujuan* {#1.1-tujuan}

Dokumen ini mendefinisikan kebutuhan perangkat lunak Adoublee versi 0.1. Adoublee adalah aplikasi Android yang membantu pengguna menemukan baris duplikat pada data tabular, berupa berkas CSV atau XLSX maupun tautan Google Sheets publik. Analisis dilakukan oleh backend Laravel, lalu layanan AI menyusun ringkasan laporan. Pengguna dapat membagikan hasil kepada Tamu melalui tautan hanya-baca.  
Cakupan dokumen ini adalah aplikasi mobile Android berbasis Kotlin dan Jetpack Compose. Backend Laravel dan MySQL dijelaskan sebagai ketergantungan dan kontrak antarmuka pada Bagian 4.3. Spesifikasi backend dicatat di PRD terpisah.

## *1.2 Konvensi Dokumen* {#1.2-konvensi-dokumen}

- Setiap kebutuhan memiliki ID dengan format **REQ-\<modul\>-\<nomor\>**, misalnya REQ-ANA-01.  
- Kata harus menunjukkan kebutuhan wajib. Kata dapat menunjukkan kebutuhan opsional.  
- **Prioritas:** Tinggi (wajib pada versi 0.1), Sedang (direncanakan), dan Rendah (jika waktu memungkinkan).  
- **TBD** (to be determined) menandakan keputusan yang belum final. Daftarnya ada di Bagian 6\.

## *1.3 Audiens dan Saran Membaca* {#1.3-audiens-dan-saran-membaca}

- **Dosen dan pembimbing:** Bagian 1 dan 2 untuk gambaran umum, Bagian 3 untuk kebutuhan fungsional, dan Lampiran B untuk pemetaan pedoman.  
- **Pengembang Android:** Bagian 2, 3, 4, dan 5\.  
- **Penguji:** Bagian 3 untuk skenario uji dan Bagian 5 untuk target kinerja dan keamanan.

## *1.4 Ruang Lingkup Proyek* {#1.4-ruang-lingkup-proyek}

Data spreadsheet sering memuat baris duplikat, misalnya nama dan nomor induk yang sama ditulis dua kali. Pemeriksaan manual lambat dan mudah terlewat. Adoublee memungkinkan pengguna memasukkan data dari berkas atau tautan publik, memilih kolom kunci, lalu menerima laporan duplikat yang dilengkapi ringkasan AI.  
**Termasuk dalam versi 0.1:** autentikasi dan peran Pengguna, Tamu sebagai penampil hasil, sumber data, analisis, laporan dengan ekspor CSV, tautan bagikan, konfigurasi analisis, histori, dan profil.  
**Di luar cakupan:** spreadsheet privat yang memerlukan login Google (tidak memakai OAuth), antarmuka admin web, ekspor PDF, notifikasi push, dan fitur yang tercatat di Bagian 6\.

## *1.5 Referensi* {#1.5-referensi}

- Pedoman Project Akhir Pengembangan Aplikasi Mobile 2026\.  
- Software Requirement Specification Document Template versi 0.1 (1 Desember 2025).  
- Dokumentasi Android Developers: Jetpack Compose, Navigation Compose, Android Keystore, Storage Access Framework, dan Share Intent.  
- RFC 7519 (JSON Web Token), RFC 6750 (Bearer Token), dan RFC 7807 (Problem Details for HTTP APIs).  
- Dokumentasi Laravel untuk antrean dan autentikasi API, serta dokumentasi paket JWT yang dipilih (TBD).  
- Dokumentasi Google Sheets mengenai ekspor CSV untuk tautan yang dapat dilihat publik.

## *1.6 Akronim dan Singkatan* {#1.6-akronim-dan-singkatan}

- **API:** Application Programming Interface  
- **JWT:** JSON Web Token  
- **CRUDS:** Create, Read, Update, Delete, Search  
- **MVVM:** Model-View-ViewModel  
- **CSV / XLSX:** Comma-Separated Values / Office Open XML Spreadsheet  
- **AI:** Artificial Intelligence  
- **SSRF:** Server-Side Request Forgery  
- **ANR:** Application Not Responding  
- **HTTPS:** Hypertext Transfer Protocol Secure  
- **PAM:** Pengembangan Aplikasi Mobile

# **2 Deskripsi Umum** {#2-deskripsi-umum}

## *2.1 Perspektif Produk* {#2.1-perspektif-produk}

Adoublee adalah produk baru. Aplikasi Android menjadi antarmuka bagi Pengguna dan Tamu. Backend Laravel dengan MySQL menyimpan akun, sumber data, analisis, laporan, dan tautan bagikan, serta memanggil layanan AI.  
Alur utama: Pengguna memasukkan berkas atau tautan, backend mendeteksi baris duplikat, laporan dibuat, layanan AI menyusun ringkasan, Pengguna membaca hasil, lalu membagikan laporan ke Tamu melalui tautan.  
Entitas data utama (enam entitas yang saling terhubung dan ditampilkan di antarmuka):

- **Pengguna:** nama, email, peran, dan status akun. Memiliki banyak sumber, konfigurasi, analisis, dan tautan.  
- **Sumber Data:** jenis (berkas atau tautan), nama, daftar kolom (dinamis), dan jumlah baris. Menjadi input analisis.  
- **Konfigurasi Analisis:** nama, kolom kunci (dinamis sesuai sumber), dan aturan normalisasi. Dipakai oleh analisis.  
- **Analisis:** status deteksi, status AI, waktu proses, dan pesan kesalahan. Menghasilkan satu laporan.  
- **Laporan:** judul, catatan, ringkasan AI (dapat kosong), kelompok duplikat, dan berkas ekspor CSV.  
- **Tautan Bagikan:** token, masa berlaku (1, 7, atau 30 hari), dan status (aktif, kedaluwarsa, atau dicabut).

## *2.2 Fitur Produk* {#2.2-fitur-produk}

- **F1 Autentikasi dan peran:** daftar, masuk, dan keluar untuk Pengguna. Tamu tidak memerlukan akun.  
- **F2 Sumber data:** tambah, baca, ubah, hapus, dan cari sumber dari berkas atau tautan publik.  
- **F3 Analisis duplikasi:** buat, pantau, ubah konfigurasi, hapus, dan cari analisis. Ringkasan AI dibuat terpisah dari deteksi.  
- **F4 Laporan dan dokumen:** baca, ubah catatan, hapus, cari, dan ekspor ke CSV.  
- **F5 Tautan bagikan:** buat, baca, ubah masa berlaku, cabut, dan cari.  
- **F6 Konfigurasi analisis:** CRUDS konfigurasi kolom kunci yang dapat dipakai ulang.  
- **F7 Histori dan profil:** lihat dan cari histori, sembunyikan item histori, ubah profil, ganti kata sandi, dan hapus akun.  
- **F8 Penampil tamu:** membuka laporan yang dibagikan tanpa akun.

## *2.3 Kelas Pengguna dan Karakteristik* {#2.3-kelas-pengguna-dan-karakteristik}

- **Pengguna (User):** pengguna terdaftar yang menjalankan fitur F1 sampai F7. Hanya dapat mengakses data miliknya sendiri.  
- **Tamu (Guest):** penerima tautan tanpa akun. Hanya dapat membaca laporan yang dibagikan melalui F8.

Peran Admin (web) berada di luar cakupan dokumen ini.

## *2.4 Lingkungan Operasi* {#2.4-lingkungan-operasi}

- **Perangkat:** ponsel Android dengan layar minimal 5 inci.  
- **Sistem operasi:** Android 8.0 (API 26\) atau lebih baru. Versi minimum final: TBD.  
- **Koneksi internet:** diperlukan untuk semua fitur, kecuali membuka berkas ekspor yang sudah tersimpan.  
- **Penyimpanan:** ruang kosong minimal sebesar berkas yang diunggah atau diekspor. Disarankan 100 MB.

## *2.5 Batasan Desain dan Implementasi* {#2.5-batasan-desain-dan-implementasi}

- Pemrosesan dan deteksi duplikat dijalankan di backend Laravel (PHP 8.3) dengan MySQL 8\. Aplikasi tidak memproses data mentah.  
- **Autentikasi memakai JWT:** token akses berumur 15 menit dan token penyegar berumur 30 hari.  
- **Antrean kerja dijalankan di backend.** Hosting harus mendukung worker yang berjalan terus-menerus.  
- Antarmuka dibangun dengan Jetpack Compose dan Material 3\. Navigasi memakai Navigation Compose. Arsitektur MVVM dengan StateFlow.  
- **Room tidak digunakan.** Penyimpanan lokal berupa berkas dan DataStore. Token disimpan dengan Android Keystore.  
- Kunci layanan AI dan kredensial MySQL tidak boleh berada di aplikasi.  
- **Penyedia AI: Gemini API tier gratis dengan model Flash, dibalik antarmuka AiSummarizer agar penyedia dapat diganti.**  
- Pengerjaan bersifat individu dan dibatasi waktu satu semester.

## *2.6 Dokumentasi Pengguna* {#2.6-dokumentasi-pengguna}

- Panduan singkat di dalam aplikasi yang menjelaskan jenis aturan dan cara membuat tautan bagikan.  
- README repositori yang berisi cara menjalankan backend dan aplikasi serta dokumentasi timeline progres pengembangan sistem pekanan.

## *2.7 Asumsi dan Ketergantungan* {#2.7-asumsi-dan-ketergantungan}

- **Asumsi: data uji memiliki hingga 5.000 baris dan 30 kolom.** Target kinerja diukur pada ukuran ini.  
- **Asumsi:** tautan yang didukung hanya Google Sheets yang dapat dilihat publik dan tautan langsung ke berkas CSV atau XLSX publik.  
- **Asumsi:** autentikasi cukup dengan email dan kata sandi.  
- **Ketergantungan:** backend Laravel dengan kontrak endpoint pada Bagian 4.3.  
- **Ketergantungan:** layanan AI eksternal yang dipanggil oleh backend, yaitu Gemini API tier gratis (model Flash).  
- **Ketergantungan:** paket JWT untuk Laravel (PHP-Open-Source-Saver/jwt-auth).  
- **Ketergantungan Android:** Retrofit, OkHttp, kotlinx.serialization, Navigation Compose, DataStore, dan file picker.

# **3 Fitur Sistem** {#3-fitur-sistem}

Kebutuhan fungsional dikelompokkan per fitur. Setiap kebutuhan memiliki ID unik dan dapat diuji secara terpisah.

## *3.1 Autentikasi dan Peran* {#3.1-autentikasi-dan-peran}

### **3.1.1 Deskripsi dan Prioritas** {#3.1.1-deskripsi-dan-prioritas}

Pengguna mendaftar, masuk, dan keluar dengan email dan kata sandi. Sesi dijaga dengan JWT akses dan penyegar. Tamu tidak memerlukan akun. Prioritas: Tinggi.

### **3.1.2 Urutan Stimulus dan Respons** {#3.1.2-urutan-stimulus-dan-respons}

- Pengguna mendaftar dengan nama, email, dan kata sandi. Aplikasi masuk otomatis setelah pendaftaran berhasil.  
- Pengguna masuk. Aplikasi menyimpan token akses dan penyegar secara terenkripsi.  
- Token akses kedaluwarsa. Aplikasi memperbaruinya secara otomatis. Jika penyegar tidak valid, Pengguna diminta masuk ulang.  
- Pengguna keluar. Sesi dicabut di server dan token dihapus dari perangkat.

  ### **3.1.3 Kebutuhan Fungsional** {#3.1.3-kebutuhan-fungsional}

- **REQ-AKS-01:** Aplikasi menyediakan daftar, masuk, dan keluar melalui endpoint JWT backend. **(Tinggi)**  
- **REQ-AKS-02:** Token akses dan penyegar disimpan dengan Android Keystore dan tidak boleh tercatat di log. **(Tinggi)**  
- **REQ-AKS-03:** Token akses diperbarui otomatis dengan token penyegar. Jika gagal, Pengguna diminta masuk ulang tanpa kehilangan data lokal. **(Tinggi)**  
- **REQ-AKS-04:** Aplikasi membedakan peran Pengguna dan Tamu. Menu yang memerlukan akun tidak tampil untuk Tamu. Jika Tamu membuka fitur khusus Pengguna, aplikasi menampilkan pesan dan tombol masuk. **(Tinggi)**

## *3.2 Sumber Data (Berkas dan Tautan)* {#3.2-sumber-data-(berkas-dan-tautan)}

### **3.2.1 Deskripsi dan Prioritas** {#3.2.1-deskripsi-dan-prioritas}

Pengguna menambahkan sumber data dari berkas CSV atau XLSX, atau dari tautan Google Sheets publik dan tautan langsung ke berkas publik. Backend membaca daftar kolom dan jumlah baris. Fitur ini memiliki CRUDS penuh. Prioritas: Tinggi.

### **3.2.2 Urutan Stimulus dan Respons** {#3.2.2-urutan-stimulus-dan-respons}

- Pengguna memilih Berkas atau Tautan, mengisi sumber, lalu melihat pratinjau kolom dan jumlah baris.  
- Pengguna mengubah nama atau menghapus sumber. Penghapusan ditolak jika ada analisis yang sedang antre atau berjalan.  
- Pengguna mencari sumber berdasarkan nama, jenis, atau tanggal.

  ### **3.2.3 Kebutuhan Fungsional** {#3.2.3-kebutuhan-fungsional}

- **REQ-SMB-01:** Aplikasi menerima berkas CSV berenkode UTF-8 dan XLSX (sheet pertama). Format lain ditolak dengan pesan Format tidak didukung. **(Tinggi)**  
- **REQ-SMB-02:** Aplikasi menerima tautan Google Sheets publik dan tautan langsung ke CSV atau XLSX publik. Tautan privat ditolak dengan kode *SOURCE\_NOT\_PUBLIC* dan pesan: Spreadsheet tidak publik. Ubah akses ke Siapa saja yang memiliki link. **(Tinggi)**  
- **REQ-SMB-03:** Backend memvalidasi tautan sebelum mengambil data: hanya HTTPS, alamat tujuan publik (bukan privat, loopback, atau link-local), maksimal 3 redirect dengan pemeriksaan ulang di setiap tujuan, dan timeout 10 detik. Respons berupa HTML, termasuk halaman login Google, ditolak. **(Tinggi)**  
- **REQ-SMB-04:** Backend memeriksa Content-Type (text/csv, text/plain, application/octet-stream, atau MIME XLSX) dan struktur minimal (ada baris header dan satu baris data) sebelum sumber disimpan. **(Tinggi)**  
- **REQ-SMB-05:** Batas 5 MB, 5.000 baris, dan 30 kolom. Untuk XLSX, ukuran isi tidak terkompresi maksimal 100 MB. Pelanggaran ditolak dengan pesan yang menjelaskan batasnya. **(Tinggi)**  
- **REQ-SMB-06:** Aplikasi menyediakan CRUDS sumber data: tambah, baca daftar dan detail, ubah nama, hapus dengan konfirmasi, dan cari. **(Tinggi)**

## *3.3 Analisis Duplikasi* {#3.3-analisis-duplikasi}

### **3.3.1 Deskripsi dan Prioritas** {#3.3.1-deskripsi-dan-prioritas}

Pengguna membuat analisis dari sumber data dan konfigurasi. Deteksi duplikat dijalankan backend secara asinkron. Ringkasan AI dibuat terpisah, sehingga kegagalan AI tidak menghapus hasil deteksi. Fitur ini memiliki CRUDS penuh. Prioritas: Tinggi.

### **3.3.2 Urutan Stimulus dan Respons** {#3.3.2-urutan-stimulus-dan-respons}

- Pengguna memilih sumber dan konfigurasi, lalu menyetujui pemrosesan AI pada dialog. Aplikasi menerima respons 202 dan menampilkan status antre.  
- Aplikasi memeriksa status setiap 3 detik sampai selesai atau gagal.  
- Jika deteksi gagal, aplikasi menampilkan alasan dan tombol Coba Lagi. Jika deteksi berhasil tetapi ringkasan AI gagal, laporan tetap dibuka dengan tombol Coba Ulang Ringkasan.  
- Pengguna mengubah konfigurasi (analisis diantrikan ulang) atau menghapus analisis beserta laporannya setelah konfirmasi.

  ### **3.3.3 Kebutuhan Fungsional** {#3.3.3-kebutuhan-fungsional}

- **REQ-ANA-01:** Analisis hanya dibuat jika Pengguna menyetujui pemrosesan AI. Tanpa persetujuan, backend menolak dengan kode AI\_CONSENT\_REQUIRED (422). **(Tinggi)**  
- **REQ-ANA-02:** Status deteksi berurutan: queued, processing, done, atau failed. Status deteksi terpisah dari status AI. **(Tinggi)**  
- **REQ-ANA-03:** Baris dikelompokkan berdasarkan kolom kunci setelah normalisasi. Laporan dibuat setelah deteksi selesai dan sebelum layanan AI dipanggil. **(Tinggi)**  
- **REQ-ANA-04:** Layanan AI hanya menerima statistik dan sampel maksimal 20 baris. Status AI berupa pending, ok, failed, atau quota\_exceeded. Saat quota\_exceeded, ai\_retry\_after\_at berisi waktu reset kuota. **(Tinggi)**  
- **REQ-ANA-05:** Jika AI gagal, lambat, atau kuota habis, laporan tetap tersimpan dengan ringkasan kosong dan pesan *ai\_error*. Hasil deteksi tetap dapat dilihat dan diekspor. **(Tinggi)**  
- **REQ-ANA-06:** Kuota ringkasan AI adalah 10 permintaan per pengguna per hari dan 200 permintaan per hari untuk seluruh sistem (zona waktu WIB). Laju permintaan ke layanan AI maksimal 8 per menit. Jika habis saat pengguna meminta coba ulang ringkasan, backend merespons 429 dengan kode AI\_QUOTA\_EXCEEDED dan retry\_after. Kegagalan di worker ditampilkan melalui ai\_status quota\_exceeded dan ai\_retry\_after\_at. **(Tinggi)**  
- **REQ-ANA-07:** Coba ulang deteksi hanya untuk status failed. Coba ulang ringkasan hanya untuk ai\_status failed atau quota\_exceeded, dan tidak meminta persetujuan ulang selama konfigurasi tidak berubah. **(Sedang)**  
- **REQ-ANA-08:** Setiap laporan dengan ringkasan AI memiliki flag ai\_generated. Klien menampilkan peringatan bahwa ringkasan dibuat oleh AI dan dapat mengandung kesalahan. **(Sedang)**

## *3.4 Laporan dan Dokumen* {#3.4-laporan-dan-dokumen}

### **3.4.1 Deskripsi dan Prioritas** {#3.4.1-deskripsi-dan-prioritas}

Laporan berisi ringkasan AI (jika tersedia), jumlah kelompok duplikat, daftar kelompok dengan pagination, dan catatan Pengguna. Create berupa ekspor CSV. Fitur ini memiliki CRUDS penuh. Prioritas: Tinggi.

### **3.4.2 Urutan Stimulus dan Respons** {#3.4.2-urutan-stimulus-dan-respons}

- Pengguna membuka laporan dari hasil analisis.  
- Pengguna menulis catatan atau mengubah judul, lalu menyimpannya.  
- Pengguna menekan Ekspor. Aplikasi membuat berkas CSV di penyimpanan lokal dan menawarkan Bagikan.  
- Pengguna mencari laporan berdasarkan judul atau tanggal, atau menghapus laporan setelah konfirmasi.

  ### **3.4.3 Kebutuhan Fungsional** {#3.4.3-kebutuhan-fungsional}

- **REQ-LAP-01:** Laporan menampilkan ringkasan AI atau pesan bahwa ringkasan belum tersedia, jumlah kelompok duplikat, jumlah baris terdampak, dan kelompok duplikat dengan pagination. **(Tinggi)**  
- **REQ-LAP-02:** Judul dan catatan dapat diubah dan disimpan ke backend. **(Tinggi)**  
- **REQ-LAP-03:** Ekspor hanya berformat CSV. Berkas disimpan di penyimpanan aplikasi, lalu dibagikan melalui Android share sheet. **(Tinggi)**  
- **REQ-LAP-04:** Berkas ekspor yang sudah tersimpan dapat dibaca ulang tanpa koneksi internet. **(Sedang)**  
- **REQ-LAP-05:** Laporan dapat dicari berdasarkan judul atau tanggal, dan dihapus setelah konfirmasi. **(Tinggi)**

## *3.5 Tautan Bagikan* {#3.5-tautan-bagikan}

### **3.5.1 Deskripsi dan Prioritas** {#3.5.1-deskripsi-dan-prioritas}

Pengguna membuat tautan hanya-baca untuk satu laporan dengan masa berlaku 1, 7, atau 30 hari. Fitur ini memiliki CRUDS penuh. Prioritas: Tinggi.

### **3.5.2 Urutan Stimulus dan Respons** {#3.5.2-urutan-stimulus-dan-respons}

- Pengguna menekan Bagikan, memilih masa berlaku, lalu menekan Buat Tautan. Aplikasi menyalin tautan ke papan klip.  
- Pengguna membuka daftar tautan, mengubah masa berlaku, atau mencabut tautan.  
- Pengguna mencari tautan berdasarkan judul laporan atau status.

  ### **3.5.3 Kebutuhan Fungsional** {#3.5.3-kebutuhan-fungsional}

- **REQ-BAG-01:** Token acak minimal 128 bit dibuat backend dan hanya disimpan sebagai hash. Token asli hanya ditampilkan sekali. **(Tinggi)**  
- **REQ-BAG-02:** Masa berlaku hanya 1, 7, atau 30 hari. Nilai lain ditolak. **(Tinggi)**  
- **REQ-BAG-03:** Tautan yang dicabut atau kedaluwarsa tidak dapat dibuka, dan statusnya ditampilkan dengan jelas. **(Tinggi)**  
- **REQ-BAG-04:** Aplikasi menyediakan operasi baca daftar dan detail, ubah masa berlaku, cabut, dan cari. **(Tinggi)**

## *3.6 Konfigurasi Analisis* {#3.6-konfigurasi-analisis}

### **3.6.1 Deskripsi dan Prioritas** {#3.6.1-deskripsi-dan-prioritas}

Konfigurasi menyimpan kolom kunci dan aturan normalisasi yang dapat dipakai ulang. Fitur ini memiliki CRUDS penuh. Prioritas: Sedang.

### **3.6.2 Urutan Stimulus dan Respons** {#3.6.2-urutan-stimulus-dan-respons}

- Pengguna memilih sumber, memilih satu atau lebih kolom kunci dan aturan normalisasi, lalu menyimpan konfigurasi dengan nama.  
- Pengguna mengubah atau menghapus konfigurasi. Analisis yang sudah dibuat tidak berubah.

  ### **3.6.3 Kebutuhan Fungsional** {#3.6.3-kebutuhan-fungsional}

- **REQ-KON-01:** Daftar kolom kunci bersifat dinamis mengikuti kolom sumber data yang dipilih. **(Tinggi)**  
- **REQ-KON-02:** Normalisasi mengabaikan huruf besar atau kecil dan spasi di awal atau akhir nilai. **(Tinggi)**  
- **REQ-KON-03:** Aplikasi menyediakan CRUDS konfigurasi, termasuk pencarian berdasarkan nama. **(Tinggi)**  
- **REQ-KON-04:** Mengubah atau menghapus konfigurasi tidak mengubah analisis dan laporan yang sudah dibuat. **(Sedang)**

## *3.7 Histori dan Profil* {#3.7-histori-dan-profil}

### **3.7.1 Deskripsi dan Prioritas** {#3.7.1-deskripsi-dan-prioritas}

Histori mencatat seluruh analisis Pengguna. Profil menampilkan dan mengubah data akun, termasuk kata sandi, serta dapat menghapus akun. Prioritas: Sedang.

### **3.7.2 Urutan Stimulus dan Respons** {#3.7.2-urutan-stimulus-dan-respons}

- Pengguna membuka histori dan mencari analisis.  
- Pengguna menghapus item histori. Laporan terkait tetap ada.  
- Pengguna mengubah nama, mengganti kata sandi, atau menghapus akun dengan memasukkan kata sandi.

  ### **3.7.3 Kebutuhan Fungsional** {#3.7.3-kebutuhan-fungsional}

- **REQ-PRF-01:** Histori menampilkan analisis Pengguna dengan status, tanggal, dan sumber, serta dapat dicari. **(Sedang)**  
- **REQ-PRF-02:** Item histori dihapus setelah konfirmasi. Laporan tidak ikut terhapus. **(Sedang)**  
- **REQ-PRF-03:** Pengguna dapat mengubah nama dan kata sandi dengan memasukkan kata sandi lama. Perubahan email dan reset kata sandi yang lupa berada di luar cakupan v0.1. **(Sedang)**  
- **REQ-PRF-04:** Pengguna dapat menghapus akun dengan memasukkan kata sandi. Seluruh data dan berkas milik pengguna dihapus permanen. Penghapusan ditolak dengan kode 409 jika ada analisis yang sedang berjalan. **(Sedang)**

## *3.8 Penampil Tamu* {#3.8-penampil-tamu}

### **3.8.1 Deskripsi dan Prioritas** {#3.8.1-deskripsi-dan-prioritas}

Tamu membuka tautan bagikan tanpa akun dan hanya dapat membaca laporan. Prioritas: Tinggi.

### **3.8.2 Urutan Stimulus dan Respons** {#3.8.2-urutan-stimulus-dan-respons}

- Tamu membuka tautan melalui deep link *adoublee://share/{token}*, atau menempelkan URL atau token di layar Selamat Datang melalui input Buka Tautan / Masukkan Token.  
- Tamu melihat ringkasan, kelompok duplikat, dan catatan. Tidak ada tombol ubah, hapus, atau ekspor.  
- Jika tautan tidak valid, dicabut, atau kedaluwarsa, aplikasi menampilkan pesan Tautan tidak tersedia.

  ### **3.8.3 Kebutuhan Fungsional** {#3.8.3-kebutuhan-fungsional}

- **REQ-TMU-01:** Laporan dapat dibuka melalui deep link dan melalui input manual. Input manual menerima URL lengkap atau token minimal 32 karakter alfanumerik. **(Tinggi)**  
- **REQ-TMU-02:** Tampilan Tamu bersifat hanya-baca. **(Tinggi)**  
- **REQ-TMU-03:** Tautan tidak valid, dicabut, dan kedaluwarsa menghasilkan pesan yang sama tanpa membocorkan data lain. **(Tinggi)**  
- **REQ-TMU-04:** Kelompok duplikat dimuat melalui endpoint /api/v1/public/shares/{token}/groups dengan pagination maksimal 50 item per halaman. **(Sedang)**

## *3.9 Navigasi dan Alur Cepat* {#3.9-navigasi-dan-alur-cepat}

### **3.9.1 Deskripsi dan Prioritas** {#3.9.1-deskripsi-dan-prioritas}

Aplikasi terdiri dari beberapa halaman yang diatur dengan Navigation Compose. Alur utama dirancang sesingkat mungkin. Prioritas: Tinggi.

### **3.9.2 Urutan Stimulus dan Respons** {#3.9.2-urutan-stimulus-dan-respons}

- Pengguna yang sudah masuk langsung melihat Beranda dengan sumber dan laporan terbaru.  
- Alur dari sumber data hingga tautan bagikan membutuhkan maksimal empat tindakan: mulai analisis, lihat laporan, bagikan, dan salin tautan.  
- Data formulir tidak hilang saat layar diputar atau aplikasi berpindah ke latar belakang.

  ### **3.9.3 Kebutuhan Fungsional** {#3.9.3-kebutuhan-fungsional}

- **REQ-NAV-01:** Seluruh perpindahan halaman menggunakan Navigation Compose. **(Tinggi)**  
- **REQ-NAV-02:** Alur dari sumber data hingga tautan bagikan maksimal empat tindakan. **(Tinggi)**  
- **REQ-NAV-03:** Sumber yang sudah ada dapat dipakai untuk analisis baru tanpa diunggah ulang. **(Tinggi)**  
- **REQ-NAV-04:** Data formulir dipertahankan saat rotasi atau saat aplikasi berpindah ke latar belakang. **(Sedang)**

# **4 Kebutuhan Antarmuka Eksternal** {#4-kebutuhan-antarmuka-eksternal}

## *4.1 Antarmuka Pengguna* {#4.1-antarmuka-pengguna}

Antarmuka dibangun dengan Jetpack Compose dan Material 3\. Layar utama: Selamat Datang, Masuk dan Daftar, Beranda, Sumber Data, Konfigurasi Analisis, Analisis dengan status, Laporan, Bagikan, Histori, Profil, dan Penampil Tamu.  
Kesalahan ringan ditampilkan sebagai snackbar. Kesalahan yang memerlukan tindakan ditampilkan sebagai dialog. Seluruh teks antarmuka dalam Bahasa Indonesia. Detail visual (warna, tipografi, dan wireframe) TBD.

## *4.2 Antarmuka Perangkat Keras* {#4.2-antarmuka-perangkat-keras}

- Aplikasi memakai penyimpanan perangkat dan koneksi jaringan. Tidak memerlukan sensor khusus.  
- Pemilihan berkas memakai *Storage Access Framework*. Berbagi laporan memakai *Android share intent*.

## *4.3 Antarmuka Perangkat Lunak* {#4.3-antarmuka-perangkat-lunak}

Aplikasi bergantung pada REST API Laravel dengan endpoint berikut. Format respons JSON. Nama endpoint mengikuti PRD backend.

- ***POST** /api/v1/auth/register, /login, /refresh, /logout*  
- ***GET, PATCH, DELETE** /api/v1/me; **POST** /api/v1/me/password*  
- ***GET** /api/v1/history; **DELETE** /api/v1/history/{analysis}*  
- ***GET, POST** /api/v1/sources; **GET, PATCH, DELETE** /api/v1/sources/{id}*  
- ***GET, POST** /api/v1/configs; **GET, PATCH, DELETE** /api/v1/configs/{id}*  
- ***GET, POST** /api/v1/analyses; **GET, PATCH, DELETE** /api/v1/analyses/{id}; POST /api/v1/analyses/{id}/retry*  
- ***GET** /api/v1/reports; **GET, PATCH, DELETE** /api/v1/reports/{id}; **GET** /api/v1/reports/{id}/groups; **GET** /api/v1/reports/{id}/export?format=csv*  
- ***GET, POST** /api/v1/shares; **GET, PATCH** /api/v1/shares/{id}; **POST** /api/v1/shares/{id}/revoke*  
- ***GET /api/v1/ (health check, tanpa autentikasi)***  
- ***GET /api/v1/public/shares/{token} (tanpa autentikasi)***  
- ***GET /api/v1/public/shares/{token}/groups (tanpa autentikasi, dengan cursor dan per\_page)***

Pustaka Android yang dipakai: **Retrofit**, **OkHttp**, **kotlinx.serialization**, **Navigation Compose**, **DataStore**, dan **Android Keystore**. Aplikasi tidak memuat pustaka parsing CSV atau XLSX karena parsing dilakukan backend.

## *4.4 Antarmuka Komunikasi* {#4.4-antarmuka-komunikasi}

- Seluruh komunikasi memakai HTTPS dengan TLS 1.2 atau lebih baru. HTTP biasa hanya diizinkan pada build debug untuk emulator (10.0.2.2).  
- Permintaan dan respons memakai JSON. Permintaan terautentikasi memakai header Authorization: Bearer.  
- Kesalahan memakai RFC 7807 (application/problem+json) dengan kolom kode. Kode yang digunakan: *VALIDATION\_FAILED, SOURCE\_NOT\_PUBLIC, SOURCE\_UNSUPPORTED, SOURCE\_LIMIT, AI\_CONSENT\_REQUIRED, AI\_QUOTA\_EXCEEDED (429, hanya dari endpoint retry, dengan retry\_after), SHARE\_NOT\_AVAILABLE (404), AUTH\_FAILED (401), dan CONFLICT (409). AI\_UNAVAILABLE tidak dikembalikan secara sinkron di v0.1. Kegagalan AI di worker tidak menjadi respons HTTP. Klien membacanya dari GET /api/v1/analyses/{id}.*  
- Daftar memakai cursor pagination dengan maksimal 50 item per halaman. Unggahan memakai *multipart/form-data*.  
- Status analisis diambil dengan polling setiap 3 detik sampai selesai atau gagal.

# **5 Kebutuhan Nonfungsional Lainnya** {#5-kebutuhan-nonfungsional-lainnya}

## *5.1 Kebutuhan Kinerja* {#5.1-kebutuhan-kinerja}

- **REQ-PERF-01:** Unggah berkas 5 MB selesai dalam 15 detik pada koneksi 4G. **(Tinggi)**  
- **REQ-PERF-02:** Deteksi duplikat untuk 5.000 baris dan 10 kolom selesai dalam 10 detik (CSV) atau 20 detik (XLSX) di backend, tidak termasuk waktu AI. **(Tinggi)**  
- **REQ-PERF-03:** Layar laporan tampil dalam 2 detik setelah data diterima, untuk hingga 500 kelompok pertama. **(Sedang)**  
- **REQ-PERF-04:** Aplikasi tidak menampilkan ANR selama unggah, pengambilan data, atau ekspor. **(Tinggi)**

## *5.2 Kebutuhan Keselamatan* {#5.2-kebutuhan-keselamatan}

- **REQ-SAF-01:** Berkas dan tautan sumber tidak boleh diubah oleh aplikasi atau backend. **(Tinggi)**  
- **REQ-SAF-02:** Menghapus sumber, analisis, laporan, konfigurasi, tautan, atau akun harus meminta konfirmasi. **(Tinggi)**  
- **REQ-SAF-03:** Ringkasan AI harus disertai peringatan bahwa isinya dapat keliru dan perlu diverifikasi. **(Sedang)**

## *5.3 Kebutuhan Keamanan dan Privasi* {#5.3-kebutuhan-keamanan-dan-privasi}

- **REQ-SEC-01:** Seluruh endpoint kecuali register, login, dan tautan publik memerlukan token akses yang valid. **(Tinggi)**  
- **REQ-SEC-02:** Backend memastikan Pengguna hanya dapat mengakses data miliknya. Akses ke data milik orang lain dijawab 404\. **(Tinggi)**  
- **REQ-SEC-03:** Tautan publik hanya mengembalikan laporan yang ditautkan, tanpa data pengguna, sumber, atau laporan lain. **(Tinggi)**  
- **REQ-SEC-04:** Token disimpan dengan Android Keystore dan tidak boleh tercatat di log. Kata sandi di-hash dengan bcrypt atau argon2id. **(Tinggi)**  
- **REQ-SEC-05:** Login dibatasi 5 kegagalan per 15 menit per akun dan per IP. Endpoint tautan publik dibatasi 60 permintaan per menit per IP. **(Tinggi)**  
- **REQ-SEC-06:** Backend mencegah SSRF dan memvalidasi seluruh input (lihat REQ-SMB-03). **(Tinggi)**  
- **REQ-SEC-07:** Kunci layanan AI dan kredensial MySQL hanya disimpan di konfigurasi server. **(Tinggi)**  
- **REQ-SEC-08:** Data mentah tidak dikirim ke layanan AI. Hanya statistik dan sampel maksimal 20 baris yang dikirim, dan hanya setelah Pengguna menyetujui. **(Tinggi)**  
- **REQ-SEC-09:** Aplikasi meminta izin penyimpanan seminimal mungkin. **(Sedang)**

## *5.4 Atribut Kualitas Perangkat Lunak* {#5.4-atribut-kualitas-perangkat-lunak}

- **Kegunaan:** Pengguna baru dapat menyelesaikan siklus utama (tambah sumber, analisis, bagikan) dalam 5 menit. Diukur dengan 5 pengguna uji.  
- **Keandalan:** minimal 99% sesi bebas crash selama pengujian dan demo.  
- **Kemudahan pemeliharaan:** kode dipisahkan ke lapisan UI, ViewModel, Repository, dan Data. Logika normalisasi dan ViewModel memiliki unit test.  
- **Portabilitas:** berjalan di Android 8.0 (API 26\) atau lebih baru dengan berbagai ukuran layar.  
- **Prioritas relatif:** alur yang sederhana didahulukan daripada fitur tambahan. Keamanan token dan data didahulukan daripada kenyamanan masuk.

# **6 Kebutuhan Lainnya** {#6-kebutuhan-lainnya}

- **Basis data:** MySQL melalui backend Laravel. Skema dan migrasi detail: TBD. Room tidak digunakan di aplikasi.  
- **Bahasa:** teks antarmuka dan pesan kesalahan dalam Bahasa Indonesia.  
- **Kebijakan privasi:** wajib tersedia sebelum demo atau publikasi. Isi kebijakan: (1) **data yang dikumpulkan:** nama, email, kata sandi dalam bentuk hash, berkas atau tautan yang diunggah, konfigurasi, dan hasil analisis; (2) **data yang dikirim ke Gemini API:** statistik dan maksimal 20 baris contoh setelah persetujuan, tidak pernah berkas mentah; (3) pada tier gratis, Google dapat memakai data permintaan untuk meningkatkan produknya, dan pengguna dapat berhenti memakai fitur AI kapan saja; (4) data disimpan selama akun aktif, dan semua data serta berkas dihapus permanen saat akun dihapus; (5) **hak pengguna:** ubah nama dan kata sandi, serta hapus akun dari menu Profil; (6) **keamanan:** HTTPS, kata sandi di-hash, token akses berumur 15 menit, token penyegar 30 hari, dan tautan bagikan memakai token acak; (7) **kontak:** email pengembang.  
- **Batas nilai yang berlaku:** berkas 5 MB, 5.000 baris, 30 kolom, XLSX 100 MB tidak terkompresi, kuota AI 10 per pengguna per hari dan 200 per hari secara global, serta laju AI 8 per menit. Nilai ini disesuaikan dengan Gemini API tier gratis dan hosting Wasmer edge, dan dapat diubah setelah pengujian. **Retensi cadangan basis data:** TBD.  
- Uji awal pola ekspor Google Sheets sebelum fitur tautan dikerjakan. Hasil dicatat di dokumen ini.  
- **Spesifikasi perangkat referensi untuk pengujian kinerja:** TBD. Deployment backend menggunakan Wasmer edge. Dukungan queue worker dan koneksi MySQL pada Wasmer harus diuji sebelum implementasi. Jika tidak didukung, worker dijalankan di host terpisah.  
- **Proses proyek:** repositori bernama 0093\_Adoublee, minimal 30 commit bertahap, dan progres mingguan di README sesuai pedoman.  
- **Keputusan yang masih TBD: versi Android minimum (API 26 diasumsikan) dan retensi cadangan basis data.**

# **Lampiran A: Glosarium** {#lampiran-a:-glosarium}

- **Data tabular:** data yang tersusun dalam baris dan kolom, seperti berkas CSV atau sheet XLSX.  
- **Kolom kunci:** kolom yang dipakai untuk menentukan dua baris sebagai duplikat.  
- **Baris duplikat:** dua baris atau lebih dengan nilai kunci yang sama setelah normalisasi.  
- **Analisis:** proses deteksi duplikat untuk satu sumber data dan satu konfigurasi.  
- **Laporan:** hasil analisis yang berisi kelompok duplikat, ringkasan AI (jika tersedia), dan catatan Pengguna.  
- **Tautan bagikan:** tautan dengan token acak yang memberi Tamu akses baca ke satu laporan hingga kedaluwarsa atau dicabut.  
- **Pengguna (User):** peran akun terdaftar yang dapat menjalankan seluruh fitur.  
- **Tamu (Guest):** peran tanpa akun yang hanya dapat membaca laporan yang dibagikan.  
- **JWT:** JSON Web Token untuk autentikasi API.  
- **CRUDS:** Create, Read, Update, Delete, Search.  
- **Deep link:** tautan yang membuka layar tertentu di dalam aplikasi.

# **Lampiran B: Pemetaan Pedoman Project Akhir PAM 2026** {#lampiran-b:-pemetaan-pedoman-project-akhir-pam-2026}

- Jetpack Compose wajib (selain itu nilai 0): 2.5, 4.1, dan **REQ-NAV-01.**  
- Proyek harus selaras dengan SRS: seluruh dokumen.  
- Autentikasi login, register, JWT, dan refresh token: 3.1 (**REQ-AKS-01** sampai 03).  
- Otorisasi, minimal satu peran: 2.3 dan **REQ-AKS-04**.  
- Navigasi dengan Navigation Compose: 3.9 **(REQ-NAV-01)**.  
- **MVVM wajib:** 2.5 dan 5.4.  
- Minimal 4 entitas yang saling terhubung: 2.1 (enam entitas).  
- Minimal 5 fitur dengan CRUDS penuh: 3.2, 3.3, 3.4, 3.5, dan 3.6.  
- REST API dengan request dan parsing JSON: 4.3 dan 4.4.  
- Database minimal MySQL, Room dilarang: 2.5 dan 6\.  
- Penyimpanan file lokal (simpan dan baca): 3.4 (**REQ-LAP-03** dan **REQ-LAP-04**).  
- UI/UX dengan Jetpack Compose: 4.1 dan 5.4.  
- Progres mingguan dan minimal 30 commit: 6\.

