# SakuKu - Pencatat Keuangan Mandiri

SakuKu adalah aplikasi Android pencatat keuangan pribadi berbasis Jetpack Compose. Data dicatat secara lokal lebih dulu lalu dapat disinkronkan ke cloud, dilengkapi scan struk belanja, input suara Bahasa Indonesia, widget layar utama, dan pembaca notifikasi transaksi opsional.

## 1. Identitas Proyek

| Keterangan | Detail |
| :--- | :--- |
| Nama Aplikasi | SakuKu |
| Versi | `2.0` |
| Platform | Android 8.0 ke atas (API 26) |
| Pengembang | `txtTitle` |

## 2. Cara Menjalankan di Laptop

### Prasyarat
- Git
- Android Studio dengan Android SDK terbaru (minimal API 26, JDK 17)

### Langkah Singkat
1. Clone repositori:
   ```bash
   git clone https://github.com/michaeljaya/SakuKu.git
   cd SakuKu
   ```
2. Buka folder proyek di Android Studio, pastikan `local.properties` mengarah ke Android SDK di laptop Anda, lalu tunggu Gradle Sync selesai.
3. Build atau jalankan aplikasi:
   ```powershell
   # Windows
   .\gradlew.bat assembleDebug
   .\gradlew.bat installDebug
   ```
   ```bash
   # macOS / Linux
   ./gradlew assembleDebug
   ./gradlew installDebug
   ```

Jika Anda ingin menjalankan sinkronisasi dengan backend sendiri, sesuaikan konfigurasi proyek cloud pada pengaturan build sebelum melakukan kompilasi. Detail skema, kunci layanan, dan aturan akses tidak dicantumkan di README ini.

## 3. Ringkasan Teknologi

- UI dan navigasi memakai Kotlin, Jetpack Compose, Material 3, dan Navigation Compose.
- Penyimpanan lokal memakai Room dan DataStore Preferences dengan sinkronisasi latar belakang via WorkManager.
- Layanan akun, database cloud, dan penyimpanan lampiran memakai Supabase melalui klien Ktor.
- Scan struk memakai CameraX dan ML Kit Text Recognition; pemuatan gambar memakai Coil.
- Widget layar utama dibuat dengan Jetpack Glance.
- Komponen efek kaca pada navigasi dan overlay memakai modul lokal `material-glass` (kredit dan lisensi ada di `docs/material-glass/`).

### Struktur Direktori

```text
SakuKu/
├── app/src/
│   ├── main/
│   │   ├── java/com/txttitle/sakuku/
│   │   │   ├── MainActivity.kt               # Activity utama dan penerima gambar yang dibagikan
│   │   │   ├── QuickAddActivity.kt           # Dialog cepat untuk pintasan dari widget
│   │   │   ├── SakuKuApplication.kt          # Inisialisasi aplikasi
│   │   │   ├── data/
│   │   │   │   ├── local/                    # Penyimpanan lokal (Room dan DataStore)
│   │   │   │   ├── parser/                   # Parser notifikasi, struk, dan suara
│   │   │   │   ├── remote/                   # Klien dan model data cloud
│   │   │   │   ├── repository/               # Koordinasi data lokal dan sinkronisasi
│   │   │   │   └── security/                 # Utilitas validasi dan pemulihan akun
│   │   │   ├── materialglass/
│   │   │   │   ├── glass/                    # Komponen bar, sheet, overlay, dan toast
│   │   │   │   ├── motion/                   # Animasi dan transisi komponen
│   │   │   │   └── ui/                       # Kontrol dan permukaan pendukung
│   │   │   ├── notification/                 # Layanan pembaca notifikasi dan notifikasi aplikasi
│   │   │   ├── sync/                         # Worker sinkronisasi latar belakang
│   │   │   ├── ui/
│   │   │   │   ├── components/               # Komponen bersama dan format angka/tanggal
│   │   │   │   ├── navigation/               # Alur navigasi dan ViewModel utama
│   │   │   │   ├── screens/                  # Layar Splash, Auth, Beranda, Riwayat, Catat, Scan, Voice, Detail, Edit, Analisis, Akun
│   │   │   │   └── theme/                    # Palet warna, tipografi, bentuk, dan tema
│   │   │   └── widget/                       # Widget klasik, widget kaca, aksi, dan updater
│   │   └── res/
│   │       ├── drawable/                     # Ikon dan latar XML
│   │       ├── layout/                       # Layout preview widget
│   │       ├── mipmap-*/                     # Ikon launcher berbagai kepadatan layar
│   │       ├── values/                       # String dan tema dasar
│   │       └── xml/                          # Konfigurasi resource Android dan info widget
│   └── test/java/com/txttitle/sakuku/
│       └── ParserUnitTest.kt                 # Unit test parser
├── docs/material-glass/                      # Kredit dan lisensi komponen UI kaca
├── supabase/                                 # Konfigurasi backend (tidak diuraikan di sini)
└── README.md
```

