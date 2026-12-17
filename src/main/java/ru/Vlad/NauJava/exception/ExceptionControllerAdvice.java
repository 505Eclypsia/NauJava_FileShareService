package ru.Vlad.NauJava.exception;

import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Глобальный обработчик исключений REST-слоя приложения.
 */
@ControllerAdvice
public class ExceptionControllerAdvice {

    /**
     * Создаёт глобальный обработчик исключений.
     */
    public ExceptionControllerAdvice() {
    }

    /**
     * Обрабатывает неперехваченные внутренние ошибки сервера (HTTP 500).
     *
     * @param e возникшее исключение
     * @return объект ошибки с описанием
     */
    @ExceptionHandler(java.lang.Exception.class)
    @ResponseBody
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Exception exception(java.lang.Exception e)
    {
        return Exception.create(e);
    }

    /**
     * Обрабатывает ситуации отсутствия запрашиваемого ресурса (HTTP 404).
     *
     * @param e исключение отсутствия ресурса
     * @return объект ошибки с описанием
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseBody
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Exception exception(ResourceNotFoundException e)
    {
        return Exception.create(e);
    }

    /**
     * Обрабатывает некорректные или отсутствующие параметры запроса (HTTP 400).
     *
     * @param e исключение валидации параметров
     * @return объект ошибки с описанием
     */
    @ExceptionHandler({MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    @ResponseBody
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Exception badRequest(java.lang.Exception e)
    {
        return Exception.create(e);
    }
}