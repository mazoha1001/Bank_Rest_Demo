# Bank Card Management System

REST API для управления банковскими картами с аутентификацией, шифрованием данных и поддержкой транзакций.

## 🚀 Технологии

- **Java 21**
- **Spring Boot 3.5.6**
- **Spring Security** + **JWT**
- **Spring Data JPA**
- **PostgreSQL**
- **Liquibase** (миграции БД)
- **Swagger/OpenAPI** (документация)
- **Docker** & **Docker Compose**
- **Lombok**

## 📋 Функциональность

### Аутентификация и авторизация
- JWT-based аутентификация
- Роли: **ADMIN** и **USER**
- Регистрация и вход пользователей

### Возможности администратора (ADMIN)
- Создание карт для пользователей
- Просмотр всех карт в системе
- Блокировка и активация карт
- Удаление карт
- Управление пользователями

### Возможности пользователя (USER)
- Просмотр своих карт с пагинацией и фильтрацией
- Запрос блокировки карты
- Переводы между своими картами
- Просмотр истории транзакций
- Просмотр баланса

## 🔒 Безопасность

- **Шифрование номеров карт** с использованием AES
- **Маскирование** номеров карт при отображении (`**** **** **** 1234`)
- **JWT токены** для аутентификации
- **Ролевой доступ** к эндпоинтам
- **Валидация** входных данных

## 🗄️ База данных

Миграции выполняются автоматически через **Liquibase** при запуске приложения.

### Схема БД:
- **users** - пользователи системы
- **user_roles** - роли пользователей
- **cards** - банковские карты
- **transactions** - история транзакций

### Начальные данные:
```
Admin:
  username: admin
  password: password

User:
  username: user
  password: password
```

## 🚀 Запуск проекта

### Вариант 1: Локальный запуск с PostgreSQL

1. Установите PostgreSQL и создайте БД:
```bash
createdb bank_db
```

2. Настройте подключение в `application.properties` (если необходимо)

3. Запустите приложение:
```bash
./gradlew bootRun
```

### Вариант 2: Docker Compose (рекомендуется)

1. Убедитесь, что Docker установлен и запущен

2. Запустите все сервисы:
```bash
docker-compose up -d
```

3. Приложение будет доступно на `http://localhost:8080`

4. Остановка:
```bash
docker-compose down
```

## 📚 API Документация

После запуска приложения документация доступна:
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/api-docs

### Основные эндпоинты:

#### Аутентификация
- `POST /api/auth/register` - регистрация
- `POST /api/auth/login` - вход

#### Карты (пользователь)
- `GET /api/cards` - список своих карт
- `GET /api/cards/{id}` - получить карту
- `POST /api/cards/{id}/block` - заблокировать карту

#### Транзакции
- `POST /api/transactions/transfer` - перевод между своими картами
- `GET /api/transactions` - история транзакций

#### Администрирование
- `GET /api/admin/cards` - все карты
- `POST /api/admin/cards` - создать карту
- `POST /api/admin/cards/{id}/activate` - активировать
- `POST /api/admin/cards/{id}/block` - заблокировать
- `DELETE /api/admin/cards/{id}` - удалить

## 🧪 Тестирование

### Запуск тестов:
```bash
./gradlew test
```

### Пример использования API:

1. **Регистрация**:
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "newuser",
    "password": "password123",
    "email": "user@example.com",
    "fullName": "New User"
  }'
```

2. **Вход**:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "password"
  }'
```

3. **Создание карты** (нужен JWT токен admin):
```bash
curl -X POST http://localhost:8080/api/admin/cards \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "cardNumber": "1234567890123456",
    "ownerUsername": "user",
    "expiryDate": "2027-12-31",
    "initialBalance": 1000.00
  }'
```

4. **Перевод средств**:
```bash
curl -X POST http://localhost:8080/api/transactions/transfer \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "fromCardId": 1,
    "toCardId": 2,
    "amount": 100.50,
    "description": "Transfer between my cards"
  }'
```

## 📁 Структура проекта

```
src/
├── main/
│   ├── java/com/example/bank_rest_demo/
│   │   ├── config/          # Конфигурация (Security, OpenAPI)
│   │   ├── controller/      # REST контроллеры
│   │   ├── dto/             # Data Transfer Objects
│   │   ├── entity/          # JPA сущности
│   │   ├── exception/       # Обработка исключений
│   │   ├── repository/      # JPA репозитории
│   │   ├── security/        # JWT и Security компоненты
│   │   ├── service/         # Бизнес-логика
│   │   └── util/            # Утилиты (шифрование)
│   └── resources/
│       ├── db/changelog/    # Liquibase миграции
│       └── application.properties
└── test/                    # Unit тесты
```

## ⚙️ Конфигурация

Основные параметры в `application.properties`:

```properties
# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/bank_db
spring.datasource.username=bank_user
spring.datasource.password=bank_password

# JWT
jwt.secret=YOUR_SECRET_KEY
jwt.expiration=86400000

# Swagger
springdoc.swagger-ui.path=/swagger-ui.html
```

## 📝 Примечания

- Пароли хешируются с использованием **BCrypt**
- Номера карт шифруются алгоритмом **AES**
- JWT токены действительны **24 часа**
- Поддерживается **пагинация** и **сортировка** для списков
- Все даты в формате **ISO-8601**

## 🔧 Разработка

### Требования:
- Java 21+
- Gradle 8+
- PostgreSQL 12+
- Docker (опционально)

### Build:
```bash
./gradlew clean build
```

### Создание JAR:
```bash
./gradlew bootJar
```

### Запуск JAR:
```bash
java -jar build/libs/Bank_Rest_Demo-0.0.1-SNAPSHOT.jar
```

## 📄 Лицензия

Проект создан в учебных целях.
