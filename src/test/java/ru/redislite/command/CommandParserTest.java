package ru.redislite.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    @Test
    void parsesCommands() {
        assertInstanceOf(SetCommand.class, parser.parse("SET name Anna"));
        assertInstanceOf(GetCommand.class, parser.parse("get name"));
        assertInstanceOf(DelCommand.class, parser.parse("DEL name"));
    }

    @Test
    void unknownCommandIsError() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse("HELLO"));
    }

    @Test
    void wrongArgumentsIsError() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse("GET"));
        assertThrows(IllegalArgumentException.class, () -> parser.parse("SET name"));
    }
}
