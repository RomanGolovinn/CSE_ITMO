<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="partials/setup.jspf" %>
<%
    String error = (String) request.getAttribute("error");
    List<PointResult> results = (List<PointResult>) request.getAttribute("results");
    if (results == null) results = List.of();
%>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Результат проверки · Лабораторная №3</title>
    <link rel="stylesheet" href="<%= base %>/css/style.css?v=4">
</head>
<body>
<%@ include file="partials/header.jspf" %>
<main>
    <section class="results-section">
        <h2>Результат проверки</h2>
        <% if (error != null) { %>
        <p class="error" role="alert"><%= Html.escape(error) %></p>
        <% } else { %>
        <% List<PointResult> tablePoints = results; %>
        <%@ include file="partials/table.jspf" %>
        <% } %>
        <p><a id="backLink" href="<%= base %>/controller">Сформировать новый запрос</a></p>
    </section>
</main>
<footer class="footer">Веб-программирование · Лабораторная работа №3</footer>
</body>
</html>