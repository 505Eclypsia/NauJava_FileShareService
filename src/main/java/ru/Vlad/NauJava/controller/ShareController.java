package ru.Vlad.NauJava.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.service.FileService;
import ru.Vlad.NauJava.service.ShareLinkService;
import ru.Vlad.NauJava.service.ShareLinkService.PublicShareData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Публичный контроллер гостевого доступа к пакетам по уникальному коду ссылки.
 */
@Controller
@RequestMapping("/share")
public class ShareController {

    private final ShareLinkService shareLinkService;
    private final FileService fileService;

    /**
     * Создаёт контроллер публичного скачивания по ссылкам.
     *
     * @param shareLinkService сервис ссылок доступа
     * @param fileService      сервис работы с файлами и ZIP-архивами
     */
    @Autowired
    public ShareController(ShareLinkService shareLinkService, FileService fileService) {
        this.shareLinkService = shareLinkService;
        this.fileService = fileService;
    }

    /**
     * Отображает публичную страницу пакета по коду ссылки.
     *
     * @param code  уникальный код ссылки
     * @param model модель представления
     * @return имя шаблона {@code share}
     */
    @GetMapping("/{code}")
    public String viewSharedPacket(@PathVariable String code, Model model) {
        PublicShareData data = shareLinkService.getPublicShareData(code);
        model.addAttribute("linkInfo", data.linkInfo());
        model.addAttribute("packet", data.packet());
        model.addAttribute("files", data.files());
        model.addAttribute("totalSizeBytes", data.totalSizeBytes());
        return "share";
    }

    /**
     * Регистрирует скачивание в журнале загрузок и отдаёт содержимое пакета в виде ZIP-архива.
     *
     * @param code     уникальный код ссылки
     * @param request  HTTP-запрос клиента для определения IP и User-Agent
     * @param response HTTP-ответ для потоковой передачи ZIP-архива
     * @throws IOException при ошибке чтения файлов или записи в поток ответа
     */
    @GetMapping("/{code}/download")
    public void downloadSharedPacket(@PathVariable String code,
                                     HttpServletRequest request,
                                     HttpServletResponse response) throws IOException {
        String ipAddress = extractClientIp(request);
        String userAgent = request.getHeader("User-Agent");

        Packet packet = shareLinkService.registerDownloadAndGetPacket(code, ipAddress, userAgent);

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(packet.getName() + ".zip", StandardCharsets.UTF_8)
                .build();
        response.setContentType("application/zip");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, disposition.toString());
        fileService.writePacketAsZip(packet, response.getOutputStream());
    }

    /**
     * Перехватывает ошибки отсутствующей, просроченной или исчерпанной ссылки и возвращает HTML-страницу со статусом 404.
     *
     * @param ex       исключение отсутствия или недействительности ресурса
     * @param response HTTP-ответ
     * @return модель и представление {@code shareError} со статусом 404
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ModelAndView handleNotFound(ResourceNotFoundException ex, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        ModelAndView mav = new ModelAndView("shareError");
        mav.setStatus(HttpStatus.NOT_FOUND);
        mav.addObject("errorMessage", ex.getMessage());
        return mav;
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
