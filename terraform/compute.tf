data "yandex_compute_image" "ubuntu_2404" {
  family = "ubuntu-2404-lts"
}


resource "yandex_compute_instance" "app_vm" {
  name               = "${var.project_name}-app-vm"
  platform_id        = "standard-v3"
  zone               = var.zone
  service_account_id = yandex_iam_service_account.app_vm_sa.id

  resources {
    cores         = var.vm_cores
    memory        = var.vm_memory_gb
    core_fraction = var.vm_fraction
  }

  boot_disk {
    initialize_params {
      image_id = data.yandex_compute_image.ubuntu_2404.id
      size     = var.vm_disk_size_gb
      type     = "network-ssd"
    }
  }

  scheduling_policy {
      preemptible = true
  }

  network_interface {
    subnet_id          = yandex_vpc_subnet.project_devops_subnet.id
    nat                = true
    security_group_ids = [yandex_vpc_security_group.vm_sg.id]
  }

  metadata = {
    user-data = templatefile("${path.module}/cloud-init.yaml.tftpl", {
      vm_admin_user  = var.vm_admin_user
      ssh_public_key = trimspace(file(pathexpand(var.ssh_public_key_path)))
    })
  }

  depends_on = [
    yandex_resourcemanager_folder_iam_member.vm_ydb_editor,
    yandex_resourcemanager_folder_iam_member.vm_storage_viewer,
  ]
}
