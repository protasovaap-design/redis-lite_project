package ru.redislite.storage;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * сохраняет данные в JSON-файл и загружает их обратно
 */
public class FileStore {

    private final Path path;
    private final Gson gson = new Gson();

    public FileStore(String path) {
        this.path = Path.of(path);
    }

    public void save(Map<String, String> data) {
        try {
            Files.writeString(path, gson.toJson(data), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("[ERROR] cannot save file: " + e.getMessage());
        }
    }

    public Map<String, String> load() {
        if (!Files.exists(path)) {
            return new HashMap<>();
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            Type type = new TypeToken<HashMap<String, String>>() { }.getType();
            Map<String, String> data = gson.fromJson(json, type);
            return data != null ? data : new HashMap<>();
        } catch (IOException e) {
            System.out.println("[ERROR] cannot read file: " + e.getMessage());
            return new HashMap<>();
        }
    }
}
