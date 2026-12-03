package ru.redislite.command;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("DelCommand – команда DEL")
class DelCommandTest {

    @TempDir
    Path tempDir;

    private Storage storage;

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    private String del(String key) throws KeyNotFoundException {
        return new DelCommand(List.of(key)).execute(storage);
    }

    @Nested
    @DisplayName("execute()")
    class Execute {

        @Test
        @DisplayName("возвращает OK")
        void returnsOk() throws KeyNotFoundException {
            storage.set("name", "Anna");
            assertEquals("OK", del("name"));
        }

        @Test
        @DisplayName("удаляет ключ")
        void removesKey() throws KeyNotFoundException {
            storage.set("name", "Anna");
            del("name");
            assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
        }

        @Test
        @DisplayName("отсутствующий ключ – KeyNotFoundException")
        void missingKeyThrows() {
            assertThrows(KeyNotFoundException.class, () -> del("city"));
        }

        @Test
        @DisplayName("текст ошибки содержит ключ")
        void errorMessageContainsKey() {
            KeyNotFoundException e = assertThrows(KeyNotFoundException.class, () -> del("city"));
            assertEquals("key not found: city", e.getMessage());
        }

        @Test
        @DisplayName("не трогает другие ключи")
        void keepsOtherKeys() throws KeyNotFoundException {
            storage.set("a", "1");
            storage.set("b", "2");
            del("a");
            assertEquals("2", storage.get("b"));
        }

        @Test
        @DisplayName("второе удаление того же ключа – ошибка")
        void secondDeleteThrows() throws KeyNotFoundException {
            storage.set("name", "Anna");
            del("name");
            assertThrows(KeyNotFoundException.class, () -> del("name"));
        }

        @Test
        @DisplayName("удаляет ключ с пустым значением")
        void removesKeyWithEmptyValue() throws KeyNotFoundException {
            storage.set("empty", "");
            assertEquals("OK", del("empty"));
            assertTrue(storage.snapshot().isEmpty());
        }
    }

    @Nested
    @DisplayName("changesData()")
    class ChangesData {

        @ParameterizedTest(name = "DEL {0} меняет данные")
        @ValueSource(strings = {"name", "age", "город", "x", "key_1"})
        void alwaysTrue(String key) {
            assertTrue(new DelCommand(List.of(key)).changesData());
        }
    }
}
