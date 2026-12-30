resource "yandex_vpc_network" "vpc" {
  name = "${var.project_name}-vpc"
}

resource "yandex_vpc_subnet" "project_devops_subnet" {
  name           = "${var.project_name}-subnet"
  zone           = var.zone
  network_id     = yandex_vpc_network.vpc.id
  v4_cidr_blocks = ["10.10.1.0/24"]
}

resource "yandex_vpc_security_group" "alb_sg" {
  name        = "${var.project_name}-alb-sg"
  description = "Группа безопасности для Application Load Balancer (входящий HTTP/HTTPS и проверки здоровья)"
  network_id  = yandex_vpc_network.vpc.id

  ingress {
    protocol       = "TCP"
    description    = "Входящий HTTP-трафик с клиентов"
    v4_cidr_blocks = ["0.0.0.0/0"]
    port           = 80
  }

  ingress {
    protocol       = "TCP"
    description    = "Входящий HTTPS-трафик с клиентов"
    v4_cidr_blocks = ["0.0.0.0/0"]
    port           = 443
  }

  ingress {
    protocol          = "TCP"
    description       = "Проверки состояния узлов ALB"
    predefined_target = "loadbalancer_healthchecks"
    port              = 30080
  }

  egress {
    protocol       = "ANY"
    description    = "Исходящий трафик от ALB к бэкендам"
    v4_cidr_blocks = ["0.0.0.0/0"]
  }
}

resource "yandex_vpc_security_group" "vm_sg" {
  name        = "${var.project_name}-vm-sg"
  description = "Группа безопасности ВМ: 8080 только от ALB, SSH только с доверенного IP, без публичного PostgreSQL"
  network_id  = yandex_vpc_network.vpc.id

  ingress {
    protocol          = "TCP"
    description       = "Трафик приложения Spring Boot на порт 8080 от ALB"
    security_group_id = yandex_vpc_security_group.alb_sg.id
    port              = 8080
  }

  ingress {
    protocol          = "TCP"
    description       = "Health checks ALB на /actuator/health (порт 8080)"
    predefined_target = "loadbalancer_healthchecks"
    port              = 8080
  }

  ingress {
    protocol       = "TCP"
    description    = "SSH/Ansible доступ только с доверенного CIDR"
    v4_cidr_blocks = var.allowed_ssh_cidrs
    port           = 22
  }

  egress {
    protocol       = "ANY"
    description    = "Исходящий доступ к Serverless YDB, Docker Hub и обновлениям Ubuntu"
    v4_cidr_blocks = ["0.0.0.0/0"]
  }
}
