package ru.redislite.command;

import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.util.List;

/**
 * Общий родитель всех команд (паттерн Command).
 */
public abstract class Command {

    protected final List<String> args;

    protected Command(List<String> args) {
        this.args = args;
    }

    /** Выполнить команду и вернуть ответ для клиента. */
    public abstract String execute(Storage storage) throws KeyNotFoundException;

    /** Меняет ли команда данные (GET не меняет). */
    public boolean changesData() {
        return true;
    }
}
