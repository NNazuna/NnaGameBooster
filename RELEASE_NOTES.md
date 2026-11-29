# NnaGameBooster v1.0.0-beta.1

Beta pertama NnaGameBooster — pengubah resolusi dan DPI per aplikasi untuk Android, memakai Shizuku tanpa root.

## Fitur

- Daftar aplikasi terpasang dengan pencarian nama dan package
- Pilih aplikasi, atur lebar, tinggi, dan DPI lewat slider
- Terapkan resolusi lalu otomatis buka aplikasi tujuan
- Tombol reset untuk mengembalikan resolusi dan DPI ke bawaan
- Berjalan lewat Shizuku, jadi tidak perlu root

## Persyaratan

- Android 7.0 (API 24) ke atas
- Shizuku sudah terpasang dan berjalan
- Izin Shizuku diberikan saat aplikasi meminta

## Cara pasang

1. Unduh `app-debug.apk` di bagian Assets.
2. Pasang di perangkat (izinkan install dari sumber tidak dikenal).
3. Buka Shizuku, pastikan service aktif.
4. Buka NnaGameBooster, pilih aplikasi, atur resolusi, tekan Apply.

## Catatan beta

- Resolusi diubah pada level sistem (`wm size` dan `wm density`), bukan hanya untuk satu aplikasi. Setelah selesai bermain, tekan Reset Global Resolution.
- APK ini ditandatangani dengan debug key. Build rilis bertanda tangan akan menyusul.
- Laporkan bug lewat Issues di repo ini.

Dibangun otomatis lewat GitHub Actions dari commit `4705243`.
