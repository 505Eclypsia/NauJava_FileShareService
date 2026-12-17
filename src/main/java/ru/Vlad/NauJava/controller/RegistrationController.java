package ru.Vlad.NauJava.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.Vlad.NauJava.entity.User;
import ru.Vlad.NauJava.service.UserService;

/**
 * Контроллер публичной страницы регистрации новых пользователей.
 */
@Controller
public class RegistrationController
{
    /**
     * Создаёт контроллер регистрации пользователей.
     */
    public RegistrationController() {
    }

    @Autowired
    private UserService userService;

    /**
     * Отображает страницу входа в систему.
     *
     * @return имя шаблона {@code login}
     */
    @GetMapping("/login")
    public String login()
    {
        return "login";
    }

    /**
     * Отображает форму регистрации нового пользователя.
     *
     * @return имя шаблона {@code registration}
     */
    @GetMapping("/registration")
    public String registration()
    {
        return "registration";
    }

    /**
     * Регистрирует нового пользователя и перенаправляет на страницу входа.
     *
     * @param username логин пользователя
     * @param password пароль пользователя
     * @param model    модель представления для отображения ошибок
     * @return перенаправление на {@code /login?registered} либо возврат формы с сообщением об ошибке
     */
    @PostMapping("/registration")
    public String adduser(@RequestParam String username, @RequestParam String password, Model model)
    {
        try
        {
            userService.addUser(username, password);
            return "redirect:/login?registered";
        }
        catch (Exception ex)
        {
            model.addAttribute("message", "User exists");
            return "registration";
        }
    }
}