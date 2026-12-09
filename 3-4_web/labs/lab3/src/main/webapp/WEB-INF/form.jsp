<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="partials/setup.jspf" %>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Лабораторная №3 · Вариант 2854</title>
    <link rel="stylesheet" href="<%= base %>/css/style.css?v=4">
    <script src="<%= base %>/js/script.js?v=5" defer></script>
</head>
<body>
<%@ include file="partials/header.jspf" %>
<main>
    <%@ include file="partials/graph.jspf" %>
    <section class="form-section">
        <h2>Проверка точки</h2>
        <noscript><p class="error">Для выбора радиуса и интерактивного графика включите JavaScript.</p></noscript>
        <form id="pointForm" action="<%= base %>/controller" method="get" novalidate>
            <input type="hidden" name="source" value="form">
            <div class="form-row">
                <label for="x">X:</label>
                <input id="x" name="x" type="text" inputmode="decimal" maxlength="32"
                       placeholder="от −5 до 3 включительно" aria-describedby="xError" autocomplete="off">
                <small id="xError" class="field-error" aria-live="polite"></small>
            </div>
            <fieldset class="form-row choice-row">
                <legend>Y</legend>
                <div class="choice-group">
                    <% for (int y = -4; y <= 4; y++) { %>
                    <label class="choice-option"><input type="checkbox" name="y" value="<%= y %>"> <%= y %></label>
                    <% } %>
                </div>
                <small id="yError" class="field-error" aria-live="polite"></small>
            </fieldset>
            <fieldset class="form-row choice-row">
                <legend>R</legend>
                <input type="hidden" id="r" name="r" value="<%= selectedRadius == null ? "" : Html.number(selectedRadius) %>">
                <div class="choice-group">
                    <% for (int r = 1; r <= 5; r++) { %>
                    <button type="button" class="radius-button" data-radius="<%= r %>"
                            aria-pressed="<%= selectedRadius != null && selectedRadius == r %>"><%= r %></button>
                    <% } %>
                </div>
                <small id="rError" class="field-error" aria-live="polite"></small>
            </fieldset>
            <button type="submit" class="submit-button">Проверить точку</button>
            <p id="formMessage" class="form-message" role="status" aria-live="polite"></p>
        </form>
    </section>
    <section class="results-section">
        <h2>Результаты проверок</h2>
        <% List<PointResult> tablePoints = history; %>
        <%@ include file="partials/table.jspf" %>
    </section>
</main>
<footer class="footer">Веб-программирование · Лабораторная работа №3</footer>
</body>
</html>