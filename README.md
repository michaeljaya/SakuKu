# SakuKu V2

Pengembangan lanjutan dari SakuKu V1 dengan Jetpack Compose (Material 3), penyimpanan lokal-pertama (Room), sinkronisasi cloud gratis lewat Supabase, serta empat jalur input cepat: manual, scan struk belanja, suara, widget layar utama, dan pembaca notifikasi transaksi.

## Ringkasan Fitur

- **Pencatatan inti (semua fitur V1 + upgrade):** Beranda dengan kartu saldo utama dan mode privasi (sembunyikan/tampilkan saldo), filter periode lintas layar, Riwayat dengan pencarian dan filter tipe, Catat dinamis (Pengeluaran/Pemasukan), Detail transaksi lengkap dengan lampiran struk dan tombol Bagikan, **Edit Transaksi**, Analisis 6 kartu, serta Akun dengan edit nama, kantong default, batas pengeluaran, dan **Mode Gelap**.
- **Scan Struk Belanja:** Ambil foto lewat CameraX, pilih dari galeri, atau bagikan gambar struk langsung ke aplikasi (`ACTION_SEND`). Membaca teks dengan ML Kit OCR di perangkat dan opsional diperkuat oleh Supabase Edge Function `parse-receipt` (Gemini API).
- **Input via Suara:** Pengenalan suara Bahasa Indonesia (`id-ID`) lewat `SpeechRecognizer`, memahami istilah nominal populer (`gocap`, `cepek`, `seceng`, `setengah juta`, `50 ribu`), serta kolom ketik cepat untuk perangkat tanpa mikrofon.
- **Widget Cepat:** Widget Jetpack Glance di layar utama yang menampilkan saldo bulan berjalan, persentase anggaran, dan pintasan `+ Catat`, `Scan`, serta `Suara` ke jendela overlay `QuickAddActivity`.
- **Pembaca Notifikasi Transaksi:** `NotificationListenerService` opsional untuk mendeteksi notifikasi dari m-banking dan e-money (BCA Mobile, myBCA, Livin' by Mandiri, BRImo, BNI Mobile, wondr by BNI, GoPay, OVO, ShopeePay, DANA, SeaBank, Bank Jago). Mengabaikan pesan OTP/promo, memakai hash SHA-256 untuk mencegah duplikat, serta menyediakan toggle simpan langsung atau mode pengingat saja.

## Sistem Desain

- Mengacu pada rancangan `SakuKuV2.figcraft` dan token warna di `app/src/main/java/com/txttitle/sakuku/ui/theme/`.
- **Palet utama:** Pine Primary `#0E4D3B`, Pine Deep `#0A382B`, Lime Accent `#B8F255` di atas kanvas terang `#F4F6F5` dan kanvas gelap `#0B110E`.
- **Efek glass (Haze 2.2.0):** Dibatasi hanya pada lapisan mengambang fungsional (`GlassBottomNavContainer` dan `GlassPillSurface`) dengan blur di Android 12+ dan fallback solid di Android 8 sampai 11. Semua kartu konten tetap solid agar teks kontras dan mudah dibaca.
- **Tipografi:** Angka nominal memakai `tabular numerals` agar kolom angka tetap sejajar.

## Arsitektur Cloud (Supabase Gratis)

- **Project ref:** `cxhtoeqspwjenuhcwwmy` (`ap-southeast-1`)
- **Database PostgreSQL + RLS:** `public.profiles`, `public.transactions`, `public.transaction_items` (semua dikunci per pengguna dengan `(select auth.uid())`).
- **Storage privat:** bucket `receipts` (maksimal 5 MB, JPEG/PNG/WebP).
- **Edge Functions (`verify_jwt: true`):**
  - `parse-receipt`: memanggil Gemini API (`gemini-3.5-flash-lite` lewat Interactions API) dengan fallback otomatis ke parser OCR lokal.
  - `parse-voice`: mengurai transkrip suara (satu atau beberapa transaksi sekaligus) dengan fallback otomatis ke parser lokal.

### Mengaktifkan Mode AI Cloud (Opsional)

Tanpa API key, aplikasi tetap berjalan penuh memakai OCR ML Kit dan parser lokal. Untuk mengaktifkan ekstraksi Gemini API di cloud:

1. Buka [Supabase Dashboard](https://supabase.com/dashboard/project/cxhtoeqspwjenuhcwwmy/settings/functions).
2. Tambahkan secret bernama `GEMINI_API_KEY` berisi API key Gemini Anda.
3. Opsional, tambahkan `GEMINI_MODEL` bila ingin mengganti model default (`gemini-3.5-flash-lite`).

Jangan pernah menaruh `GEMINI_API_KEY` atau `service_role` key di kode Android maupun repositori git.

## Cara Build di Laptop

1. Buka folder `D:\txtTilte\SakuKuV2` di Android Studio (atau terminal Windows).
2. Pastikan `local.properties` mengarah ke lokasi Android SDK Anda (saat ini `D:\Android\Sdk`).
3. Jalankan build debug:

```powershell
.\gradlew.bat assembleDebug
```

Hasil APK berada di `app\build\outputs\apk\debug\app-debug.apk`.

## Pengembang (Kelompok txtTitle)

- Richard Alexander (232100024)
- Michael Jaya (232100030)
- Vincentius Jonathan K. (232100036)