## 4. Fitur Aplikasi

### A. Masuk, Daftar, & Mode Tamu
Pengguna dapat membuat akun dan masuk memakai username serta password. Tersedia opsi pemulihan password memakai kode pemulihan satu kali, atau mode tamu jika hanya ingin mencatat secara lokal di perangkat.

### B. Beranda
Menampilkan sapaan pengguna, tombol ganti mode terang/gelap, indikator sinkronisasi, dan pemilih periode dinamis (hanya menampilkan bulan aktif dan bulan yang berisi transaksi; opsi `Semua Waktu` muncul bila data lebih dari satu bulan). Kartu saldo utama menyediakan tombol sembunyikan/tampilkan nominal yang terpisah dari privasi di widget, diikuti progres batas pengeluaran (atau pemasukan terpakai jika batas belum diisi) serta maksimal 5 transaksi terbaru.

### C. Riwayat Transaksi
Menampilkan seluruh transaksi pada periode terpilih lengkap dengan kolom pencarian dan filter `Semua`, `Pengeluaran`, atau `Pemasukan`.

### D. Catat Transaksi
Mendukung pencatatan pengeluaran dan pemasukan dengan pemisah ribuan otomatis pada kolom nominal, penanda pengeluaran prioritas, kantong default dari pengaturan akun, serta pintasan menuju scan struk dan input suara.

### E. Scan Struk Belanja
Foto struk dapat diambil dari kamera, dipilih dari galeri, atau dibagikan dari aplikasi lain. Aplikasi membaca teks struk di perangkat, menolak gambar yang tidak mengandung pola belanja, memisahkan daftar item bila terbaca, dan melampirkan foto ke transaksi.

### F. Input via Suara
Pengguna dapat berbicara dalam Bahasa Indonesia atau mengetik kalimat transaksi singkat (nominal angka, kata bilangan, maupun istilah umum seperti `gocap`, `cepek`, `goceng`, `seceng`, dan `setengah juta`). Bila kalimat belum memuat nominal atau konteks transaksi, aplikasi menampilkan peringatan sebelum menyimpan.

### G. Detail & Edit Transaksi
Menampilkan rincian transaksi, daftar item struk, dan foto lampiran yang dapat diperbesar layar penuh. Pengguna dapat membagikan ringkasan transaksi, mengedit data, atau menghapusnya dengan konfirmasi.

### H. Analisis Keuangan
Memuat 6 ringkasan berdasarkan periode aktif: arus kas, pengeluaran per kategori (`Donat`, `Batang`, `Pie`, dan `Daftar`), perbandingan prioritas dan biasa, pengeluaran per kantong, 3 pengeluaran terbesar, serta sumber pemasukan.

### I. Akun & Pembaca Notifikasi
Pengguna dapat mengubah nama tampilan, mengganti foto profil dari galeri, mengatur kantong default dan batas pengeluaran, membuat kode pemulihan password, mengaktifkan mode gelap, serta keluar akun dengan konfirmasi. Layanan pembaca notifikasi bersifat opsional untuk mencatat transaksi dari beberapa aplikasi m-banking dan e-wallet populer di Indonesia sambil mengabaikan OTP dan promo.

### J. Widget Layar Utama
Tersedia dua pilihan tampilan: `SakuKu` (latar hijau tua) dan `SakuKu Kaca` (transparan). Keduanya mendukung ukuran `4x1` dan `4x2`, tombol privasi saldo yang mandiri dari aplikasi utama, serta pintasan cepat untuk Catat, Scan, dan Suara.

## 5. Sistem Desain

- Warna utama memakai hijau tua (`#0E4D3B`) dengan aksen hijau muda (`#B8F255`) di atas latar terang (`#F4F6F5`) atau gelap (`#000000`).
- Navigasi bawah terdiri dari 5 tab: `Beranda`, `Riwayat`, `Catat`, `Analisis`, dan `Akun`.
- Angka saldo dan nominal memakai tabular numerals agar kolom Rupiah tetap sejajar.
- Kategori pengeluaran (13): `Makan & Minum`, `Transportasi`, `Belanja`, `Tagihan`, `Kesehatan`, `Pendidikan`, `Hiburan`, `Donasi & Sosial`, `Cicilan & Utang`, `Perawatan`, `Rumah Tangga`, `Transfer`, `Lainnya`.
- Kategori pemasukan (8): `Gaji`, `Bonus`, `Bisnis & Usaha`, `Freelance`, `Investasi`, `Hadiah & Transfer`, `Refund & Cashback`, `Lainnya`.
- Kantong (11): `Tunai`, `Bank BCA`, `Mandiri`, `BRI`, `BNI`, `GoPay`, `OVO`, `ShopeePay`, `DANA`, `SeaBank`, `Jago`.
