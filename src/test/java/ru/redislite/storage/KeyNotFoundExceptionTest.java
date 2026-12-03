package ru.redislite.storage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("KeyNotFoundException – ошибка «ключ не найден»")
class KeyNotFoundExceptionTest {

    @ParameterizedTest(name = "сообщение для ключа «{0}»")
    @ValueSource(strings = {"name", "age", "город", "user_1", "a"})
    void messageContainsKey(String key) {
        assertEquals("key not found: " + key, new KeyNotFoundException(key).getMessage());
    }

    @Test
    @DisplayName("это проверяемое исключение (наследник Exception, не RuntimeException)")
    void isCheckedException() {
        Object e = new KeyNotFoundException("x");
        assertTrue(e instanceof Exception);
        assertFalse(e instanceof RuntimeException);
    }

    @Test
    @DisplayName("можно выбросить и поймать")
    void canBeThrownAndCaught() {
        KeyNotFoundException e = assertThrows(KeyNotFoundException.class, () -> {
            throw new KeyNotFoundException("city");
        });
        assertEquals("key not found: city", e.getMessage());
    }
}
