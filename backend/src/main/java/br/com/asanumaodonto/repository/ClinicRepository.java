package br.com.asanumaodonto.repository;

import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

@Repository
public class ClinicRepository {
    private final JdbcTemplate jdbc;
    private final boolean mysql;
    private final boolean demoMode;

    public ClinicRepository(JdbcTemplate jdbc, @Value("${clinic.demo:false}") boolean demoMode) {
        this.jdbc = jdbc;
        this.demoMode = demoMode;
        this.mysql = Boolean.TRUE.equals(jdbc.execute((ConnectionCallback<Boolean>) connection ->
                connection.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("mysql")));
    }

    private void upsert(String table, String[] columns, String key, Object... values) {
        String columnList = String.join(",", columns);
        String placeholders = String.join(",", Collections.nCopies(columns.length, "?"));
        String sql;
        if (mysql) {
            String updates = Arrays.stream(columns).filter(column -> !column.equals(key))
                    .map(column -> column + "=incoming." + column).collect(Collectors.joining(","));
            sql = "INSERT INTO " + table + " (" + columnList + ") VALUES (" + placeholders
                    + ") AS incoming ON DUPLICATE KEY UPDATE " + updates;
        } else {
            sql = "MERGE INTO " + table + " (" + columnList + ") KEY(" + key + ") VALUES (" + placeholders + ")";
        }
        jdbc.update(sql, values);
    }

    private String idFor(String namespace, String value) {
        return UUID.nameUUIDFromBytes((namespace + ":" + value).getBytes(StandardCharsets.UTF_8)).toString();
    }

    private LocalDate date(ResultSet rs, String column) throws SQLException {
        var value = rs.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    private LocalTime time(ResultSet rs, String column) throws SQLException {
        var value = rs.getTime(column);
        return value == null ? null : value.toLocalTime();
    }

    private Map<String, Object> patient(ResultSet rs, int row) throws SQLException {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", rs.getString("id"));
        item.put("name", rs.getString("name"));
        item.put("age", rs.getInt("age"));
        var birthDate = date(rs, "birth_date");
        item.put("birthDate", birthDate == null ? "" : birthDate.toString());
        item.put("phone", rs.getString("phone"));
        item.put("email", rs.getString("email"));
        item.put("cpf", rs.getString("cpf"));
        item.put("insurance", rs.getString("insurance"));
        item.put("allergies", rs.getString("allergies"));
        item.put("notes", rs.getString("notes"));
        item.put("status", rs.getString("status"));
        return item;
    }

    private Map<String, Object> procedure(ResultSet rs, int row) throws SQLException {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", rs.getString("id"));
        item.put("name", rs.getString("name"));
        item.put("category", rs.getString("specialty_name"));
        item.put("description", rs.getString("description"));
        item.put("duration", rs.getInt("duration"));
        item.put("price", rs.getBigDecimal("price"));
        return item;
    }

    private Map<String, Object> appointment(ResultSet rs, int row) throws SQLException {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", rs.getString("id"));
        item.put("patientId", rs.getString("patient_id"));
        item.put("procedureId", rs.getString("procedure_id"));
        item.put("dentist", rs.getString("dentist_name"));
        item.put("date", date(rs, "appointment_date").toString());
        item.put("time", time(rs, "appointment_time").toString());
        item.put("duration", rs.getInt("duration"));
        item.put("status", rs.getString("status"));
        item.put("payment", rs.getString("payment"));
        item.put("price", rs.getBigDecimal("price"));
        item.put("discount", rs.getBigDecimal("discount"));
        item.put("notes", rs.getString("notes"));
        return item;
    }

    private Map<String, Object> record(ResultSet rs, int row) throws SQLException {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", rs.getString("id"));
        item.put("patientId", rs.getString("patient_id"));
        item.put("date", date(rs, "record_date").toString());
        item.put("title", rs.getString("title"));
        item.put("notes", rs.getString("notes"));
        item.put("dentist", rs.getString("dentist"));
        item.put("tooth", rs.getString("tooth"));
        item.put("condition", rs.getString("tooth_condition"));
        item.put("anamnesis", rs.getString("anamnesis"));
        item.put("category", rs.getString("category"));
        return item;
    }

    private List<String> activeDentists() {
        if (demoMode)
            return jdbc.query("SELECT name FROM employees WHERE role='Dentista' AND active=TRUE ORDER BY name",
                    (rs, row) -> rs.getString(1));
        return jdbc.query("SELECT name FROM clinic_users WHERE role='Dentista' AND active=TRUE ORDER BY name,email",
                (rs, row) -> rs.getString(1));
    }

    public List<Map<String, Object>> list(String kind) {
        return switch (kind) {
            case "patients" -> jdbc.query("SELECT * FROM patients ORDER BY name,id", this::patient);
            case "procedures" -> jdbc.query("SELECT p.*,s.name AS specialty_name FROM procedures p "
                    + "JOIN specialties s ON s.id=p.specialty_id ORDER BY p.name,p.id", this::procedure);
            case "appointments" -> jdbc.query("SELECT a.*,e.name AS dentist_name FROM appointments a "
                    + "JOIN employees e ON e.id=a.employee_id ORDER BY a.appointment_date,a.appointment_time,a.id",
                    this::appointment);
            case "records" -> jdbc.query("SELECT * FROM clinical_records ORDER BY record_date DESC,id", this::record);
            case "settings" -> {
                var settings = find("settings", "clinic");
                yield settings == null ? List.of() : List.of(settings);
            }
            default -> throw new IllegalArgumentException("Unsupported clinic entity: " + kind);
        };
    }

    public Map<String, Object> find(String kind, String id) {
        if ("settings".equals(kind)) {
            if (!"clinic".equals(id)) return null;
            var rows = jdbc.query("SELECT * FROM clinic_settings WHERE id=?", (rs, row) -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", rs.getString("id"));
                item.put("clinicName", rs.getString("clinic_name"));
                item.put("phone", rs.getString("phone"));
                item.put("email", rs.getString("email"));
                item.put("address", rs.getString("address"));
                item.put("openTime", time(rs, "open_time").toString());
                item.put("closeTime", time(rs, "close_time").toString());
                item.put("demo", rs.getBoolean("demo"));
                item.put("dentists", activeDentists());
                return item;
            }, id);
            return rows.stream().findFirst().orElse(null);
        }
        return list(kind).stream().filter(item -> id.equals(item.get("id"))).findFirst().orElse(null);
    }

