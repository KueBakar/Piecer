# Daftar Uji Asap Rilis PIECER

> **Penting:** Semua pengujian di bawah ini **WAJIB** dijalankan pada **APK RELEASE asli** (`dist/PIECER-v<versi>.apk`), **bukan** build `debug` atau `staging`. Build `staging` menyalakan diagnostik sehingga dapat menyembunyikan bug khusus build `release` (seperti R8/ProGuard, signing, atau perilaku inisialisasi rilis).

## 1. Instalasi Baru (Fresh Install)
- [ ] Uninstall aplikasi versi sebelumnya terlebih dahulu dari perangkat uji.
- [ ] Pasang APK `release` asli, lalu verifikasi layar **Splash** muncul normal.
- [ ] Selesaikan alur **Onboarding** hingga masuk ke **Home**.
- [ ] Pastikan **kategori bawaan** muncul lengkap.
- [ ] Tutup aplikasi sepenuhnya (swipe/force stop) dan buka kembali berulang kali untuk memastikan tidak ada crash atau data hilang.

## 2. Pembaruan dari Versi Sebelumnya (Upgrade)
- [ ] Pasang APK `release` baru di atas versi rilis sebelumnya yang sudah berisi data transaksi, dompet, dan pengaturan.
- [ ] Verifikasi seluruh data lama tetap utuh tanpa error migrasi.
- [ ] Pastikan kunci **PIN** dan **biometrik** tetap berjalan normal.

## 3. Navigasi Menu Lainnya
- [ ] Buka menu **Lainnya**, ketuk **SEMUA** ubin fitur satu per satu, lalu kembali ke menu sebelumnya tanpa crash atau layar kosong.

## 4. Input Cepat & Suara
- [ ] Uji **Ketik cepat** dengan beberapa kalimat sekaligus dan pastikan hasil parsing akurat.
- [ ] Uji input **suara** (pada perangkat yang mendukung layanan pengenalan suara bawaan).
- [ ] Verifikasi **layar konfirmasi** muncul dengan benar dan transaksi tersimpan sesuai nominal/kategori.

## 5. Pengingat & Notifikasi
- [ ] Periksa **Status pengingat** di pengaturan/layar pengingat.
- [ ] Jalankan **notifikasi uji 1 menit** lalu tutup aplikasi sepenuhnya, pastikan notifikasi tetap muncul tepat waktu.
- [ ] Pastikan alarm pengingat tetap hidup dan terjadwal setelah pembaruan aplikasi (dan setelah restart perangkat bila relevan).

## 6. Fitur Ekspor, Backup, Widget & Pintasan
- [ ] Buka **Wrapped**: geser seluruh slide dan uji tombol **Bagikan**.
- [ ] Uji **ekspor CSV** dan pastikan berkas dapat dibuat dan dibuka.
- [ ] Uji **backup** lalu **restore** data dan pastikan data kembali utuh.
- [ ] Pasang dan cek **widget** di layar beranda.
- [ ] Uji **shortcut ikon** (tekan lama ikon aplikasi).
- [ ] Uji ubin **Quick Settings** di panel notifikasi Android.

## 7. Tentang, Pembaruan & Diagnostik
- [ ] Buka layar **Tentang**: pastikan foto dan animasi tampil normal.
- [ ] Uji **Cek pembaruan** (pastikan tidak error pada build release).
- [ ] Periksa **Laporan crash terakhir** (pastikan tidak ada crash tak terduga dan fitur berjalan semestinya).

## 8. Aksesibilitas, Tema & Variasi Perangkat
- [ ] Uji mode **Kurangi animasi** (aktif dan nonaktif).
- [ ] Uji **mode gelap** dan **mode terang** di layar utama dan modal.
- [ ] Uji pada **HP lama (Android 8 / API 26)** dan **HP baru**.

## 9. Verifikasi Berkas Rilis & Urutan Publikasi
- [ ] Nama berkas APK sesuai format `PIECER-v<versi>.apk`.
- [ ] Hash **SHA-256** APK cocok dengan nilai `sha256` di `docs/update.json`.
- [ ] Tanda tangan APK valid dan cocok dengan keystore rilis resmi (verifikasi dengan `apksigner verify --print-certs`).
- [ ] `versionCode` lebih tinggi dari rilis sebelumnya.
- [ ] `CHANGELOG.md` sudah diperbarui untuk versi terkait.
- [ ] Urutan publikasi benar: **unggah APK ke GitHub Release DULU**, baru **commit dan push `docs/update.json`**.

## 10. Keamanan Repositori
- [ ] Jalankan `git ls-files` dan pastikan **tidak** memuat berkas `.jks`, `keystore`, `.apk`, atau `.aab`.
