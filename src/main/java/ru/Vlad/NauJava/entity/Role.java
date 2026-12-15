package ru.Vlad.NauJava.entity;

/**
 * Роли пользователей в системе FileShareService.
 */
public enum Role {
    /** Обычный авторизованный пользователь. */
    USER,
    /** Администратор системы с доступом к отчётам и Swagger UI. */
    ADMIN
}