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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("CommandParser – разбор строки в команду")
class CommandParserTest {

    @TempDir
    Path tempDir;

    private final CommandParser parser = new CommandParser();
    private Storage storage;

    @BeforeEach
    void setUp() {
        storage = new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    @Nested
    @DisplayName("parse(): правильные команды")
    class ValidCommands {

        @Test
        @DisplayName("SET → SetCommand")
        void parsesSet() {
            assertInstanceOf(SetCommand.class, parser.parse("SET name Anna"));
        }

        @Test
        @DisplayName("GET → GetCommand")
        void parsesGet() {
            assertInstanceOf(GetCommand.class, parser.parse("GET name"));
        }

        @Test
        @DisplayName("DEL → DelCommand")
        void parsesDel() {
            assertInstanceOf(DelCommand.class, parser.parse("DEL name"));
        }

        @ParameterizedTest(name = "регистр не важен: «{0}»")
        @ValueSource(strings = {"get name", "Get name", "gEt name"})
        void caseInsensitive(String line) {
            assertInstanceOf(GetCommand.class, parser.parse(line));
        }

        @Test
        @DisplayName("пробелы по краям строки игнорируются")
        void trimsSpaces() {
            assertInstanceOf(GetCommand.class, parser.parse("   GET name   "));
        }

        @Test
        @DisplayName("значение SET может содержать пробелы")
        void setValueWithSpaces() throws KeyNotFoundException {
            parser.parse("SET text hello big world").execute(storage);
            assertEquals("hello big world", storage.get("text"));
        }

        @Test
        @DisplayName("\"\" в SET даёт пустое значение")
        void quotesGiveEmptyValue() throws KeyNotFoundException {
            parser.parse("SET empty \"\"").execute(storage);
            assertEquals("", storage.get("empty"));
        }

        @Test
        @DisplayName("ключ и значение передаются в команду правильно")
        void keyAndValuePassed() throws KeyNotFoundException {
            parser.parse("SET city Москва").execute(storage);
            assertEquals("Москва", storage.get("city"));
        }
    }

    @Nested
    @DisplayName("parse(): ошибки")
    class Errors {

        @Test
        @DisplayName("неизвестная команда – IllegalArgumentException")
        void unknownCommand() {
            assertThrows(IllegalArgumentException.class, () -> parser.parse("HELLO"));
        }

        @Test
        @DisplayName("текст ошибки содержит имя неизвестной команды")
        void unknownCommandMessage() {
            IllegalArgumentException e =
                    assertThrows(IllegalArgumentException.class, () -> parser.parse("HELLO world"));
            assertTrue(e.getMessage().contains("HELLO"));
        }

        @Test
        @DisplayName("пустая строка – ошибка")
        void emptyLine() {
            assertThrows(IllegalArgumentException.class, () -> parser.parse(""));
        }

        @Test
        @DisplayName("GET без ключа – ошибка с подсказкой")
        void getWithoutKey() {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> parser.parse("GET"));
            assertEquals("wrong arguments, use: GET key", e.getMessage());
        }

        @Test
        @DisplayName("SET без значения – ошибка")
        void setWithoutValue() {
            assertThrows(IllegalArgumentException.class, () -> parser.parse("SET name"));
        }

        @Test
        @DisplayName("DEL с двумя ключами – ошибка")
        void delWithTwoKeys() {
            assertThrows(IllegalArgumentException.class, () -> parser.parse("DEL name city"));
        }

        @Test
        @DisplayName("GET с лишним словом – ошибка")
        void getWithExtraWord() {
            assertThrows(IllegalArgumentException.class, () -> parser.parse("GET name city"));
        }
    }
}
