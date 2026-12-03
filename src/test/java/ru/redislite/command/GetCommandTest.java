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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("GetCommand – команда GET")
class GetCommandTest {

    @TempDir
    Path tempDir;

    private Storage storage;

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    private String get(String key) throws KeyNotFoundException {
        return new GetCommand(List.of(key)).execute(storage);
    }

    @Nested
    @DisplayName("execute()")
    class Execute {

        @Test
        @DisplayName("возвращает значение")
        void returnsValue() throws KeyNotFoundException {
            storage.set("name", "Anna");
            assertEquals("Anna", get("name"));
        }

        @Test
        @DisplayName("отсутствующий ключ – KeyNotFoundException")
        void missingKeyThrows() {
            assertThrows(KeyNotFoundException.class, () -> get("age"));
        }

        @Test
        @DisplayName("текст ошибки содержит ключ")
        void errorMessageContainsKey() {
            KeyNotFoundException e = assertThrows(KeyNotFoundException.class, () -> get("age"));
            assertEquals("key not found: age", e.getMessage());
        }

        @Test
        @DisplayName("возвращает пустое значение")
        void returnsEmptyValue() throws KeyNotFoundException {
            storage.set("empty", "");
            assertEquals("", get("empty"));
        }

        @Test
        @DisplayName("возвращает значение с пробелами и русским текстом")
        void returnsRussianWithSpaces() throws KeyNotFoundException {
            storage.set("friend", "Маша Иванова");
            assertEquals("Маша Иванова", get("friend"));
        }

        @Test
        @DisplayName("не меняет данные хранилища")
        void doesNotChangeStorage() throws KeyNotFoundException {
            storage.set("name", "Anna");
            get("name");
            assertEquals(Map.of("name", "Anna"), storage.snapshot());
        }

        @Test
        @DisplayName("возвращает последнее записанное значение")
        void returnsLatestValue() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.set("name", "Kate");
            assertEquals("Kate", get("name"));
        }
    }

    @Nested
    @DisplayName("changesData()")
    class ChangesData {

        @ParameterizedTest(name = "GET {0} не меняет данные")
        @ValueSource(strings = {"name", "age", "город", "x", "key_1"})
        void alwaysFalse(String key) {
            assertFalse(new GetCommand(List.of(key)).changesData());
        }
    }
}
