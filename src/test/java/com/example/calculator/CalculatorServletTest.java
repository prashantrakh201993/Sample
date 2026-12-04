package com.example.calculator;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculatorServletTest {
    @TempDir
    static Path directory;

    private static Tomcat tomcat;
    private static String baseUrl;
    private static final HttpClient client = HttpClient.newHttpClient();
    private static final ObjectMapper mapper = new ObjectMapper();

    @BeforeAll
    static void startTomcat() throws Exception {
        tomcat = new Tomcat();
        tomcat.setBaseDir(directory.resolve("tomcat").toString());
        tomcat.setPort(0);
        tomcat.getConnector().setProperty("address", "127.0.0.1");
        Context context = tomcat.addContext("", Files.createDirectory(directory.resolve("webapp")).toString());
        Tomcat.addServlet(context, "calculator", new CalculatorServlet());
        context.addServletMappingDecoded("/health", "calculator");
        context.addServletMappingDecoded("/calculate", "calculator");
        tomcat.start();
        baseUrl = "http://127.0.0.1:" + tomcat.getConnector().getLocalPort();
    }

    @AfterAll
    static void stopTomcat() throws Exception {
        if (tomcat != null) {
            try {
                tomcat.stop();
            } finally {
                tomcat.destroy();
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"add,8,3,11", "subtract,8,3,5", "multiply,8,3,24", "divide,8,4,2"})
    void calculates(String operation, double left, double right, double expected) throws Exception {
        HttpResponse<String> response = calculate(
                "{\"operation\":\"" + operation + "\",\"left\":" + left + ",\"right\":" + right + "}");
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("content-type").orElseThrow().startsWith("application/json"));
        assertEquals(expected, mapper.readTree(response.body()).get("result").doubleValue());
    }

    @Test
    void rejectsDivisionByZero() throws Exception {
        HttpResponse<String> response = calculate("{\"operation\":\"divide\",\"left\":8,\"right\":0}");
        assertEquals(400, response.statusCode());
        assertEquals("Division by zero is not allowed", mapper.readTree(response.body()).get("detail").asText());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"operation\":\"power\",\"left\":2,\"right\":3}",
            "{\"operation\":\"add\",\"left\":2}",
            "{\"operation\":\"add\",\"left\":\"not a number\",\"right\":3}",
            "{\"operation\":\"add\",\"left\":1e309,\"right\":3}",
            "null",
            "{"
    })
    void rejectsInvalidRequests(String body) throws Exception {
        HttpResponse<String> response = calculate(body);
        assertEquals(422, response.statusCode());
        assertTrue(mapper.readTree(response.body()).has("detail"));
    }

    @Test
    void rejectsOverflow() throws Exception {
        HttpResponse<String> response = calculate("{\"operation\":\"multiply\",\"left\":1e308,\"right\":10}");
        assertEquals(400, response.statusCode());
        assertEquals("Calculation result is not finite", mapper.readTree(response.body()).get("detail").asText());
    }

    @Test
    void reportsHealth() throws Exception {
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/health")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertEquals("ok", mapper.readTree(response.body()).get("status").asText());
    }

    private HttpResponse<String> calculate(String body) throws Exception {
        return client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/calculate"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
