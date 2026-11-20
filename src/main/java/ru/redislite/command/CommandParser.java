package ru.redislite.command;

import java.util.List;

/**
 * Превращает строку от клиента в объект команды (паттерн Factory Method).
 */
public class CommandParser {

    public Command parse(String line) {
        // split с лимитом 3: значение у SET может содержать пробелы
        String[] parts = line.trim().split(" ", 3);
        String name = parts[0].toUpperCase();

        return switch (name) {
            case "SET" -> {
                checkArgs(parts, 3, "SET key value");
                yield new SetCommand(List.of(parts[1], unquote(parts[2])));
            }
            case "GET" -> {
                checkArgs(parts, 2, "GET key");
                yield new GetCommand(List.of(parts[1]));
            }
            case "DEL" -> {
                checkArgs(parts, 2, "DEL key");
                yield new DelCommand(List.of(parts[1]));
            }
            default -> throw new IllegalArgumentException("unknown command: " + parts[0]);
        };
    }

    private void checkArgs(String[] parts, int count, String usage) {
        if (parts.length != count) {
            throw new IllegalArgumentException("wrong arguments, use: " + usage);
        }
    }

    /** "" превращаем в пустую строку, чтобы можно было сохранить пустое значение. */
    private String unquote(String value) {
        if (value.equals("\"\"")) {
            return "";
        }
        return value;
    }
}
