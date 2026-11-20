package ru.redislite.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StorageTest {

    @TempDir
    Path tempDir;

    private Storage storage;

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    @Test
    void setAndGet() throws KeyNotFoundException {
        storage.set("name", "Anna");
        assertEquals("Anna", storage.get("name"));
    }

    @Test
    void setOverwritesValue() throws KeyNotFoundException {
        storage.set("name", "Anna");
        storage.set("name", "Maria");
        assertEquals("Maria", storage.get("name"));
    }

    @Test
    void getMissingKeyThrows() {
        assertThrows(KeyNotFoundException.class, () -> storage.get("nope"));
    }

    @Test
    void deleteMissingKeyThrows() {
        assertThrows(KeyNotFoundException.class, () -> storage.delete("nope"));
    }

    @Test
    void dataSurvivesRestart() throws KeyNotFoundException {
        String file = tempDir.resolve("data.json").toString();
        Storage first = new Storage(new FileStore(file));
        first.set("city", "Москва");
        first.persist();

        Storage second = new Storage(new FileStore(file));
        assertEquals("Москва", second.get("city"));
    }
}
