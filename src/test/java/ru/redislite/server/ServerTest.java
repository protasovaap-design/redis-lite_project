package ru.redislite.server;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.Storage;
import ru.redislite.support.LineClient;
import ru.redislite.support.TestServer;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Server – приём подключений (start)")
class ServerTest {

    @TempDir
    Path tempDir;

    private TestServer server;

    @BeforeEach
    void setUp() throws IOException {
        server = TestServer.start(tempDir.resolve("data.json"));
    }

    @Test
    @DisplayName("принимает клиента и отвечает на команды")
    void acceptsClient() throws IOException {
        try (LineClient client = server.connect()) {
            assertEquals("OK", client.send("SET name Anna"));
            assertEquals("Anna", client.send("GET name"));
        }
    }

    @Test
    @DisplayName("обслуживает клиентов по очереди")
    void servesClientsOneAfterAnother() throws IOException {
        try (LineClient first = server.connect()) {
            assertEquals("BYE", first.send("QUIT"));
        }
        try (LineClient second = server.connect()) {
            assertEquals("OK", second.send("SET a 1"));
        }
    }

    @Test
    @DisplayName("все клиенты работают с общим хранилищем")
    void clientsShareStorage() throws IOException {
        try (LineClient first = server.connect()) {
            first.send("SET city Kazan");
            first.send("QUIT");
        }
        try (LineClient second = server.connect()) {
            assertEquals("Kazan", second.send("GET city"));
        }
    }

    @Test
    @DisplayName("второй клиент ждёт, пока первый не отключится")
    void secondClientWaits() throws IOException {
        try (LineClient first = server.connect(); LineClient second = server.connect()) {
            first.send("SET name Anna");
            second.setTimeout(300);
            second.sendOnly("GET name");
            assertThrows(SocketTimeoutException.class, second::readLine);
            first.send("QUIT");
            second.setTimeout(5000);
            assertEquals("Anna", second.readLine());
        }
    }

    @Test
    @DisplayName("клиент отключился без QUIT – сервер продолжает работать")
    void survivesAbruptDisconnect() throws IOException {
        LineClient first = server.connect();
        first.send("SET a 1");
        first.close();
        try (LineClient second = server.connect()) {
            assertEquals("1", second.send("GET a"));
        }
    }

    @Test
    @DisplayName("изменения сохраняются в файл данных")
    void savesDataFile() throws IOException {
        try (LineClient client = server.connect()) {
            client.send("SET name Anna");
        }
        assertTrue(Files.readString(tempDir.resolve("data.json")).contains("Anna"));
    }

    @Test
    @DisplayName("порт занят – start() выбрасывает IOException")
    void busyPortThrows() throws IOException {
        try (ServerSocket busy = new ServerSocket(0)) {
            Server second = new Server(busy.getLocalPort(),
                    new Storage(new FileStore(tempDir.resolve("other.json").toString())));
            assertThrows(IOException.class, second::start);
        }
    }
}
