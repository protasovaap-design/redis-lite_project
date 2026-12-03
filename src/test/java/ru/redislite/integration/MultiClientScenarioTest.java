package ru.redislite.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.support.LineClient;
import ru.redislite.support.TestServer;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Сценарий С-13: несколько клиентов по очереди. */
@DisplayName("Сценарии: несколько клиентов")
class MultiClientScenarioTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("С-13. Клиенты по очереди работают с общими данными")
    void clientsTakeTurns() throws IOException {
        TestServer server = TestServer.start(tempDir.resolve("data.json"));
        try (LineClient anna = server.connect()) {
            anna.send("SET note написала Анна");
            assertEquals("BYE", anna.send("QUIT"));
        }
        try (LineClient boris = server.connect()) {
            assertEquals("написала Анна", boris.send("GET note"));
            boris.send("SET note дописал Борис");
            assertEquals("BYE", boris.send("QUIT"));
        }
        try (LineClient anna = server.connect()) {
            assertEquals("дописал Борис", anna.send("GET note"));
        }
    }
}
