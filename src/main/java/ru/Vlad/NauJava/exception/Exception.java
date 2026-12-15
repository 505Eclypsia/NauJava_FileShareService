package ru.Vlad.NauJava.exception;

/**
 * DTO-модель ответа об ошибке, возвращаемая глобальным обработчиком исключений.
 */
public class Exception {
    private String message;
    private Exception(String message)
    {
        this.message = message;
    }

    /**
     * Возвращает текст сообщения об ошибке.
     *
     * @return сообщение об ошибке
     */
    public String getMessage()
    {
        return message;
    }

    /**
     * Устанавливает текст сообщения об ошибке.
     *
     * @param message сообщение об ошибке
     */
    public void setMessage(String message)
    {
        this.message = message;
    }

    /**
     * Создаёт объект ошибки на основе исключения.
     *
     * @param e перехваченное исключение
     * @return объект {@link Exception}
     */
    public static Exception create(Throwable e)
    {
        return new Exception(e.getMessage());
    }

    /**
     * Создаёт объект ошибки на основе текстового сообщения.
     *
     * @param message текст ошибки
     * @return объект {@link Exception}
     */
    public static Exception create(String message)
    {
        return new Exception(message);
    }
}
