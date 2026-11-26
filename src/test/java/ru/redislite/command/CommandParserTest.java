package ru.redislite.command;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandParserTest {

    @TempDir
    Path tempDir;

    private final CommandParser parser = new CommandParser();
    private Storage storage;

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    @Test
    void parsesSet() {
        assertInstanceOf(SetCommand.class, parser.parse("SET name Anna"));
    }

    @Test
    void parsesGet() {
        assertInstanceOf(GetCommand.class, parser.parse("GET name"));
    }

    @Test
    void parsesDel() {
        assertInstanceOf(DelCommand.class, parser.parse("DEL name"));
    }

    @Test
    void lowercaseCommandWorks() {
        assertInstanceOf(GetCommand.class, parser.parse("get name"));
        assertInstanceOf(SetCommand.class, parser.parse("set name Anna"));
    }

    @Test
    void extraSpacesAroundLineAreIgnored() {
        assertInstanceOf(GetCommand.class, parser.parse("   GET name   "));
    }

    @Test
    void setValueCanContainSpaces() throws KeyNotFoundException {
        parser.parse("SET text hello big world").execute(storage);
        assertEquals("hello big world", storage.get("text"));
    }

    @Test
    void quotesGiveEmptyValue() throws KeyNotFoundException {
        parser.parse("SET empty \"\"").execute(storage);
        assertEquals("", storage.get("empty"));
    }

    @Test
    void unknownCommandIsError() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse("HELLO"));
    }

    @Test
    void unknownCommandMessageContainsName() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> parser.parse("HELLO world"));
        assertTrue(e.getMessage().contains("HELLO"));
    }

    @Test
    void emptyLineIsError() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(""));
    }

    @Test
    void getWithoutKeyIsError() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse("GET"));
    }

    @Test
    void setWithoutValueIsError() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse("SET name"));
    }

    @Test
    void delWithTwoKeysIsError() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse("DEL name city"));
    }
}
