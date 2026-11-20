package ru.redislite.command;

import ru.redislite.storage.Storage;

import java.util.List;

/** SET key value */
public class SetCommand extends Command {

    public SetCommand(List<String> args) {
        super(args);
    }

    @Override
    public String execute(Storage storage) {
        storage.set(args.get(0), args.get(1));
        return "OK";
    }
}
