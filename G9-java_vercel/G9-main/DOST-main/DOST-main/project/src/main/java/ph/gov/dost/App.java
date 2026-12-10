package ph.gov.dost;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DOST website as a Java application. Serves the existing pages and assets unchanged
 * and exposes a small JSON API for search and the course dashboard.
 *
 * Run from the project folder:  ./run.sh   (optionally: PORT=9090 ./run.sh)
 */
public final class App {

    private static final Pattern MODULE_ACTION = Pattern.compile("^/api/modules/([a-z0-9-]+)/(advance|reset)$");

    private final Path root;
    private final DashboardService dashboard;
    private final HtmlRenderer renderer;

    private App(Path root) {
        this.root = root.toAbsolutePath().normalize();
        ProgressStore store = new ProgressStore(this.root.resolve("data/progress.properties"),
                DashboardService.seedProgress());
        this.dashboard = new DashboardService(store);
        this.renderer = new HtmlRenderer(dashboard);
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", args.length > 0 ? args[0] : "8080"));
        App app = new App(Path.of(System.getProperty("dost.root", ".")));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", app::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("DOST site running at http://localhost:" + port + "/");
    }

    private void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            String method = ex.getRequestMethod();
            if (path.startsWith("/api/")) {
                api(ex, method, path);
            } else if (method.equals("GET") || method.equals("HEAD")) {
                page(ex, path);
            } else {
                send(ex, 405, "text/plain; charset=utf-8", "Method not allowed");
            }
        } catch (NoSuchElementException e) {
            sendJson(ex, 404, Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            e.printStackTrace();
            sendJson(ex, 500, Map.of("error", "Internal server error"));
        } finally {
            ex.close();
        }
    }

    // ---------- API ----------

    private void api(HttpExchange ex, String method, String path) throws IOException {
        String q = queryParam(ex, "q");
        if (method.equals("GET") && path.equals("/api/search")) {
            List<Map<String, String>> results = SiteContent.PROGRAMS.stream()
                    .filter(p -> !q.isBlank() && p.matches(q.trim()))
                    .map(p -> Map.of("id", p.id(), "title", p.title(), "audience", p.audience()))
                    .toList();
            sendJson(ex, 200, Map.of("query", q, "results", results));
        } else if (method.equals("GET") && path.equals("/api/dashboard")) {
            sendJson(ex, 200, dashboard.snapshot(q));
        } else if (method.equals("POST")) {
            Matcher m = MODULE_ACTION.matcher(path);
            if (!m.matches()) {
                sendJson(ex, 404, Map.of("error", "Not found"));
                return;
            }
            sendJson(ex, 200, m.group(2).equals("advance")
                    ? dashboard.advance(m.group(1), q)
                    : dashboard.reset(m.group(1), q));
        } else {
            sendJson(ex, 404, Map.of("error", "Not found"));
        }
    }

    // ---------- Pages and static files ----------

    private void page(HttpExchange ex, String path) throws IOException {
        if (path.equals("/") || path.equals("/index.html")) {
            String template = Files.readString(root.resolve("templates/index.html"), StandardCharsets.UTF_8);
            send(ex, 200, "text/html; charset=utf-8", renderer.render(template));
            return;
        }
        Path file = resolveStatic(path);
        if (file == null || !Files.isRegularFile(file)) {
            send(ex, 404, "text/plain; charset=utf-8", "Not found");
            return;
        }
        byte[] body = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", contentType(file.getFileName().toString()));
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        write(ex, 200, body);
    }

    /** Only styles.css, dashboard.js and everything under /public are served. */
    private Path resolveStatic(String urlPath) {
        String decoded = URLDecoder.decode(urlPath, StandardCharsets.UTF_8);
        Path file = root.resolve(decoded.substring(1)).normalize();
        boolean allowed = file.equals(root.resolve("styles.css"))
                || file.equals(root.resolve("dashboard.js"))
                || file.startsWith(root.resolve("public"));
        return allowed ? file : null;
    }

    private static String contentType(String name) {
        String n = name.toLowerCase();
        if (n.endsWith(".css")) return "text/css; charset=utf-8";
        if (n.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    // ---------- Helpers ----------

    private static String queryParam(HttpExchange ex, String name) {
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) return "";
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String key = URLDecoder.decode(eq < 0 ? pair : pair.substring(0, eq), StandardCharsets.UTF_8);
            if (key.equals(name)) {
                return eq < 0 ? "" : URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return "";
    }

    private static void sendJson(HttpExchange ex, int status, Object body) throws IOException {
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        send(ex, status, "application/json; charset=utf-8", Json.write(body));
    }

    private static void send(HttpExchange ex, int status, String type, String body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        write(ex, status, body.getBytes(StandardCharsets.UTF_8));
    }

    private static void write(HttpExchange ex, int status, byte[] body) throws IOException {
        if (ex.getRequestMethod().equals("HEAD")) {
            ex.getResponseHeaders().set("Content-Length", String.valueOf(body.length));
            ex.sendResponseHeaders(status, -1);
            return;
        }
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(body);
        }
    }
}
