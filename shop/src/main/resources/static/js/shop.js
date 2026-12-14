// Drobne udogodnienia sklepu. Wszystko działa też bez JavaScriptu (zwykłe linki i formularze).
(function () {
    'use strict';

    // Galeria: miniatura podmienia duże zdjęcie zamiast otwierać plik.
    var main = document.getElementById('gallery-main');
    document.querySelectorAll('.thumb[data-large]').forEach(function (thumb) {
        thumb.addEventListener('click', function (event) {
            if (!main) {
                return;
            }
            event.preventDefault();
            // Krótkie przenikanie zamiast skoku między zdjęciami.
            main.classList.add('swapping');
            window.setTimeout(function () {
                main.src = thumb.getAttribute('data-large');
                main.classList.remove('swapping');
            }, 180);
            document.querySelectorAll('.thumb').forEach(function (other) {
                other.removeAttribute('aria-current');
            });
            thumb.setAttribute('aria-current', 'true');
        });
    });

    // Filtry i sortowanie zatwierdzają się same po zmianie.
    document.querySelectorAll('[data-autosubmit]').forEach(function (field) {
        field.addEventListener('change', function () {
            var form = field.form;
            if (form) {
                form.requestSubmit ? form.requestSubmit() : form.submit();
            }
        });
    });

    // Na telefonie panel filtrów startuje zwinięty, żeby produkty były od razu widoczne.
    var panel = document.getElementById('filter-panel');
    if (panel && window.matchMedia && window.matchMedia('(max-width: 900px)').matches) {
        panel.removeAttribute('open');
    }

    // Dostawa przy zamówieniu wydruku: pokazuje tylko potrzebne pola i aktualizuje sumę.
    var shippingRadios = document.querySelectorAll('[data-shipping]');
    function showShipping() {
        var chosen = document.querySelector('[data-shipping]:checked');
        if (!chosen) {
            return;
        }
        document.querySelectorAll('[data-for]').forEach(function (block) {
            block.hidden = block.getAttribute('data-for') !== chosen.value;
        });
        var total = document.getElementById('quote-total');
        if (total) {
            total.textContent = chosen.getAttribute('data-total');
        }
    }
    shippingRadios.forEach(function (radio) {
        radio.addEventListener('change', showShipping);
    });
    showShipping();

    // Przyciski − / + przy ilości.
    document.querySelectorAll('.stepper').forEach(function (stepper) {
        var input = stepper.querySelector('input');
        stepper.querySelectorAll('[data-step]').forEach(function (button) {
            button.addEventListener('click', function () {
                var next = (parseInt(input.value, 10) || 1) + parseInt(button.getAttribute('data-step'), 10);
                var max = parseInt(input.max, 10) || next;
                input.value = Math.max(1, Math.min(max, next));
            });
        });
    });
}());
