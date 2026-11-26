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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void newTransactionIsNotActive() {
        assertFalse(transaction.isActive());
    }

    @Test
    void beginMakesTransactionActive() {
        transaction.begin();
        assertTrue(transaction.isActive());
    }

    @Test
    void commandsWaitForCommit() {
        transaction.begin();
        transaction.add(parser.parse("SET name Anna"));
        // до COMMIT значение ещё не записано
        assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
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
    void commitEndsTransaction() throws KeyNotFoundException {
        transaction.begin();
        transaction.commit(storage);
        assertFalse(transaction.isActive());
    }

    @Test
    void commitOfEmptyTransactionIsOk() throws KeyNotFoundException {
        transaction.begin();
        assertEquals("OK", transaction.commit(storage));
    }

    @Test
    void commitSavesDataToFile() throws KeyNotFoundException {
        String file = tempDir.resolve("data.json").toString();
        transaction.begin();
        transaction.add(parser.parse("SET name Anna"));
        transaction.commit(storage);

        Storage afterRestart = new Storage(new FileStore(file));
        assertEquals("Anna", afterRestart.get("name"));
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
    void errorKeepsOldValue() throws KeyNotFoundException {
        storage.set("name", "Anna");
        transaction.begin();
        transaction.add(parser.parse("SET name Maria"));
        transaction.add(parser.parse("DEL city"));
        assertThrows(KeyNotFoundException.class, () -> transaction.commit(storage));
        assertEquals("Anna", storage.get("name"));
    }

    @Test
    void failedCommitEndsTransaction() {
        transaction.begin();
        transaction.add(parser.parse("DEL city"));
        assertThrows(KeyNotFoundException.class, () -> transaction.commit(storage));
        assertFalse(transaction.isActive());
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

    @Test
    void rollbackCancelsQueuedCommands() throws KeyNotFoundException {
        transaction.begin();
        transaction.add(parser.parse("SET name Anna"));
        transaction.rollback();
        assertFalse(transaction.isActive());

        transaction.begin();
        transaction.commit(storage);
        assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
    }

    @Test
    void rollbackWithoutBeginIsError() {
        assertThrows(IllegalStateException.class, transaction::rollback);
    }

    @Test
    void canBeginAgainAfterCommit() throws KeyNotFoundException {
        transaction.begin();
        transaction.commit(storage);
        transaction.begin();
        assertTrue(transaction.isActive());
    }
}
