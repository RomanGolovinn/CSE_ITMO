package ru.itmo.lab3.model;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public final class SessionHistory {
    private SessionHistory() {
    }

    private static final class State implements Serializable {
        private static final long serialVersionUID = 1L;
        private final List<PointResult> results = new ArrayList<>();
        private Double selectedRadius;
    }

    private static State state(HttpServletRequest request) {
        HttpSession session = request.getSession();
            State state = (State) session.getAttribute("historyState");
            if (state == null) {
                state = new State();
                session.setAttribute("historyState", state);
            }
            return state;
    }

    public static void add(HttpServletRequest request, List<PointResult> results) {
        State state = state(request);
        synchronized (state) {
            state.results.addAll(0, results);
            state.selectedRadius = results.get(0).getR();
        }
    }

    public static void expose(HttpServletRequest request) {
        State state = state(request);
        synchronized (state) {
            request.setAttribute("history", List.copyOf(state.results));
            request.setAttribute("selectedRadius", state.selectedRadius);
        }
    }
}
