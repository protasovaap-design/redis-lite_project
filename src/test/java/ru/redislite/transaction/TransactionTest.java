package ru.redislite.transaction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.redislite.command.CommandParser;
import ru.redislite.storage.FileStore;
import ru.redislite.storage.KeyNotFoundException;
import ru.redislite.storage.Storage;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Transaction – транзакции")
class TransactionTest {

    @TempDir
    Path tempDir;

    private Path file;
    private Storage storage;
    private final CommandParser parser = new CommandParser();
    private final Transaction transaction = new Transaction();

    @BeforeEach
    void setUp() {
        file = tempDir.resolve("data.json");
        storage = new Storage(new FileStore(file.toString()));
    }

    private void add(String line) {
        transaction.add(parser.parse(line));
    }

    private Storage restart() {
        return new Storage(new FileStore(file.toString()));
    }

    @Nested
    @DisplayName("isActive()")
    class IsActive {

        @Test
        @DisplayName("новая транзакция не активна")
        void falseInitially() {
            assertFalse(transaction.isActive());
        }

        @Test
        @DisplayName("после BEGIN активна")
        void trueAfterBegin() {
            transaction.begin();
            assertTrue(transaction.isActive());
        }

        @Test
        @DisplayName("после COMMIT не активна")
        void falseAfterCommit() throws KeyNotFoundException {
            transaction.begin();
            transaction.commit(storage);
            assertFalse(transaction.isActive());
        }

        @Test
        @DisplayName("после ROLLBACK не активна")
        void falseAfterRollback() {
            transaction.begin();
            transaction.rollback();
            assertFalse(transaction.isActive());
        }

        @Test
        @DisplayName("после неудачного COMMIT не активна")
        void falseAfterFailedCommit() {
            transaction.begin();
            add("DEL nothing");
            assertThrows(KeyNotFoundException.class, () -> transaction.commit(storage));
            assertFalse(transaction.isActive());
        }
    }

    @Nested
    @DisplayName("begin()")
    class Begin {

        @Test
        @DisplayName("открывает транзакцию")
        void opensTransaction() {
            transaction.begin();
            assertTrue(transaction.isActive());
        }

        @Test
        @DisplayName("повторный BEGIN – IllegalStateException")
        void secondBeginThrows() {
            transaction.begin();
            assertThrows(IllegalStateException.class, transaction::begin);
        }

        @Test
        @DisplayName("текст ошибки повторного BEGIN")
        void secondBeginMessage() {
            transaction.begin();
            IllegalStateException e = assertThrows(IllegalStateException.class, transaction::begin);
            assertEquals("transaction already started", e.getMessage());
        }

        @Test
        @DisplayName("после COMMIT можно начать новую транзакцию")
        void canBeginAfterCommit() throws KeyNotFoundException {
            transaction.begin();
            transaction.commit(storage);
            transaction.begin();
            assertTrue(transaction.isActive());
        }

        @Test
        @DisplayName("после ROLLBACK можно начать новую транзакцию")
        void canBeginAfterRollback() {
            transaction.begin();
            transaction.rollback();
            transaction.begin();
            assertTrue(transaction.isActive());
        }

        @Test
        @DisplayName("BEGIN не меняет данные хранилища")
        void doesNotChangeStorage() {
            storage.set("name", "Anna");
            transaction.begin();
            assertEquals(Map.of("name", "Anna"), storage.snapshot());
        }
    }

    @Nested
    @DisplayName("add()")
    class Add {

        @Test
        @DisplayName("команда в очереди не выполняется до COMMIT")
        void queuedCommandNotApplied() {
            transaction.begin();
            add("SET name Anna");
            assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
        }

        @Test
        @DisplayName("команды выполняются в порядке добавления")
        void keepsOrder() throws KeyNotFoundException {
            transaction.begin();
            add("SET name Anna");
            add("SET name Kate");
            transaction.commit(storage);
            assertEquals("Kate", storage.get("name"));
        }

        @Test
        @DisplayName("в очередь помещается 100 команд")
        void manyCommands() throws KeyNotFoundException {
            transaction.begin();
            for (int i = 0; i < 100; i++) {
                add("SET key" + i + " " + i);
            }
            transaction.commit(storage);
            assertEquals(100, storage.snapshot().size());
        }

        @Test
        @DisplayName("SET и DEL одного ключа в одной транзакции")
        void setThenDelSameKey() throws KeyNotFoundException {
            transaction.begin();
            add("SET temp 1");
            add("DEL temp");
            transaction.commit(storage);
            assertTrue(storage.snapshot().isEmpty());
        }

