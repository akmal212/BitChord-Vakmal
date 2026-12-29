<div align="center">

<img src="../Logo.png" alt="Ikon BitChord" width="140" />

# BitChord CUstom

Fork pribadi dari [BitChord](https://github.com/TeamBitChord/BitChord), pemutar YouTube Music untuk Android.

[**Unduh APK**](https://github.com/akmal212/BitChord-Vakmal/releases/latest) · [BitChord resmi](https://github.com/TeamBitChord/BitChord)

</div>

> [!NOTE]
> Ini bukan rilis resmi BitChord. Hampir seluruh aplikasinya karya tim BitChord. Kalau ada masalah dengan APK dari sini, jangan laporkan ke mereka sebelum memastikan masalahnya juga muncul di BitChord resmi.
>
> BitChord tidak berafiliasi dengan YouTube atau Google.

## Bedanya dengan BitChord resmi

| Perubahan | Keterangan |
|---|---|
| Cek update bisa diatur | **Settings > Miscellaneous > Update**. Cek otomatis mati secara bawaan, dan ada tombol cek manual. |
| Update dari fork ini | APK diambil dari halaman Releases repo ini, bukan dari BitChord resmi. |
| Cadangan audio tambahan | Kalau InnerTube dan NewPipe gagal, aplikasi mencoba instance Piped dan Invidious. Server publik ini sering tidak bisa memberi audio. |

Fitur lainnya sama. Daftar lengkapnya ada di [README resmi](../README.md).

## Memasang

1. Unduh `BitChord-v….apk` dari [Releases](https://github.com/akmal212/BitChord-Vakmal/releases/latest). Kalau HP-mu arm64, file `_arm64-v8a` lebih kecil.
2. Kalau BitChord resmi masih terpasang, uninstall dulu. Tanda tangannya berbeda, jadi tidak bisa ditimpa. Cadangkan data lewat **Settings > Your data** ke sebuah file sebelumnya.
3. Pasang APK, lalu login YouTube.

## Keterbatasan

Beberapa layanan terikat pada kunci atau server milik BitChord resmi:

- Backup ke Google Drive kemungkinan tidak berfungsi.
- Addon yang meminta "BitChord auth" tidak berfungsi.
- Last.fm perlu API key sendiri.
- Aplikasi Wear OS tidak disertakan.

## Cara update dibuat

Workflow [Fork release](workflows/fork-release.yml) berjalan setiap hari. Ia mengambil rilis terbaru BitChord resmi, menggabungkannya dengan perubahan di branch `custom-fallback`, membangun APK, lalu menerbitkannya sebagai Release. Kalau penggabungannya bentrok, build gagal dan rilis lama tetap tersedia.

## Lisensi

Sama dengan proyek asalnya, [GNU GPLv3](../LICENSE).
