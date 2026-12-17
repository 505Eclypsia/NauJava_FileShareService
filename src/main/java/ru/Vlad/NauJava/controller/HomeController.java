package ru.Vlad.NauJava.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

/**
 * Контроллер главной страницы личного кабинета пользователя.
 */
@Controller
public class HomeController {

    /**
     * Создаёт контроллер главной страницы.
     */
    public HomeController() {
    }

    /**
     * Отображает главную страницу личного кабинета с учётом роли пользователя.
     *
     * @param model          модель представления
     * @param principal      текущий авторизованный пользователь
     * @param authentication данные аутентификации для проверки административных прав
     * @return имя шаблона {@code home}
     */
    @GetMapping("/")
    public String home(Model model, Principal principal, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        model.addAttribute("username", principal.getName());
        model.addAttribute("isAdmin", isAdmin);
        return "home";
    }
}
