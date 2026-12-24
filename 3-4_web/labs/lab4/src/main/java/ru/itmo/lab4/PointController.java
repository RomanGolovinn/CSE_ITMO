package ru.itmo.lab4;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PointController {
    private final PointHistory history;

    public PointController(PointHistory history) {
        this.history = history;
    }

    @GetMapping("/")
    public String statistics(Model model) {
        model.addAttribute("stats", history.getStats());
        return "statistics";
    }

    @PostMapping("/clear")
    public String clear() {
        history.clear();
        return "redirect:/";
    }

    @GetMapping("/points")
    public String points(@RequestParam(name = "r", defaultValue = "0") int r, Model model) {
        model.addAttribute("radius", r >= 1 && r <= 5 ? r : null);
        model.addAttribute("points", history.getPoints());
        return "points";
    }

    @PostMapping("/points")
    public String check(@RequestParam MultiValueMap<String, String> params,
                        Model model, HttpServletResponse response) {
        try {
            Point point = PointValidator.parse(params);
            history.add(point);
            return "redirect:/points?r=" + point.r();
        } catch (IllegalArgumentException ex) {
            response.setStatus(400);
            model.addAttribute("error", ex.getMessage());
            return points(0, model);
        }
    }
}