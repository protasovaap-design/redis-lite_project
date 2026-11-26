package ru.redislite.command;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandTest {

    @TempDir
    Path tempDir;

    private Storage storage;

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    @Test
    void setReturnsOkAndSavesValue() throws KeyNotFoundException {
        Command set = new SetCommand(List.of("name", "Anna"));
        assertEquals("OK", set.execute(storage));
        assertEquals("Anna", storage.get("name"));
    }

    @Test
    void getReturnsValue() throws KeyNotFoundException {
        storage.set("name", "Anna");
        assertEquals("Anna", new GetCommand(List.of("name")).execute(storage));
    }

    @Test
    void getMissingKeyThrows() {
        Command get = new GetCommand(List.of("age"));
        assertThrows(KeyNotFoundException.class, () -> get.execute(storage));
    }

    @Test
    void delReturnsOkAndRemovesKey() throws KeyNotFoundException {
        storage.set("name", "Anna");
        assertEquals("OK", new DelCommand(List.of("name")).execute(storage));
        assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
    }

    @Test
    void delMissingKeyThrows() {
        Command del = new DelCommand(List.of("city"));
        assertThrows(KeyNotFoundException.class, () -> del.execute(storage));
    }

    @Test
    void getDoesNotChangeData() {
        assertFalse(new GetCommand(List.of("name")).changesData());
    }

    @Test
    void setAndDelChangeData() {
        assertTrue(new SetCommand(List.of("name", "Anna")).changesData());
        assertTrue(new DelCommand(List.of("name")).changesData());
    }
}
