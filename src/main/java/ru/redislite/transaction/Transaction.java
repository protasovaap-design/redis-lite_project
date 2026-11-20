package ru.redislite.transaction;

import ru.redislite.command.Command;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Транзакция: копит команды и выполняет их все вместе по COMMIT.
 * Если хоть одна команда ошибочна, данные возвращаются к копии (паттерн Memento).
 */
public class Transaction {

    private boolean active = false;
    private final List<Command> queue = new ArrayList<>();

    public void begin() {
        if (active) {
            throw new IllegalStateException("transaction already started");
        }
        active = true;
    }

    public void add(Command command) {
        queue.add(command);
    }

    public String commit(Storage storage) throws KeyNotFoundException {
        if (!active) {
            throw new IllegalStateException("COMMIT without BEGIN");
        }
        Map<String, String> copy = storage.snapshot();
        try {
            for (Command command : queue) {
                command.execute(storage);
            }
            storage.persist();
            return "OK";
        } catch (KeyNotFoundException e) {
            storage.restore(copy);
            throw e;
        } finally {
            queue.clear();
            active = false;
        }
    }

    public void rollback() {
        if (!active) {
            throw new IllegalStateException("ROLLBACK without BEGIN");
        }
        queue.clear();
        active = false;
    }

    public boolean isActive() {
        return active;
    }
}
