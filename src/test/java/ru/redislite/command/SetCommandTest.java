package ru.redislite.command;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SetCommand – команда SET")
class SetCommandTest {

    @TempDir
    Path tempDir;

    private Storage storage;

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    private String set(String key, String value) {
        return new SetCommand(List.of(key, value)).execute(storage);
    }

    @Nested
    @DisplayName("execute()")
    class Execute {

        @Test
        @DisplayName("возвращает OK")
        void returnsOk() {
            assertEquals("OK", set("name", "Anna"));
        }

        @Test
        @DisplayName("записывает значение в хранилище")
        void savesValue() throws KeyNotFoundException {
            set("name", "Anna");
            assertEquals("Anna", storage.get("name"));
        }

        @Test
        @DisplayName("перезаписывает существующее значение")
        void overwritesValue() throws KeyNotFoundException {
            set("name", "Anna");
            set("name", "Kate");
            assertEquals("Kate", storage.get("name"));
        }

        @Test
        @DisplayName("записывает пустое значение")
        void savesEmptyValue() throws KeyNotFoundException {
            set("empty", "");
            assertEquals("", storage.get("empty"));
        }

        @Test
        @DisplayName("записывает значение с пробелами")
        void savesValueWithSpaces() throws KeyNotFoundException {
            set("friend", "Маша Иванова");
            assertEquals("Маша Иванова", storage.get("friend"));
        }

        @Test
        @DisplayName("не трогает другие ключи")
        void keepsOtherKeys() throws KeyNotFoundException {
            set("a", "1");
            set("b", "2");
            assertEquals("1", storage.get("a"));
        }

        @Test
        @DisplayName("сама по себе не пишет в файл (это делает persist)")
        void doesNotWriteFile() {
            set("name", "Anna");
            assertTrue(new FileStore(tempDir.resolve("data.json").toString()).load().isEmpty());
        }
    }

    @Nested
    @DisplayName("changesData()")
    class ChangesData {

        @ParameterizedTest(name = "SET {0} {1} меняет данные")
        @CsvSource({"name, Anna", "age, 19", "city, Москва", "e, ''", "k, v"})
        void alwaysTrue(String key, String value) {
            assertTrue(new SetCommand(List.of(key, value)).changesData());
        }
    }
}
