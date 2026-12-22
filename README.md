# AnimeKompi — Aplikasi Android untuk HP, Tablet, Android TV & STB

<img src="app/src/main/res/drawable-xhdpi/app_banner.png" alt="AnimeKompi — HP & STB / Android TV" width="480">

Aplikasi Android berbasis WebView untuk situs **[animekompi.my.id](https://animekompi.my.id)**.
Satu APK yang sama bisa dipasang di HP/tablet **dan** Android TV / Set-Top Box (STB).

> **Baru pertama kali memasang?** Ikuti panduan langkah demi langkah (termasuk flashdisk, ADB, dan solusi masalah) di **[INSTALL.md](INSTALL.md)**.

| | |
|---|---|
| Nama aplikasi | AnimeKompi |
| Package | `id.my.animekompi.app` |
| Versi | 1.0.0 (versionCode 1) |
| Android minimum | 6.0 Marshmallow (API 23) |
| Target SDK | 35 (Android 15) |
| Ukuran APK | ± 1,4 MB (release) |
| Izin | `INTERNET`, `ACCESS_NETWORK_STATE` saja |

---

## 1. APK siap pasang

Ada di folder [`dist/`](dist):

| Berkas | Keterangan |
|---|---|
| [`dist/AnimeKompi-v1.0.0-universal.apk`](dist/AnimeKompi-v1.0.0-universal.apk) | **Pakai ini.** Build release, di-sign dengan debug key agar bisa langsung di-sideload ke HP maupun TV/STB. |
| `dist/AnimeKompi-v1.0.0-debug.apk` | Build debug (ukuran lebih besar, Chrome inspect aktif). Untuk pengujian. |

Unduh langsung:
`https://github.com/yontrisnaa/animekompi-app/raw/main/dist/AnimeKompi-v1.0.0-universal.apk`

Checksum SHA-256:

```
424920b741ec8a42af63ef04d0fccb0134020a4e5d2e3d168e9cfd70c1966aff  AnimeKompi-v1.0.0-universal.apk
3392d7fe94a55e0758a26c1466238946beecf46038ff8b73d37e7443ec259be7  AnimeKompi-v1.0.0-debug.apk
```

> APK release di atas ditandatangani dengan **debug keystore** supaya bisa langsung dipasang.
> Untuk rilis ke Play Store atau update jangka panjang, buat keystore sendiri (lihat bagian [Signing](#5-signing-release)).

---

## 2. Cara instal

> Panduan lengkap langkah demi langkah (unduh, HP, flashdisk TV, ADB, Send Files to TV, Downloader, dan troubleshooting) ada di **[INSTALL.md](INSTALL.md)**. Ringkasannya:

### HP / tablet

1. Salin `AnimeKompi-v1.0.0-universal.apk` ke HP (kabel USB, Google Drive, dsb).
2. Buka berkas APK → izinkan **"Instal aplikasi tidak dikenal"** untuk aplikasi File Manager / browser yang dipakai → **Instal**.
3. Buka aplikasi **AnimeKompi** dari launcher.

Lewat ADB (opsional):

```bash
adb install -r dist/AnimeKompi-v1.0.0-universal.apk
```

### Android TV / STB

**Cara A — USB flashdisk (paling mudah, STB biasanya sudah punya file manager):**

1. Salin APK ke flashdisk, colok ke TV box.
2. Buka aplikasi *File Manager* / *ES File Explorer* / *X-plore* di STB → pilih APK → **Install**.
3. Aktifkan **"Unknown sources / Sumber tidak dikenal"** bila diminta.
4. Aplikasi muncul di baris aplikasi launcher Android TV dengan **banner TV 16:9** dan ikon. Kalau tidak muncul di baris utama, buka daftar semua aplikasi (*Apps*).

**Cara B — ADB dari jaringan (tanpa flashdisk):**

```bash
# 1. Aktifkan Developer Options + USB/Network debugging di STB
#    (Settings → About → klik Build 7x → Developer options → ADB debugging)
adb connect 192.168.1.50:5555          # ganti IP STB
adb install -r dist/AnimeKompi-v1.0.0-universal.apk
```

> Beberapa STB murah tidak punya ADB/Play Store. Gunakan Cara A (flashdisk) atau aplikasi *Send Files to TV* / *Downloader*.

---

## 3. Menggunakan remote di TV / STB

Aplikasi otomatis mendeteksi TV/STB (mode UI Television, fitur Leanback, atau perangkat tanpa layar sentuh).
Tampilan situs di TV diubah agar nyaman dari jarak jauh: navigasi desktop, kartu lebih besar, grid 4–6 kolom, dan **cincin fokus hijau** yang jelas.

| Tombol remote | Fungsi |
|---|---|
| **D-pad / arah** | Pindah fokus ke elemen terdekat (spatial navigation) |
| **OK / Enter** | Buka / klik elemen yang sedang difokuskan |
| **Tahan OK (± 0,5 detik)** atau **MENU** | Aktifkan **mode kursor** (dan matikan lagi) |
| Saat mode kursor: **D-pad** | Geser kursor panah |
| Saat mode kursor: **OK** | Klik di posisi kursor (bisa mengenai iframe player) |
| Saat mode kursor: dorong kursor ke **tepi atas/bawah** | Scroll halaman |
| Saat mode kursor: **BACK** / **MENU** | Keluar dari mode kursor |
| **BACK** | Kembali ke halaman sebelumnya; di halaman awal tekan 2× untuk keluar |
| **INFO / tombol info** | Menampilkan tips singkat mode kursor |
| **Volume** | Tetap diatur sistem |

Kapan perlu mode kursor?
- Saat memilih tombol di dalam **iframe player** (tombol play/seek/fullscreen milik player pihak ketiga) atau iklan.
- Saat ingin scroll bebas atau mengklik area yang tidak bisa difokuskan.

Hal yang perlu diketahui di TV:

- **Popup iklan** situs (muncul ± 3 detik setelah halaman utama terbuka) langsung mendapat fokus pada tombol **"Tutup ×"** — cukup tekan **OK** untuk menutupnya.
- Saat video **fullscreen**, tombol remote memakai navigasi bawaan Android WebView; tekan **BACK** untuk keluar dari fullscreen.
- Saat keyboard layar muncul (mis. mencari anime), tombol remote dipakai keyboard tersebut. Kursor tetap terlihat di layar.

---

## 4. Fitur

**Umum (HP & TV)**

- Membuka `https://animekompi.my.id` penuh (SPA / History API situs tetap berjalan normal di dalam aplikasi).
- **Pull-to-refresh** di HP/tablet (di TV dinonaktifkan agar tidak bentrok dengan remote).
- **Back** mengikuti riwayat WebView; tekan 2× di halaman awal untuk keluar.
- Splash screen bermerek (Android 12+ splash API, dan splash overlay untuk versi lama).
- Halaman error ramah saat offline / server error (HTTP 5xx) dengan tombol **Coba Lagi** dan **Buka di Browser**.
- Tautan ke domain **luar** animekompi.my.id, `window.open`, `target="_blank"`, dan tautan unduhan dibuka di **browser eksternal** — bukan di dalam aplikasi (mencegah iklan *pop-under* dan jendela liar).
- Skema `mailto:`, `tel:`, `intent://`, `market:` dsb. diteruskan dengan aman (komponen eksplisit dari halaman web dihapus).
- Video **fullscreen** (landscape, layar penuh, layar tetap menyala), pemilih berkas (`<input type=file>`), izin kamera/mikrofon/lokasi ditolak.
- **Edge-to-edge** mengikuti notch/status bar/navigation bar, termasuk saat keyboard muncul.
- Mendukung **deep link** `https://animekompi.my.id/...` (muncul di dialog "Buka dengan" saat link diklik dari aplikasi lain; tidak di-`autoVerify` sehingga tidak merebut link secara default).
- Kode dibungkus tanpa dependensi berat: hanya Java + `androidx.swiperefreshlayout`.

**Khusus TV / STB**

- Entri `LEANBACK_LAUNCHER` + `LAUNCHER` di satu APK, banner TV 640×360.
- `android.hardware.touchscreen` **tidak wajib** → APK yang sama mau diinstal di STB.
- Deteksi TV: `UiModeManager` Television, fitur `leanback`/`television`, atau tidak ada touchscreen/faketouch.
- **Spatial navigation** (`assets/ak-tv.js`): fokus berpindah secara geometris (jarak utama + jarak samping + bonus tumpang tindih).
  - Fokus terkunci di dalam `<dialog>` saat popup/iklan/trailer terbuka.
  - Overlay iklan transparan layar penuh (mis. `div#gfanaxr > a` dari `apiguinee.org`) **diabaikan** sehingga tidak mencuri fokus atau tombol OK.
  - Setelah navigasi SPA, fokus terakhir dipertahankan/ditandai ulang.
- **Mode kursor virtual** native (`tv_pointer`): D-pad menggerakkan panah, OK mengirim event sentuh sintetis ke WebView, dorong ke tepi atas/bawah untuk scroll.
- CSS TV (`assets/ak-tv.css`) seluruhnya di-scope ke `html.ak-tv`, kelas yang hanya ditambahkan di mode TV → **tampilan HP/tablet tidak berubah**.

---

## 5. Signing release

Build release tanpa konfigurasi akan otomatis memakai debug key (tetap bisa di-sideload, tetapi tidak untuk Play Store dan tidak bisa dipakai update jika keystore hilang).

Untuk memakai keystore sendiri:

```bash
keytool -genkeypair -v -keystore animekompi-release.jks -keyalg RSA -keysize 2048 \
  -validity 10000 -alias animekompi
```

Buat berkas `keystore.properties` di root proyek (sudah masuk `.gitignore`):

```properties
storeFile=/jalur/absolut/animekompi-release.jks
storePassword=RAHASIA
keyAlias=animekompi
keyPassword=RAHASIA
```

Lalu build ulang `./gradlew assembleRelease`. Simpan keystore & password baik-baik: update aplikasi berikutnya **wajib** memakai keystore yang sama.

---

## 6. Build dari source

Prasyarat:

- **JDK 17** (mis. `brew install openjdk@17` di macOS, atau Temurin 17)
- **Android SDK** dengan **Platform 36** dan **Build-Tools 36.0.0** (`sdkmanager "platforms;android-36" "build-tools;36.0.0"`)
- Koneksi internet untuk mengunduh dependensi Gradle pertama kali (Gradle 9.5.0, AGP 9.1.1)

```bash
# 1. Arahkan SDK (atau buat local.properties berisi sdk.dir=/path/ke/Android/Sdk)
export ANDROID_HOME="$HOME/Library/Android/sdk"      # macOS; Linux: ~/Android/Sdk
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"    # macOS; Linux: path JDK 17

# 2. Build
./gradlew assembleRelease      # → app/build/outputs/apk/release/app-release.apk
./gradlew assembleDebug        # → app/build/outputs/apk/debug/app-debug.apk
./gradlew bundleRelease        # → app/build/outputs/bundle/release/app-release.aab (Play Store)
```

### Menjalankan pengujian web (opsional, tanpa perangkat Android)

Aset injeksi (`ak-tv.js`, `ak-tv.css`, `ak-bridge.js`) bisa diuji di Chrome desktop dengan Playwright pada viewport 960×540 dan stub `window.Android` — lihat pola di skrip validasi `ak_verify2.py` (membuka situs produksi, menyuntik aset, menekan `__akRecenter()` / `__akNav()` / `__akClick()`).

### Regenerasi ikon, banner, dan splash

```bash
python3 tools/make_assets.py     # butuh Pillow; memakai logo di tools/branding/
```

Menghasilkan `mipmap-*/ic_launcher*.png`, `drawable-xhdpi/app_banner.png`, `drawable-xxxhdpi/ic_splash_logo.png`, dan `drawable-xxxhdpi/splash_logo.png`.

---

## 7. Struktur proyek

```
animekompi-app/
├── app/src/main/
│   ├── AndroidManifest.xml            # LAUNCHER + LEANBACK_LAUNCHER, banner, deep link, izin
│   ├── java/id/my/animekompi/app/
│   │   ├── AnimeKompiApp.java         # Application (debug WebView inspect)
│   │   └── MainActivity.java          # WebView shell, remote TV, kursor, fullscreen, bridge, error
│   ├── assets/
│   │   ├── ak-tv.js                   # Spatial navigation TV (__akNav/__akClick/__akScroll/__akRecenter)
│   │   ├── ak-tv.css                  # Gaya TV, di-scope html.ak-tv
│   │   └── ak-bridge.js               # window.open / target=_blank / download → browser eksternal
│   └── res/                           # layout, drawable, mipmap, values (tema, splash v31, cutout v28)
├── tools/
│   ├── make_assets.py                 # Generator ikon/banner/splash
│   └── branding/                      # Logo & favicon sumber
├── dist/                              # APK siap pasang
├── app/build.gradle.kts               # AGP 9.1.1, signing opsional via keystore.properties
└── gradle/wrapper/                    # Gradle Wrapper 9.5.0
```

### Titik kustomisasi cepat

| Ingin mengubah | Berkas |
|---|---|
| URL situs / host | `MainActivity.java` → `HOME_URL`, `HOST` |
| Nama aplikasi | `res/values/strings.xml` → `app_name` |
| Package / versi | `app/build.gradle.kts` → `applicationId`, `versionCode`, `versionName` |
| Warna brand | `res/values/colors.xml`, lalu `python3 tools/make_assets.py` |
| Teks tombol & pesan | `res/values/strings.xml` |
| Kecepatan kursor / lama tahan OK | `MainActivity.java` → `pointerMove`, `LONG_PRESS_MS` |
| Tampilan TV | `assets/ak-tv.css` (harus tetap di bawah `html.ak-tv`) |

---

## 8. Catatan & batasan

- **Belum diuji di perangkat Android / emulator fisik.** Lingkungan pembuatan tidak memiliki emulator atau perangkat ADB. Yang sudah diverifikasi: build Gradle sukses (debug & release), tanda tangan APK v1+v2 valid, `aapt2 dump badging` (package, izin, banner, `LAUNCHER` + `LEANBACK_LAUNCHER`, `uses-feature-not-required`), dan validasi aset injeksi pada situs produksi memakai Chrome/Playwright 960×540 (fokus, popup iklan, overlay transparan, `window.open`/`target=_blank`, navigasi SPA, tanpa error halaman).
- Aplikasi ini **pembungkus tidak resmi** (unofficial wrapper). Konten, iklan, dan ketersediaan situs sepenuhnya milik animekompi.my.id. Jika situs mengganti struktur HTML secara drastis, selector TV di `ak-tv.css`/`ak-tv.js` mungkin perlu disesuaikan.
- Player video adalah **iframe pihak ketiga** (OK.ru, blogger, abyssplayer, dll.). Kualitas, iklan, dan kontrol di dalamnya di luar kendali aplikasi; gunakan mode kursor untuk berinteraksi dengannya. Jika player memblokir embedding di WebView, buka halaman episode di browser lewat tombol **Buka di Browser** pada layar error atau tautan eksternal.
- Perangkat butuh **Android System WebView** yang diperbarui (bawaan Android 6+); di STB lama yang WebView-nya dibekukan, situs bisa tampil tidak sempurna.
- Tautan `http://` (bukan https) ke animekompi.my.id tetap dimuat di dalam aplikasi, tetapi sumber daya campuran (mixed content) dari player mengikuti kebijakan `MIXED_CONTENT_COMPATIBILITY_MODE`.
- Aplikasi tidak menyimpan unduhan sendiri: tautan unduhan / tautan eksternal diteruskan ke browser atau aplikasi pengelola unduhan di perangkat.
- Batas navigasi lokal: tautan ke subdomain lain (mis. `cdn.animekompi.my.id`) dianggap eksternal dan dibuka di browser.
