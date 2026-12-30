#!/usr/bin/env bash
set -euo pipefail

# Создание канала уведомлений (email) и правила алертинга для 5xx ошибок ALB в Yandex Monitoring.
# Требуются: авторизованный `yc` CLI, `jq` и `curl`.

: "${FOLDER_ID:?Укажите FOLDER_ID (terraform -chdir=../../terraform output или yc config get folder-id)}"
: "${ALB_ID:?Укажите ALB_ID (terraform -chdir=../../terraform output -raw alb_id)}"
: "${NOTIFY_EMAIL:?Укажите NOTIFY_EMAIL для получения уведомлений Yandex Monitoring}"

IAM_TOKEN="$(yc iam create-token)"
API_BASE="https://monitoring.api.cloud.yandex.net/monitoring/v2"

echo "1. Создание канала уведомлений для ${NOTIFY_EMAIL}..."
CHANNEL_RESPONSE="$(curl -fsS -X POST "${API_BASE}/notificationChannels?folderId=${FOLDER_ID}" \
  -H "Authorization: Bearer ${IAM_TOKEN}" \
  -H "Content-Type: application/json" \
  -d "$(cat <<EOF
{
  "name": "fileshare-email-channel",
  "description": "Email-канал уведомлений FileShareService",
  "email": {
    "recipients": ["${NOTIFY_EMAIL}"]
  }
}
EOF
)")"

CHANNEL_ID="$(echo "${CHANNEL_RESPONSE}" | jq -r '.id')"
echo "Создан канал уведомлений: ${CHANNEL_ID}"

echo "2. Создание алерта на ошибки ALB 5xx..."
ALERT_RESPONSE="$(curl -fsS -X POST "${API_BASE}/alerts?folderId=${FOLDER_ID}" \
  -H "Authorization: Bearer ${IAM_TOKEN}" \
  -H "Content-Type: application/json" \
  -d "$(cat <<EOF
{
  "name": "fileshare-alb-5xx-alert",
  "description": "Оповещение при появлении ответов 5xx от Application Load Balancer",
  "window": "1m",
  "evaluationDelay": "10s",
  "notificationChannels": ["${CHANNEL_ID}"],
  "type": {
    "threshold": {
      "selectors": "service=\"application-load-balancer\", load_balancer=\"${ALB_ID}\", code=\"5xx\"",
      "predicateRules": [
        {
          "type": "THRESHOLD_TYPE_AT_LEAST_ONE",
          "comparison": "COMPARISON_GT",
          "threshold": 0.0,
          "targetStatus": "STATUS_ALARM"
        }
      ]
    }
  }
}
EOF
)")"

ALERT_ID="$(echo "${ALERT_RESPONSE}" | jq -r '.id')"
echo "Создан алерт: ${ALERT_ID}"
echo "Подтвердите email в консоли Yandex Monitoring и при необходимости отправьте тестовое уведомление (Test notification)."
