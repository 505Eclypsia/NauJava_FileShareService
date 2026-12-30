output "alb_public_url" {
  description = "Публичный URL приложения через Application Load Balancer."
  value       = "http://${yandex_vpc_address.alb_public_ip.external_ipv4_address[0].address}"
}

output "alb_id" {
  description = "Идентификатор Application Load Balancer (для настройки алерта в Yandex Monitoring)."
  value       = yandex_alb_load_balancer.app_alb.id
}

output "vm_public_ip" {
  description = "Публичный IP-адрес ВМ для SSH и Ansible."
  value       = yandex_compute_instance.app_vm.network_interface[0].nat_ip_address
}

output "vm_private_ip" {
  description = "Внутренний IP-адрес ВМ в VPC."
  value       = yandex_compute_instance.app_vm.network_interface[0].ip_address
}

output "vm_id" {
  description = "Идентификатор виртуальной машины."
  value       = yandex_compute_instance.app_vm.id
}

output "ydb_jdbc_url" {
  description = "JDBC URL подключения к Serverless YDB через метаданные сервисного аккаунта ВМ."
  value       = "jdbc:ydb:grpcs://${trimsuffix(replace(yandex_ydb_database_serverless.downloads_ydb.ydb_api_endpoint, "/^grpcs?:\\/\\//", ""), "/")}${yandex_ydb_database_serverless.downloads_ydb.database_path}?useMetadata=true"
}

output "static_css_object_url" {
  description = "URL CSS-файла через ALB (маршрутизируется в Object Storage)."
  value       = "http://${yandex_vpc_address.alb_public_ip.external_ipv4_address[0].address}/css/style.css"
}

output "artifacts_bucket_name" {
  description = "Имя приватного бакета Object Storage для хранения app.jar."
  value       = yandex_storage_bucket.artifacts_bucket.bucket
}

output "monitoring_dashboard_id" {
  description = "Идентификатор дашборда в Yandex Monitoring."
  value       = yandex_monitoring_dashboard.app_dashboard.id
}
