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

/** Сценарии С-05 – С-10: транзакции. */
@DisplayName("Сценарии: транзакции")
class TransactionScenarioTest {

    @TempDir
    Path tempDir;

    private TestServer server;

    @BeforeEach
    void setUp() throws IOException {
        server = TestServer.start(tempDir.resolve("data.json"));
    }

    @Test
    @DisplayName("С-05. Успешная транзакция: все команды применяются по COMMIT")
    void successfulTransaction() throws IOException {
        try (LineClient client = server.connect()) {
            assertEquals("OK", client.send("BEGIN"));
            assertEquals("QUEUED", client.send("SET color red"));
            assertEquals("QUEUED", client.send("SET size M"));
            assertEquals("OK", client.send("COMMIT"));
            assertEquals("red", client.send("GET color"));
            assertEquals("M", client.send("GET size"));
        }
    }

    @Test
    @DisplayName("С-06. Транзакция с ошибкой: не применяется ни одна команда")
    void failedTransaction() throws IOException {
        try (LineClient client = server.connect()) {
            client.send("SET drink coffee");
            assertEquals("OK", client.send("BEGIN"));
            assertEquals("QUEUED", client.send("SET drink tea"));
            assertEquals("QUEUED", client.send("DEL nothing"));
            assertEquals("ERR key not found: nothing", client.send("COMMIT"));
            assertEquals("coffee", client.send("GET drink"));
        }
    }

    @Test
    @DisplayName("С-07. Отмена транзакции командой ROLLBACK")
    void rollback() throws IOException {
        try (LineClient client = server.connect()) {
            assertEquals("OK", client.send("BEGIN"));
            assertEquals("QUEUED", client.send("SET pet cat"));
            assertEquals("OK", client.send("ROLLBACK"));
            assertEquals("ERR key not found: pet", client.send("GET pet"));
        }
    }

    @Test
    @DisplayName("С-08. Ошибки состояния транзакции")
    void transactionStateErrors() throws IOException {
        try (LineClient client = server.connect()) {
            assertEquals("ERR COMMIT without BEGIN", client.send("COMMIT"));
            assertEquals("ERR ROLLBACK without BEGIN", client.send("ROLLBACK"));
            assertEquals("OK", client.send("BEGIN"));
            assertEquals("ERR transaction already started", client.send("BEGIN"));
            assertEquals("OK", client.send("ROLLBACK"));
        }
    }

    @Test
    @DisplayName("С-09. Разрыв соединения до COMMIT: транзакция отменяется")
    void disconnectBeforeCommit() throws IOException {
        LineClient first = server.connect();
        first.send("BEGIN");
        first.send("SET secret 42");
        first.close();
        try (LineClient second = server.connect()) {
            assertEquals("ERR key not found: secret", second.send("GET secret"));
            assertEquals("OK", second.send("BEGIN"));
        }
    }

    @Test
    @DisplayName("С-10. Чтение внутри транзакции видит только зафиксированные данные")
    void readInsideTransaction() throws IOException {
        try (LineClient client = server.connect()) {
            client.send("SET name Anna");
            client.send("BEGIN");
            assertEquals("QUEUED", client.send("SET name Kate"));
            assertEquals("Anna", client.send("GET name"));
            assertEquals("OK", client.send("COMMIT"));
            assertEquals("Kate", client.send("GET name"));
        }
    }
}
