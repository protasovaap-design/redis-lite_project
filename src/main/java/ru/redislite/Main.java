package ru.redislite;

import ru.redislite.server.Server;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.Storage;

import java.io.IOException;

/**
 * Точка входа. Запуск: java -jar redis-lite.jar [порт]
 */
public class Main {

    private static final int DEFAULT_PORT = 6380;
    private static final String DATA_FILE = "data.json";

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }

        Storage storage = new Storage(new FileStore(DATA_FILE));
        Server server = new Server(port, storage);
        server.start();
    }
}
