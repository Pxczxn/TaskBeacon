package com.taskbeacon.common;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public final class BeaconServerTest {
    public static void main(String[] args) throws Exception {
        EventQueue queue = new EventQueue();
        BeaconServer server = new BeaconServer(queue);
        int port = 18999;
        String token = "test-token";
        server.start(port, token);

        HttpClient client = HttpClient.newHttpClient();
        String body = "{\"app\":\"Cursor\",\"task\":\"series 重构\",\"id\":\"evt-1\"}";

        HttpRequest noToken = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/notify"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> denied = client.send(noToken, HttpResponse.BodyHandlers.ofString());
        check(denied.statusCode() == 401, "missing token should be rejected");

        HttpRequest authorized = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/notify"))
                .header("Content-Type", "application/json")
                .header("X-TaskBeacon-Token", token)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> accepted = client.send(authorized, HttpResponse.BodyHandlers.ofString());
        check(accepted.statusCode() == 200, "authorized event should be accepted");

        HttpResponse<String> duplicate = client.send(authorized, HttpResponse.BodyHandlers.ofString());
        check(duplicate.statusCode() == 202, "duplicate event id should be deduplicated");

        HttpRequest health = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/health"))
                .GET()
                .build();
        HttpResponse<String> healthResponse = client.send(health, HttpResponse.BodyHandlers.ofString());
        JsonObject healthJson = JsonParser.parseString(healthResponse.body()).getAsJsonObject();
        check(healthJson.get("ok").getAsBoolean(), "health ok");
        check(healthJson.get("pending").getAsInt() == 1, "queue should hold exactly one event");

        var events = queue.drain();
        check(events.size() == 1, "drained event count");
        check("Cursor".equals(events.get(0).app()), "app field parsed");
        check("series 重构".equals(events.get(0).task()), "utf-8 task field parsed");
        check("evt-1".equals(events.get(0).id()), "id field parsed");

        HttpRequest badJson = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/notify"))
                .header("X-TaskBeacon-Token", token)
                .POST(HttpRequest.BodyPublishers.ofString("{not json"))
                .build();
        HttpResponse<String> invalid = client.send(badJson, HttpResponse.BodyHandlers.ofString());
        check(invalid.statusCode() == 400, "invalid json should be rejected");

        server.stop();
        System.out.println("ALL COMMON TESTS PASSED");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        System.out.println("PASS: " + message);
    }
}
