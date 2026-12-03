package ru.redislite.support;

import ru.redislite.server.Server;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.Storage;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;

/**
 * Запускает настоящий сервер Redis Lite в фоновом потоке на свободном порту.
 * Нужен для тестов Server и интеграционных сценариев.
 */
public final class TestServer {

    public final int port;
    public final Storage storage;

    private TestServer(int port, Storage storage) {
        this.port = port;
        this.storage = storage;
    }

    /** Запустить сервер, который хранит данные в указанном файле. */
    public static TestServer start(Path dataFile) throws IOException {
        int port = freePort();
        Storage storage = new Storage(new FileStore(dataFile.toString()));
        Server server = new Server(port, storage);
        Thread thread = new Thread(() -> {
            try {
                server.start();
            } catch (IOException e) {
                System.out.println("[TEST] server stopped: " + e.getMessage());
            }
        }, "test-server-" + port);
        thread.setDaemon(true);
        thread.start();
        waitForPort(port);
        return new TestServer(port, storage);
    }

    /** Подключить нового клиента. */
    public LineClient connect() throws IOException {
        return new LineClient(port);
    }

    /** Найти свободный порт. */
    public static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    /** Подождать, пока сервер откроет порт (до 5 секунд). */
    public static void waitForPort(int port) throws IOException {
        for (int i = 0; i < 100; i++) {
            try (Socket probe = new Socket("127.0.0.1", port)) {
                return;
            } catch (IOException e) {
                try {
                    Thread.sleep(50);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        throw new IOException("server did not start on port " + port);
    }
}
