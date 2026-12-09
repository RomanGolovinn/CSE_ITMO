package ru.itmo.lab3.checker;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.itmo.lab3.model.PointRequest;
import ru.itmo.lab3.model.PointResult;
import ru.itmo.lab3.model.SessionHistory;
import ru.itmo.lab3.view.JsonResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

public final class AreaCheckServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String error = null;
        try {
            List<PointRequest> points = PointValidator.validate(request.getParameterMap());
            List<PointResult> results = points.stream().map(point -> new PointResult(point,
                    AreaChecker.contains(point.getX(), point.getY(), point.getR()), LocalDateTime.now())).toList();
            SessionHistory.add(request, results);
            request.setAttribute("results", results);
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            error = exception.getMessage();
            request.setAttribute("error", error);
            request.setAttribute("results", List.of());
        }
        SessionHistory.expose(request);
        if (acceptsJson(request)) {
            @SuppressWarnings("unchecked")
            List<PointResult> results = (List<PointResult>) request.getAttribute("results");
            @SuppressWarnings("unchecked")
            List<PointResult> history = (List<PointResult>) request.getAttribute("history");
            Double selectedRadius = (Double) request.getAttribute("selectedRadius");
            JsonResponse.write(response, error, results, history, selectedRadius);
            return;
        }
        request.getRequestDispatcher("/WEB-INF/result.jsp").forward(request, response);
    }

    private static boolean acceptsJson(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        return accept != null && accept.contains("application/json");
    }
}