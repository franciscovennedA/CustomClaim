package com.venned.customclaim.config;


import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.representer.Representer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class YamlConfig {
    private final Path path;
    public Map<String, Object> values = new LinkedHashMap<>();
    private final Yaml yaml;

    public YamlConfig(Path path) {
        this.path = path;

        LoaderOptions loaderOptions = new LoaderOptions();
        DumperOptions dumperOptions = new DumperOptions();
        dumperOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        dumperOptions.setPrettyFlow(true);

        Representer representer = new Representer(dumperOptions);
        yaml = new Yaml(new SafeConstructor(loaderOptions), representer, dumperOptions);
    }

    @SuppressWarnings("unchecked")
    public void load() {
        try {
            if (!Files.exists(path)) {
                save();
                System.out.println("[CustomExpedition] Config creada por defecto.");
            } else {
                try (InputStream in = Files.newInputStream(path)) {
                    Object data = yaml.load(in);
                    if (data instanceof Map<?, ?> map) {
                        values = (Map<String, Object>) map;
                    }
                    System.out.println("[CustomExpedition] Config loaded.");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void save() {
        try (OutputStreamWriter writer = new OutputStreamWriter(Files.newOutputStream(path))) {
            yaml.dump(values, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }



    @SuppressWarnings("unchecked")
    public List<Map<?, ?>> getMapList(String path) {
        Object value = getObject(path);
        if (value instanceof List<?> list) {
            List<Map<?, ?>> result = new ArrayList<>();
            for (Object obj : list) {
                if (obj instanceof Map<?, ?> map) {
                    result.add(map);
                }
            }
            return result;
        }
        return new ArrayList<>();
    }

    public Object getObject(String path) {
        String[] keys = path.split("\\.");
        Object current = values;
        for (String key : keys) {
            if (!(current instanceof Map<?, ?> map)) return null;
            Object next = map.get(key);
            if (next == null) {
                try {
                    int intKey = Integer.parseInt(key);
                    next = map.get(intKey);
                } catch (NumberFormatException ignored) {}
            }
            if (next == null) return null;
            current = next;
        }
        return current;
    }

    public long getLong(String path) {
        return getLong(path, 0L);
    }

    public long getLong(String path, long def) {
        Object value = getObject(path);
        if (value instanceof Number num) return num.longValue();
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ignored) {}
        return def;
    }

    @SuppressWarnings("unchecked")
    public YamlSection getConfigurationSection(String path) {
        Object value = getObject(path);
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> fixed = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                fixed.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return new YamlSection(fixed);
        }
        return null;
    }

    public String getString(String path) {
        Object value = getObject(path);
        return value != null ? String.valueOf(value) : null;
    }

    public String getString(String path, String def) {
        String value = getString(path);
        return value != null ? value : def;
    }

    public int getInt(String path) {
        return getInt(path, 0);
    }

    public int getInt(String path, int def) {
        Object value = getObject(path);
        if (value instanceof Number num) return num.intValue();
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ignored) {}
        return def;
    }

    public double getDouble(String path, double def) {
        Object value = getObject(path);
        if (value instanceof Number num) return num.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ignored) {}
        return def;
    }

    public boolean getBoolean(String path, boolean def) {
        Object value = getObject(path);
        if (value instanceof Boolean b) return b;
        try {
            return Boolean.parseBoolean(String.valueOf(value));
        } catch (Exception ignored) {}
        return def;
    }

    @SuppressWarnings("unchecked")
    public List<String> getStringList(String path) {
        Object value = getObject(path);
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object o : list) result.add(String.valueOf(o));
            return result;
        }
        return new ArrayList<>();
    }

    public boolean contains(String path) {
        return getObject(path) != null;
    }

    @SuppressWarnings("unchecked")
    public void set(String path, Object value) {
        String[] keys = path.split("\\.");
        Map<String, Object> current = values;

        for (int i = 0; i < keys.length - 1; i++) {
            Object next = current.get(keys[i]);

            if (!(next instanceof Map)) {
                next = new LinkedHashMap<>();
                current.put(keys[i], next);
            }

            current = (Map<String, Object>) next;
        }

        String lastKey = keys[keys.length - 1];

        if (value == null) {
            current.remove(lastKey);

            try {
                current.remove(Integer.parseInt(lastKey));
            } catch (NumberFormatException ignored) {}
        } else {
            current.put(lastKey, value);
        }
    }


}