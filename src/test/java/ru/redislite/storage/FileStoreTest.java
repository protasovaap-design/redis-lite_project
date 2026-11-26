package ru.redislite.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void missingFileGivesEmptyMap() {
        FileStore store = new FileStore(tempDir.resolve("no-file.json").toString());
        assertTrue(store.load().isEmpty());
    }

    @Test
    void saveCreatesFile() {
        Path file = tempDir.resolve("data.json");
        new FileStore(file.toString()).save(Map.of("name", "Anna"));
        assertTrue(Files.exists(file));
    }

    @Test
    void saveAndLoadReturnSameData() {
        FileStore store = new FileStore(tempDir.resolve("data.json").toString());
        Map<String, String> data = new HashMap<>();
        data.put("name", "Anna");
        data.put("city", "Kazan");
        store.save(data);
        assertEquals(data, store.load());
    }

    @Test
    void russianTextIsSavedCorrectly() {
        FileStore store = new FileStore(tempDir.resolve("data.json").toString());
        store.save(Map.of("город", "Москва"));
        assertEquals("Москва", store.load().get("город"));
    }

    @Test
    void saveOverwritesOldData() {
        FileStore store = new FileStore(tempDir.resolve("data.json").toString());
        store.save(Map.of("name", "Anna"));
        store.save(Map.of("city", "Kazan"));
        Map<String, String> loaded = store.load();
        assertEquals(1, loaded.size());
        assertEquals("Kazan", loaded.get("city"));
    }

    @Test
    void emptyFileGivesEmptyMap() throws IOException {
        Path file = tempDir.resolve("data.json");
        Files.writeString(file, "");
        assertTrue(new FileStore(file.toString()).load().isEmpty());
    }
}
