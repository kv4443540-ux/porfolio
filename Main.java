import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import com.sun.net.httpserver.*;

public class Main {

    static final Path ROOT = Paths.get(".")
            .toAbsolutePath().normalize();

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0);

        server.createContext("/", Main::handle);

        server.start();

        System.out.println("Portfolio Website Started!");
        System.out.println("Open: http://localhost:8080");
    }

    static void handle(HttpExchange exchange) throws IOException {

        String path = exchange.getRequestURI().getPath();

        // Contact form
        if (path.equals("/contact")
                && exchange.getRequestMethod().equals("POST")) {

            String data = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
            );

            String name = getValue(data, "name");
            String email = getValue(data, "email");
            String message = getValue(data, "message");

            String record =
                "Name: " + name +
                "\nEmail: " + email +
                "\nMessage: " + message +
                "\n----------------------\n";

            Files.writeString(
                ROOT.resolve("messages.txt"),
                record,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            );

            send(exchange, 200,
                "<h1>Thank you!</h1><p>Your message was saved.</p>"
                + "<a href='/'>Go Back</a>",
                "text/html; charset=UTF-8");

            return;
        }

        // Display HTML and CSS files
        if (!exchange.getRequestMethod().equals("GET")) {
            send(exchange, 405, "Method Not Allowed", "text/plain");
            return;
        }

        if (path.equals("/")) {
            path = "/index.html";
        }

        Path file = ROOT.resolve(path.substring(1)).normalize();

        if (!file.startsWith(ROOT) || !Files.isRegularFile(file)) {
            send(exchange, 404, "File Not Found", "text/plain");
            return;
        }

        String type = "text/plain";

        if (path.endsWith(".html")) {
            type = "text/html; charset=UTF-8";
        } else if (path.endsWith(".css")) {
            type = "text/css; charset=UTF-8";
        }

        byte[] content = Files.readAllBytes(file);

        exchange.getResponseHeaders()
                .set("Content-Type", type);

        exchange.sendResponseHeaders(200, content.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(content);
        }
    }

    static String getValue(String data, String key) {

        for (String pair : data.split("&")) {

            String[] parts = pair.split("=", 2);

            if (parts.length == 2 && parts[0].equals(key)) {
                return URLDecoder.decode(
                    parts[1], StandardCharsets.UTF_8
                ).replace("\n", " ").replace("\r", " ");
            }
        }

        return "";
    }

    static void send(HttpExchange exchange, int status,
                     String response, String contentType)
                     throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders()
                .set("Content-Type", contentType);

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}