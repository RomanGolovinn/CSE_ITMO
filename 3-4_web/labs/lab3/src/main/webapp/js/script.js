"use strict";

(() => {
    const canvas = document.getElementById("coordinateCanvas");
    if (!canvas) return;

    const ctx = canvas.getContext("2d");
    const form = document.getElementById("pointForm");
    const xInput = document.getElementById("x");
    const rInput = document.getElementById("r");
    const xError = document.getElementById("xError");
    const yError = document.getElementById("yError");
    const rError = document.getElementById("rError");
    const formMessage = document.getElementById("formMessage");
    const graphMessage = document.getElementById("graphMessage");
    const resultsBody = document.getElementById("resultsBody");
    const originX = 340;
    const originY = 250;
    const scale = 40;
    let radius = Number(canvas.dataset.radius) || null;
    const results = Array.from(document.querySelectorAll("#pointHistory [data-x]"), point => ({
        x: Number(point.dataset.x),
        y: Number(point.dataset.y),
        r: Number(point.dataset.r),
        hit: point.dataset.hit === "true",
        checkedAt: point.dataset.checkedAt || ""
    }));

    function parseNumber(raw) {
        if (raw.length > 32 || !/^[+-]?(?:\d+(?:[.,]\d{1,10})?|[.,]\d{1,10})$/.test(raw.trim())) return null;
        const value = Number(raw.trim().replace(",", "."));
        return Number.isFinite(value) ? value : null;
    }

    function clearErrors() {
        if (xError) xError.textContent = "";
        if (yError) yError.textContent = "";
        if (rError) rError.textContent = "";
        if (formMessage) {
            formMessage.textContent = "";
            formMessage.className = "form-message";
        }
    }

    function validateForm() {
        clearErrors();
        const x = parseNumber(xInput.value);
        const ys = Array.from(form.querySelectorAll('input[name="y"]:checked'), input => Number(input.value));
        let valid = true;
        if (x === null) {
            xError.textContent = "Введите десятичное число (до 10 знаков после запятой).";
            valid = false;
        } else if (x < -5 || x > 3) {
            xError.textContent = "X должен быть от −5 до 3 включительно.";
            valid = false;
        }
        if (ys.length === 0) {
            yError.textContent = "Выберите хотя бы одно значение Y.";
            valid = false;
        }
        if (![1, 2, 3, 4, 5].includes(radius)) {
            rError.textContent = "Выберите радиус R.";
            valid = false;
        }
        xInput.setAttribute("aria-invalid", String(x === null || x < -5 || x > 3));
        return {valid, x, ys, r: radius};
    }

    function checkPoint(parameters) {
        const url = new URL(canvas.dataset.controller, window.location.origin);
        url.search = parameters.toString();
        window.location.assign(url.toString());
    }

    function renderResults() {
        if (!resultsBody) return;
        resultsBody.replaceChildren();
        if (results.length === 0) {
            const row = document.createElement("tr");
            row.className = "empty-row";
            const cell = document.createElement("td");
            cell.colSpan = 5;
            cell.textContent = "История проверок пуста.";
            row.appendChild(cell);
            resultsBody.appendChild(row);
            return;
        }
        results.forEach(result => {
            const row = document.createElement("tr");
            row.className = "point-row";
            [result.x, result.y, result.r].forEach(value => {
                const cell = document.createElement("td");
                cell.textContent = String(value);
                row.appendChild(cell);
            });
            const outcome = document.createElement("td");
            outcome.className = result.hit ? "result-hit" : "result-miss";
            outcome.textContent = result.hit ? "Попадание" : "Промах";
            row.appendChild(outcome);
            const time = document.createElement("td");
            time.textContent = result.checkedAt || "—";
            row.appendChild(time);
            resultsBody.appendChild(row);
        });
    }

    function setRadius(value, announce = true) {
        radius = value;
        if (rInput) rInput.value = String(value);
        document.querySelectorAll(".radius-button").forEach(button => {
            button.setAttribute("aria-pressed", String(Number(button.dataset.radius) === value));
        });
        if (rError) rError.textContent = "";
        if (announce && graphMessage) graphMessage.textContent = `Выбран R = ${value}. Можно выбрать точку.`;
        drawCanvas();
    }

    function drawCanvas() {
        if (!ctx) return;
        const drawingRadius = (radius || 4) * scale;
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        ctx.save();
        ctx.fillStyle = "#3399e8";
        ctx.beginPath();
        ctx.moveTo(originX, originY);
        ctx.arc(originX, originY, drawingRadius, -Math.PI / 2, 0);
        ctx.closePath();
        ctx.fill();
        ctx.beginPath();
        ctx.moveTo(originX - drawingRadius, originY);
        ctx.lineTo(originX, originY - drawingRadius / 2);
        ctx.lineTo(originX, originY);
        ctx.closePath();
        ctx.fill();
        ctx.fillRect(originX, originY, drawingRadius / 2, drawingRadius);
        ctx.restore();
        drawAxes(drawingRadius);
        results.slice().reverse().filter(point => Number(point.r) === radius).forEach(point => {
            const px = originX + Number(point.x) * scale;
            const py = originY - Number(point.y) * scale;
            if (px < 0 || px > canvas.width || py < 0 || py > canvas.height) return;
            ctx.beginPath();
            ctx.arc(px, py, 5, 0, Math.PI * 2);
            ctx.fillStyle = point.hit ? "#198754" : "#c62828";
            ctx.fill();
            ctx.strokeStyle = "#111";
            ctx.stroke();
        });
    }

    function drawAxes(drawingRadius) {
        ctx.save();
        ctx.strokeStyle = "#111";
        ctx.fillStyle = "#111";
        ctx.lineWidth = 1;
        ctx.font = "15px Arial";
        line(20, originY, canvas.width - 20, originY);
        line(canvas.width - 20, originY, canvas.width - 29, originY - 4);
        line(canvas.width - 20, originY, canvas.width - 29, originY + 4);
        line(originX, canvas.height - 20, originX, 20);
        line(originX, 20, originX - 4, 29);
        line(originX, 20, originX + 4, 29);
        ctx.fillText("x", canvas.width - 13, originY + 5);
        ctx.fillText("y", originX + 8, 18);
        [[-1, "−R"], [-.5, "−R/2"], [.5, "R/2"], [1, "R"]].forEach(([factor, label]) => {
            const x = originX + drawingRadius * factor;
            const y = originY - drawingRadius * factor;
            line(x, originY - 4, x, originY + 4);
            line(originX - 4, y, originX + 4, y);
            ctx.fillText(label, x - 14, originY - 10);
            ctx.fillText(label, originX + 10, y + 5);
        });
        ctx.fillText("0", originX - 16, originY + 18);
        ctx.restore();
    }

    function line(x1, y1, x2, y2) {
        ctx.beginPath();
        ctx.moveTo(x1, y1);
        ctx.lineTo(x2, y2);
        ctx.stroke();
    }

    document.querySelectorAll(".radius-button").forEach(button => {
        button.addEventListener("click", () => setRadius(Number(button.dataset.radius)));
    });

    if (form) form.addEventListener("submit", event => {
        event.preventDefault();
        const validation = validateForm();
        if (!validation.valid) {
            formMessage.textContent = "Исправьте ошибки в форме.";
            formMessage.className = "form-message error";
            return;
        }
        const parameters = new URLSearchParams({source: "form", x: String(validation.x), r: String(validation.r)});
        validation.ys.forEach(y => parameters.append("y", String(y)));
        checkPoint(parameters);
    });

    canvas.addEventListener("click", event => {
        if (!radius) {
            graphMessage.textContent = "Невозможно определить координаты: сначала выберите радиус R.";
            return;
        }
        const bounds = canvas.getBoundingClientRect();
        const x = ((event.clientX - bounds.left) * canvas.width / bounds.width - originX) / scale;
        const y = (originY - (event.clientY - bounds.top) * canvas.height / bounds.height) / scale;
        const parameters = new URLSearchParams({source: "graph", x: x.toFixed(6), y: y.toFixed(6), r: String(radius)});
        checkPoint(parameters);
    });

    graphMessage.textContent = radius
        ? `Выбран R = ${radius}. Можно выбрать точку.`
        : "Область показана схематично. Сначала выберите радиус R.";
    if (form) renderResults();
    drawCanvas();
})();
