package ru.redislite.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.support.LineClient;
import ru.redislite.support.TestServer;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Сценарии С-01 – С-03: подключение и основные команды. */
@DisplayName("Сценарии: основные команды")
class BasicCommandsScenarioTest {

    @TempDir
    Path tempDir;

    private TestServer server;

    @BeforeEach
    void setUp() throws IOException {
        server = TestServer.start(tempDir.resolve("data.json"));
    }

    @Test
    @DisplayName("С-01. Запуск сервера, подключение клиента и выход")
    void connectAndQuit() throws IOException {
        try (LineClient client = server.connect()) {
            assertEquals("ERR key not found: name", client.send("GET name"));
            assertEquals("BYE", client.send("QUIT"));
        }
    }

    @Test
    @DisplayName("С-02. Полный цикл работы с ключом: запись, чтение, перезапись, удаление")
    void fullKeyLifecycle() throws IOException {
        try (LineClient client = server.connect()) {
            assertEquals("OK", client.send("SET name Anna"));
            assertEquals("Anna", client.send("GET name"));
            assertEquals("OK", client.send("SET name Kate"));
            assertEquals("Kate", client.send("GET name"));
            assertEquals("OK", client.send("DEL name"));
            assertEquals("ERR key not found: name", client.send("GET name"));
        }
    }

    @Test
    @DisplayName("С-03. Разные виды данных: русский текст, пробелы, пустое значение, регистр ключей")
    void differentData() throws IOException {
        try (LineClient client = server.connect()) {
            assertEquals("OK", client.send("SET city Москва"));
            assertEquals("OK", client.send("SET friend Маша Иванова"));
            assertEquals("OK", client.send("SET empty \"\""));
            assertEquals("Москва", client.send("GET city"));
            assertEquals("Маша Иванова", client.send("GET friend"));
            assertEquals("", client.send("GET empty"));
            assertEquals("ERR key not found: CITY", client.send("GET CITY"));
        }
    }
}
