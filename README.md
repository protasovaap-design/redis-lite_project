# Redis Lite

Учебный проект: простое хранилище «ключ — значение» с транзакциями, как упрощённый Redis.

Сервер хранит данные в оперативной памяти и сохраняет их в файл `data.json`, поэтому после перезапуска данные не теряются. Клиент подключается по TCP (например, через `nc` или telnet) и отправляет текстовые команды, по одной в строке. Одновременно обслуживается один клиент.

## Команды

| Команда | Что делает | Ответ |
|---|---|---|
| `SET key value` | записать значение (или перезаписать) | `OK` |
| `GET key` | получить значение | значение или `ERR key not found: key` |
| `DEL key` | удалить ключ | `OK` или `ERR key not found: key` |
| `BEGIN` | начать транзакцию | `OK` |
| `COMMIT` | выполнить все команды транзакции | `OK` или `ERR ...` (тогда не выполняется ни одна) |
| `ROLLBACK` | отменить транзакцию | `OK` |
| `QUIT` | отключиться | `BYE` |

Пустое значение записывается так: `SET key ""`. Значение может содержать пробелы: `SET msg hello world`.

## Структура проекта

```
redis-lite/
├── pom.xml                         файл сборки Maven
├── Dockerfile, .dockerignore       сборка и запуск в Docker
├── README.md
└── src/
    ├── main/java/ru/redislite/
    │   ├── Main.java               точка входа
    │   ├── server/                 сеть: Server, ClientHandler
    │   ├── command/                команды: Command, SetCommand, GetCommand, DelCommand, CommandParser
    │   ├── transaction/            Transaction
    │   └── storage/                данные: Storage, FileStore, KeyNotFoundException
    └── test/java/ru/redislite/
        ├── MainTest.java, server/, command/, transaction/, storage/   модульные тесты
        ├── integration/            интеграционные тесты-сценарии С-01 – С-13
        └── support/                помощники для тестов: TestServer, LineClient
```

## Сборка

Нужны JDK 17 или новее и Maven.

```
mvn clean package
```

Maven скачает библиотеки, запустит тесты и соберёт файл `target/redis-lite.jar`. Все файлы сборки складываются в папку `target/`.

## Запуск

```
java -jar target/redis-lite.jar
```

По умолчанию сервер слушает порт 6380. Другой порт можно передать аргументом: `java -jar target/redis-lite.jar 7000`.

Подключение из второго окна терминала:

```
nc localhost 6380
```

Пример сессии:

```
SET name Anna
OK
GET name
Anna
BEGIN
OK
SET city Kazan
QUEUED
DEL age
QUEUED
COMMIT
ERR key not found: age
GET city
ERR key not found: city
QUIT
BYE
```

Транзакция не выполнилась целиком: ключа `age` не было, поэтому запись `city` тоже отменена.

## Тесты

Тесты написаны на JUnit 5 и лежат в `src/test/java`. Всего 196 тестов:

- **модульные (183)** – для каждого класса и каждого его основного метода не меньше 5 тестов с разными входными данными;
- **интеграционные (13)** – пакет `integration`: настоящий сервер запускается на свободном порту, тестовый клиент подключается по TCP и проходит сценарии работы (команды, ошибки, транзакции, сохранение после перезапуска, несколько клиентов).

Запуск всех тестов:

```
mvn test
```

## Docker

`Dockerfile` использует многостадийную сборку:

1. `build` – образ с JDK 17 и Maven: скачивает зависимости, собирает проект и запускает все тесты (если тест упал, образ не соберётся);
2. `test` – тот же образ, но для отдельного запуска тестов в контейнере;
3. `runtime` – итоговый образ: только JRE 17 и `redis-lite.jar`, без исходников и временных файлов сборки.

Собрать образ (заодно пройдут все тесты):

```
docker build -t redis-lite .
```

Запустить тесты внутри контейнера:

```
docker build --target test -t redis-lite-test .
docker run --rm redis-lite-test
```

Запустить сервер (порт 6380, данные сохраняются в томе `redis-data`):

```
docker run -d --name redis-lite -p 6380:6380 -v redis-data:/data redis-lite
nc localhost 6380
```

Передать другой порт аргументом командной строки:

```
docker run -d --name redis-lite-7000 -p 7000:7000 redis-lite 7000
```

Посмотреть лог и остановить:

```
docker logs redis-lite
docker stop redis-lite && docker rm redis-lite
```

## Сторонние библиотеки

- [Gson 2.10.1](https://github.com/google/gson): сохранение данных в JSON-файл.
- [JUnit 5.10.2](https://junit.org/junit5/): модульные и интеграционные тесты (только для тестов).
- Плагин `maven-shade-plugin`: собирает исполняемый JAR вместе с Gson.
