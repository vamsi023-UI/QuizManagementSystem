import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Lightweight web server for the Quiz Arena demo.
 * Uses only the JDK's built-in com.sun.net.httpserver.HttpServer - no frameworks.
 *
 * It serves the files in the web/ folder and exposes two Java-powered API endpoints:
 *   POST /api/generate  (topic, difficulty)      -> generates a quiz from QuestionBank
 *   POST /api/submit    (quizId, student, answers) -> evaluates answers and returns a QuizResult
 *
 * Run from the project root:
 *   java -cp out QuizArenaServer
 *
 * Port selection (the server always binds to 0.0.0.0 so hosts like Render can reach it):
 *   1. Command-line argument, e.g. "java -cp out QuizArenaServer 8081"
 *   2. PORT environment variable (used by Render and other cloud platforms)
 *   3. Default 8080 for local development
 */
public class QuizArenaServer {

    private static final String BIND_HOST = "0.0.0.0";
    private static final int DEFAULT_PORT = 8080;
    private static final int MAX_BODY_BYTES = 32 * 1024;

    private static final Map<String, String> STATIC_FILES = new HashMap<>();
    static {
        STATIC_FILES.put("/", "index.html");
        STATIC_FILES.put("/index.html", "index.html");
        STATIC_FILES.put("/styles.css", "styles.css");
        STATIC_FILES.put("/app.js", "app.js");
        STATIC_FILES.put("/favicon.svg", "favicon.svg");
    }

    private final QuizManager quizManager = new QuizManager();
    private final Path webDirectory;

    public QuizArenaServer(Path webDirectory) {
        this.webDirectory = webDirectory.toAbsolutePath().normalize();
    }

    public static void main(String[] args) {
        int port;
        try {
            port = resolvePort(args);
        } catch (IllegalArgumentException e) {
            System.out.println("ERROR: " + e.getMessage());
            return;
        }

        Path webDirectory = Paths.get("web").toAbsolutePath().normalize();
        if (!Files.isRegularFile(webDirectory.resolve("index.html"))) {
            System.out.println("ERROR: web/index.html was not found.");
            System.out.println("Run this command from the QuizManagementSystem project folder:");
            System.out.println("  java -cp out QuizArenaServer");
            return;
        }

        HttpServer server;
        try {
            // Bind to 0.0.0.0 so the server is reachable through Render's router (and locally via localhost).
            server = HttpServer.create(new InetSocketAddress(BIND_HOST, port), 0);
        } catch (IOException e) {
            System.out.println("ERROR: Could not start the server on " + BIND_HOST + ":" + port + ". " + e.getMessage());
            System.out.println("Try another port, for example: java -cp out QuizArenaServer " + (port + 1));
            return;
        }

        QuizArenaServer app = new QuizArenaServer(webDirectory);
        server.createContext("/", app::handleRequest);
        // One worker thread keeps the in-memory DataStore simple and thread-safe for a local demo.
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();

        System.out.println("==================================================");
        System.out.println("   QUIZ ARENA is running!");
        System.out.println("   Listening on: http://" + BIND_HOST + ":" + port);
        System.out.println("   Local URL:    http://localhost:" + port);
        System.out.println("   Press Ctrl+C to stop the server.");
        System.out.println("==================================================");
    }

