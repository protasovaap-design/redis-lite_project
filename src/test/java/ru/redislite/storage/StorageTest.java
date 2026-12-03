package ru.redislite.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Storage – хранилище ключ-значение")
class StorageTest {

    @TempDir
    Path tempDir;

    private Path file;
    private Storage storage;

    @BeforeEach
    void setUp() {
        file = tempDir.resolve("data.json");
        storage = new Storage(new FileStore(file.toString()));
    }

    private Storage restart() {
        return new Storage(new FileStore(file.toString()));
    }

    @Nested
    @DisplayName("конструктор: загрузка данных из файла")
    class Constructor {

        @Test
        @DisplayName("нет файла – хранилище пустое")
        void emptyWhenNoFile() {
            assertTrue(storage.snapshot().isEmpty());
        }

        @Test
        @DisplayName("загружает данные из существующего файла")
        void loadsExistingFile() throws Exception {
            Files.writeString(file, "{\"name\":\"Anna\"}");
            assertEquals("Anna", restart().get("name"));
        }

        @Test
        @DisplayName("загружает все ключи из файла")
        void loadsAllKeys() throws IOException {
            Files.writeString(file, "{\"a\":\"1\",\"b\":\"2\",\"c\":\"3\"}");
            assertEquals(3, restart().snapshot().size());
        }

        @Test
        @DisplayName("загружает русский текст")
        void loadsRussianText() throws Exception {
            Files.writeString(file, "{\"город\":\"Москва\"}");
            assertEquals("Москва", restart().get("город"));
        }

        @Test
        @DisplayName("пустой файл – хранилище пустое")
        void emptyFileGivesEmptyStorage() throws IOException {
            Files.writeString(file, "");
            assertTrue(restart().snapshot().isEmpty());
        }
    }

    @Nested
    @DisplayName("set()")
    class Set {

        @Test
        @DisplayName("записывает новый ключ")
        void savesNewKey() throws KeyNotFoundException {
            storage.set("name", "Anna");
            assertEquals("Anna", storage.get("name"));
        }

        @Test
        @DisplayName("перезаписывает существующее значение")
        void overwritesValue() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.set("name", "Maria");
            assertEquals("Maria", storage.get("name"));
        }

        @Test
        @DisplayName("разрешает пустое значение")
        void allowsEmptyValue() throws KeyNotFoundException {
            storage.set("empty", "");
            assertEquals("", storage.get("empty"));
        }

        @Test
        @DisplayName("разрешает значение с пробелами")
        void allowsSpaces() throws KeyNotFoundException {
            storage.set("text", "hello big world");
            assertEquals("hello big world", storage.get("text"));
        }

        @Test
        @DisplayName("сохраняет русский текст")
        void savesRussianText() throws KeyNotFoundException {
            storage.set("город", "Санкт-Петербург");
            assertEquals("Санкт-Петербург", storage.get("город"));
        }

        @Test
        @DisplayName("сохраняет очень длинное значение (10 000 символов)")
        void savesLongValue() throws KeyNotFoundException {
            String longValue = "x".repeat(10_000);
            storage.set("long", longValue);
            assertEquals(longValue, storage.get("long"));
        }

