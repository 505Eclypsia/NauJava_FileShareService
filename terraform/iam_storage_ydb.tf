resource "yandex_iam_service_account" "app_vm_sa" {
  name        = "${var.project_name}-vm-sa"
  description = "Сервисный аккаунт ВМ для работы с Serverless YDB без локальных ключей"
}

locals {
  artifacts_bucket  = var.artifacts_bucket_name != "" ? var.artifacts_bucket_name : "${var.bucket_name}-artifacts"
  resolved_jar_path = startswith(var.app_jar_path, "/") || startswith(var.app_jar_path, "~") ? pathexpand(var.app_jar_path) : "${path.module}/${var.app_jar_path}"
}

resource "yandex_resourcemanager_folder_iam_member" "vm_ydb_editor" {
  folder_id = var.folder_id
  role      = "ydb.editor"
  member    = "serviceAccount:${yandex_iam_service_account.app_vm_sa.id}"
}

resource "yandex_resourcemanager_folder_iam_member" "vm_storage_viewer" {
  folder_id = var.folder_id
  role      = "storage.viewer"
  member    = "serviceAccount:${yandex_iam_service_account.app_vm_sa.id}"
}

resource "yandex_ydb_database_serverless" "downloads_ydb" {
  name                = "${var.project_name}-downloads-ydb"
  folder_id           = var.folder_id
  deletion_protection = false
}

resource "yandex_storage_bucket" "static_bucket" {
  bucket        = var.bucket_name
  force_destroy = true

  anonymous_access_flags {
    read        = true
    list        = false
    config_read = false
  }
}

resource "yandex_storage_object" "style_css" {
  bucket       = yandex_storage_bucket.static_bucket.bucket
  key          = "css/style.css"
  source       = "${path.module}/../src/main/resources/static/css/style.css"
  content_type = "text/css"
  source_hash  = filemd5("${path.module}/../src/main/resources/static/css/style.css")

  depends_on = [yandex_storage_bucket.static_bucket]
}

resource "yandex_storage_bucket" "artifacts_bucket" {
  bucket        = local.artifacts_bucket
  force_destroy = true

  anonymous_access_flags {
    read        = false
    list        = false
    config_read = false
  }
}

resource "yandex_storage_object" "app_jar" {
  bucket       = yandex_storage_bucket.artifacts_bucket.bucket
  key          = "releases/app.jar"
  source       = local.resolved_jar_path
  content_type = "application/java-archive"
  source_hash  = filemd5(local.resolved_jar_path)

  depends_on = [yandex_storage_bucket.artifacts_bucket]
}

