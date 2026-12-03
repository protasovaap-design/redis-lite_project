package ru.redislite.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.support.LineClient;
import ru.redislite.support.TestServer;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Сценарии С-11 – С-12: сохранение данных между перезапусками. */
@DisplayName("Сценарии: сохранение данных")
class PersistenceScenarioTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("С-11. Данные сохраняются после перезапуска сервера")
    void dataSurvivesRestart() throws IOException {
        Path file = tempDir.resolve("data.json");
        TestServer first = TestServer.start(file);
        try (LineClient client = first.connect()) {
            client.send("SET city Москва");
            client.send("BEGIN");
            client.send("SET color red");
            client.send("COMMIT");
            client.send("QUIT");
        }
        TestServer restarted = TestServer.start(file);
        try (LineClient client = restarted.connect()) {
            assertEquals("Москва", client.send("GET city"));
            assertEquals("red", client.send("GET color"));
        }
    }

    @Test
    @DisplayName("С-12. После перезапуска нет удалённых ключей и данных неудачной транзакции")
    void deletedAndFailedDataNotRestored() throws IOException {
        Path file = tempDir.resolve("data.json");
        TestServer first = TestServer.start(file);
        try (LineClient client = first.connect()) {
            client.send("SET temp 1");
            client.send("DEL temp");
            client.send("BEGIN");
            client.send("SET drink tea");
            client.send("DEL nothing");
            client.send("COMMIT");
            client.send("QUIT");
        }
        TestServer restarted = TestServer.start(file);
        try (LineClient client = restarted.connect()) {
            assertEquals("ERR key not found: temp", client.send("GET temp"));
            assertEquals("ERR key not found: drink", client.send("GET drink"));
        }
    }
}