        @Test
        @DisplayName("хранит 1000 разных ключей")
        void savesManyKeys() throws KeyNotFoundException {
            for (int i = 0; i < 1000; i++) {
                storage.set("key" + i, "value" + i);
            }
            assertEquals(1000, storage.snapshot().size());
            assertEquals("value777", storage.get("key777"));
        }
    }

    @Nested
    @DisplayName("get()")
    class Get {

        @Test
        @DisplayName("возвращает значение существующего ключа")
        void returnsValue() throws KeyNotFoundException {
            storage.set("name", "Anna");
            assertEquals("Anna", storage.get("name"));
        }

        @Test
        @DisplayName("отсутствующий ключ – KeyNotFoundException")
        void missingKeyThrows() {
            assertThrows(KeyNotFoundException.class, () -> storage.get("nope"));
        }

        @Test
        @DisplayName("текст ошибки содержит имя ключа")
        void errorMessageContainsKey() {
            KeyNotFoundException e = assertThrows(KeyNotFoundException.class, () -> storage.get("age"));
            assertEquals("key not found: age", e.getMessage());
        }

        @Test
        @DisplayName("ключи чувствительны к регистру")
        void keysAreCaseSensitive() throws KeyNotFoundException {
            storage.set("name", "Anna");
            assertThrows(KeyNotFoundException.class, () -> storage.get("NAME"));
            assertEquals("Anna", storage.get("name"));
        }

        @Test
        @DisplayName("после удаления ключа – ошибка")
        void afterDeleteThrows() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.delete("name");
            assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
        }

        @Test
        @DisplayName("повторное чтение не меняет данные")
        void readingDoesNotChangeData() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.get("name");
            storage.get("name");
            assertEquals(Map.of("name", "Anna"), storage.snapshot());
        }

        @Test
        @DisplayName("возвращает пустое значение, если оно было записано")
        void returnsEmptyValue() throws KeyNotFoundException {
            storage.set("empty", "");
            assertEquals("", storage.get("empty"));
        }
    }

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("удаляет существующий ключ")
        void removesKey() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.delete("name");
            assertFalse(storage.snapshot().containsKey("name"));
        }

        @Test
        @DisplayName("отсутствующий ключ – KeyNotFoundException")
        void missingKeyThrows() {
            assertThrows(KeyNotFoundException.class, () -> storage.delete("nope"));
        }

        @Test
        @DisplayName("повторное удаление того же ключа – ошибка")
        void secondDeleteThrows() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.delete("name");
            assertThrows(KeyNotFoundException.class, () -> storage.delete("name"));
        }

        @Test
        @DisplayName("не трогает другие ключи")
        void keepsOtherKeys() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.set("city", "Kazan");
            storage.delete("name");
            assertEquals("Kazan", storage.get("city"));
        }

        @Test
        @DisplayName("после удаления ключ можно записать снова")
        void canSetAgainAfterDelete() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.delete("name");
            storage.set("name", "Kate");
            assertEquals("Kate", storage.get("name"));
        }

        @Test
        @DisplayName("удаление из пустого хранилища – ошибка")
        void deleteFromEmptyStorageThrows() {
            assertThrows(KeyNotFoundException.class, () -> storage.delete("any"));
        }
    }

    @Nested
    @DisplayName("snapshot()")
    class Snapshot {

        @Test
        @DisplayName("копия содержит все данные")
        void containsAllData() {
            storage.set("a", "1");
            storage.set("b", "2");
            assertEquals(Map.of("a", "1", "b", "2"), storage.snapshot());
        }

        @Test
        @DisplayName("копия не меняется при изменении хранилища")
        void independentFromLaterChanges() {
            storage.set("name", "Anna");
            Map<String, String> copy = storage.snapshot();
            storage.set("name", "Maria");
            storage.set("city", "Kazan");
            assertEquals(Map.of("name", "Anna"), copy);
        }

        @Test
        @DisplayName("изменение копии не меняет хранилище")
        void changingCopyDoesNotChangeStorage() throws KeyNotFoundException {
            storage.set("name", "Anna");
            Map<String, String> copy = storage.snapshot();
            copy.put("name", "Hacker");
            assertEquals("Anna", storage.get("name"));
        }

        @Test
        @DisplayName("снимок пустого хранилища пустой")
        void emptySnapshot() {
            assertTrue(storage.snapshot().isEmpty());
        }

        @Test
        @DisplayName("каждый вызов создаёт новый объект")
        void eachCallReturnsNewObject() {
            storage.set("a", "1");
            assertNotSame(storage.snapshot(), storage.snapshot());
        }
    }

    @Nested
    @DisplayName("restore()")
    class Restore {

        @Test
        @DisplayName("возвращает старые значения")
        void returnsOldValues() throws KeyNotFoundException {
            storage.set("name", "Anna");
            Map<String, String> copy = storage.snapshot();
            storage.set("name", "Maria");
            storage.restore(copy);
            assertEquals("Anna", storage.get("name"));
        }

        @Test
        @DisplayName("удаляет ключи, добавленные после снимка")
        void removesKeysAddedLater() {
            Map<String, String> copy = storage.snapshot();
            storage.set("city", "Kazan");
            storage.restore(copy);
            assertThrows(KeyNotFoundException.class, () -> storage.get("city"));
        }

        @Test
        @DisplayName("возвращает ключи, удалённые после снимка")
        void returnsDeletedKeys() throws KeyNotFoundException {
            storage.set("name", "Anna");
            Map<String, String> copy = storage.snapshot();
            storage.delete("name");
            storage.restore(copy);
            assertEquals("Anna", storage.get("name"));
        }

        @Test
        @DisplayName("пустой снимок очищает хранилище")
        void emptySnapshotClearsStorage() {
            storage.set("a", "1");
            storage.set("b", "2");
            storage.restore(Map.of());
            assertTrue(storage.snapshot().isEmpty());
        }

        @Test
        @DisplayName("после restore хранилище не связано с переданной копией")
        void storageNotLinkedToCopy() throws KeyNotFoundException {
            Map<String, String> copy = new java.util.HashMap<>(Map.of("name", "Anna"));
            storage.restore(copy);
            copy.put("name", "Changed");
            assertEquals("Anna", storage.get("name"));
        }
    }

    @Nested
    @DisplayName("persist()")
    class Persist {

        @Test
        @DisplayName("создаёт файл с данными")
        void createsFile() {
            storage.set("name", "Anna");
            storage.persist();
            assertTrue(Files.exists(file));
        }

        @Test
        @DisplayName("данные сохраняются после перезапуска")
        void dataSurvivesRestart() throws KeyNotFoundException {
            storage.set("city", "Москва");
            storage.persist();
            assertEquals("Москва", restart().get("city"));
        }

        @Test
        @DisplayName("без persist данные не попадают в файл")
        void withoutPersistNothingSaved() {
            storage.set("city", "Москва");
            assertThrows(KeyNotFoundException.class, () -> restart().get("city"));
        }

        @Test
        @DisplayName("удалённый ключ исчезает из файла")
        void deletedKeyRemovedFromFile() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.persist();
            storage.delete("name");
            storage.persist();
            assertThrows(KeyNotFoundException.class, () -> restart().get("name"));
        }

        @Test
        @DisplayName("повторный вызов записывает новую версию данных")
        void secondPersistOverwrites() throws KeyNotFoundException {
            storage.set("name", "Anna");
            storage.persist();
            storage.set("name", "Kate");
            storage.persist();
            assertEquals("Kate", restart().get("name"));
        }

        @Test
        @DisplayName("пустое хранилище сохраняется как пустой JSON")
        void emptyStorageSavedAsEmptyJson() throws IOException {
            storage.persist();
            assertEquals("{}", Files.readString(file));
        }
    }
}
