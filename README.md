# Annisa Online Service

[![Build, Test & Deploy (Dev)](https://github.com/PersisLabs/annisa-online-service/actions/workflows/ci.yml/badge.svg)](https://github.com/PersisLabs/annisa-online-service/actions/workflows/ci.yml)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen.svg)
![Java](https://img.shields.io/badge/Java-25-orange.svg)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue.svg)

REST API **Annisa Online**, sistem informasi manajemen anggota Pemudi Persatuan Islam (Pemudi PERSIS).
Service ini menggantikan backend aplikasi Laravel lama (dahulu `annisa-service` di GitLab) dan dipakai oleh frontend
[new-annisa-online](https://github.com/PersisLabs/new-annisa-online) (Next.js).

- **Dev API:** https://apidev.annisaonline.id (Swagger: `/swagger-ui`)
- **Dev web:** https://new-dev.annisaonline.id

## Daftar Isi

- [Fitur](#fitur)
- [Teknologi](#teknologi)
- [Menjalankan Lokal](#menjalankan-lokal)
- [Konfigurasi](#konfigurasi)
- [Autentikasi & Hak Akses](#autentikasi--hak-akses)
- [Dokumentasi API](#dokumentasi-api)
- [Migrasi Database (Flyway)](#migrasi-database-flyway)
- [Testing](#testing)
- [Deployment (Dev)](#deployment-dev)
- [Struktur Proyek](#struktur-proyek)
- [Kontribusi](#kontribusi)

## Fitur

Semua endpoint ada di bawah `/api/v1`. Endpoint `/publik/**` tidak butuh login.

| Modul | Endpoint | Isi |
|---|---|---|
| Auth | `/auth` | Login NPA + kata sandi, **login dengan Google** (hanya email terdaftar), refresh token, profil sesi (`/me`), ganti kata sandi |
| Akun publik | `/publik/akun` | Cek NPA, daftar akun, aktivasi, lupa & reset kata sandi |
| Anggota | `/anggota`, `/anggota/{npa}/data/{jenis}` | CRUD anggota, filter bertingkat PW/PD/PC, ekspor Excel/CSV, foto profil, data riwayat (pendidikan, keluarga, pekerjaan, organisasi, dll.) beserta data terhapus & pemulihan |
| Calon anggota | `/{caang\|muhadloroh}`, `/{rekap-caang\|rekap-pramaruf\|heregistrasi}` | Calon anggota & pra ma'ruf, rekap, heregistrasi, ganti foto |
| Kaderisasi | `/{pkp1\|pkp2}`, `/esyahadah` | PKP 1, PKP 2/TAM, level tafiq, e-Syahadah (PDF) |
| Mutasi | `/mutasi` | Mutasi keanggotaan, ubah, unggah & unduh surat mutasi, notifikasi email/WhatsApp |
| Jam'iyyah | `/wilayah`, `/master`, `/jamiyyah/{jenjang}`, `/otonom` | Wilayah administratif, data master, PW/PD/PC/PJ, otonom |
| Monografi & performa | `/monografi/{tingkat}`, `/performa/{tingkat}` | Monografi pimpinan (foto, berkas SK) dan indeks performa jam'iyyah |
| Dokumen | `/dokumen` | Dokumen organisasi di S3 |
| Dashboard | `/dashboard` | Ringkasan KPI, jenjang pengaderan, demografi |
| Pengaturan | `/users`, role & permission, `/analytics` | User, role assignment, Google Analytics (GA4) |
| Acara | `/acara/{seminar\|talkshow\|funwalk}`, `/publik/acara/...` | Pendaftaran publik, pembayaran, kehadiran |
| Muktamar XIII | `/muktamar13`, `/publik/muktamar13` | Peserta, utusan, acara, perhitungan suara (pendaftaran sudah ditutup) |
| Formulir publik | `/publik` | Registrasi, heregistrasi, PKP, TAM dengan reCAPTCHA dan batas laju |

Pendukung: penyimpanan berkas di Amazon S3, email lewat Brevo API (cadangan SMTP), WhatsApp, PDF (PDFBox), Excel
(Apache POI), Sentry untuk pelacakan error, dan Actuator untuk health check.

## Teknologi

- **Spring Boot 4.2** (Web, Data JPA, Security, Validation, Mail, Actuator), **Java 25**, Maven Wrapper
- **MySQL 8** + **Flyway**
- **Keamanan:** JWT (jjwt) untuk sesi; verifikasi ID token Google dengan Spring Security OAuth2 JOSE
- **SpringDoc OpenAPI** (Swagger UI)
- **AWS SDK v2** (S3), **Brevo** / Spring Mail, WhatsApp API
- **Google Analytics Data API** (google-auth-library, service account)
- **Apache POI**, **PDFBox**, **ModelMapper**, **Lombok**, **Sentry**
- Test: JUnit 5, Mockito, H2, GreenMail

## Menjalankan Lokal

Prasyarat: **JDK 25** dan **Docker** (untuk MySQL lokal). Maven tidak perlu dipasang karena ada `./mvnw`.

```bash
git clone https://github.com/PersisLabs/annisa-online-service.git
cd annisa-online-service

# MySQL lokal (port 3311) + phpMyAdmin (port 8082)
docker compose -f compose.yml up -d

# JWT_SECRET wajib (minimal 32 karakter)
export JWT_SECRET="$(openssl rand -base64 48)"

./mvnw spring-boot:run        # http://localhost:8080
```

Default koneksi DB lokal ada di `application.yml` (`localhost:3311`); Flyway membuat skema saat start.
Saat menguji lokal, matikan notifikasi supaya tidak terkirim ke nomor/email asli:

```bash
export MAIL_HOST=127.0.0.1 MAIL_PORT=9 WHATSAPP_API_URL=http://127.0.0.1:9 WHATSAPP_TOKEN= BREVO_API_KEY=
```

Build JAR: `./mvnw clean package` → `target/annisa-service-0.0.1.jar`.

## Konfigurasi

Semua konfigurasi dibaca dari environment variable (lihat `src/main/resources/application*.yml` dan contoh di
`config/.env.example`). **Jangan pernah meng-commit nilai asli.** Di server dev tidak ada file `.env`: semua nilai
disimpan di GitHub environment `dev` (lihat [Deployment](#deployment-dev)).

| Kelompok | Variabel |
|---|---|
| Database | `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` |
| Keamanan | `JWT_SECRET` (wajib, ≥ 32 karakter), `CORS_ALLOWED_ORIGINS`, `RECAPTCHA_SECRET`, `RECAPTCHA_SKOR_MINIMAL` |
| Login Google | `GOOGLE_CLIENT_ID` (OAuth Web Client ID; kosong = login Google nonaktif) |
| Amazon S3 | `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_BUCKET_NAME`, `AWS_DEFAULT_REGION`, `AWS_ENDPOINT` (opsional) |
| Email | `BREVO_API_KEY`, `BREVO_API_URL`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` |
| WhatsApp | `WHATSAPP_API_URL`, `WHATSAPP_TOKEN`, `WHATSAPP_IMAGE_URL`, `WHATSAPP_DELAY`, `WHATSAPP_REGISTRATION_URL` |
| Google Analytics | `ANALYTICS_PROPERTY_ID`, `ANALYTICS_CREDENTIALS` (JSON service account, mentah atau base64), `ANALYTICS_CACHE_MENIT` |
| Formulir publik | `PUBLIK_BATAS_KIRIM`, `PUBLIK_BATAS_CEK`, `ANNISA_WEB_URL` |
| Infaq anggota | `INFAQ_REKENING_BANK`, `INFAQ_REKENING_NOMOR`, `INFAQ_REKENING_NAMA` (wajib saat deploy), `INFAQ_NOTIFIKASI_AKTIF` (opsional, bawaan `false`: kwitansi, kabar konfirmasi ke bendahara dan pengingat tunggakan tidak dikirim), `INFAQ_PENGINGAT_CRON` (opsional, bawaan `0 0 9 5 * *` WIB) |
| Acara | `SEMINAR_*`, `TALKSHOW_*`, `FUNWALK_*`, `MUKTAMAR*` |
| Monitoring | `SENTRY_DNS` |

Profil Spring: default (lokal), `dev`, `prod`, `docker`.

## Autentikasi & Hak Akses

- `POST /api/v1/auth/login` dengan `{ npa, password, rememberMe }` → `accessToken` (Bearer JWT). `rememberMe`
  memperpanjang masa berlaku token.
- `POST /api/v1/auth/google` dengan `{ credential, rememberMe }` (ID token dari Google Identity Services). Token
  diverifikasi: tanda tangan, `iss`, `aud` = `GOOGLE_CLIENT_ID`, kedaluwarsa, dan `email_verified`. Email lalu dicocokkan
  ke email login **atau** email data anggota; hanya **tepat satu** akun terdaftar yang diterima, selain itu ditolak.
  `GET /api/v1/auth/google` memberi `{ aktif, clientId }` untuk frontend.
- Login NPA maupun Google sama-sama menolak akun nonaktif, belum aktivasi, atau belum heregistrasi.
- Hak akses berbasis **role → permission** (mis. `anggota.read`, `analytics.read`); `superadmin` selalu lolos.
  Data dibatasi **cakupan wilayah** dari role user (PP, PW, PD, PC, PJ, atau anggota itu sendiri).

## Dokumentasi API

- Swagger UI: `http://localhost:8080/swagger-ui` (dev: https://apidev.annisaonline.id/swagger-ui)
- OpenAPI JSON: `/v3/api-docs`
- Health check: `/actuator/health`

Respons memakai bentuk `{ data, message, status, statusCode, took }`; respons error berisi `errors` dan `timestamp`.

## Migrasi Database (Flyway)

Flyway berjalan otomatis saat aplikasi start. Skrip ada di `src/main/resources/db/migration/`. `V1` adalah baseline
skema produksi; migrasi berikutnya menambah kolom, seed permission, dan fitur baru.

Semua migrasi **wajib** memakai format:

```
Vx_DDMMYYYY_HHMM__DESCRIPTION.sql
```

| Bagian | Arti | Contoh |
|---|---|---|
| `x` | Nomor urut berikutnya (lanjutkan yang terakhir) | `8` |
| `DDMMYYYY` | Tanggal pembuatan | `25122026` |
| `HHMM` | Jam pembuatan (24 jam) | `0815` |
| `DESCRIPTION` | Huruf besar, angka, dan underscore | `ADD_INDEX_ANGGOTA_NPA` |

Contoh: `V8_25122026_0815__ADD_INDEX_ANGGOTA_NPA.sql`. Flyway membaca versinya sebagai `8.25122026.0815`, jadi urutan
ditentukan oleh nomor `x` terlebih dahulu. Jangan mengubah migrasi yang sudah dijalankan; buat migrasi baru untuk
setiap perubahan. CI menolak nama yang tidak sesuai format. Cek lokal: `bash scripts/check-flyway-names.sh`.

## Testing

```bash
# Semua unit test (tanpa context test yang butuh MySQL)
./mvnw test -Dtest='!AnnisaServiceApplicationTests' -Dsurefire.failIfNoSpecifiedTests=false

# Satu kelas
./mvnw test -Dtest=AuthServiceTest
```

Test memakai Mockito, H2, dan GreenMail, sehingga tidak mengirim email/WhatsApp sungguhan. Data uji memakai nama karangan.

## Deployment (Dev)

CI dan CD ada dalam satu workflow **Build, Test & Deploy (Dev)** (`.github/workflows/ci.yml`):
`flyway` (cek nama migrasi) → `build` (test + JAR) → `docker` → `deploy-dev`. Job `docker` dan `deploy-dev` hanya
berjalan untuk push ke `main` atau *Run workflow* manual di `main`.

**Image.** JAR hasil CI dibangun menjadi image dan di-push ke Amazon ECR Jakarta, repo `annisa-online-service`
(region `ap-southeast-3`), dengan tag **nomor run GitHub Actions** (tag *immutable*, 30 image terakhir disimpan).
Login AWS memakai OIDC: variabel `AWS_ROLE_ARN` menunjuk role yang hanya boleh push ke repo ECR ini, dan hanya dari
environment `dev` repo ini.

**Konfigurasi aplikasi, tanpa `.env` di server.** Semua secret dan variabel aplikasi disimpan di GitHub environment
**`dev`**: nilai rahasia (DB, AWS, JWT, Brevo, mail, WhatsApp, reCAPTCHA, kredensial Analytics) sebagai *secret*,
sisanya (nama/port DB, bucket, URL, Client ID, dll.) sebagai *variable*. Step **Susun env aplikasi** memetakan setiap
nama secara eksplisit (tanpa `toJSON(secrets)`), memastikan semuanya terisi, lalu mengirimnya ke server lewat stdin SSH.

**Deploy.** Runner masuk VPN WireGuard tim (peer `gha-annisa-online-service-dev`), lalu SSH ke server dev dengan kunci
yang dibatasi *forced command* `scripts/deploy-dev.sh`. Skrip itu menerima `<nomor-run>` dan env lewat stdin, lalu:

1. menulis env sementara ke `/dev/shm` (RAM), yang dihapus saat skrip selesai;
2. menarik image dari ECR;
3. membackup database dengan kredensial dari env yang dikirim;
4. menjalankan `docker compose up -d` (`docker/docker-compose-dev.yml`, port 8098) dan menunggu `/actuator/health` = 200;
5. kembali ke image yang sebelumnya berjalan bila tidak sehat (migrasi Flyway tidak dibatalkan; pulihkan dari backup bila perlu).

Lima image dan sepuluh backup DB terakhir disimpan; riwayat ada di `deploy.log`.

**Mengubah konfigurasi dev:** ubah secret/variable di environment `dev`, lalu jalankan ulang workflow. Variabel baru juga
harus ditambahkan di step *Susun env aplikasi* (blok `env` dan `APP_ENV_KEYS`). Jangan menjalankan `docker compose up`
manual di server, karena env tidak tersimpan di sana.

Secret deploy: `DEV_SSH_HOST`, `DEV_SSH_USER`, `DEV_SSH_KEY`, `DEV_SSH_KNOWN_HOSTS`, `DEV_WG_PRIVATE_KEY`, `DEV_WG_ADDRESS`.
Jika `scripts/deploy-dev.sh` atau `docker/docker-compose-dev.yml` berubah, salin ulang ke `~/annisa-service/` di server
(forced command tidak bisa memperbarui dirinya sendiri).

**Domain dev:** `https://apidev.annisaonline.id` (Cloudflare HTTPS → nginx :80 → `127.0.0.1:8098`), konfigurasi di
`nginx/apidev.annisaonline.id.conf`.

## Struktur Proyek

```
annisa-online-service/
├── src/main/java/id/or/persis/pemudi/annisaservice/
│   ├── config/          # Security, JWT, CORS, OpenAPI, S3, mail
│   ├── controller/      # REST controller per modul
│   ├── dto/  request/  response/
│   ├── entity/          # Entity JPA (skema mengikuti DB produksi)
│   ├── repository/      # Spring Data JPA
│   ├── service/         # Logika bisnis per modul (auth, anggota, caang, pkp, esyahadah, mutasi, monografi, analytics, ...)
│   ├── specification/   # Filter dinamis (JPA Specification)
│   └── exception/  constant/  util/
├── src/main/resources/
│   ├── db/migration/    # Flyway
│   ├── application*.yml
│   └── fonts/  monografi/  performa/  muktamar13/   # Aset PDF & formulir
├── docker/              # Compose server dev
├── nginx/               # Konfigurasi nginx dev
├── scripts/             # deploy-dev.sh, cek nama Flyway, skrip data
└── compose.yml          # MySQL + phpMyAdmin lokal
```

## Kontribusi

1. Buat GitHub issue di repo ini terlebih dahulu.
2. Commit dengan format `#<issue> | @<user> | type(scope): pesan <emoji>` (conventional commit, satu commit per task).
3. Pastikan test lulus dan nama migrasi sesuai format sebelum push.

---

Dikembangkan untuk PP Pemudi PERSIS · Dibangun oleh [PERSIS Labs](https://s.id/persislabs) · Kontak: pp.pemudi@persis.or.id
