package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import repository.ClinicStore;
import repository.ClinicStore.Row;

/**
 * Server HTTP kecil tanpa dependensi tambahan: melayani berkas antarmuka di
 * folder web/ dan API JSON di /api/*.
 */
public class ApiServer {

    private static final ClinicStore STORE = new ClinicStore();
    private static final Path WEB_ROOT = Paths.get("web");
    private static final List<String> METHODS = List.of("CASH", "QRIS", "TRANSFER", "DEBIT");
    private static final Map<String, Map<String, String>> SESSIONS = new ConcurrentHashMap<>();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ADMIN_EMAIL = env("SMARTCLINIC_ADMIN_EMAIL", "admin@smartclinic.id");
    private static final String ADMIN_PASSWORD = env("SMARTCLINIC_ADMIN_PASSWORD", "admin123");
    private static final String ADMIN_NAME = env("SMARTCLINIC_ADMIN_NAME", "Admin Klinik");

    public static void main(String[] args) throws IOException {
        int port = 8787;
        String configuredPort = System.getenv("PORT");
        if (configuredPort != null && !configuredPort.isBlank()) {
            try {
                int parsed = Integer.parseInt(configuredPort.trim());
                if (parsed > 0) {
                    port = parsed;
                }
            } catch (NumberFormatException ignored) {
                // PORT tidak valid, pakai 8787
            }
        }
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", ApiServer::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("SmartClinic berjalan di http://127.0.0.1:" + port);
        System.out.println("Sumber data: " + (STORE.isOnline() ? "PostgreSQL" : "data contoh lokal"));
        System.out.println("Login admin: " + ADMIN_EMAIL);
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                route(exchange, path);
            } else {
                serveStatic(exchange, path);
            }
        } catch (ClinicStore.ScheduleException e) {
            sendJson(exchange, 409, Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            sendJson(exchange, 500, Map.of("error", e.getMessage() == null ? "Kesalahan server." : e.getMessage()));
        } finally {
            exchange.close();
        }
    }

    private static void route(HttpExchange exchange, String path) throws IOException {
        String method = exchange.getRequestMethod();
        Map<String, String> query = parse(exchange.getRequestURI().getRawQuery());
        Map<String, String> form = "POST".equalsIgnoreCase(method) ? parse(readBody(exchange)) : new HashMap<>();

        if ("POST".equalsIgnoreCase(method) && "/api/login".equals(path)) {
            login(exchange, form);
            return;
        }
        if ("POST".equalsIgnoreCase(method) && "/api/logout".equals(path)) {
            SESSIONS.remove(tokenOf(exchange));
            sendJson(exchange, 200, Map.of("ok", true));
            return;
        }
        if (!authorized(exchange)) {
            sendJson(exchange, 401, Map.of("error", "Sesi berakhir. Silakan login kembali."));
            return;
        }
        if ("GET".equalsIgnoreCase(method) && "/api/session".equals(path)) {
            Map<String, String> user = SESSIONS.get(tokenOf(exchange));
            sendJson(exchange, 200, Map.of("user", user == null ? Map.of() : user));
            return;
        }

        if ("GET".equalsIgnoreCase(method)) {
            switch (path) {
                case "/api/summary" -> sendJson(exchange, 200, summary());
                case "/api/patients" -> sendJson(exchange, 200, STORE.patients(query.get("q")));
                case "/api/patients/detail" -> sendJson(exchange, 200, patientDetail(query.get("id")));
                case "/api/doctors" -> sendJson(exchange, 200, STORE.doctors());
                case "/api/doctors/detail" -> sendJson(exchange, 200, doctorDetail(query.get("id")));
                case "/api/appointments" -> sendJson(exchange, 200, appointmentList());
                case "/api/queues" -> sendJson(exchange, 200, queueState());
                case "/api/payments" -> sendJson(exchange, 200, paymentState());
                case "/api/reports" -> sendJson(exchange, 200, reportState());
                default -> sendJson(exchange, 404, Map.of("error", "Endpoint tidak ditemukan."));
            }
            return;
        }

        switch (path) {
            case "/api/patients" -> sendJson(exchange, 201, STORE.addPatient(form.get("name"), form.get("phone"), form.get("birthDate")));
            case "/api/doctors" -> sendJson(exchange, 201, STORE.addDoctor(form.get("name"),
                    form.get("specialization"), !"false".equals(form.get("available")), form.get("schedule")));
            case "/api/doctors/delete" -> {
                STORE.deleteDoctor(form.get("id"));
                sendJson(exchange, 200, Map.of("ok", true));
            }
            case "/api/appointments" -> sendJson(exchange, 201, STORE.createAppointment(form.get("patientId"),
                    form.get("doctorId"), form.get("service"), form.get("date"), form.get("time")));
            case "/api/appointments/validate" -> sendJson(exchange, 200,
                    STORE.validateSchedule(form.get("doctorId"), form.get("date"), form.get("time")));
            case "/api/appointments/status" -> {
                STORE.setAppointmentStatus(form.get("id"), form.get("status"));
                sendJson(exchange, 200, Map.of("ok", true));
            }
            case "/api/queues" -> sendJson(exchange, 201, STORE.addQueue(form.get("patientId"), form.get("appointmentId")));
            case "/api/queues/call" -> sendJson(exchange, 200, STORE.callNext());
            case "/api/queues/delete" -> {
                int queueId;
                try {
                    queueId = Integer.parseInt(form.getOrDefault("id", "").trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Antrean tidak ditemukan.");
                }
                STORE.deleteQueue(queueId);
                sendJson(exchange, 200, Map.of("ok", true));
            }
            case "/api/payments" -> sendJson(exchange, 201, STORE.addPayment(form.get("appointmentId"), form.get("method")));
            default -> sendJson(exchange, 404, Map.of("error", "Endpoint tidak ditemukan."));
        }
    }

    // ------------------------------------------------------------- view model

    private static Map<String, Object> summary() {
        int totalPatients;
        int totalDoctors;
        int totalAppointments;
        int waiting;
        BigDecimal revenue;
        List<Row> recent;
        if (STORE.isOnline()) {
            Row counts = STORE.summaryCounts();
            totalPatients = ((Number) counts.getOrDefault("patients", 0)).intValue();
            totalDoctors = ((Number) counts.getOrDefault("doctors", 0)).intValue();
            totalAppointments = ((Number) counts.getOrDefault("appointments", 0)).intValue();
            waiting = ((Number) counts.getOrDefault("waiting", 0)).intValue();
            revenue = counts.get("revenue") instanceof BigDecimal value ? value : BigDecimal.ZERO;
            recent = STORE.recentAppointments(3);
        } else {
            List<Row> patients = STORE.patients(null);
            List<Row> appointments = STORE.appointments();
            List<Row> queues = STORE.queues();
            List<Row> payments = STORE.payments();
            totalPatients = patients.size();
            totalDoctors = STORE.doctors().size();
            totalAppointments = appointments.size();
            waiting = 0;
            for (Row row : queues) {
                if ("WAITING".equals(row.get("status"))) {
                    waiting++;
                }
            }
            Map<String, String> queueByAppointment = queueStatusMap(queues);
            revenue = BigDecimal.ZERO;
            for (Row row : payments) {
                if ("PAID".equals(row.get("status"))) {
                    revenue = revenue.add(new BigDecimal(String.valueOf(row.get("amount"))));
                }
            }
            recent = new ArrayList<>(appointments);
            recent.sort((a, b) -> String.valueOf(b.get("schedule")).compareTo(String.valueOf(a.get("schedule"))));
            if (recent.size() > 3) {
                recent = new ArrayList<>(recent.subList(0, 3));
            }
            for (Row row : recent) {
                row.put("queueStatus", queueByAppointment.getOrDefault(String.valueOf(row.get("id")), ""));
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("totalPatients", totalPatients);
        body.put("totalDoctors", totalDoctors);
        body.put("totalAppointments", totalAppointments);
        body.put("queueWaiting", waiting);
        body.put("revenue", revenue);
        body.put("recent", recent);
        body.put("fees", ClinicStore.FEES);
        body.put("paymentMethods", METHODS);
        body.put("online", STORE.isOnline());
        return body;
    }

    private static Map<String, String> queueStatusMap(List<Row> queues) {
        Map<String, String> byAppointment = new HashMap<>();
        for (Row row : queues) {
            byAppointment.put(String.valueOf(row.get("appointmentId")), String.valueOf(row.get("status")));
        }
        return byAppointment;
    }

    private static Map<String, Row> paymentMap() {
        Map<String, Row> byAppointment = new HashMap<>();
        for (Row row : STORE.payments()) {
            if ("PAID".equals(row.get("status"))) {
                byAppointment.put(String.valueOf(row.get("appointmentId")), row);
            }
        }
        return byAppointment;
    }

    private static Map<String, Object> patientDetail(String id) {
        Row patient = null;
        for (Row row : STORE.patients(null)) {
            if (String.valueOf(row.get("id")).equals(id)) {
                patient = row;
            }
        }
        if (patient == null) {
            throw new IllegalArgumentException("Pasien tidak ditemukan.");
        }
        List<Row> appointments = STORE.patientAppointments(id);
        Map<String, Row> payments = paymentMap();
        for (Row row : appointments) {
            row.put("payment", payments.get(String.valueOf(row.get("id"))));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("patient", patient);
        body.put("appointments", appointments);
        return body;
    }

    private static Map<String, Object> doctorDetail(String id) {
        Row doctor = STORE.findDoctor(id);
        if (doctor == null) {
            throw new IllegalArgumentException("Dokter tidak ditemukan.");
        }
        List<Row> appointments = new ArrayList<>();
        for (Row row : STORE.appointments()) {
            if (id.equals(row.get("doctorId"))) {
                appointments.add(row);
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("doctor", doctor);
        body.put("appointments", appointments);
        return body;
    }

    private static List<Row> appointmentList() {
        List<Row> rows = STORE.appointments();
        Map<String, String> queueByAppointment = queueStatusMap(STORE.queues());
        Map<String, Row> paymentByAppointment = paymentMap();
        for (Row row : rows) {
            String id = String.valueOf(row.get("id"));
            row.put("queueStatus", queueByAppointment.getOrDefault(id, ""));
            row.put("paid", paymentByAppointment.containsKey(id));
        }
        return rows;
    }

    private static Map<String, Object> queueState() {
        List<Row> all = STORE.queues();
        List<Row> waiting = new ArrayList<>();
        Row current = null;
        for (Row row : all) {
            if ("WAITING".equals(row.get("status"))) {
                waiting.add(row);
            }
            if ("CALLED".equals(row.get("status"))) {
                current = row;
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("waiting", waiting);
        body.put("current", current);
        body.put("all", all);
        return body;
    }

    private static Map<String, Object> paymentState() {
        BigDecimal paidTotal = BigDecimal.ZERO;
        BigDecimal unpaidTotal = BigDecimal.ZERO;
        List<Map<String, Object>> paid = new ArrayList<>();
        List<Map<String, Object>> unpaid = new ArrayList<>();
        Map<String, Row> payments = paymentMap();
        for (Row appointment : STORE.appointments()) {
            if (!"COMPLETED".equals(appointment.get("status"))) {
                continue;
            }
            BigDecimal fee = ClinicStore.FEES.getOrDefault(String.valueOf(appointment.get("service")),
                    new BigDecimal("150000"));
            Row payment = payments.get(String.valueOf(appointment.get("id")));
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("appointmentId", appointment.get("id"));
            entry.put("patientId", appointment.get("patientId"));
            entry.put("patientName", appointment.get("patientName"));
            entry.put("service", appointment.get("service"));
            entry.put("amount", fee);
            entry.put("schedule", appointment.get("schedule"));
            if (payment == null) {
                unpaidTotal = unpaidTotal.add(fee);
                unpaid.add(entry);
            } else {
                paidTotal = paidTotal.add(fee);
                entry.put("method", payment.get("method"));
                entry.put("paymentId", payment.get("id"));
                paid.add(entry);
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("paid", paid);
        body.put("unpaid", unpaid);
        body.put("paidTotal", paidTotal);
        body.put("unpaidTotal", unpaidTotal);
        body.put("methods", METHODS);
        return body;
    }

    private static Map<String, Object> reportState() {
        BigDecimal revenue = BigDecimal.ZERO;
        List<Map<String, Object>> transactions = new ArrayList<>();
        for (Row payment : STORE.payments()) {
            if (!"PAID".equals(payment.get("status"))) {
                continue;
            }
            BigDecimal amount = new BigDecimal(String.valueOf(payment.get("amount")));
            revenue = revenue.add(amount);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("patientId", payment.get("patientId"));
            entry.put("patientName", payment.get("patientName"));
            entry.put("service", payment.get("service"));
            entry.put("amount", amount);
            entry.put("method", payment.get("method"));
            transactions.add(entry);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("uniquePatients", STORE.patients(null).size());
        body.put("totalAppointments", STORE.appointments().size());
        body.put("revenue", revenue);
        body.put("transactions", transactions);
        return body;
    }

    // ---------------------------------------------------------------- helpers

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String tokenOf(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        return "";
    }

    private static boolean authorized(HttpExchange exchange) {
        String token = tokenOf(exchange);
        return !token.isEmpty() && SESSIONS.containsKey(token);
    }

    private static void login(HttpExchange exchange, Map<String, String> form) throws IOException {
        String email = form.getOrDefault("email", "").trim();
        String password = form.getOrDefault("password", "");
        if (!ADMIN_EMAIL.equalsIgnoreCase(email) || !ADMIN_PASSWORD.equals(password)) {
            sendJson(exchange, 401, Map.of("error", "Email atau password salah."));
            return;
        }
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Map<String, String> user = new LinkedHashMap<>();
        user.put("name", ADMIN_NAME);
        user.put("email", ADMIN_EMAIL);
        SESSIONS.put(token, user);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("token", token);
        body.put("user", user);
        sendJson(exchange, 200, body);
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static Map<String, String> parse(String raw) {
        Map<String, String> values = new HashMap<>();
        if (raw == null || raw.isBlank()) {
            return values;
        }
        for (String pair : raw.split("&")) {
            int index = pair.indexOf('=');
            String key = index < 0 ? pair : pair.substring(0, index);
            String value = index < 0 ? "" : pair.substring(index + 1);
            values.put(URLDecoder.decode(key, StandardCharsets.UTF_8), URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return values;
    }

    private static void serveStatic(HttpExchange exchange, String path) throws IOException {
        String relative = "/".equals(path) ? "index.html" : path.substring(1);
        Path file = WEB_ROOT.resolve(relative).normalize();
        if (!file.startsWith(WEB_ROOT) || !Files.isRegularFile(file)) {
            send(exchange, 404, "text/plain; charset=utf-8", "Tidak ditemukan".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String type = relative.endsWith(".css") ? "text/css; charset=utf-8"
                : relative.endsWith(".js") ? "application/javascript; charset=utf-8"
                : relative.endsWith(".svg") ? "image/svg+xml"
                : relative.endsWith(".png") ? "image/png"
                : relative.endsWith(".jpg") || relative.endsWith(".jpeg") ? "image/jpeg"
                : relative.endsWith(".webp") ? "image/webp"
                : "text/html; charset=utf-8";
        send(exchange, 200, type, Files.readAllBytes(file));
    }

    private static void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        send(exchange, status, "application/json; charset=utf-8", json(body).getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String contentType, byte[] payload) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(payload);
        }
    }

    private static String json(Object value) {
        StringBuilder sb = new StringBuilder();
        write(sb, value);
        return sb.toString();
    }

    private static void write(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String text) {
            sb.append('"');
            for (char c : text.toCharArray()) {
                switch (c) {
                    case '"' -> sb.append("\\\"");
                    case '\\' -> sb.append("\\\\");
                    case '\n' -> sb.append("\\n");
                    case '\r' -> sb.append("\\r");
                    case '\t' -> sb.append("\\t");
                    default -> {
                        if (c < 0x20) {
                            sb.append(String.format("\\u%04x", (int) c));
                        } else {
                            sb.append(c);
                        }
                    }
                }
            }
            sb.append('"');
        } else if (value instanceof BigDecimal decimal) {
            sb.append(decimal.toPlainString());
        } else if (value instanceof Number || value instanceof Boolean) {
            sb.append(value);
        } else if (value instanceof Map<?, ?> map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                write(sb, String.valueOf(entry.getKey()));
                sb.append(':');
                write(sb, entry.getValue());
            }
            sb.append('}');
        } else if (value instanceof Iterable<?> iterable) {
            sb.append('[');
            boolean first = true;
            for (Object item : iterable) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                write(sb, item);
            }
            sb.append(']');
        } else {
            write(sb, String.valueOf(value));
        }
    }
}
