# Cara Instal AnimeKompi di HP & Android TV / STB

Panduan ini menjelaskan cara memasang **AnimeKompi** di HP/tablet maupun Android TV / Set-Top Box (STB), tanpa perlu root, tanpa Play Store.

> **Satu APK untuk semua perangkat:** `AnimeKompi-v1.0.0-universal.apk` (± 1,4 MB).
> APK yang sama dipakai di HP, tablet, Android TV, dan STB.

---

## 1. Unduh APK

Pilih salah satu:

- **Langsung dari repo:** buka folder [`dist/`](dist/) → klik `AnimeKompi-v1.0.0-universal.apk` → tombol **Download** (ikon unduh di kanan atas pratinjau berkas).
- **Lewat tautan langsung:**
  `https://github.com/yontrisnaa/animekompi-app/raw/main/dist/AnimeKompi-v1.0.0-universal.apk`
- **Lewat GitHub Releases** (jika tersedia): buka tab **Releases** → versi terbaru → unduh bagian **Assets**.

Ukuran berkas yang benar ± **1,4 MB**. Jika hasil unduhan berupa halaman HTML atau ukurannya 0 KB, ulangi lewat tombol **Download** di halaman berkas.

> `AnimeKompi-v1.0.0-debug.apk` adalah build debug untuk pengujian — **tidak perlu** dipasang kalau hanya ingin memakai aplikasinya.

---

## 2. Instal di HP / tablet

### Cara A — lewat File Manager (paling mudah)

1. Unduh APK di HP (dari browser / Google Drive / flashdisk).
2. Buka aplikasi **Files** / **File Manager** / **Pengelola Berkas** → buka folder **Download**.
3. Ketuk `AnimeKompi-v1.0.0-universal.apk`.
4. Jika muncul peringatan **"Demi keamanan, HP kamu tidak diizinkan memasang aplikasi tidak dikenal dari sumber ini"**:
   - Ketuk **Setelan / Pengaturan** → aktifkan **Izinkan dari sumber ini** (*Allow from this source*).
   - Tekan **Kembali** ke layar pemasangan.
5. Ketuk **Instal / Install** → tunggu beberapa detik → **Buka / Open**.
6. Ikon **AnimeKompi** muncul di layar utama / daftar aplikasi.

> Jika muncul **"Play Protect tidak mengenali aplikasi ini"** (wajar untuk APK di luar Play Store): ketuk **Instal tanpa pemindaian / Install anyway** atau **Tetap instal**.

### Cara B — lewat ADB dari komputer

Aktifkan **Opsi Pengembang** di HP: *Setelan → Tentang ponsel → ketuk **Nomor build** 7×*. Lalu di *Opsi Pengembang* aktifkan **USB debugging**, sambungkan kabel USB, dan jalankan:

```bash
adb devices                        # pastikan HP terdeteksi (izinkan "Allow USB debugging" di HP)
adb install -r AnimeKompi-v1.0.0-universal.apk
```

