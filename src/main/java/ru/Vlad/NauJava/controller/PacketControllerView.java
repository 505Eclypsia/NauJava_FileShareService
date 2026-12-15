package ru.Vlad.NauJava.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.Vlad.NauJava.entity.FileItem;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.service.FileService;
import ru.Vlad.NauJava.service.PacketService;
import ru.Vlad.NauJava.service.ShareLinkService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Principal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

/**
 * Веб-контроллер личного кабинета для управления пакетами, файлами, прямым скачиванием и ссылками доступа.
 */
@Controller
@RequestMapping("/custom/packets/view")
public class PacketControllerView {

    private final PacketService packetService;
    private final FileService fileService;
    private final ShareLinkService shareLinkService;

    /**
     * Создаёт контроллер личного кабинета пакетов.
     *
     * @param packetService    сервис управления пакетами
     * @param fileService      сервис управления файлами
     * @param shareLinkService сервис публичных ссылок
     */
    @Autowired
    public PacketControllerView(PacketService packetService,
                                FileService fileService,
                                ShareLinkService shareLinkService) {
        this.packetService = packetService;
        this.fileService = fileService;
        this.shareLinkService = shareLinkService;
    }

    /**
     * Отображает список пакетов текущего пользователя.
     *
     * @param model     модель представления
     * @param principal текущий авторизованный пользователь
     * @return имя шаблона {@code packetList}
     */
    @GetMapping("/list")
    public String packetListView(Model model, Principal principal) {
        List<Packet> packets = packetService.findByOwnerUsername(principal.getName());
        model.addAttribute("packets", packets);
        model.addAttribute("username", principal.getName());
        return "packetList";
    }

