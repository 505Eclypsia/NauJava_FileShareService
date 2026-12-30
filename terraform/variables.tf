variable "folder_id" {
  description = "Идентификатор каталога Yandex Cloud"
  type        = string
}

variable "zone" {
  description = "Зона доступности"
  type        = string
}

variable "project_name" {
  description = "Префикс имён создаваемых облачных ресурсов"
  type        = string
}

variable "allowed_ssh_cidrs" {
  description = "Список доверенных CIDR-адресов для доступа по SSH (порт 22), например [\"203.0.113.10/32\"]."
  type        = list(string)

  validation {
    condition     = length(var.allowed_ssh_cidrs) > 0 && !contains(var.allowed_ssh_cidrs, "0.0.0.0/0")
    error_message = "Укажите конкретный доверенный CIDR-адрес (не 0.0.0.0/0) для доступа по SSH."
  }
}

variable "vm_admin_user" {
  description = "Имя администратора ВМ для подключения по SSH и запуска Ansible"
  type        = string
}

variable "ssh_public_key_path" {
  description = "Путь к публичному SSH-ключу для доступа на виртуальную машину"
  type        = string
}

variable "bucket_name" {
  description = "Глобально уникальное имя бакета Object Storage для CSS-статики"
  type        = string
}

variable "artifacts_bucket_name" {
  description = "Имя приватного бакета Object Storage для JAR-артефактов (по умолчанию <bucket_name>-artifacts)"
  type        = string
  default     = ""
}

variable "app_jar_path" {
  description = "Путь к собранному JAR-файлу приложения для автоматической загрузки в приватный бакет"
  type        = string
  default     = "../target/app.jar"
}

variable "postgres_password" {
  description = "Пароль PostgreSQL (если пусто — генерируется случайный 24-символьный пароль)"
  type        = string
  default     = ""
  sensitive   = true
}

variable "vm_cores" {
  description = "Количество vCPU для виртуальной машины"
  type        = number
}

variable "vm_memory_gb" {
  description = "Объём RAM (ГБ) для виртуальной машины"
  type        = number
}

variable "vm_fraction" {
  description = "Гарантированная доля vCPU (%): 20, 50 или 100"
  type        = number
  default     = 100

  validation {
    condition     = contains([20, 50, 100], var.vm_fraction)
    error_message = "Для platform_id = standard-v3 допустимы значения core_fraction: 20, 50 или 100."
  }
}

variable "vm_disk_size_gb" {
  description = "Размер загрузочного SSD-диска ВМ (ГБ)"
  type        = number
}