    private String ensureDentist(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Dentist name is required");
        if (!demoMode) {
            var dentistUsers = jdbc.query("SELECT email,active FROM clinic_users WHERE name=? AND role='Dentista'",
                    (rs, row) -> {
                        Map<String, Object> user = new HashMap<>();
                        user.put("email", rs.getString("email"));
                        user.put("active", rs.getBoolean("active"));
                        return user;
                    }, name);
            if (!dentistUsers.isEmpty()) {
                Map<String, Object> dentist = dentistUsers.get(0);
                return ensureDentistEmployee(name, dentist.get("email").toString(), Boolean.TRUE.equals(dentist.get("active")));
            }
        }
        var existing = jdbc.query("SELECT id FROM employees WHERE name=?", (rs, row) -> rs.getString(1), name);
        if (!existing.isEmpty()) return existing.get(0);
        String employeeId = idFor("employee", name);
        upsert("employees", new String[] { "id", "name", "email", "role", "active" }, "id",
                employeeId, name, null, "Dentista", true);
        return employeeId;
    }

    private String ensureDentistEmployee(String name, String email, boolean active) {
        var byEmail = jdbc.query("SELECT id FROM employees WHERE email=?", (rs, row) -> rs.getString(1), email);
        if (!byEmail.isEmpty()) {
            String id = byEmail.get(0);
            jdbc.update("UPDATE employees SET name=?,role='Dentista',active=? WHERE id=?", name, active, id);
            return id;
        }
        var byName = jdbc.query("SELECT id,email FROM employees WHERE name=?",
                (rs, row) -> Map.of("id", rs.getString("id"), "email", Objects.toString(rs.getString("email"), "")), name);
        if (!byName.isEmpty()) {
            Map<String, String> employee = byName.get(0);
            if (!employee.get("email").isEmpty() && !employee.get("email").equalsIgnoreCase(email))
                throw new IllegalStateException("Já existe outro dentista cadastrado com esse nome.");
            String id = employee.get("id");
            jdbc.update("UPDATE employees SET email=?,role='Dentista',active=? WHERE id=?", email, active, id);
            return id;
        }
        String id = idFor("employee", name);
        upsert("employees", new String[] { "id", "name", "email", "role", "active" }, "id",
                id, name, email, "Dentista", active);
        return id;
    }