    // Port precedence: command-line argument > PORT environment variable > default 8080.
    private static int resolvePort(String[] args) {
        if (args.length > 0) {
            return parsePort(args[0], "command-line argument");
        }
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            return parsePort(envPort, "PORT environment variable");
        }
        return DEFAULT_PORT;
    }

    private static int parsePort(String rawValue, String source) {
        int port;
        try {
            port = Integer.parseInt(rawValue.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid port from " + source + ": '" + rawValue + "'. Provide a number such as 8080.");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException(
                    "Port from " + source + " must be between 1 and 65535 (got " + port + ").");
        }
        return port;
    }

    // ------------------------------------------------------------------
    // Request routing
    // ------------------------------------------------------------------

    private void handleRequest(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if ("/api/generate".equals(path)) {
                if (!"POST".equalsIgnoreCase(method)) {
                    sendError(exchange, 405, "Use POST for /api/generate.");
                    return;
                }
                handleGenerate(exchange);
            } else if ("/api/submit".equals(path)) {
                if (!"POST".equalsIgnoreCase(method)) {
                    sendError(exchange, 405, "Use POST for /api/submit.");
                    return;
                }
                handleSubmit(exchange);
            } else if ("/api/health".equals(path)) {
                sendJson(exchange, 200, "{\"status\":\"ok\"}");
            } else if ("GET".equalsIgnoreCase(method)) {
                serveStatic(exchange, path);
            } else {
                sendError(exchange, 405, "Method not allowed.");
            }
        } catch (InvalidQuizException e) {
            sendError(exchange, 400, e.getMessage());
        } catch (Exception e) {
            sendError(exchange, 500, "Unexpected server error: " + e.getMessage());
        } finally {
            exchange.close();
        }
    }

    // ------------------------------------------------------------------
    // API: generate a quiz
    // ------------------------------------------------------------------

    private void handleGenerate(HttpExchange exchange) throws IOException, InvalidQuizException {
        Map<String, String> params = parseForm(readBody(exchange));
        Topic topic = Topic.fromKey(requireParam(params, "topic"));
        Difficulty difficulty = Difficulty.fromKey(requireParam(params, "difficulty"));

        Quiz quiz = quizManager.createGeneratedQuiz(topic, difficulty);

        StringBuilder json = new StringBuilder();
        json.append("{\"quizId\":").append(jsonString(quiz.getQuizId()));
        json.append(",\"topicId\":").append(jsonString(topic.getKey()));
        json.append(",\"topic\":").append(jsonString(topic.getLabel()));
        json.append(",\"difficultyId\":").append(jsonString(difficulty.getKey()));
        json.append(",\"difficulty\":").append(jsonString(difficulty.getLabel()));
        json.append(",\"timeLimitSeconds\":").append(quiz.getTimeLimitSeconds());
        json.append(",\"questionCount\":").append(quiz.getQuestionCount());
        json.append(",\"questions\":[");

        List<Question> questions = quiz.getQuestions();
        for (int i = 0; i < questions.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            Question question = questions.get(i);
            json.append("{\"text\":").append(jsonString(question.getQuestionText()));
            json.append(",\"options\":[");
            for (int option = 1; option <= Question.OPTION_COUNT; option++) {
                if (option > 1) {
                    json.append(',');
                }
                json.append(jsonString(question.getOption(option)));
            }
            json.append("]}");
        }
        json.append("]}");

        sendJson(exchange, 200, json.toString());
    }

    // ------------------------------------------------------------------
    // API: submit answers and receive the evaluated result
    // ------------------------------------------------------------------

    private void handleSubmit(HttpExchange exchange) throws IOException, InvalidQuizException {
        Map<String, String> params = parseForm(readBody(exchange));
        String quizId = requireParam(params, "quizId");
        String studentName = requireParam(params, "student");
        List<Integer> answers = parseAnswers(params.get("answers"));

        Quiz quiz = quizManager.getQuiz(quizId);
        QuizResult result = quizManager.submitGeneratedQuiz(quizId, studentName, answers);

        Topic topic = quiz.getTopic();
        Difficulty difficulty = quiz.getDifficulty();

        StringBuilder json = new StringBuilder();
        json.append("{\"resultId\":").append(result.getResultId());
        json.append(",\"studentName\":").append(jsonString(result.getStudentName()));
        json.append(",\"topicId\":").append(jsonString(topic.getKey()));
        json.append(",\"topic\":").append(jsonString(topic.getLabel()));
        json.append(",\"difficultyId\":").append(jsonString(difficulty.getKey()));
        json.append(",\"difficulty\":").append(jsonString(difficulty.getLabel()));
        json.append(",\"score\":").append(result.getCorrectAnswers());
        json.append(",\"total\":").append(result.getTotalQuestions());
        json.append(",\"wrong\":").append(result.getWrongAnswers());
        json.append(",\"percentage\":").append(result.getPercentage());
        json.append(",\"grade\":").append(jsonString(result.getGrade().name()));
        json.append(",\"gradeDescription\":").append(jsonString(result.getGrade().getDescription()));
        json.append(",\"reviews\":[");

        List<AnswerReview> reviews = result.getReviews();
        for (int i = 0; i < reviews.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            AnswerReview review = reviews.get(i);
            Question question = review.getQuestion();
            json.append("{\"question\":").append(jsonString(question.getQuestionText()));
            json.append(",\"options\":[");
            for (int option = 1; option <= Question.OPTION_COUNT; option++) {
                if (option > 1) {
                    json.append(',');
                }
                json.append(jsonString(question.getOption(option)));
            }
            json.append("]");
            json.append(",\"selected\":").append(review.getSelectedOption());
            json.append(",\"selectedText\":").append(jsonString(review.getSelectedAnswer()));
            json.append(",\"correct\":").append(review.getCorrectOption());
            json.append(",\"correctText\":").append(jsonString(review.getCorrectAnswer()));
            json.append(",\"isCorrect\":").append(review.isCorrect());
            json.append("}");
        }
        json.append("]}");

        sendJson(exchange, 200, json.toString());
    }

    // ------------------------------------------------------------------
    // Static frontend files
    // ------------------------------------------------------------------

    private void serveStatic(HttpExchange exchange, String path) throws IOException {
        String fileName = STATIC_FILES.get(path);
        if (fileName == null) {
            sendError(exchange, 404, "Not found.");
            return;
        }

        Path file = webDirectory.resolve(fileName).normalize();
        if (!file.startsWith(webDirectory) || !Files.isRegularFile(file)) {
            sendError(exchange, 404, "File not found: " + fileName);
            return;
        }

        byte[] content = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentTypeFor(fileName) + "; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, content.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(content);
        }
    }

    private static String contentTypeFor(String fileName) {
        if (fileName.endsWith(".html")) {
            return "text/html";
        }
        if (fileName.endsWith(".css")) {
            return "text/css";
        }
        if (fileName.endsWith(".js")) {
            return "application/javascript";
        }
        if (fileName.endsWith(".svg")) {
            return "image/svg+xml";
        }
        return "application/octet-stream";
    }

    // ------------------------------------------------------------------
    // Request parsing helpers
    // ------------------------------------------------------------------

    private String readBody(HttpExchange exchange) throws IOException {
        InputStream in = exchange.getRequestBody();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[1024];
        int read;
        while ((read = in.read(chunk)) != -1) {
            buffer.write(chunk, 0, read);
            if (buffer.size() > MAX_BODY_BYTES) {
                throw new IOException("Request body is too large.");
            }
        }
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }

    private Map<String, String> parseForm(String body) throws InvalidQuizException {
        Map<String, String> params = new HashMap<>();
        if (body == null || body.trim().isEmpty()) {
            return params;
        }
        String[] pairs = body.split("&");
        for (String pair : pairs) {
            if (pair.isEmpty()) {
                continue;
            }
            int equalsIndex = pair.indexOf('=');
            String rawKey = (equalsIndex >= 0) ? pair.substring(0, equalsIndex) : pair;
            String rawValue = (equalsIndex >= 0) ? pair.substring(equalsIndex + 1) : "";
            try {
                String key = URLDecoder.decode(rawKey, "UTF-8");
                String value = URLDecoder.decode(rawValue, "UTF-8");
                params.put(key, value);
            } catch (Exception e) {
                throw new InvalidQuizException("Request data is not properly encoded.");
            }
        }
        return params;
    }

    private static String requireParam(Map<String, String> params, String name) throws InvalidQuizException {
        String value = params.get(name);
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidQuizException("Missing required field: " + name + ".");
        }
        return value.trim();
    }

    private static List<Integer> parseAnswers(String raw) throws InvalidQuizException {
        List<Integer> answers = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return answers; // Evaluator reports the count mismatch clearly.
        }
        String[] parts = raw.split(",");
        for (String part : parts) {
            try {
                answers.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException e) {
                throw new InvalidQuizException("Answers must be a comma-separated list of numbers.");
            }
        }
        return answers;
    }

    // ------------------------------------------------------------------
    // Response helpers
    // ------------------------------------------------------------------

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void sendError(HttpExchange exchange, int status, String message) throws IOException {
        sendJson(exchange, status, "{\"error\":" + jsonString(message) + "}");
    }

    // Escapes a Java string so it can be placed safely inside JSON double quotes.
    private static String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder escaped = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    escaped.append("\\\"");
                    break;
                case '\\':
                    escaped.append("\\\\");
                    break;
                case '\n':
                    escaped.append("\\n");
                    break;
                case '\r':
                    escaped.append("\\r");
                    break;
                case '\t':
                    escaped.append("\\t");
                    break;
                default:
                    if (c < 32) {
                        escaped.append(String.format("\\u%04x", (int) c));
                    } else {
                        escaped.append(c);
                    }
                    break;
            }
        }
        return escaped.append('"').toString();
    }
}
