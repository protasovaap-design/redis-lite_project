package ru.redislite.storage;

import com.google.gson.JsonSyntaxException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("FileStore – сохранение в JSON-файл")
class FileStoreTest {

    @TempDir
    Path tempDir;

    private FileStore store(String name) {
        return new FileStore(tempDir.resolve(name).toString());
    }

    @Nested
    @DisplayName("save()")
    class Save {

        @Test
        @DisplayName("создаёт файл")
        void createsFile() {
            store("data.json").save(Map.of("name", "Anna"));
            assertTrue(Files.exists(tempDir.resolve("data.json")));
        }

        @Test
        @DisplayName("записывает данные в формате JSON")
        void writesJson() throws IOException {
            store("data.json").save(Map.of("name", "Anna"));
            assertEquals("{\"name\":\"Anna\"}", Files.readString(tempDir.resolve("data.json")));
        }

        @Test
        @DisplayName("пустой словарь записывается как {}")
        void emptyMapWritesBraces() throws IOException {
            store("data.json").save(Map.of());
            assertEquals("{}", Files.readString(tempDir.resolve("data.json")));
        }

        @Test
        @DisplayName("перезаписывает старое содержимое файла")
        void overwritesOldData() {
            FileStore store = store("data.json");
            store.save(Map.of("name", "Anna"));
            store.save(Map.of("city", "Kazan"));
            assertEquals(Map.of("city", "Kazan"), store.load());
        }

        @Test
        @DisplayName("сохраняет русский текст в UTF-8")
        void savesRussianText() {
            FileStore store = store("data.json");
            store.save(Map.of("город", "Москва"));
            assertEquals("Москва", store.load().get("город"));
        }

        @Test
        @DisplayName("сохраняет кавычки и обратный слэш")
        void savesSpecialCharacters() {
            FileStore store = store("data.json");
            store.save(Map.of("text", "он сказал \"привет\" \\ пока"));
            assertEquals("он сказал \"привет\" \\ пока", store.load().get("text"));
        }

        @Test
        @DisplayName("несуществующая папка – ошибка выводится в лог, программа не падает")
        void missingFolderDoesNotThrow() {
            FileStore store = new FileStore(tempDir.resolve("no-such-dir/data.json").toString());
            assertDoesNotThrow(() -> store.save(Map.of("a", "1")));
            assertFalse(Files.exists(tempDir.resolve("no-such-dir/data.json")));
        }
    }

    @Nested
    @DisplayName("load()")
    class Load {

        @Test
        @DisplayName("нет файла – пустой словарь")
        void missingFileGivesEmptyMap() {
            assertTrue(store("no-file.json").load().isEmpty());
        }

        @Test
        @DisplayName("пустой файл – пустой словарь")
        void emptyFileGivesEmptyMap() throws IOException {
            Files.writeString(tempDir.resolve("data.json"), "");
            assertTrue(store("data.json").load().isEmpty());
        }

        @Test
        @DisplayName("возвращает то же, что было сохранено")
        void returnsSavedData() {
            FileStore store = store("data.json");
            Map<String, String> data = new HashMap<>();
            data.put("name", "Anna");
            data.put("city", "Kazan");
            store.save(data);
            assertEquals(data, store.load());
        }

        @Test
        @DisplayName("читает JSON, написанный вручную")
        void readsHandWrittenJson() throws IOException {
            Files.writeString(tempDir.resolve("data.json"), "{ \"a\" : \"1\", \"b\" : \"2\" }");
            assertEquals(Map.of("a", "1", "b", "2"), store("data.json").load());
        }

        @Test
        @DisplayName("читает русский текст")
        void readsRussianText() throws IOException {
            Files.writeString(tempDir.resolve("data.json"), "{\"имя\":\"Анна\"}");
            assertEquals("Анна", store("data.json").load().get("имя"));
        }

        @Test
        @DisplayName("файл с текстом null – пустой словарь")
        void nullJsonGivesEmptyMap() throws IOException {
            Files.writeString(tempDir.resolve("data.json"), "null");
            assertTrue(store("data.json").load().isEmpty());
        }

        @Test
        @DisplayName("повреждённый файл – исключение JsonSyntaxException")
        void corruptedFileThrows() throws IOException {
            Files.writeString(tempDir.resolve("data.json"), "{это не json");
            assertThrows(JsonSyntaxException.class, () -> store("data.json").load());
        }
    }
}
