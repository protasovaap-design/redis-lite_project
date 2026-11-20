package ru.redislite.command;

import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.util.List;

/** GET key */
public class GetCommand extends Command {

    public GetCommand(List<String> args) {
        super(args);
    }

    @Override
    public String execute(Storage storage) throws KeyNotFoundException {
        return storage.get(args.get(0));
    }

    @Override
    public boolean changesData() {
        return false;
    }
}
