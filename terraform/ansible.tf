resource "random_password" "postgres_password" {
  length  = 24
  special = false
}

locals {
  effective_postgres_password = var.postgres_password != "" ? var.postgres_password : random_password.postgres_password.result
}

resource "local_file" "ansible_inventory" {
  filename        = "${path.module}/../ansible/inventory.ini"
  file_permission = "0644"
  content         = <<-EOT
    [app_vm]
    fileshare-vm ansible_host=${yandex_compute_instance.app_vm.network_interface[0].nat_ip_address} ansible_user=${var.vm_admin_user} ansible_ssh_private_key_file=${trimsuffix(var.ssh_public_key_path, ".pub")}
  EOT
}

resource "local_sensitive_file" "ansible_group_vars" {
  filename        = "${path.module}/../ansible/group_vars/all.yml"
  file_permission = "0600"
  content         = <<-EOT
    app_dir: /opt/fileshare
    artifacts_bucket_name: "${yandex_storage_bucket.artifacts_bucket.bucket}"
    app_jar_key: "${yandex_storage_object.app_jar.key}"
    postgres_user: postgres
    postgres_password: "${local.effective_postgres_password}"
    ydb_jdbc_url: "jdbc:ydb:grpcs://${trimsuffix(replace(yandex_ydb_database_serverless.downloads_ydb.ydb_api_endpoint, "/^grpcs?:\\/\\//", ""), "/")}${yandex_ydb_database_serverless.downloads_ydb.database_path}?useMetadata=true"
    ydb_table_name: "download_logs_ydb"
  EOT
}
