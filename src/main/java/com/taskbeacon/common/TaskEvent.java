package com.taskbeacon.common;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public record TaskEvent(String app, String task, String id, String status, long timestamp) {
    public static final String STATUS_COMPLETED = "completed";
    public static final String STATUS_NEEDS_INPUT = "needs_input";

    public static TaskEvent fromJson(String body) {
        JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
        String app = getString(obj, "app", "unknown");
        String task = getString(obj, "task", "");
        String id = getString(obj, "id", "");
        String status = getString(obj, "status", STATUS_COMPLETED);
        if (id.isEmpty()) {
            id = app + "|" + task + "|" + status + "|" + System.nanoTime();
        }
        return new TaskEvent(app, task, id, status, System.currentTimeMillis());
    }

    private static String getString(JsonObject obj, String key, String fallback) {
        JsonElement element = obj.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }
        String value = element.getAsString();
        return value == null || value.isEmpty() ? fallback : value;
    }
}