    private void syncDentistUser(Map<String, Object> user, String previousEmail) {
        String email = Objects.toString(user.get("email"), "");
        String name = Objects.toString(user.get("name"), "");
        if ("Dentista".equals(user.get("role"))) {
            if (previousEmail != null && !previousEmail.isBlank() && !previousEmail.equalsIgnoreCase(email)) {
                var previous = jdbc.query("SELECT id FROM employees WHERE email=? AND role='Dentista'",
                        (rs, row) -> rs.getString(1), previousEmail);
                if (!previous.isEmpty()) {
                    jdbc.update("UPDATE employees SET name=?,email=?,active=? WHERE id=?", name, email,
                            Boolean.TRUE.equals(user.getOrDefault("active", true)), previous.get(0));
                    return;
                }
            }
            ensureDentistEmployee(name, email, Boolean.TRUE.equals(user.getOrDefault("active", true)));
            return;
        }
        if (previousEmail != null && !previousEmail.isBlank())
            jdbc.update("UPDATE employees SET active=FALSE WHERE email=? AND role='Dentista'", previousEmail);
        if (!email.isBlank() && !email.equalsIgnoreCase(Objects.toString(previousEmail, "")))
            jdbc.update("UPDATE employees SET active=FALSE WHERE email=? AND role='Dentista'", email);
    }

    private void saveSettings(Map<String, Object> item) {
        upsert("clinic_settings", new String[] { "id", "clinic_name", "phone", "email", "address", "open_time",
                "close_time", "demo" }, "id", "clinic", item.get("clinicName"), item.getOrDefault("phone", ""),
                item.getOrDefault("email", ""), item.getOrDefault("address", ""),
                LocalTime.parse(item.get("openTime").toString()), LocalTime.parse(item.get("closeTime").toString()),
                Boolean.TRUE.equals(item.get("demo")));
        // Dentist accounts are the source of truth for the selectable dentist list.
    }

    private void savePatient(Map<String, Object> item) {
        String birthText = Objects.toString(item.get("birthDate"), "");
        LocalDate birthDate = birthText.isBlank() ? null : LocalDate.parse(birthText);
        int age = birthDate == null ? ((Number) item.getOrDefault("age", 0)).intValue()
                : Period.between(birthDate, LocalDate.now()).getYears();
        upsert("patients", new String[] { "id", "name", "age", "birth_date", "phone", "email", "cpf", "insurance",
                "allergies", "notes", "status" }, "id", item.get("id"), item.get("name"), age, birthDate,
                item.get("phone"), item.getOrDefault("email", ""), item.getOrDefault("cpf", ""),
                item.getOrDefault("insurance", ""), item.getOrDefault("allergies", ""),
                item.getOrDefault("notes", ""), item.get("status"));
    }

    private void saveProcedure(Map<String, Object> item) {
        String specialty = Objects.toString(item.get("category"), "");
        String specialtyId = idFor("specialty", specialty);
        upsert("specialties", new String[] { "id", "name", "description" }, "id", specialtyId, specialty, "");
        upsert("procedures", new String[] { "id", "name", "description", "specialty_id", "duration", "price" },
                "id", item.get("id"), item.get("name"), item.getOrDefault("description", ""), specialtyId,
                item.get("duration"), item.get("price"));
    }

    private void saveAppointment(Map<String, Object> item) {
        String dentist = Objects.toString(item.get("dentist"), "");
        String employeeId = ensureDentist(dentist);
        upsert("appointments", new String[] { "id", "patient_id", "procedure_id", "employee_id", "appointment_date",
                "appointment_time", "duration", "status", "payment", "price", "discount", "notes" }, "id",
                item.get("id"), item.get("patientId"), item.get("procedureId"), employeeId,
                LocalDate.parse(item.get("date").toString()), LocalTime.parse(item.get("time").toString()),
                item.get("duration"), item.get("status"), item.get("payment"), item.get("price"),
                item.getOrDefault("discount", 0), item.getOrDefault("notes", ""));
    }

    private void saveRecord(Map<String, Object> item) {
        upsert("clinical_records", new String[] { "id", "patient_id", "record_date", "title", "notes", "dentist", "tooth",
                "tooth_condition", "anamnesis", "category" }, "id", item.get("id"), item.get("patientId"),
                LocalDate.parse(item.get("date").toString()), item.get("title"), item.get("notes"),
                item.getOrDefault("dentist", ""), item.getOrDefault("tooth", ""),
                item.getOrDefault("condition", "Sadio"), item.getOrDefault("anamnesis", ""),
                item.getOrDefault("category", "Evolução"));
    }

    public Map<String, Object> save(String kind, Map<String, Object> item) {
        switch (kind) {
            case "settings" -> saveSettings(item);
            case "patients" -> savePatient(item);
            case "procedures" -> saveProcedure(item);
            case "appointments" -> saveAppointment(item);
            case "records" -> saveRecord(item);
            default -> throw new IllegalArgumentException("Unsupported clinic entity: " + kind);
        }
        return item;
    }

