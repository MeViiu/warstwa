// Wycena na żywo: zmiana opcji (skala, materiał, jakość, wypełnienie, ilość) przelicza cenę bez przeładowania.
// Bez JavaScriptu działa zwykły formularz z przyciskiem „Przelicz”. Odpowiedź wstawiamy zawsze jako tekst.
(function () {
    'use strict';
    var form = document.querySelector('[data-requote]');
    if (!form || !window.fetch) {
        return;
    }
    var status = form.querySelector('[data-live-status]');
    var range = form.querySelector('[data-scale-range]');
    var rangeValue = form.querySelector('[data-scale-value]');
    var labels = {
        updating: document.documentElement.lang === 'en' ? 'Recalculating…' : 'Przeliczam…',
        updated: document.documentElement.lang === 'en' ? 'Price updated' : 'Cena zaktualizowana'
    };
    var timer = null;
    var sequence = 0;

    function setText(selector, value) {
        document.querySelectorAll(selector).forEach(function (element) {
            element.textContent = value;
        });
    }

    function pulse(element) {
        if (!element) {
            return;
        }
        element.classList.remove('pulse');
        void element.offsetWidth; // ponowne uruchomienie animacji
        element.classList.add('pulse');
    }

    function apply(data) {
        ['price', 'unitPrice', 'priceFor', 'size', 'volume', 'grams', 'time', 'ready', 'parts'].forEach(function (key) {
            setText('[data-live="' + key + '"]', data[key]);
        });
        pulse(document.querySelector('[data-live="price"]'));
        var minimum = document.querySelector('[data-live-minimum]');
        if (minimum) {
            minimum.hidden = !data.minimumApplied;
        }
        Object.keys(data.shipping || {}).forEach(function (method) {
            setText('[data-live-ship="' + method + '"]', data.shipping[method]);
            var radio = document.querySelector('[data-shipping][value="' + method + '"]');
            if (radio) {
                radio.setAttribute('data-total', data.totals[method]);
                if (radio.checked) {
                    var total = document.getElementById('quote-total');
                    if (total) {
                        total.textContent = data.totals[method];
                        pulse(total);
                    }
                }
            }
        });
        document.querySelectorAll('.material-option').forEach(function (option) {
            var material = option.getAttribute('data-material');
            option.classList.toggle('chosen', material === data.material);
            if (data.alternatives && data.alternatives[material]) {
                setText('[data-live-alt="' + material + '"]', data.alternatives[material]);
            }
        });
        document.querySelectorAll('[data-cheapest]').forEach(function (tag) {
            tag.classList.toggle('show', tag.getAttribute('data-cheapest') === data.cheapest);
        });
    }

    function showStatus(text, isProblem) {
        if (!status) {
            return;
        }
        status.textContent = text;
        status.classList.toggle('problem-text', Boolean(isProblem));
        status.classList.add('visible');
    }

    function send() {
        var mine = ++sequence;
        form.classList.add('updating');
        showStatus(labels.updating, false);
        window.fetch(form.action, {
            method: 'POST',
            headers: {'Accept': 'application/json'},
            body: new URLSearchParams(new FormData(form)),
            credentials: 'same-origin'
        }).then(function (response) {
            return response.json().then(function (body) {
                return {ok: response.ok, body: body};
            });
        }).then(function (result) {
            if (mine !== sequence) {
                return; // przyszła już nowsza odpowiedź
            }
            form.classList.remove('updating');
            if (result.ok) {
                apply(result.body);
                showStatus(labels.updated, false);
            } else {
                showStatus(result.body.problem || '', true);
            }
        }).catch(function () {
            form.classList.remove('updating');
            form.submit();
        });
    }

    function schedule() {
        window.clearTimeout(timer);
        timer = window.setTimeout(send, 350);
    }

    form.addEventListener('change', schedule);
    form.addEventListener('input', function (event) {
        if (event.target === range && rangeValue) {
            rangeValue.textContent = range.value + ' %';
        }
        if (event.target.type !== 'text') {
            schedule();
        }
    });
    form.addEventListener('submit', function (event) {
        event.preventDefault();
        send();
    });

    document.querySelectorAll('.material-option').forEach(function (option) {
        option.addEventListener('click', function () {
            var select = form.querySelector('#material');
            select.value = option.getAttribute('data-material');
            select.dispatchEvent(new Event('change', {bubbles: true}));
        });
    });
}());
