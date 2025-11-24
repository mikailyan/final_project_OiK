# sentiment-java-se (Variant A)

Минимальное Java SE REST API для определения тональности текста.

## Эндпоинты
- `GET /api/sentiment?text=hello world`
  - ответ: `{"sentiment":"positive|negative|neutral"}`
- `GET /health` — простая проверка живости
- `GET /metrics` — базовые метрики в формате Prometheus (counter + uptime)

## Локальный запуск без Docker
Нужен JDK 17:
```bash
javac -d out src/com/example/sentiment/SentimentServer.java
java -cp out com.example.sentiment.SentimentServer
```

## Сборка Docker-образа
```bash
docker build -t sentiment-java-se:1.0 .
docker run -p 8080:8080 sentiment-java-se:1.0
```

Проверка:
- http://localhost:8080/api/sentiment?text=i+love+it
- http://localhost:8080/metrics
