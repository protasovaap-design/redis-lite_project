package ru.redislite.storage;

/**
 * Ошибка: ключа нет в хранилище.
 */
public class KeyNotFoundException extends Exception {

    public KeyNotFoundException(String key) {
        super("key not found: " + key);
    }
}