Jika muncul `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, berarti sudah ada AnimeKompi dengan tanda tangan berbeda di HP — uninstall dulu versi lama, lalu install ulang.

### Cara C — lewat aplikasi pengirim berkas (tanpa kabel)

Kirim APK ke HP dengan Google Drive, Telegram (kirim ke *Saved Messages*), atau *Send Files to TV*, lalu buka berkasnya dari aplikasi tersebut dan pilih **Instal**.

---

## 3. Instal di Android TV / STB

Android TV dan STB umumnya **tidak punya browser**, jadi unduh APK di perangkat lain lalu pindahkan.

### Cara A — Flashdisk (paling mudah untuk STB)

1. Unduh `AnimeKompi-v1.0.0-universal.apk` di komputer/HP.
2. Salin ke **flashdisk** (format FAT32 paling aman), lalu cabut dengan aman.
3. Colok flashdisk ke port USB TV / STB.
4. Buka aplikasi **File Manager** di TV/STB:
   - Di banyak STB: *File Manager*, *ES File Explorer*, *X-plore*, atau *File Commander* sudah terpasang.
   - Kalau belum ada, pasang dari Play Store TV: cari **X-plore File Manager** atau **File Manager**.
5. Pilih flashdisk → buka `AnimeKompi-v1.0.0-universal.apk` → **Install**.
6. Jika diminta **"Unknown sources / Sumber tidak dikenal"**: *Settings → Security → Unknown sources* → **ON** (di Google TV: *Settings → Apps → Security & restrictions → Install unknown apps → [File Manager] → Allow*).
7. Setelah selesai, pilih **Open**, atau cari **AnimeKompi** di baris aplikasi launcher (banner TV 16:9 berwarna gelap dengan logo AnimeKompi).

### Cara B — ADB lewat jaringan Wi-Fi (tanpa flashdisk)

Cocok untuk Android TV / STB yang sudah mendukung ADB.

1. Di TV/STB: *Settings → Device Preferences → About* → ketuk **Build** 7× sampai muncul **"You are now a developer"**.
2. Masuk ke *Developer options* → aktifkan **USB debugging** dan **ADB debugging** (beberapa STB: *Network debugging*).
3. Cari **IP address** TV/STB di *Settings → Network* (mis. `192.168.1.50`).
4. Dari komputer yang satu jaringan Wi-Fi:

```bash
adb connect 192.168.1.50:5555     # ganti dengan IP TV/STB; jika diminta kode, ketik yang tampil di layar TV
adb devices                        # pastikan perangkat berstatus "device"
adb install -r AnimeKompi-v1.0.0-universal.apk
```

Jika `adb connect` ditolak, coba port lain (mis. `:5555` pada banyak STB; Xiaomi/Google TV kadang memakai *pairing code* lewat menu *Wireless debugging*).

### Cara C — Aplikasi pengirim berkas dari HP ke TV

1. Pasang **Send Files to TV** (SFTTV) di HP **dan** di TV/STB (dari Play Store).
2. Di HP: pilih **Send** → pilih `AnimeKompi-v1.0.0-universal.apk`.
3. Di TV/STB: buka SFTTV → pilih **Receive** → berkas masuk ke folder **Download**.
4. Buka APK dari **File Manager** TV/STB atau langsung dari notifikasi SFTTV → **Install**.

### Cara D — Downloader (khusus Google TV / Android TV dengan Play Store)

Pasang aplikasi **Downloader** (by AFTVnews) dari Play Store TV, buka, masukkan URL unduhan APK di atas, lalu install langsung dari dalam aplikasi tersebut.

---

## 4. Setelah terpasang: pertama kali membuka

1. Buka **AnimeKompi** dari launcher.
2. Akan tampil splash screen sebentar, lalu halaman utama animekompi.my.id dimuat.
3. Sekitar 3 detik setelah halaman utama terbuka, muncul **popup iklan** situs:
   - Di TV: tombol **"Tutup ×"** langsung mendapat cincin fokus hijau → tekan **OK** di remote.
   - Di HP: ketuk **"Tutup ×"**.
4. Aplikasi butuh koneksi internet. Jika offline atau server gangguan, akan muncul layar **"Tidak dapat terhubung"** dengan tombol **Coba Lagi** dan **Buka di Browser**.
5. Tautan ke situs luar, tautan unduhan, dan `window.open` akan otomatis dibuka di **browser bawaan perangkat**.

---

## 5. Panduan singkat remote TV / STB

| Tombol remote | Fungsi |
|---|---|
| **D-pad (atas/bawah/kiri/kanan)** | Pindah fokus (cincin hijau) |
| **OK / Enter** | Buka / klik item yang difokuskan |
| **Tahan OK ± 0,5 detik** atau **MENU** | Aktifkan **mode kursor** (panah) — untuk kontrol di dalam player/iframe |
| Saat mode kursor: **D-pad** | Geser kursor |
| Saat mode kursor: **OK** | Klik di posisi kursor |
| Saat mode kursor: dorong ke **tepi atas/bawah** | Scroll halaman |
| Saat mode kursor: **BACK / MENU** | Keluar dari mode kursor |
| **BACK** | Kembali ke halaman sebelumnya |
| **BACK 2×** di halaman awal | Keluar dari aplikasi |
| **Volume** | Tetap diatur sistem |

Tips:

- Untuk memutar video: fokuskan tombol **putar (▶)** → tekan **OK**. Setelah player tampil, aktifkan **mode kursor** untuk menekan tombol play di dalam player.
- Untuk mencari anime: fokuskan kolom pencarian → **OK** → gunakan tombol remote/keyboard di layar.
- Saat video **fullscreen**, tekan **BACK** untuk keluar dari fullscreen.

---

## 6. Jika gagal instal / bermasalah

| Gejala | Penyebab & solusi |
|---|---|
| **"Aplikasi tidak terpasang / App not installed"** | Sudah ada AnimeKompi versi lain dengan tanda tangan berbeda → uninstall dulu versi lama, lalu install ulang. Atau ruang penyimpanan penuh. |
| **"There was a problem parsing the package"** | APK rusak / unduhan tidak lengkap (ukuran harusnya ± 1,4 MB) → unduh ulang. Atau Android di bawah 6.0 (tidak didukung). |
| **"Aplikasi ini tidak diizinkan memasang aplikasi tidak dikenal"** | Aktifkan *Install unknown apps* untuk aplikasi yang dipakai membuka APK (File Manager/browser), bukan untuk aplikasi lain. Di Google TV: *Settings → Apps → Security & restrictions → Install unknown apps*. |
| **Aplikasi tidak muncul di launcher TV** | Buka daftar semua aplikasi (*Apps* / tombol panah di launcher), cari **AnimeKompi**. Beberapa launcher STB tidak menampilkan aplikasi sideload di baris utama. |
| **Layar putih / hitam terus** | Perbarui **Android System WebView** dan **Chrome** di Play Store, lalu buka ulang aplikasi. Di STB lama, WebView sering belum diperbarui. |
| **Video tidak bisa diputar di dalam aplikasi** | Player berasal dari pihak ketiga dan bisa memblokir WebView. Coba tombol server lain, atau buka episode lewat menu browser. |
| **Tidak bisa mengklik tombol di dalam player** | Aktifkan mode kursor (tahan **OK** / **MENU**), arahkan panah ke tombol, lalu tekan **OK**. |
| **Muncul "Tekan BACK sekali lagi untuk keluar"** | Itu normal — tekan **BACK** sekali lagi dalam 2 detik untuk keluar. |
| **Iklan / tautan aneh terbuka di browser** | Iklan situs memang membuka jendela baru; di aplikasi ini jendela tersebut dialihkan ke browser eksternal agar tidak mengganggu pemutaran. |

---

## 7. Uninstall

- **HP:** tekan lama ikon **AnimeKompi** → **Uninstall** / *Info aplikasi → Uninstall*.
- **TV/STB:** *Settings → Apps → AnimeKompi → Uninstall*.
- **ADB:** `adb uninstall id.my.animekompi.app`

---

## 8. Info teknis singkat

| | |
|---|---|
| Nama aplikasi | AnimeKompi |
| Package | `id.my.animekompi.app` |
| Versi | 1.0.0 |
| Android minimum | 6.0 Marshmallow (API 23) |
| Izin | Internet & status jaringan saja |
| Sumber | https://animekompi.my.id |

Aplikasi ini pembungkus tidak resmi (*unofficial wrapper*); seluruh konten milik situs animekompi.my.id. Lihat [`README.md`](README.md) untuk fitur lengkap, cara build dari source, dan konfigurasi signing.
