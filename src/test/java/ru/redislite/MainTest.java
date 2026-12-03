package ru.redislite;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.redislite.support.LineClient;
import ru.redislite.support.TestServer;

import java.io.IOException;
import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Main – точка входа (main)")
class MainTest {

    /** Запустить Main.main в фоне и дождаться, пока откроется порт. */
    private void startMain(String... args) throws IOException {
        Thread thread = new Thread(() -> {
            try {
                Main.main(args);
            } catch (IOException e) {
                System.out.println("[TEST] main stopped: " + e.getMessage());
            }
        });
        thread.setDaemon(true);
        thread.start();
        TestServer.waitForPort(Integer.parseInt(args[0]));
    }

    @Test
    @DisplayName("запускает сервер на порту из аргумента")
    void startsOnGivenPort() throws IOException {
        int port = TestServer.freePort();
        startMain(String.valueOf(port));
        try (LineClient client = new LineClient(port)) {
            assertTrue(client.send("GET __main_test_key__").startsWith("ERR key not found"));
        }
    }

    @Test
    @DisplayName("использует только первый аргумент, остальные игнорирует")
    void usesFirstArgument() throws IOException {
        int port = TestServer.freePort();
        startMain(String.valueOf(port), "1", "extra");
        try (LineClient client = new LineClient(port)) {
            assertTrue(client.send("QUIT").equals("BYE"));
        }
    }

    @Test
    @DisplayName("порт не число – NumberFormatException")
    void notNumberPortThrows() {
        assertThrows(NumberFormatException.class, () -> Main.main(new String[]{"abc"}));
    }

    @Test
    @DisplayName("отрицательный порт – IllegalArgumentException")
    void negativePortThrows() {
        assertThrows(IllegalArgumentException.class, () -> Main.main(new String[]{"-1"}));
    }

    @Test
    @DisplayName("порт больше 65535 – IllegalArgumentException")
    void tooBigPortThrows() {
        assertThrows(IllegalArgumentException.class, () -> Main.main(new String[]{"70000"}));
    }

    @Test
    @DisplayName("порт занят – IOException")
    void busyPortThrows() throws IOException {
        try (ServerSocket busy = new ServerSocket(0)) {
            String port = String.valueOf(busy.getLocalPort());
            assertThrows(IOException.class, () -> Main.main(new String[]{port}));
        }
    }
}