        @Test
        @DisplayName("команды, добавленные без BEGIN, не выполнятся: COMMIT даёт ошибку")
        void addWithoutBeginThenCommitThrows() {
            add("SET name Anna");
            assertThrows(IllegalStateException.class, () -> transaction.commit(storage));
            assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
        }
    }

    @Nested
    @DisplayName("commit()")
    class Commit {

        @Test
        @DisplayName("выполняет все команды очереди")
        void appliesAllCommands() throws KeyNotFoundException {
            transaction.begin();
            add("SET name Anna");
            add("SET city Kazan");
            transaction.commit(storage);
            assertEquals("Anna", storage.get("name"));
            assertEquals("Kazan", storage.get("city"));
        }

        @Test
        @DisplayName("возвращает OK")
        void returnsOk() throws KeyNotFoundException {
            transaction.begin();
            add("SET name Anna");
            assertEquals("OK", transaction.commit(storage));
        }

        @Test
        @DisplayName("пустая транзакция – OK")
        void emptyTransactionOk() throws KeyNotFoundException {
            transaction.begin();
            assertEquals("OK", transaction.commit(storage));
        }

        @Test
        @DisplayName("COMMIT без BEGIN – IllegalStateException")
        void withoutBeginThrows() {
            IllegalStateException e =
                    assertThrows(IllegalStateException.class, () -> transaction.commit(storage));
            assertEquals("COMMIT without BEGIN", e.getMessage());
        }

        @Test
        @DisplayName("ошибка одной команды отменяет все («всё или ничего»)")
        void errorCancelsEverything() {
            transaction.begin();
            add("SET name Anna");
            add("DEL city");
            assertThrows(KeyNotFoundException.class, () -> transaction.commit(storage));
            assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
        }

        @Test
        @DisplayName("при ошибке старые значения сохраняются")
        void errorKeepsOldValues() throws KeyNotFoundException {
            storage.set("name", "Anna");
            transaction.begin();
            add("SET name Maria");
            add("DEL city");
            assertThrows(KeyNotFoundException.class, () -> transaction.commit(storage));
            assertEquals("Anna", storage.get("name"));
        }

        @Test
        @DisplayName("успешный COMMIT записывает данные в файл")
        void savesToFile() throws KeyNotFoundException {
            transaction.begin();
            add("SET name Anna");
            transaction.commit(storage);
            assertEquals("Anna", restart().get("name"));
        }

        @Test
        @DisplayName("неудачный COMMIT ничего не записывает в файл")
        void failedCommitDoesNotSave() {
            transaction.begin();
            add("SET name Anna");
            add("DEL city");
            assertThrows(KeyNotFoundException.class, () -> transaction.commit(storage));
            assertThrows(KeyNotFoundException.class, () -> restart().get("name"));
        }

        @Test
        @DisplayName("после COMMIT очередь очищается")
        void queueClearedAfterCommit() throws KeyNotFoundException {
            transaction.begin();
            add("SET counter 1");
            transaction.commit(storage);
            storage.set("counter", "2");
            transaction.begin();
            transaction.commit(storage);
            assertEquals("2", storage.get("counter"));
        }
    }

    @Nested
    @DisplayName("rollback()")
    class Rollback {

        @Test
        @DisplayName("отменяет команды очереди")
        void discardsQueue() throws KeyNotFoundException {
            transaction.begin();
            add("SET name Anna");
            transaction.rollback();
            transaction.begin();
            transaction.commit(storage);
            assertThrows(KeyNotFoundException.class, () -> storage.get("name"));
        }

        @Test
        @DisplayName("закрывает транзакцию")
        void closesTransaction() {
            transaction.begin();
            transaction.rollback();
            assertFalse(transaction.isActive());
        }

        @Test
        @DisplayName("ROLLBACK без BEGIN – IllegalStateException")
        void withoutBeginThrows() {
            assertThrows(IllegalStateException.class, transaction::rollback);
        }

        @Test
        @DisplayName("текст ошибки ROLLBACK без BEGIN")
        void withoutBeginMessage() {
            IllegalStateException e = assertThrows(IllegalStateException.class, transaction::rollback);
            assertEquals("ROLLBACK without BEGIN", e.getMessage());
        }

        @Test
        @DisplayName("не меняет данные хранилища")
        void storageUnchanged() {
            storage.set("name", "Anna");
            transaction.begin();
            add("DEL name");
            transaction.rollback();
            assertEquals(Map.of("name", "Anna"), storage.snapshot());
        }

        @Test
        @DisplayName("повторный ROLLBACK – ошибка")
        void secondRollbackThrows() {
            transaction.begin();
            transaction.rollback();
            assertThrows(IllegalStateException.class, transaction::rollback);
        }
    }
}
