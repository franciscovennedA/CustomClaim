package com.venned.customclaim.config;


import com.google.gson.*;

import java.util.*;

public class YamlSection {
    private final Map<String, Object> section;

    public YamlSection(Map<String, Object> section) {
        this.section = section != null ? section : new LinkedHashMap<>();
    }

    public Set<String> getKeys(boolean deep) {
        return section.keySet();
    }

    @SuppressWarnings("unchecked")
    public YamlSection getConfigurationSection(String key) {
        Object obj = section.get(key);

        if (obj instanceof Map<?, ?> map) {
            return new YamlSection((Map<String, Object>) map);
        }

        return null;
    }

    public void set(String key, Object value) {
        if (value == null) {
            section.remove(key);
        } else {
            section.put(key, value);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getValues(boolean deep) {
        if (!deep) return new LinkedHashMap<>(section);

        Map<String, Object> deepMap = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : section.entrySet()) {
            if (entry.getValue() instanceof Map<?, ?> map) {
                deepMap.put(entry.getKey(), new YamlSection((Map<String, Object>) map).getValues(true));
            } else {
                deepMap.put(entry.getKey(), entry.getValue());
            }
        }
        return deepMap;
    }

    public String getString(String key, String def) {
        Object value = section.get(key);
        return value != null ? String.valueOf(value) : def;
    }


    public boolean isConfigurationSection(String key) {
        Object obj = section.get(key);
        return obj instanceof Map;
    }


    public double getDouble(String key, double def) {
        Object value = section.get(key);
        if (value instanceof Number num) return num.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ignored) {}
        return def;
    }


    @SuppressWarnings("unchecked")
    public List<String> getStringList(String key) {
        Object value = section.get(key);
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object o : list) {
                result.add(String.valueOf(o));
            }
            return result;
        }
        return new ArrayList<>();
    }


    public int getInt(String key, int def) {
        Object value = section.get(key);
        if (value instanceof Number num) return num.intValue();
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ignored) {}
        return def;
    }

    public boolean contains(String key) {
        return section.containsKey(key);
    }



    private static JsonElement toJson(Object obj) {
        if (obj == null) {
            return JsonNull.INSTANCE;
        }

        if (obj instanceof Map<?, ?> map) {
            JsonObject json = new JsonObject();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                json.add(String.valueOf(entry.getKey()), toJson(entry.getValue()));
            }
            return json;
        }

        if (obj instanceof List<?> list) {
            JsonArray array = new JsonArray();
            for (Object o : list) {
                array.add(toJson(o));
            }
            return array;
        }

        if (obj instanceof Number n) {
            return new JsonPrimitive(n);
        }

        if (obj instanceof Boolean b) {
            return new JsonPrimitive(b);
        }

        return new JsonPrimitive(String.valueOf(obj));
    }

    public boolean getBoolean(String key, boolean def) {
        Object value = section.get(key);
        if (value instanceof Boolean b) return b;
        if (value instanceof String s) return Boolean.parseBoolean(s);
        return def;
    }

    public float getFloat(String key, float def) {
        Object value = section.get(key);
        if (value instanceof Number num) return num.floatValue();
        try {
            return Float.parseFloat(String.valueOf(value));
        } catch (Exception ignored) {}
        return def;
    }


}