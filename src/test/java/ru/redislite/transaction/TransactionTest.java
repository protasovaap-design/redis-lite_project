package ru.redislite.transaction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.command.CommandParser;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransactionTest {

    @TempDir
    Path tempDir;

    private Storage storage;
    private final CommandParser parser = new CommandParser();
    private final Transaction transaction = new Transaction();

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    @Test
    void commitAppliesAllCommands() throws KeyNotFoundException {
        transaction.begin();
        transaction.add(parser.parse("SET name Anna"));
        transaction.add(parser.parse("SET city Kazan"));
        assertEquals("OK", transaction.commit(storage));
        assertEquals("Anna", storage.get("name"));
        assertEquals("Kazan", storage.get("city"));
    }

    @Test
    void errorInTransactionCancelsEverything() {
        transaction.begin();
        transaction.add(parser.parse("SET name Anna"));
        transaction.add(parser.parse("DEL city"));
        assertThrows(KeyNotFoundException.class, () -> transaction.commit(storage));
        // SET тоже отменён
        assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
    }

    @Test
    void secondBeginIsError() {
        transaction.begin();
        assertThrows(IllegalStateException.class, transaction::begin);
    }

    @Test
    void commitWithoutBeginIsError() {
        assertThrows(IllegalStateException.class, () -> transaction.commit(storage));
    }
}
