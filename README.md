# FileShareService (NauJava)

Веб-платформа для обмена файлами между пользователями на базе Spring Boot, PostgreSQL и Thymeleaf.

Пользователь загружает файлы в пакеты (хранящиеся на диске в каталогах по `storageUUID`), создаёт публичные ссылки с опциональными сроком действия и лимитом скачиваний и передаёт ссылку другим пользователям для скачивания пакета в виде ZIP-архива. Каждое гостевое скачивание фиксируется в журнале загрузок (`DownloadLog`) и учитывается в аналитическом отчёте администратора.

## Стек технологий

- **Java 27** / **Spring Boot 4.1.1**
- **Spring Web**, **Spring Security**, **Spring Data JPA**, **Spring Data REST**, **Spring Boot Actuator**
- **Thymeleaf** (веб-интерфейс и HTML-отчёты)
- **Hibernate ORM** + **PostgreSQL**
- **springdoc-openapi (Swagger UI)**
- **JUnit 5**, **Mockito**, **RestAssured**, **Selenium** (тестирование)
- **Maven**

## Архитектура

Проект построен по классической трёхслойной архитектуре:

1. **Слой представления (`controller`)**:
    - Web GUI контроллеры (`HomeController`, `RegistrationController`, `PacketControllerView`, `ShareController`, `ReportViewController`)
    - REST API контроллеры (`PacketController`, `ReportController`) и глобальный обработчик исключений (`ExceptionControllerAdvice`)
2. **Сервисный слой (`service`)**:
    - `UserService` / `UserServiceImpl` / `UserDetailService` — регистрация, BCrypt-хэширование паролей, создание администратора по умолчанию
    - `PacketService` / `PacketServiceImpl` — управление пакетами, проверка прав владельца, транзакционное каскадное удаление пакетов в БД и на диске
    - `FileService` / `FileServiceImpl` — загрузка, переименование, удаление файлов и потоковая сборка ZIP-архивов
    - `ShareLinkService` / `ShareLinkServiceImpl` — генерация уникальных кодов доступа, проверка сроков/лимитов, логирование гостевых загрузок
    - `ReportService` / `ReportServiceImpl` — многопоточный асинхронный сбор статистики (пользователи, пакеты, скачивания, популярный браузер, замеры времени) и рендеринг HTML-отчёта
3. **Слой доступа к данным (`entity`, `repository`, `dao`)**:
    - Сущности: `User`, `Packet`, `FileItem`, `ShareLink`, `DownloadLog`, `Report`
    - Spring Data JPA / REST репозитории и пользовательский DAO (`PacketRepositoryCustom` / `PacketRepositoryImpl` на базе Criteria API)

## Ролевая модель и основные маршруты

### Публичный доступ (`permitAll`)
- `GET /login` — форма входа
- `GET /registration`, `POST /registration` — регистрация нового пользователя (`ROLE_USER`)
- `GET /share/{code}` — просмотр содержимого пакета по публичной ссылке
- `GET /share/{code}/download` — скачивание пакета в виде `.zip` с записью в `DownloadLog` (возвращает `404`, если ссылка не найдена, просрочена или исчерпана)

### Авторизованный пользователь (`USER` / `ADMIN`)
- `GET /` — главная страница личного кабинета
- `GET /custom/packets/view/list` — список пакетов пользователя
- `GET /custom/packets/view/{storageUUID}` — детали пакета, управление файлами и ссылками доступа
- `GET /custom/packets/view/{storageUUID}/download` — прямое скачивание пакета владельцем в `.zip`
- `GET /custom/packets/view/{storageUUID}/files/{id}/download` — прямое скачивание отдельного файла владельцем
- `POST /custom/packets/view/{storageUUID}/share-links/create` — создание ссылки доступа с опциональными лимитом и сроком действия
- `POST /custom/packets/view/{storageUUID}/share-links/{linkId}/delete` — удаление ссылки доступа

### Администратор (`ADMIN`)
При первом запуске приложения автоматически создаётся учётная запись администратора: **`admin` / `admin`**.
- `GET /custom/reports/panel` — панель управления отчётами администратора
- `POST /custom/reports` — асинхронный запуск генерации отчёта (REST)
- `GET /custom/reports/{id}` — просмотр сформированного HTML-отчёта
- `GET /swagger-ui/index.html` — интерактивная документация API (Swagger UI)
- `GET /javadoc/index.html` — документация Javadoc по исходному коду (доступна после сборки Javadoc или в JAR/Docker)

## Запуск и тестирование

### Предварительные требования
- JDK 27
- PostgreSQL (по умолчанию используется база `NauJava` на `localhost:5432`, логин/пароль `postgres` / `postgres`, настраивается в `src/main/resources/application.properties`)

### Запуск приложения
```bash
./mvnw spring-boot:run
```
После запуска приложение доступно по адресу `http://localhost:8080`.

### Запуск в Docker
```bash
docker compose up --build
```
Команда соберёт Docker-образ приложения, поднимет PostgreSQL (`db`) и само приложение (`app`) с постоянными томами для БД и загруженных файлов (`http://localhost:8080`).

### Запуск тестов
```bash
./mvnw test
```
### Сборка Javadoc
```bash
./mvnw javadoc:javadoc
```
