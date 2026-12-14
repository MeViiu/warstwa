// Przełącznik motywu. Bez wyboru strona idzie za ustawieniem urządzenia; wybór zapisujemy
// w ciasteczku, żeby serwer od razu wysłał stronę w dobrym motywie (bez mignięcia).
(function () {
    'use strict';
    var button = document.getElementById('theme-toggle');
    if (!button) {
        return;
    }
    button.addEventListener('click', function () {
        var root = document.documentElement;
        var prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
        var current = root.getAttribute('data-theme') || (prefersDark ? 'dark' : 'light');
        var next = current === 'dark' ? 'light' : 'dark';
        root.setAttribute('data-theme', next);
        document.cookie = 'theme=' + next + '; Path=/; Max-Age=31536000; SameSite=Lax';
    });
}());
