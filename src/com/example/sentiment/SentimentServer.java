package com.example.sentiment;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class SentimentServer {

    private static final Set<String> POSITIVE = Set.of(
            "good","great","love","awesome","excellent","happy","amazing","cool","nice","like","wonderful"
    );
    private static final Set<String> NEGATIVE = Set.of(
            "bad","terrible","hate","awful","sad","angry","horrible","worst","poor","dislike","ugly"
    );

    private static final AtomicLong requestsTotal = new AtomicLong(0);
    private static final long startMillis = System.currentTimeMillis();

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(Optional.ofNullable(System.getenv("PORT")).orElse("8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/sentiment", new SentimentHandler());
        server.createContext("/health", new HealthHandler());
        server.createContext("/metrics", new MetricsHandler());

        server.setExecutor(Executors.newFixedThreadPool(8));
        System.out.println("SentimentServer started on port " + port);
        server.start();
    }

    static class SentimentHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            requestsTotal.incrementAndGet();

            Map<String, String> params = queryParams(ex.getRequestURI().getRawQuery());
            String text = params.getOrDefault("text", "");
            String sentiment = analyze(text);

            String body = "{\"sentiment\":\"" + sentiment + "\"}";
            writeJson(ex, 200, body);
        }
    }

    static class HealthHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            writeJson(ex, 200, "{\"status\":\"UP\"}");
        }
    }

    // minimal Prometheus-style metrics endpoint
    static class MetricsHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            long uptimeSec = Duration.ofMillis(System.currentTimeMillis() - startMillis).toSeconds();
            String body =
                    "# HELP sentiment_requests_total Total number of /api/sentiment requests\n" +
                    "# TYPE sentiment_requests_total counter\n" +
                    "sentiment_requests_total " + requestsTotal.get() + "\n" +
                    "# HELP sentiment_uptime_seconds App uptime in seconds\n" +
                    "# TYPE sentiment_uptime_seconds gauge\n" +
                    "sentiment_uptime_seconds " + uptimeSec + "\n";
            ex.getResponseHeaders().set("Content-Type", "text/plain; version=0.0.4");
            ex.sendResponseHeaders(200, body.getBytes(StandardCharsets.UTF_8).length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    private static String analyze(String text) {
        if (text == null || text.isBlank()) return "neutral";
        String[] tokens = text.toLowerCase(Locale.ROOT).split("[^a-zA-Z]+");
        int score = 0;
        for (String t : tokens) {
            if (POSITIVE.contains(t)) score++;
            if (NEGATIVE.contains(t)) score--;
        }
        if (score > 0) return "positive";
        if (score < 0) return "negative";
        return "neutral";
    }

    private static Map<String, String> queryParams(String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return map;
        for (String pair : rawQuery.split("&")) {
            String[] kv = pair.split("=", 2);
            String k = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String v = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(k, v);
        }
        return map;
    }

    private static void writeJson(HttpExchange ex, int code, String body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(code, body.getBytes(StandardCharsets.UTF_8).length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }
    }
}
