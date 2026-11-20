package ru.redislite.server;

import ru.redislite.storage.Storage;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Сервер: ждёт подключения и обслуживает клиентов по одному.
 */
public class Server {

    private final int port;
    private final Storage storage;

    public Server(int port, Storage storage) {
        this.port = port;
        this.storage = storage;
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[INFO] Redis Lite started on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("[INFO] client connected: " + socket.getRemoteSocketAddress());
                new ClientHandler(socket, storage).handle();
                System.out.println("[INFO] client disconnected");
            }
        }
    }
}
