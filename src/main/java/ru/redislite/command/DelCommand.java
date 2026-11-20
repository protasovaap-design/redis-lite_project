package ru.redislite.command;

import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.util.List;

/** DEL key */
public class DelCommand extends Command {

    public DelCommand(List<String> args) {
        super(args);
    }

    @Override
    public String execute(Storage storage) throws KeyNotFoundException {
        storage.delete(args.get(0));
        return "OK";
    }
}
