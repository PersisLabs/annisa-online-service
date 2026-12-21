# Annisa Online Service

[![Build, Test & Deploy (Dev)](https://github.com/PersisLabs/annisa-online-service/actions/workflows/ci.yml/badge.svg)](https://github.com/PersisLabs/annisa-online-service/actions/workflows/ci.yml)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen.svg)
![Java](https://img.shields.io/badge/Java-25-orange.svg)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue.svg)
![License](https://img.shields.io/badge/license-MIT-blue.svg)

Annisa Online Service (sebelumnya `annisa-service` di GitLab) is a comprehensive REST API service for managing Pemudi Persis member administration. This service
provides secure, scalable backend functionality for member registration, profile management, training records,
organizational data, and performance tracking. Built with love using Spring Boot and modern Java technologies.

## Table of Contents

- [Features](#features)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Configuration](#configuration)
- [Running the Application](#running-the-application)
- [API Documentation](#api-documentation)
- [Database Migration](#database-migration)
- [Deployment (Dev)](#deployment-dev)
- [Testing](#testing)
- [Project Structure](#project-structure)
- [Built With](#built-with)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Member Management**: Complete CRUD operations for member profiles
- **Training Records**: Track member training and certifications
- **Organization Hierarchy**: Manage organizational structure (PW/PC/PD/PJ levels)
- **Performance Tracking**: Monitor and evaluate member performance across organizational levels
- **Family Data**: Manage member family information
- **Education & Employment**: Track educational background and employment history
- **Skills & Competencies**: Record member skills and competencies
- **Mutation Management**: Handle member transfers between organizational units
- **File Upload**: AWS S3 integration for document and image management
- **Email Notifications**: Automated email notifications for various events
- **Security**: OAuth2 authentication and authorization
- **API Documentation**: Interactive API documentation with Swagger/OpenAPI
- **Monitoring**: Spring Boot Actuator for health checks and metrics
- **Error Tracking**: Sentry integration for error monitoring and tracking

## Technology Stack

- **Framework**: Spring Boot 3.5.6
- **Language**: Java 21
- **Database**: MySQL 8.0
- **ORM**: Spring Data JPA / Hibernate
- **Migration**: Flyway
- **Security**: Spring Security with OAuth2
- **Documentation**: SpringDoc OpenAPI 3 (Swagger)
- **Cloud Storage**: AWS S3
- **Email**: Spring Mail
- **Monitoring**: Spring Boot Actuator
- **Error Tracking**: Sentry
- **Build Tool**: Maven
- **Container**: Docker & Docker Compose

## Prerequisites

Before running this application, ensure you have the following installed:

1. **[JDK 21](https://adoptium.net/)** or later
2. **[Maven 3.8+](https://maven.apache.org/download.cgi)**
3. **[MySQL 8.0+](https://dev.mysql.com/downloads/mysql/)**
4. **[Docker](https://www.docker.com/get-started)** (optional, for containerized deployment)
5. **AWS Account** (for S3 file storage)

## Installation

### 1. Clone the Repository

```bash
git clone https://github.com/PersisLabs/annisa-online-service.git
cd annisa-online-service
```

### 2. Database Setup

Create a MySQL database:

```sql
CREATE
DATABASE annisa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 3. Configure Application Properties

Update `src/main/resources/application.yml` with your database credentials:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/annisa
    username: your_mysql_username
    password: your_mysql_password
```

### 4. Install Dependencies

```bash
mvn clean install
```

## Configuration

### Environment Variables

For production deployment, set the following environment variables:

#### Database Configuration

```bash
DB_SERVER_DEV=localhost:3306
DB_NAME_DEV=annisa
DB_USERNAME_DEV=your_username
DB_PASSWORD_DEV=your_password
```

#### JWT (wajib)

```bash
# Minimal 32 karakter. Aplikasi menolak start bila kosong atau terlalu pendek.
JWT_SECRET=ganti_dengan_string_acak_minimal_32_karakter
```

Contoh membuat nilai acak: `openssl rand -base64 48`.

> **Jangan pernah meng-commit kredensial asli** (JWT secret, AWS key, password SMTP, token WhatsApp).
> Simpan di `.env` (sudah di-ignore) atau secret server/CI. Contoh variabel ada di `config/.env.example`.

#### AWS Configuration

```bash
AWS_DEFAULT_REGION=ap-southeast-1
AWS_ACCESS_KEY_ID=your_access_key
AWS_SECRET_ACCESS_KEY=your_secret_key
AWS_BUCKET_NAME=your_bucket_name
```

#### Email Configuration

```bash
SPRING_MAIL_USERNAME=your_email@example.com
SPRING_MAIL_PASSWORD=your_email_password
```

#### Monitoring

```bash
SENTRY_DNS=your_sentry_dsn
```

### Application Profiles

The application supports multiple profiles:

- **default**: Local development (uses local MySQL on port 3308)
- **dev**: Development environment (uses environment variables)
- **prod**: Production environment

Activate a profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Running the Application

### Option 1: Maven

```bash
mvn clean spring-boot:run
```

The application will start on `http://localhost:8080`

### Option 2: Docker Compose

The application includes Docker Compose support for easy development:

```bash
docker-compose -f compose.yml up
```

This will start both the application and MySQL database in containers.

### Option 3: Build JAR and Run

```bash
mvn clean package
java -jar target/annisa-service-0.0.1.jar
```

## API Documentation

### Swagger UI

Once the application is running, access the interactive API documentation:

**Swagger UI**: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

**OpenAPI JSON**: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

### Actuator Endpoints

Health and monitoring endpoints are available at:

**Health Check**: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

**All Endpoints**: [http://localhost:8080/actuator](http://localhost:8080/actuator)

## Database Migration

This project uses Flyway (via `spring-boot-starter-flyway`) for database version control and migration.
Flyway automatically runs migrations on application startup.

Migration scripts are located in:

- `src/main/resources/db/migration/` — skema & data dasar
- `src/main/resources/db/migration/dev/` — perbaikan khusus lingkungan dev

### Format nama file

Semua migrasi **wajib** memakai format:

```
Vx_DDMMYYYY_HHMM__DESCRIPTION.sql
```

| Bagian        | Arti                                         | Contoh                         |
|---------------|----------------------------------------------|--------------------------------|
| `x`           | Nomor urut berikutnya (lanjutkan yang terakhir) | `45`                        |
| `DDMMYYYY`    | Tanggal pembuatan                            | `21122026`                     |
| `HHMM`        | Jam pembuatan (24 jam)                       | `0815`                         |
| `DESCRIPTION` | Huruf besar, angka, dan underscore           | `ADD_INDEX_ANGGOTA_NPA`        |

Contoh: `V45_21122026_0815__ADD_INDEX_ANGGOTA_NPA.sql`

Flyway membaca versinya sebagai `45.21122026.0815`, jadi urutan ditentukan oleh nomor `x` terlebih dahulu.
Jangan mengubah migrasi yang sudah dijalankan; buat migrasi baru untuk setiap perubahan.

CI menolak nama yang tidak sesuai format. Cek lokal:

```bash
bash scripts/check-flyway-names.sh
```

To run migrations manually:

```bash
mvn flyway:migrate
```

Other useful Flyway commands:

```bash
mvn flyway:info      # Show migration status
mvn flyway:validate  # Validate migrations
mvn flyway:clean     # Clean database (use with caution!)
```

## Deployment (Dev)

CI dan CD ada dalam satu workflow **Build, Test & Deploy (Dev)** (`.github/workflows/ci.yml`): `flyway` → `build` (test + JAR) → `docker` → `deploy-dev`.
Job `docker` dan `deploy-dev` hanya berjalan untuk push ke `main` atau *Run workflow* manual di `main`.

**Image:** JAR hasil CI dibangun menjadi image dan di-push ke Amazon ECR Jakarta, repo `annisa-online-service`
(region `ap-southeast-3`), dengan tag **nomor run GitHub Actions** (`github.run_number`; tag *immutable*, 30 image
terakhir disimpan). Login AWS memakai OIDC: variabel environment `dev` `AWS_ROLE_ARN` menunjuk role yang hanya boleh
push ke repo ECR ini dan hanya dari environment `dev` repo ini (klaim *immutable subject* `repo:PersisLabs@<id>/annisa-online-service@<id>:environment:dev`).

**Deploy:** runner masuk VPN WireGuard tim (peer `gha-annisa-online-service-dev` di wg-portal; tanpa secret VPN, deploy
dilewati dengan peringatan dan image tetap ada di ECR), lalu SSH ke server dev dengan kunci yang dibatasi *forced command*
`scripts/deploy-dev.sh`. Skrip itu hanya menerima `<nomor-run>`: menarik image dari ECR (profil AWS CLI `persislabs` bila ada), membackup database, mengganti `TAG_NUMBER` di `.env`, `docker compose up -d`, menunggu `/actuator/health` = 200,
dan kembali ke image sebelumnya bila tidak sehat (migrasi Flyway tidak dibatalkan; pulihkan dari backup bila perlu).
Lima image dan sepuluh backup terakhir disimpan; riwayat ada di `deploy.log`.

Environment `dev`: variabel `AWS_ROLE_ARN`; secret `DEV_SSH_HOST`, `DEV_SSH_USER`, `DEV_SSH_KEY`, `DEV_SSH_KNOWN_HOSTS`,
`DEV_WG_PRIVATE_KEY`, `DEV_WG_ADDRESS`.
**Domain dev:** `https://apidev.annisaonline.id` (Cloudflare HTTPS → nginx :80 → `127.0.0.1:8098`), konfigurasi di
`nginx/apidev.annisaonline.id.conf`.
Jika `scripts/deploy-dev.sh` berubah, salin ulang ke `~/annisa-service/deploy-dev.sh` di server (forced command
tidak bisa memperbarui dirinya sendiri).

## Testing

### Run All Tests

```bash
mvn test
```

### Run Specific Test Class

```bash
mvn test -Dtest=YourTestClassName
```

### Test Coverage

```bash
mvn clean test jacoco:report
```

Coverage report will be available at: `target/site/jacoco/index.html`

## Project Structure

```
annisa-service/
├── src/
│   ├── main/
│   │   ├── java/org/pemudipersis/annisaservice/
│   │   │   ├── config/          # Configuration classes
│   │   │   ├── constant/        # Application constants
│   │   │   ├── dto/             # Data Transfer Objects
│   │   │   ├── entity/          # JPA entities
│   │   │   ├── exception/       # Custom exceptions
│   │   │   ├── repository/      # Database repositories
│   │   │   ├── request/         # Request models
│   │   │   ├── response/        # Response models
│   │   │   ├── service/         # Business logic
│   │   │   └── util/            # Utility classes
│   │   └── resources/
│   │       ├── db/migration/    # Flyway migration scripts
│   │       └── application.yml  # Application configuration
│   └── test/                    # Test classes
├── docker/                      # Docker configuration
├── pom.xml                      # Maven configuration
└── README.md
```

## Built With

- **[Spring Boot](https://spring.boot)** - Application framework
- **[Spring Data JPA](https://spring.io/projects/spring-data-jpa)** - Data persistence
- **[Spring Security](https://spring.io/projects/spring-security)** - Authentication & authorization
- **[Hibernate](https://hibernate.org/)** - ORM framework
- **[Flyway](https://flywaydb.org/)** - Database migration
- **[MySQL](https://www.mysql.com/)** - Database
- **[Lombok](https://projectlombok.org/)** - Boilerplate code reduction
- **[ModelMapper](http://modelmapper.org/)** - Object mapping
- **[SpringDoc OpenAPI](https://springdoc.org/)** - API documentation
- **[AWS SDK](https://aws.amazon.com/sdk-for-java/)** - Cloud services integration
- **[Sentry](https://sentry.io/)** - Error tracking
- **[Docker](https://www.docker.com/)** - Containerization

## Contributing

Contributions are welcome! Please follow these steps:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

Please ensure your code follows the project's coding standards and includes appropriate tests.

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Contact & Support

- **Project Link**: [https://github.com/PersisLabs/annisa-online-service](https://github.com/PersisLabs/annisa-online-service)
- **Organization**: Kominfo Pemuda Persis
- **Email**: pp.pemuda.persis@gmail.com

## Acknowledgments

- Pemudi Persis organization for supporting this project
- All contributors who have helped shape this service
- Spring Boot community for excellent documentation and support

---

Made with ❤️ by Kominfo Pemuda Persis