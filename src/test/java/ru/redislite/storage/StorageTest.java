package ru.redislite.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageTest {

    @TempDir
    Path tempDir;

    private Storage storage;

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    @Test
    void newStorageIsEmpty() {
        assertTrue(storage.snapshot().isEmpty());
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
    void emptyValueIsAllowed() throws KeyNotFoundException {
        storage.set("empty", "");
        assertEquals("", storage.get("empty"));
    }

    @Test
    void valueWithSpacesIsAllowed() throws KeyNotFoundException {
        storage.set("text", "hello big world");
        assertEquals("hello big world", storage.get("text"));
    }

    @Test
    void keysAreCaseSensitive() throws KeyNotFoundException {
        storage.set("name", "Anna");
        assertThrows(KeyNotFoundException.class, () -> storage.get("NAME"));
        assertEquals("Anna", storage.get("name"));
    }

    @Test
    void getMissingKeyThrows() {
        assertThrows(KeyNotFoundException.class, () -> storage.get("nope"));
    }

    @Test
    void errorMessageContainsKey() {
        KeyNotFoundException e = assertThrows(KeyNotFoundException.class, () -> storage.get("age"));
        assertEquals("key not found: age", e.getMessage());
    }

    @Test
    void deleteRemovesKey() throws KeyNotFoundException {
        storage.set("name", "Anna");
        storage.delete("name");
        assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
    }

    @Test
    void deleteMissingKeyThrows() {
        assertThrows(KeyNotFoundException.class, () -> storage.delete("nope"));
    }

    @Test
    void snapshotIsIndependentCopy() {
        storage.set("name", "Anna");
        Map<String, String> copy = storage.snapshot();
        storage.set("name", "Maria");
        assertEquals("Anna", copy.get("name"));
    }

    @Test
    void restoreReturnsOldData() throws KeyNotFoundException {
        storage.set("name", "Anna");
        Map<String, String> copy = storage.snapshot();
        storage.set("name", "Maria");
        storage.set("city", "Kazan");
        storage.restore(copy);
        assertEquals("Anna", storage.get("name"));
        assertThrows(KeyNotFoundException.class, () -> storage.get("city"));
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

    @Test
    void dataWithoutPersistIsNotSaved() {
        String file = tempDir.resolve("data.json").toString();
        Storage first = new Storage(new FileStore(file));
        first.set("city", "Москва");

        Storage second = new Storage(new FileStore(file));
        assertThrows(KeyNotFoundException.class, () -> second.get("city"));
    }
}
