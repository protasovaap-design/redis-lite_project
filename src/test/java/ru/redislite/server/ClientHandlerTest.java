package ru.redislite.server;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;
import ru.redislite.support.LineClient;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("ClientHandler – обработка команд одного клиента (handle)")
class ClientHandlerTest {

    @TempDir
    Path tempDir;

    private Path file;
    private Storage storage;
    private ServerSocket listener;
    private LineClient client;
    private Thread handlerThread;

    @BeforeEach
    void setUp() throws IOException {
        file = tempDir.resolve("data.json");
        storage = new Storage(new FileStore(file.toString()));
        listener = new ServerSocket(0);
        client = new LineClient(listener.getLocalPort());
        Socket serverSide = listener.accept();
        handlerThread = new Thread(() -> new ClientHandler(serverSide, storage).handle());
        handlerThread.setDaemon(true);
        handlerThread.start();
    }

    @AfterEach
    void tearDown() throws Exception {
        client.close();
        listener.close();
        handlerThread.join(2000);
    }

    /** Закрыть соединение и дождаться, пока обработчик закончит работу. */
    private void disconnect() throws Exception {
        client.close();
        handlerThread.join(2000);
    }

    @Test
    @DisplayName("SET отвечает OK")
    void setReturnsOk() throws IOException {
        assertEquals("OK", client.send("SET name Anna"));
    }

    @Test
    @DisplayName("GET возвращает записанное значение")
    void getReturnsValue() throws IOException {
        client.send("SET name Anna");
        assertEquals("Anna", client.send("GET name"));
    }

    @Test
    @DisplayName("GET отсутствующего ключа – ERR key not found")
    void getMissingKey() throws IOException {
        assertEquals("ERR key not found: age", client.send("GET age"));
    }

    @Test
    @DisplayName("неизвестная команда – ERR unknown command")
    void unknownCommand() throws IOException {
        assertEquals("ERR unknown command: HELLO", client.send("HELLO"));
    }

    @Test
    @DisplayName("неверное число аргументов – ERR с подсказкой")
    void wrongArguments() throws IOException {
        assertEquals("ERR wrong arguments, use: GET key", client.send("GET"));
    }

    @Test
    @DisplayName("пустые строки пропускаются без ответа")
    void blankLinesIgnored() throws IOException {
        client.sendOnly("");
        client.sendOnly("   ");
        assertEquals("OK", client.send("SET name Anna"));
    }

    @Test
    @DisplayName("QUIT отвечает BYE и завершает обработку")
    void quitEndsSession() throws Exception {
        assertEquals("BYE", client.send("QUIT"));
        handlerThread.join(2000);
        assertFalse(handlerThread.isAlive());
    }

    @Test
    @DisplayName("после ошибки сервер продолжает принимать команды")
    void continuesAfterError() throws IOException {
        client.send("HELLO");
        client.send("DEL nothing");
        assertEquals("OK", client.send("SET name Anna"));
    }

    @Test
    @DisplayName("SET вне транзакции сразу сохраняется в файл")
    void setPersistsToFile() throws Exception {
        client.send("SET city Kazan");
        assertEquals("Kazan", new Storage(new FileStore(file.toString())).get("city"));
    }

    @Test
    @DisplayName("внутри транзакции SET отвечает QUEUED и не меняет данные до COMMIT")
    void setInsideTransactionQueued() throws IOException {
        assertEquals("OK", client.send("BEGIN"));
        assertEquals("QUEUED", client.send("SET name Anna"));
        assertTrue(storage.snapshot().isEmpty());
        assertEquals("OK", client.send("COMMIT"));
        assertEquals(Map.of("name", "Anna"), storage.snapshot());
    }

    @Test
    @DisplayName("GET внутри транзакции выполняется сразу")
    void getInsideTransactionImmediate() throws IOException {
        client.send("SET name Anna");
        client.send("BEGIN");
        assertEquals("Anna", client.send("GET name"));
    }

    @Test
    @DisplayName("команды транзакций понимаются в любом регистре")
    void transactionCommandsCaseInsensitive() throws IOException {
        assertEquals("OK", client.send("begin"));
        assertEquals("QUEUED", client.send("set a 1"));
        assertEquals("OK", client.send("Commit"));
    }

    @Test
    @DisplayName("COMMIT без BEGIN – ERR")
    void commitWithoutBegin() throws IOException {
        assertEquals("ERR COMMIT without BEGIN", client.send("COMMIT"));
    }

    @Test
    @DisplayName("неудачный COMMIT – ERR, данные не меняются")
    void failedCommit() throws IOException {
        client.send("BEGIN");
        client.send("SET name Anna");
        client.send("DEL city");
        assertEquals("ERR key not found: city", client.send("COMMIT"));
        assertTrue(storage.snapshot().isEmpty());
    }

    @Test
    @DisplayName("разрыв соединения до COMMIT отменяет транзакцию")
    void disconnectCancelsTransaction() throws Exception {
        client.send("BEGIN");
        client.send("SET name Anna");
        disconnect();
        assertFalse(handlerThread.isAlive());
        assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
    }
}
