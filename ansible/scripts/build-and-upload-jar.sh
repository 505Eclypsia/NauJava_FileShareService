#!/usr/bin/env bash
set -euo pipefail

# Сборка JAR на управляющей ВМ (или CI) и загрузка в приватный бакет Yandex Object Storage.
# Использование:
#   export ARTIFACTS_BUCKET=$(terraform -chdir=../../terraform output -raw artifacts_bucket_name)
#   ./build-and-upload-jar.sh

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"

: "${ARTIFACTS_BUCKET:?Укажите ARTIFACTS_BUCKET (имя приватного бакета из terraform output -raw artifacts_bucket_name)}"
APP_JAR_KEY="${APP_JAR_KEY:-releases/app.jar}"

cd "${PROJECT_ROOT}"
sed -i 's/\r$//' mvnw 2>/dev/null || true
chmod +x mvnw

echo "1. Сборка JAR-файла..."
./mvnw -B -DskipTests package

JAR_FILE="$(find "${PROJECT_ROOT}/target" -maxdepth 1 -type f -name '*.jar' ! -name '*.jar.original' | head -n 1)"
if [[ -z "${JAR_FILE}" || ! -f "${JAR_FILE}" ]]; then
  echo "Ошибка: не найден собранный JAR в ${PROJECT_ROOT}/target" >&2
  exit 1
fi

if [[ -n "${YC_TOKEN:-}" ]]; then
  IAM_TOKEN="${YC_TOKEN}"
elif command -v yc >/dev/null 2>&1; then
  IAM_TOKEN="$(yc iam create-token)"
else
  IAM_TOKEN="$(curl -fsS -H "Metadata-Flavor: Google" \
    "http://169.254.169.254/computeMetadata/v1/instance/service-accounts/default/token" \
    | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')"
fi

if [[ -z "${IAM_TOKEN:-}" ]]; then
  echo "Ошибка: не удалось получить IAM-токен (задайте YC_TOKEN или настройте yc CLI / сервисный аккаунт ВМ)." >&2
  exit 1
fi

echo "2. Загрузка ${JAR_FILE} -> s3://${ARTIFACTS_BUCKET}/${APP_JAR_KEY}..."
curl -fsSL -X PUT \
  -H "X-YaCloud-SubjectToken: ${IAM_TOKEN}" \
  --upload-file "${JAR_FILE}" \
  "https://storage.yandexcloud.net/${ARTIFACTS_BUCKET}/${APP_JAR_KEY}"

echo "Готово: артефакт загружен в https://storage.yandexcloud.net/${ARTIFACTS_BUCKET}/${APP_JAR_KEY}"
