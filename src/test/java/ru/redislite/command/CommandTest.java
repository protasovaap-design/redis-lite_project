package ru.redislite.command;

import org.junit.jupiter.api.DisplayName;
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

@DisplayName("Command – общий родитель команд")
class CommandTest {

    @TempDir
    Path tempDir;

    /** Простейшая команда для проверки родительского класса: возвращает свои аргументы. */
    private static class EchoCommand extends Command {
        EchoCommand(List<String> args) {
            super(args);
        }

        @Override
        public String execute(Storage storage) {
            return String.join(",", args);
        }
    }

    private Storage storage() {
        return new Storage(new FileStore(tempDir.resolve("data.json").toString()));
    }

    @ParameterizedTest(name = "конструктор сохраняет аргументы «{0}»")
    @ValueSource(strings = {"name", "name Anna", "city Москва", "a b c", "key_1 value_1"})
    void constructorStoresArgs(String line) {
        List<String> args = List.of(line.split(" "));
        Command command = new EchoCommand(args);
        assertEquals(args, command.args);
    }

    @Test
    @DisplayName("наследник использует аргументы в execute()")
    void subclassUsesArgs() throws KeyNotFoundException {
        assertEquals("x,y,z", new EchoCommand(List.of("x", "y", "z")).execute(storage()));
    }

    @Test
    @DisplayName("по умолчанию команда меняет данные")
    void changesDataTrueByDefault() {
        assertTrue(new EchoCommand(List.of()).changesData());
    }

    @Test
    @DisplayName("разные команды выполняются через общий тип Command (полиморфизм)")
    void polymorphicExecute() throws KeyNotFoundException {
        Storage storage = storage();
        List<Command> commands = List.of(
                new SetCommand(List.of("name", "Anna")),
                new GetCommand(List.of("name")),
                new DelCommand(List.of("name")));
        StringBuilder answers = new StringBuilder();
        for (Command command : commands) {
            answers.append(command.execute(storage)).append(' ');
        }
        assertEquals("OK Anna OK ", answers.toString());
    }

    @Test
    @DisplayName("аргументы из List.of нельзя изменить")
    void argsAreImmutable() {
        Command command = new EchoCommand(List.of("a"));
        assertThrows(UnsupportedOperationException.class, () -> command.args.add("b"));
    }
}
