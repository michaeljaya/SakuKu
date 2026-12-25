# SakuKu

Aplikasi pencatatan keuangan pribadi berbasis Jetpack Compose (Material 3), penyimpanan lokal-pertama (Room), sinkronisasi cloud gratis lewat Supabase, scan struk belanja, input suara Bahasa Indonesia, dua varian widget layar utama, dan pembaca notifikasi transaksi.

## Ringkasan Fitur

- **Pencatatan inti:** Beranda dengan kartu saldo utama, animasi angka halus, mode privasi, filter periode lintas layar, Riwayat dengan pencarian dan filter tipe, Catat dinamis (Pengeluaran/Pemasukan), Detail transaksi lengkap dengan lampiran struk dan tombol Bagikan, Edit Transaksi, Analisis 6 kartu (Donut, Batang, Pie, Daftar dengan warna kategori unik), serta Akun dengan avatar logo aplikasi yang bisa diganti foto galeri, kantong default, batas pengeluaran, dan Mode Gelap OLED (`#000000`).
- **Akun Username & Password:** Daftar dan masuk cukup memakai username dan password tanpa perlu konfirmasi email. Password di-hash di server Supabase Auth (bcrypt ber-salt) melalui HTTPS.
- **Scan Struk Belanja:** Ambil foto lewat CameraX, pilih dari galeri, atau bagikan gambar struk langsung ke aplikasi (`ACTION_SEND`). Membaca teks dengan ML Kit OCR di perangkat dengan pencocokan merchant populer serta filter header non-merchant.
- **Input via Suara:** Pengenalan suara Bahasa Indonesia (`id-ID`) lewat `SpeechRecognizer`, memahami istilah nominal populer (`gocap`, `cepek`, `seceng`, `goceng`, `noban`, `setengah juta`, `50 ribu`), deteksi kategori otomatis (13 kategori pengeluaran, 8 pemasukan), serta peringatan kontekstual jika ucapan belum berisi transaksi keuangan atau nominal.
- **Widget Cepat (2 Varian):**
  - **SakuKu (Klasik Pine):** Saldo bulan berjalan, badge status anggaran/pengeluaran, tombol sembunyikan/tampilkan nominal, serta pintasan `+ Catat`, `Scan`, dan `Suara`.
  - **SakuKu Kaca:** Varian transparan bergaya kaca frosted dengan rim specular untuk wallpaper layar utama.
- **Pembaca Notifikasi Transaksi:** `NotificationListenerService` opsional untuk BCA Mobile, myBCA, Livin' by Mandiri, BRImo, BNI Mobile, wondr by BNI, GoPay, OVO, ShopeePay, DANA, SeaBank, dan Bank Jago. Mendukung nominal mulai dari Rp 1 (termasuk format `1.00` dan `1,00`), mengabaikan OTP/promo, memakai hash SHA-256 256-bit untuk mencegah duplikat, memakai ikon notifikasi khusus SakuKu, serta menyamarkan teks asli perbankan di catatan.

## Sistem Desain

- **Palet utama:** Pine Primary `#0E4D3B`, Pine Deep `#0A382B`, Lime Accent `#B8F255` terbatas sebagai aksen teks/status, di atas kanvas terang `#F4F6F5` dan kanvas gelap OLED `#000000`.
- **Navigasi terpisah:** Dock bawah terbagi menjadi kapsul `[Beranda | Riwayat]`, tombol `+` terpisah di tengah, dan kapsul `[Analisis | Akun]` dengan efek kaca blur (Haze 2.2.0 di Android 12+, fallback solid di Android 8 sampai 11) dan transisi slide horizontal mulus.
- **Keamanan aplikasi:** `allowBackup="false"`, aturan eksklusi database/preferensi pada backup & data extraction, HTTPS wajib (`cleartextTrafficPermitted="false"`), validasi username ketat, dan teks notifikasi mentah perbankan tidak disimpan ke database.

## Arsitektur Cloud (Supabase Gratis)

- **Project ref:** `cxhtoeqspwjenuhcwwmy` (`ap-southeast-1`)
- **Database PostgreSQL + RLS:** `public.profiles` (dengan `username` unik & `avatar_path`), `public.transactions`, `public.transaction_items`.
- **Storage privat:** bucket `receipts` (5 MB) dan `avatars` (2 MB).
- **Edge Functions:**
  - `auth-username`: membuat akun username + password tanpa konfirmasi email (password di-hash bcrypt oleh Supabase Auth).
  - `parse-receipt`: opsional ekstraksi struk lewat Gemini API dengan fallback lokal.
  - `parse-voice`: opsional parsing suara lewat Gemini API dengan fallback lokal.

### Setup Migration & Auth Username di Supabase

1. Jalankan SQL di [supabase/migrations/002_username_and_avatars.sql](supabase/migrations/002_username_and_avatars.sql) melalui **SQL Editor** Supabase Dashboard.
2. Deploy Edge Function `auth-username` (opsional, direkomendasikan):
   ```powershell
   npx supabase functions deploy auth-username --no-verify-jwt --project-ref cxhtoeqspwjenuhcwwmy
   ```
3. Sebagai alternatif jika belum men-deploy Edge Function, matikan **Confirm email** di Supabase Dashboard: **Authentication > Sign In / Providers > Email > Confirm email = OFF**.

Jangan pernah menaruh `GEMINI_API_KEY` atau `service_role` key di kode Android maupun repositori git.

## Cara Build di Laptop

1. Buka folder `D:\txtTilte\SakuKuV2` di Android Studio (atau terminal Windows).
2. Pastikan `local.properties` mengarah ke lokasi Android SDK Anda.
3. Jalankan build debug dan unit test:

```powershell
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest --console=plain
```

APK debug arm64 untuk HP fisik disalin ke `SakuKu-arm64.apk`.

## Pengembang

Dikembangkan oleh **txtTitle**.
