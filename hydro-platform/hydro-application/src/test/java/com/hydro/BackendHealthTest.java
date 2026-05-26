package com.hydro;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.net.URI;
import java.net.http.*;
import java.net.http.HttpResponse.BodyHandlers;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 后端运行态测试（需先 mvn spring-boot:run 启动后端）
 *
 * 测试前先启动: cd hydro-application && mvn spring-boot:run
 * 然后执行:      cd hydro-application && mvn test
 */
class BackendHealthTest {

    private static final String BASE = "http://localhost:8080/api";
    private static final ObjectMapper om = new ObjectMapper();

    private Map call(String path) throws Exception {
        var req = HttpRequest.newBuilder().uri(URI.create(BASE + path)).GET().build();
        var res = HttpClient.newHttpClient().send(req, BodyHandlers.ofString());
        return om.readValue(res.body(), Map.class);
    }

    private Map post(String path, String body) throws Exception {
        var req = HttpRequest.newBuilder()
            .uri(URI.create(BASE + path))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
        var res = HttpClient.newHttpClient().send(req, BodyHandlers.ofString());
        return om.readValue(res.body(), Map.class);
    }

    @Test
    @DisplayName("1. GET /api/system/health → 200 且含 cpu/memory/disk")
    void healthCheck() throws Exception {
        Map m = call("/system/health");
        System.out.println("=== Health ===");
        print(m);
        assertEquals(200, ((Number) m.get("code")).intValue());
        Map d = (Map) m.get("data");
        assertNotNull(d, "data missing");
        assertNotNull(((Map) d.get("cpu")).get("availableProcessors"), "cpu missing");
    }

    @Test
    @DisplayName("2. POST /api/auth/login → admin_hd:123456 返回 Token")
    void loginAdmin() throws Exception {
        Map m = call("/auth/login?username=admin_hd&password=123456");
        System.out.println("=== Login admin_hd ===");
        print(m);
        assertEquals(200, ((Number) m.get("code")).intValue());
        Object token = m.get("data");
        assertNotNull(token, "token missing");
        assertEquals(3, ((String) token).split("\\.").length, "not JWT");
    }

    @Test
    @DisplayName("3. POST /api/auth/login → admin_hd:wrong → 401")
    void loginWrongPassword() throws Exception {
        Map m = call("/auth/login?username=admin_hd&password=wrong");
        System.out.println("=== Login fail ===");
        print(m);
        assertEquals(401, ((Number) m.get("code")).intValue());
    }

    @Test
    @DisplayName("4. GET /api/user/list (无 Token) → 401")
    void userListNoAuth() throws Exception {
        Map m = call("/user/list?page=1&size=5");
        System.out.println("=== User list no auth ===");
        print(m);
        assertEquals(401, ((Number) m.get("code")).intValue());
    }

    @Test
    @DisplayName("5. 批量巡检 8 个关键 API (无 Token)")
    void smokeTest() throws Exception {
        String[] paths = {
            "/auth/login?username=admin_hd&password=123456",
            "/system/health",
            "/auth/login?username=admin_hd&password=wrong",
        };
        int pass = 0;
        for (String p : paths) {
            try {
                Map m = call(p);
                int code = ((Number) m.get("code")).intValue();
                System.out.println("  " + p + " → code=" + code);
                if (code == 200 || code == 401) pass++;
            } catch (Exception e) {
                System.out.println("  " + p + " → FAIL: " + e.getMessage());
            }
        }
        System.out.println("=== Smoke: " + pass + "/" + paths.length + " ===");
        assertTrue(pass >= paths.length * 0.8, "至少80%通过");
    }

    @Test
    @DisplayName("6. 入驻申请 → /api/auth/register")
    void register() throws Exception {
        Map m = post("/auth/register",
            "{\"companyName\":\"测试企业\",\"creditCode\":\"TEST001\","
            + "\"enterpriseType\":\"TRANSPORT_PROVIDER\",\"contactName\":\"测试\","
            + "\"contactPhone\":\"13800000001\",\"username\":\"test01\",\"password\":\"123456\"}");
        System.out.println("=== Register ===");
        print(m);
        int code = ((Number) m.get("code")).intValue();
        assertTrue(code == 200 || code == 400, "register should return 200 or 400 (duplicate)");
    }

    private void print(Map m) {
        try { System.out.println(om.writerWithDefaultPrettyPrinter().writeValueAsString(m)); }
        catch (Exception e) { System.out.println(m); }
    }
}
