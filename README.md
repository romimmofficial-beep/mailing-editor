# SuratMasal

Aplikasi edit dan mailing surat massal dengan blok redaksi biru dinamis, integrasi database Excel (`.xlsx` / `.csv`), pratinjau A4, dan ekspor massal **PDF / ZIP DOCX**.

Proyek ini tersedia dalam **2 versi** sekaligus:

## 1. Versi Web (Browser Desktop & HP)
Folder [`docs/`](docs/) berisi aplikasi web mandiri tanpa perlu server atau proses build tambahan.

- **Buka online via GitHub Pages**:
  1. Buka repositori GitHub Anda → **Settings** → **Pages**.
  2. Pada bagian **Source**, pilih **GitHub Actions** (atau *Deploy from a branch* → `main` / `/docs`).
  3. Push perubahan (atau jalankan workflow **Deploy Web App (GitHub Pages)** di tab **Actions**).
  4. Link web akan muncul di halaman tersebut (`https://<username>.github.io/<nama-repo>/`).
- **Buka offline**: Download/clone repo lalu klik ganda file `docs/index.html` di Chrome, Edge, atau Safari.

## 2. Versi Android (APK)
Source code Kotlin + Jetpack Compose berada di folder [`app/`](app/).

- **Unduh APK dari GitHub Actions**:
  1. Buka tab **Actions** di GitHub.
  2. Pilih workflow **Build Android APK** (bisa dijalankan manual lewat **Run workflow**).
  3. Unduh **SuratMasal-debug-apk** di bagian **Artifacts**, ekstrak ZIP, lalu pasang file `.apk` di perangkat Android.
