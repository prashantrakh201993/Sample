package com.example.calculator;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/health", "/calculate"})
public class CalculatorServlet extends HttpServlet {
    private final ObjectMapper mapper = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public record CalculationRequest(String operation, Double left, Double right) {}

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, jakarta.servlet.ServletException {
        if ("/health".equals(request.getServletPath())) {
            writeJson(response, 200, Map.of("status", "ok"));
        } else {
            super.doGet(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, jakarta.servlet.ServletException {
        if (!"/calculate".equals(request.getServletPath())) {
            super.doPost(request, response);
            return;
        }

        CalculationRequest calculation;
        try {
            calculation = mapper.readValue(request.getInputStream(), CalculationRequest.class);
        } catch (JsonProcessingException exception) {
            writeJson(response, 422, Map.of("detail", "Invalid calculation request"));
            return;
        }

        if (calculation == null || calculation.operation() == null
                || calculation.left() == null || calculation.right() == null
                || !Double.isFinite(calculation.left()) || !Double.isFinite(calculation.right())) {
            writeJson(response, 422, Map.of("detail", "Operation and two finite operands are required"));
            return;
        }

        double left = calculation.left();
        double right = calculation.right();
        double result;
        switch (calculation.operation()) {
            case "add" -> result = left + right;
            case "subtract" -> result = left - right;
            case "multiply" -> result = left * right;
            case "divide" -> {
                if (right == 0) {
                    writeJson(response, 400, Map.of("detail", "Division by zero is not allowed"));
                    return;
                }
                result = left / right;
            }
            default -> {
                writeJson(response, 422, Map.of("detail", "Unsupported operation"));
                return;
            }
        }

        if (!Double.isFinite(result)) {
            writeJson(response, 400, Map.of("detail", "Calculation result is not finite"));
            return;
        }
        writeJson(response, 200, Map.of("result", result));
    }

    private void writeJson(HttpServletResponse response, int status, Map<String, ?> body)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getWriter(), body);
    }
}
