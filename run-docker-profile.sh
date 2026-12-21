#!/bin/bash
# Run Annisa Online Service with Docker profile.
# Kredensial TIDAK ditulis di sini: isi di file .env (lihat config/.env.example) atau export sebelum menjalankan.

set -a
[ -f .env ] && . ./.env
set +a

: "${DB_HOST:=localhost}"
: "${DB_PORT:=3311}"
: "${DB_NAME:=annisa}"
: "${AWS_DEFAULT_REGION:=ap-southeast-1}"
: "${AWS_BUCKET_NAME:=persis-online-dev}"
: "${AWS_ACCESS_KEY_ID:?AWS_ACCESS_KEY_ID belum di-set (isi di .env)}"
: "${AWS_SECRET_ACCESS_KEY:?AWS_SECRET_ACCESS_KEY belum di-set (isi di .env)}"
: "${JWT_SECRET:?JWT_SECRET belum di-set (isi di .env)}"
export DB_HOST DB_PORT DB_NAME AWS_DEFAULT_REGION AWS_BUCKET_NAME JWT_SECRET

mvn spring-boot:run -Dspring-boot.run.profiles=docker -Dspring-boot.run.jvmArguments="-Dcloud.aws.access-key=${AWS_ACCESS_KEY_ID} -Dcloud.aws.access-secret=${AWS_SECRET_ACCESS_KEY} -Daws.region=${AWS_DEFAULT_REGION} -Dapplication.bucket.name=${AWS_BUCKET_NAME} -Dapplication-description='Annisa Online Service - Anggota Pemudi PERSIS API' -Dapplication-version=0.0.1"
