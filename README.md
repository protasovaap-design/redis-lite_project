# Redis Lite

Учебный проект: простое хранилище «ключ — значение» с транзакциями, как упрощённый Redis.

Сервер хранит данные в оперативной памяти и сохраняет их в файл `data.json`, поэтому после перезапуска данные не теряются. Клиент подключается по TCP (например, через telnet) и отправляет текстовые команды, по одной в строке. Одновременно обслуживается один клиент.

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
├── README.md
└── src/
    ├── main/java/ru/redislite/
    │   ├── Main.java               точка входа
    │   ├── server/                 сеть: Server, ClientHandler
    │   ├── command/                команды: Command, SetCommand, GetCommand, DelCommand, CommandParser
    │   ├── transaction/            Transaction
    │   └── storage/                данные: Storage, FileStore, KeyNotFoundException
    └── test/java/ru/redislite/     тесты JUnit 5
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
telnet localhost 6380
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

## Сторонние библиотеки

- [Gson 2.10.1](https://github.com/google/gson): сохранение данных в JSON-файл.
- [JUnit 5.10.2](https://junit.org/junit5/): модульные тесты (только для тестов).
- Плагин `maven-shade-plugin`: собирает исполняемый JAR вместе с Gson.
