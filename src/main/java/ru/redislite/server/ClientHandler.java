package ru.redislite.server;

import ru.redislite.command.Command;
import ru.redislite.command.CommandParser;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;
import ru.redislite.transaction.Transaction;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Общается с одним клиентом: читает команды и отправляет ответы.
 */
public class ClientHandler {

    private final Socket socket;
    private final Storage storage;
    private final CommandParser parser = new CommandParser();
    private final Transaction transaction = new Transaction();

    public ClientHandler(Socket socket, Storage storage) {
        this.socket = socket;
        this.storage = storage;
    }

    public void handle() {
        try (socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {

            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                if (line.trim().equalsIgnoreCase("QUIT")) {
                    out.println("BYE");
                    break;
                }
                out.println(handleLine(line));
            }
        } catch (IOException e) {
            System.out.println("[ERROR] connection error: " + e.getMessage());
        }

        // Соединение закрыто до COMMIT: транзакция не применяется
        if (transaction.isActive()) {
            transaction.rollback();
            System.out.println("[ERROR] connection lost before COMMIT, transaction cancelled");
        }
    }

    /** Обработать одну строку и вернуть ответ. */
    private String handleLine(String line) {
        String name = line.trim().split(" ")[0].toUpperCase();
        try {
            switch (name) {
                case "BEGIN":
                    transaction.begin();
                    return "OK";
                case "COMMIT":
                    return transaction.commit(storage);
                case "ROLLBACK":
                    transaction.rollback();
                    return "OK";
                default:
                    return runCommand(parser.parse(line));
            }
        } catch (KeyNotFoundException e) {
            log(e);
            return "ERR " + e.getMessage();
        } catch (IllegalArgumentException | IllegalStateException e) {
            log(e);
            return "ERR " + e.getMessage();
        }
    }

    private String runCommand(Command command) throws KeyNotFoundException {
        // Внутри транзакции изменения встают в очередь, чтение выполняется сразу
        if (transaction.isActive() && command.changesData()) {
            transaction.add(command);
            return "QUEUED";
        }
        String result = command.execute(storage);
        if (command.changesData()) {
            storage.persist();
        }
        return result;
    }

    private void log(Exception e) {
        System.out.println("[ERROR] " + e.getMessage());
    }
}
