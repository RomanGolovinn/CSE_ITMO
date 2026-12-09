package ru.itmo.lab3.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.itmo.lab3.model.SessionHistory;
import java.io.IOException;

public final class ControllerServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy", "default-src 'self'; script-src 'self'; "
                + "style-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'");
        if (request.getParameterMap().containsKey("x") || request.getParameterMap().containsKey("y")
                || request.getParameterMap().containsKey("r")) {
            getServletContext().getNamedDispatcher("AreaCheckServlet").forward(request, response);
        } else {
            SessionHistory.expose(request);
            request.getRequestDispatcher("/WEB-INF/form.jsp").forward(request, response);
        }
    }
}
