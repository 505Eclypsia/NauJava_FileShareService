resource "yandex_alb_target_group" "app_tg" {
  name = "${var.project_name}-tg"

  target {
    subnet_id  = yandex_vpc_subnet.project_devops_subnet.id
    ip_address = yandex_compute_instance.app_vm.network_interface[0].ip_address
  }
}

resource "yandex_alb_backend_group" "app_bg" {
  name = "${var.project_name}-app-bg"

  http_backend {
    name             = "springboot-app"
    weight           = 1
    port             = 8080
    target_group_ids = [yandex_alb_target_group.app_tg.id]

    load_balancing_config {
      panic_threshold = 50
    }

    healthcheck {
      timeout             = "3s"
      interval            = "5s"
      healthy_threshold   = 2
      unhealthy_threshold = 3
      http_healthcheck {
        path = "/actuator/health"
      }
    }
  }
}

resource "yandex_alb_backend_group" "static_bg" {
  name = "${var.project_name}-static-bg"

  http_backend {
    name           = "object-storage-css"
    weight         = 1
    storage_bucket = yandex_storage_bucket.static_bucket.bucket
  }
}

resource "yandex_alb_http_router" "app_router" {
  name = "${var.project_name}-router"
}

resource "yandex_alb_virtual_host" "app_vhost" {
  name           = "${var.project_name}-vhost"
  http_router_id = yandex_alb_http_router.app_router.id

  route {
    name = "static-css"

    http_route {
      http_match {
        http_method = ["GET", "HEAD"]
        path {
          prefix = "/css/"
        }
      }

      http_route_action {
        backend_group_id = yandex_alb_backend_group.static_bg.id
        timeout          = "15s"
      }
    }
  }

  route {
    name = "app-default"

    http_route {
      http_match {
        path {
          prefix = "/"
        }
      }

      http_route_action {
        backend_group_id = yandex_alb_backend_group.app_bg.id
        timeout          = "60s"
      }
    }
  }
}

resource "yandex_vpc_address" "alb_public_ip" {
  name = "${var.project_name}-alb-ip"

  external_ipv4_address {
    zone_id = var.zone
  }
}

resource "yandex_alb_load_balancer" "app_alb" {
  name               = "${var.project_name}-alb"
  network_id         = yandex_vpc_network.vpc.id
  security_group_ids = [yandex_vpc_security_group.alb_sg.id]

  allocation_policy {
    location {
      zone_id   = var.zone
      subnet_id = yandex_vpc_subnet.project_devops_subnet.id
    }
  }

  listener {
    name = "http-listener"

    endpoint {
      address {
        external_ipv4_address {
          address = yandex_vpc_address.alb_public_ip.external_ipv4_address[0].address
        }
      }
      ports = [80]
    }

    http {
      handler {
        http_router_id = yandex_alb_http_router.app_router.id
      }
    }
  }

  depends_on = [yandex_alb_virtual_host.app_vhost]
}