    /**
     * Создаёт новый пакет для текущего пользователя.
     *
     * @param name               название нового пакета
     * @param principal          текущий пользователь
     * @param redirectAttributes атрибуты для flash-сообщений
     * @return перенаправление на список пакетов
     */
    @PostMapping("/makePacket")
    public String makePacket(@RequestParam String name,
                             Principal principal,
                             RedirectAttributes redirectAttributes) {
        try {
            packetService.createPacket(name, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Пакет создан.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/custom/packets/view/list";
    }

    /**
     * Отображает страницу управления конкретным пакетом, его файлами и ссылками доступа.
     *
     * @param storageUUID UUID пакета
     * @param model       модель представления
     * @param principal   текущий пользователь
     * @return имя шаблона {@code packetDetails}
     */
    @GetMapping("/{storageUUID}")
    public String packetDetails(@PathVariable UUID storageUUID, Model model, Principal principal) {
        Packet packet = packetService.getOwnedPacket(storageUUID, principal.getName());
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .build()
                .toUriString();
        model.addAttribute("packet", packet);
        model.addAttribute("shareLinks", shareLinkService.getPacketShareLinks(packet));
        model.addAttribute("baseUrl", baseUrl);
        model.addAttribute("username", principal.getName());
        return "packetDetails";
    }

    /**
     * Переименовывает пакет владельца.
     *
     * @param storageUUID        UUID пакета
     * @param newName            новое название пакета
     * @param source             источник вызова ({@code list} или {@code details})
     * @param principal          текущий пользователь
     * @param redirectAttributes атрибуты для flash-сообщений
     * @return перенаправление на список пакетов или страницу деталей
     */
    @PostMapping("/{storageUUID}/rename")
    public String renamePacket(@PathVariable UUID storageUUID,
                               @RequestParam String newName,
                               @RequestParam(defaultValue = "details") String source,
                               Principal principal,
                               RedirectAttributes redirectAttributes) {
        try {
            packetService.renamePacket(storageUUID, newName, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Название пакета обновлено.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        if ("list".equals(source)) {
            return "redirect:/custom/packets/view/list";
        }
        return "redirect:/custom/packets/view/" + storageUUID;
    }

    /**
     * Удаляет пакет владельца вместе с файлами и ссылками.
     *
     * @param storageUUID        UUID пакета
     * @param principal          текущий пользователь
     * @param redirectAttributes атрибуты для flash-сообщений
     * @return перенаправление на список пакетов
     */
    @PostMapping("/{storageUUID}/delete")
    public String deletePacket(@PathVariable UUID storageUUID,
                               Principal principal,
                               RedirectAttributes redirectAttributes) {
        packetService.deletePacket(storageUUID, principal.getName());
        redirectAttributes.addFlashAttribute("successMessage", "Пакет удалён.");
        return "redirect:/custom/packets/view/list";
    }

    /**
     * Отдаёт владельцу весь пакет в виде ZIP-архива без записи в журнал скачиваний.
     *
     * @param storageUUID UUID пакета
     * @param principal   текущий пользователь
     * @param response    HTTP-ответ для потоковой передачи архива
     * @throws IOException при ошибке формирования архива
     */
    @GetMapping("/{storageUUID}/download")
    public void downloadPacketZip(@PathVariable UUID storageUUID,
                                  Principal principal,
                                  HttpServletResponse response) throws IOException {
        Packet packet = packetService.getOwnedPacket(storageUUID, principal.getName());
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(packet.getName() + ".zip", StandardCharsets.UTF_8)
                .build();
        response.setContentType("application/zip");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, disposition.toString());
        fileService.writePacketAsZip(packet, response.getOutputStream());
    }

    /**
     * Загружает один или несколько файлов в пакет владельца.
     *
     * @param storageUUID        UUID пакета
     * @param files              список загружаемых файлов
     * @param principal          текущий пользователь
     * @param redirectAttributes атрибуты для flash-сообщений
     * @return перенаправление на страницу деталей пакета
     */
    @PostMapping("/{storageUUID}/files/upload")
    public String uploadFiles(@PathVariable UUID storageUUID,
                              @RequestParam("files") List<MultipartFile> files,
                              Principal principal,
                              RedirectAttributes redirectAttributes) {
        int uploadedCount = 0;
        try {
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    fileService.uploadFile(storageUUID, file, principal.getName());
                    uploadedCount++;
                }
            }
            if (uploadedCount > 0) {
                redirectAttributes.addFlashAttribute("successMessage", "Загружено файлов: " + uploadedCount);
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Выберите хотя бы один непустой файл.");
            }
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/custom/packets/view/" + storageUUID;
    }

    /**
     * Отдаёт владельцу отдельный файл из пакета напрямую без записи в журнал скачиваний.
     *
     * @param storageUUID UUID пакета
     * @param id          идентификатор файла
     * @param principal   текущий пользователь
     * @param response    HTTP-ответ с содержимым файла
     * @throws IOException при ошибке чтения файла
     */
    @GetMapping("/{storageUUID}/files/{id}/download")
    public void downloadSingleFile(@PathVariable UUID storageUUID,
                                   @PathVariable Long id,
                                   Principal principal,
                                   HttpServletResponse response) throws IOException {
        FileItem fileItem = fileService.getOwnedFile(storageUUID, id, principal.getName());
        Path filePath = fileService.resolveFilePath(fileItem.getPacket(), fileItem);

        String contentType = Files.probeContentType(filePath);
        if (contentType == null) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(fileItem.getName(), StandardCharsets.UTF_8)
                .build();
        response.setContentType(contentType);
        response.setContentLengthLong(Files.size(filePath));
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, disposition.toString());
        Files.copy(filePath, response.getOutputStream());
    }

    /**
     * Переименовывает файл в пакете владельца.
     *
     * @param storageUUID        UUID пакета
     * @param id                 идентификатор файла
     * @param newName            новое имя файла
     * @param principal          текущий пользователь
     * @param redirectAttributes атрибуты для flash-сообщений
     * @return перенаправление на страницу деталей пакета
     */
    @PostMapping("/{storageUUID}/files/{id}/rename")
    public String renameFile(@PathVariable UUID storageUUID,
                             @PathVariable Long id,
                             @RequestParam String newName,
                             Principal principal,
                             RedirectAttributes redirectAttributes) {
        try {
            fileService.renameFile(storageUUID, id, newName, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Файл переименован.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/custom/packets/view/" + storageUUID;
    }

    /**
     * Удаляет файл из пакета владельца.
     *
     * @param storageUUID        UUID пакета
     * @param id                 идентификатор файла
     * @param principal          текущий пользователь
     * @param redirectAttributes атрибуты для flash-сообщений
     * @return перенаправление на страницу деталей пакета
     */
    @PostMapping("/{storageUUID}/files/{id}/delete")
    public String deleteFile(@PathVariable UUID storageUUID,
                             @PathVariable Long id,
                             Principal principal,
                             RedirectAttributes redirectAttributes) {
        fileService.deleteById(storageUUID, id, principal.getName());
        redirectAttributes.addFlashAttribute("successMessage", "Файл удалён.");
        return "redirect:/custom/packets/view/" + storageUUID;
    }

    /**
     * Создаёт новую публичную ссылку доступа для пакета с опциональными лимитом и сроком действия.
     *
     * @param storageUUID        UUID пакета
     * @param maxDownloads       опциональный лимит скачиваний
     * @param expiresAt          опциональная строка даты/времени окончания действия
     * @param principal          текущий пользователь
     * @param redirectAttributes атрибуты для flash-сообщений
     * @return перенаправление на страницу деталей пакета
     */
    @PostMapping("/{storageUUID}/share-links/create")
    public String createShareLink(@PathVariable UUID storageUUID,
                                  @RequestParam(required = false) Integer maxDownloads,
                                  @RequestParam(required = false) String expiresAt,
                                  Principal principal,
                                  RedirectAttributes redirectAttributes) {
        try {
            Instant parsedExpiresAt = null;
            if (expiresAt != null && !expiresAt.isBlank()) {
                parsedExpiresAt = LocalDateTime.parse(expiresAt.trim())
                        .atZone(ZoneId.systemDefault())
                        .toInstant();
            }
            shareLinkService.createShareLink(storageUUID, maxDownloads, parsedExpiresAt, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Ссылка доступа создана.");
        } catch (DateTimeParseException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Некорректный формат даты окончания.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/custom/packets/view/" + storageUUID;
    }

    /**
     * Удаляет публичную ссылку доступа из пакета владельца.
     *
     * @param storageUUID        UUID пакета
     * @param linkId             идентификатор ссылки
     * @param principal          текущий пользователь
     * @param redirectAttributes атрибуты для flash-сообщений
     * @return перенаправление на страницу деталей пакета
     */
    @PostMapping("/{storageUUID}/share-links/{linkId}/delete")
    public String deleteShareLink(@PathVariable UUID storageUUID,
                                  @PathVariable Long linkId,
                                  Principal principal,
                                  RedirectAttributes redirectAttributes) {
        shareLinkService.deleteShareLink(storageUUID, linkId, principal.getName());
        redirectAttributes.addFlashAttribute("successMessage", "Ссылка удалена.");
        return "redirect:/custom/packets/view/" + storageUUID;
    }
}
