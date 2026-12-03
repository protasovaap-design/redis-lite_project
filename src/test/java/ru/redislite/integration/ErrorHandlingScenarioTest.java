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

/** Сценарий С-04: ошибочные команды не останавливают сервер. */
@DisplayName("Сценарии: обработка ошибок")
class ErrorHandlingScenarioTest {

    @TempDir
    Path tempDir;

    private TestServer server;

    @BeforeEach
    void setUp() throws IOException {
        server = TestServer.start(tempDir.resolve("data.json"));
    }

    @Test
    @DisplayName("С-04. После серии ошибочных команд сервер продолжает работать")
    void errorsDoNotStopServer() throws IOException {
        try (LineClient client = server.connect()) {
            assertEquals("ERR unknown command: HELLO", client.send("HELLO"));
            assertEquals("ERR wrong arguments, use: GET key", client.send("GET"));
            assertEquals("ERR wrong arguments, use: SET key value", client.send("SET name"));
            assertEquals("ERR wrong arguments, use: DEL key", client.send("DEL a b"));
            assertEquals("ERR key not found: phone", client.send("DEL phone"));
            assertEquals("OK", client.send("SET name Anna"));
            assertEquals("Anna", client.send("GET name"));
        }
    }
}
