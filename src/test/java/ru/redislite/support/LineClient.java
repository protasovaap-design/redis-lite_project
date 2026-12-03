package ru.redislite.support;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Тестовый клиент: подключается к серверу по TCP, отправляет строку и читает ответ.
 * Делает в тестах то же, что nc / telnet делают вручную.
 */
public final class LineClient implements AutoCloseable {

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    public LineClient(int port) throws IOException {
        socket = new Socket("127.0.0.1", port);
        socket.setSoTimeout(5000);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
    }

    /** Отправить команду и вернуть ответ сервера. */
    public String send(String line) throws IOException {
        out.println(line);
        return in.readLine();
    }

    /** Отправить строку, не дожидаясь ответа. */
    public void sendOnly(String line) {
        out.println(line);
    }

    /** Прочитать следующую строку ответа. */
    public String readLine() throws IOException {
        return in.readLine();
    }

    /** Сколько миллисекунд ждать ответа. */
    public void setTimeout(int millis) throws IOException {
        socket.setSoTimeout(millis);
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
