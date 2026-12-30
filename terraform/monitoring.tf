resource "yandex_monitoring_dashboard" "app_dashboard" {
  name        = "${var.project_name}-monitoring-dashboard"
  title       = "FileShareService — Мониторинг нагрузки и доступности"
  description = "Дашборд отслеживает трафик ALB, ошибки 5xx, загрузку CPU и сеть ВМ."

  labels = {
    project = var.project_name
  }

  widgets {
    title {
      text = "FileShareService: Application Load Balancer и ВМ"
      size = "TITLE_SIZE_M"
    }
    position {
      x = 0
      y = 0
      w = 24
      h = 1
    }
  }

  widgets {
    chart {
      chart_id       = "alb-rps"
      title          = "ALB: количество запросов в секунду (RPS)"
      display_legend = true

      queries {
        target {
          query     = "series_sum(load_balancer.requests_count_per_second{folderId=\"${var.folder_id}\", service=\"application-load-balancer\", load_balancer=\"${yandex_alb_load_balancer.app_alb.id}\"})"
          text_mode = true
          hidden    = false
        }
        downsampling {
          disabled         = false
          max_points       = 200
          gap_filling      = "GAP_FILLING_NULL"
          grid_aggregation = "GRID_AGGREGATION_AVG"
        }
      }

      visualization_settings {
        type        = "VISUALIZATION_TYPE_LINE"
        aggregation = "SERIES_AGGREGATION_AVG"
      }
    }
    position {
      x = 0
      y = 1
      w = 12
      h = 8
    }
  }

  widgets {
    chart {
      chart_id       = "alb-5xx"
      title          = "ALB: ошибки сервера 5xx (req/s)"
      display_legend = true

      queries {
        target {
          query     = "series_sum(load_balancer.requests_count_per_second{folderId=\"${var.folder_id}\", service=\"application-load-balancer\", load_balancer=\"${yandex_alb_load_balancer.app_alb.id}\", code=\"5*\"})"
          text_mode = true
          hidden    = false
        }
        downsampling {
          disabled         = false
          max_points       = 200
          gap_filling      = "GAP_FILLING_ZERO"
          grid_aggregation = "GRID_AGGREGATION_MAX"
        }
      }

      visualization_settings {
        type        = "VISUALIZATION_TYPE_LINE"
        aggregation = "SERIES_AGGREGATION_SUM"
      }
    }
    position {
      x = 12
      y = 1
      w = 12
      h = 8
    }
  }

  widgets {
    chart {
      chart_id       = "vm-cpu"
      title          = "ВМ: загрузка vCPU (%)"
      display_legend = true

      queries {
        target {
          query     = "cpu_utilization{folderId=\"${var.folder_id}\", service=\"compute\", resource_id=\"${yandex_compute_instance.app_vm.id}\"}"
          text_mode = true
          hidden    = false
        }
        downsampling {
          disabled         = false
          max_points       = 200
          gap_filling      = "GAP_FILLING_NULL"
          grid_aggregation = "GRID_AGGREGATION_AVG"
        }
      }

      visualization_settings {
        type        = "VISUALIZATION_TYPE_LINE"
        aggregation = "SERIES_AGGREGATION_AVG"

        yaxis_settings {
          left {
            title       = "%"
            unit_format = "UNIT_PERCENT"
            type        = "YAXIS_TYPE_LINEAR"
            min         = "0"
            max         = "100"
          }
        }
      }
    }
    position {
      x = 0
      y = 9
      w = 12
      h = 8
    }
  }

  widgets {
    chart {
      chart_id       = "vm-network-rx"
      title          = "ВМ: входящий сетевой трафик (байт/с)"
      display_legend = true

      queries {
        target {
          query     = "network_received_bytes{folderId=\"${var.folder_id}\", service=\"compute\", resource_id=\"${yandex_compute_instance.app_vm.id}\"}"
          text_mode = true
          hidden    = false
        }
        downsampling {
          disabled         = false
          max_points       = 200
          gap_filling      = "GAP_FILLING_NULL"
          grid_aggregation = "GRID_AGGREGATION_AVG"
        }
      }

      visualization_settings {
        type        = "VISUALIZATION_TYPE_LINE"
        aggregation = "SERIES_AGGREGATION_AVG"
      }
    }
    position {
      x = 12
      y = 9
      w = 12
      h = 8
    }
  }
}
