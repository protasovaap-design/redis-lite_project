package ru.redislite.storage;

import java.util.HashMap;
import java.util.Map;

/**
 * хранилище "ключ — значение" в оперативной памяти
 */
public class Storage {

    private final Map<String, String> data;
    private final FileStore fileStore;

    public Storage(FileStore fileStore) {
        this.fileStore = fileStore;
        this.data = new HashMap<>(fileStore.load());
    }

    public void set(String key, String value) {
        data.put(key, value);
    }

    public String get(String key) throws KeyNotFoundException {
        if (!data.containsKey(key)) {
            throw new KeyNotFoundException(key);
        }
        return data.get(key);
    }

    public void delete(String key) throws KeyNotFoundException {
        if (!data.containsKey(key)) {
            throw new KeyNotFoundException(key);
        }
        data.remove(key);
    }

    /** копия текущих данных (нужна, чтобы откатить транзакцию) */
    public Map<String, String> snapshot() {
        return new HashMap<>(data);
    }

    /** вернуть данные из копии */
    public void restore(Map<String, String> copy) {
        data.clear();
        data.putAll(copy);
    }

    /** записать данные в файл */
    public void persist() {
        fileStore.save(data);
    }
}