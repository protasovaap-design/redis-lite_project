# Dockerfile для Redis Lite: многостадийная сборка (multi-stage build).
# Стадия build  – собирает проект Maven-ом и запускает тесты JUnit 5.
# Стадия test   – образ для отдельного запуска тестов внутри контейнера.
# Стадия runtime – итоговый маленький образ: только JRE и готовый jar.

# ---------- 1. Сборка и тесты ----------
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /build

# Сначала только pom.xml: зависимости скачиваются один раз и кэшируются Docker-ом
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Потом исходники и сборка. Если хоть один тест упадёт, сборка образа остановится
COPY src ./src
RUN mvn -B clean package

# ---------- 2. Запуск тестов в контейнере ----------
FROM build AS test
CMD ["mvn", "-B", "-o", "test"]

# ---------- 3. Итоговый образ для запуска ----------
FROM eclipse-temurin:17-jre AS runtime
# Папка для файла данных data.json (можно подключить как том)
WORKDIR /data
VOLUME /data
# Из стадии сборки берём только готовый jar, без исходников и временных файлов
COPY --from=build /build/target/redis-lite.jar /app/redis-lite.jar
EXPOSE 6380
# Аргументы после имени образа в docker run заменяют CMD (номер порта)
ENTRYPOINT ["java", "-jar", "/app/redis-lite.jar"]
CMD ["6380"]