    public void lockCalendar() {
        jdbc.queryForList("SELECT id FROM clinic_settings WHERE id='clinic' FOR UPDATE");
    }

    public void lockUserManagement() {
        jdbc.queryForList("SELECT id FROM clinic_settings WHERE id='clinic' FOR UPDATE");
    }

    public void delete(String kind, String id) {
        String table = switch (kind) {
            case "patients" -> "patients";
            case "procedures" -> "procedures";
            case "appointments" -> "appointments";
            case "records" -> "clinical_records";
            default -> throw new IllegalArgumentException("Unsupported clinic entity: " + kind);
        };
        jdbc.update("DELETE FROM " + table + " WHERE id=?", id);
    }

    private Map<String, Object> readUser(ResultSet rs, boolean password) throws SQLException {
        Map<String, Object> user = new HashMap<>();
        for (String key : List.of("id", "email", "name", "role")) user.put(key, rs.getString(key));
        if (password) user.put("password", rs.getString("password"));
        user.put("active", rs.getBoolean("active"));
        user.put("failedLoginAttempts", rs.getInt("failed_login_attempts"));
        Timestamp lockedUntil = rs.getTimestamp("locked_until");
        user.put("lockedUntil", lockedUntil == null ? null : lockedUntil.toLocalDateTime());
        return user;
    }

    public Map<String, Object> user(String email) {
        return jdbc.query("SELECT * FROM clinic_users WHERE email=?", (rs, row) -> readUser(rs, true), email)
                .stream().findFirst().orElse(null);
    }

    public Map<String, Object> userForLogin(String email) {
        return jdbc.query("SELECT * FROM clinic_users WHERE email=? FOR UPDATE", (rs, row) -> readUser(rs, true), email)
                .stream().findFirst().orElse(null);
    }

    public Map<String, Object> userById(String id) {
        return jdbc.query("SELECT * FROM clinic_users WHERE id=?", (rs, row) -> readUser(rs, true), id)
                .stream().findFirst().orElse(null);
    }

    public List<Map<String, Object>> users() {
        return jdbc.query("SELECT id,email,name,role,active,failed_login_attempts,locked_until FROM clinic_users ORDER BY name,email",
                (rs, row) -> readUser(rs, false));
    }

    public int countUsers() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM clinic_users", Integer.class);
    }

    public int countUsersWithRole(String role) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM clinic_users WHERE role=?", Integer.class, role);
    }

    public int countActiveAdministrators() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM clinic_users WHERE role='Administrador' AND active=TRUE", Integer.class);
    }

    public void addUser(Map<String, Object> user) {
        jdbc.update("INSERT INTO clinic_users(id,email,name,role,password,active,failed_login_attempts,locked_until) VALUES(?,?,?,?,?,?,?,?)",
                user.get("id"), user.get("email"), user.get("name"), user.get("role"), user.get("password"),
                user.getOrDefault("active", true), user.getOrDefault("failedLoginAttempts", 0),
                user.get("lockedUntil") instanceof LocalDateTime value ? Timestamp.valueOf(value) : null);
        syncDentistUser(user, null);
    }

    public void updateUser(Map<String, Object> user) {
        updateUser(user, Objects.toString(user.get("email"), ""));
    }

    public void updateUser(Map<String, Object> user, String previousEmail) {
        jdbc.update("UPDATE clinic_users SET name=?,email=?,role=?,password=?,active=? WHERE id=?", user.get("name"),
                user.get("email"), user.get("role"), user.get("password"), user.getOrDefault("active", true), user.get("id"));
        syncDentistUser(user, previousEmail);
    }

    public void recordFailedLogin(String id, int attempts, LocalDateTime lockedUntil) {
        jdbc.update("UPDATE clinic_users SET failed_login_attempts=?,locked_until=? WHERE id=?", attempts,
                lockedUntil == null ? null : Timestamp.valueOf(lockedUntil), id);
    }

    public void resetFailedLogin(String id) {
        jdbc.update("UPDATE clinic_users SET failed_login_attempts=0,locked_until=NULL WHERE id=?", id);
    }

    public void deleteUser(String id) {
        var rows = jdbc.query("SELECT email FROM clinic_users WHERE id=?", (rs, row) -> rs.getString(1), id);
        if (!rows.isEmpty())
            jdbc.update("UPDATE employees SET active=FALSE WHERE email=? AND role='Dentista'", rows.get(0));
        jdbc.update("DELETE FROM clinic_users WHERE id=?", id);
    }
}
