package com.taskbeacon.common;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class BeaconServer {
    private final EventQueue queue;
    private HttpServer server;
    private int boundPort = -1;

    public BeaconServer(EventQueue queue) {
        this.queue = queue;
    }

    public void start(int port, String token) throws IOException {
        stop();
        HttpServer httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        httpServer.createContext("/notify", exchange -> handleNotify(exchange, token));
        httpServer.createContext("/health", this::handleHealth);
        httpServer.setExecutor(null);
        httpServer.start();
        server = httpServer;
        boundPort = httpServer.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        boundPort = -1;
    }

    public boolean isRunning() {
        return server != null;
    }

    public int getBoundPort() {
        return boundPort;
    }

    private void handleNotify(HttpExchange exchange, String token) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                respond(exchange, 405, "{\"ok\":false,\"error\":\"method not allowed\"}");
                return;
            }
            if (token != null && !token.isEmpty() && !token.equals(exchange.getRequestHeaders().getFirst("X-TaskBeacon-Token"))) {
                respond(exchange, 401, "{\"ok\":false,\"error\":\"unauthorized\"}");
                return;
            }
            try {
                String body = readBody(exchange.getRequestBody());
                TaskEvent event = TaskEvent.fromJson(body);
                boolean accepted = queue.enqueue(event);
                respond(exchange, accepted ? 200 : 202, "{\"ok\":true,\"queued\":" + accepted + "}");
            } catch (Exception e) {
                respond(exchange, 400, "{\"ok\":false,\"error\":\"invalid json\"}");
            }
        } finally {
            exchange.close();
        }
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        respond(exchange, 200, "{\"ok\":true,\"pending\":" + queue.pendingSize() + "}");
        exchange.close();
    }

    private static String readBody(InputStream stream) throws IOException {
        return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
