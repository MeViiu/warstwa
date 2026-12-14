// Ruch na stronie: pojawianie się przy przewijaniu, liczniki, karty reagujące na kursor,
// nagłówek przy przewijaniu i znikające powiadomienia. Bez JavaScriptu strona wygląda tak samo, tylko stoi.
(function () {
    'use strict';
    var root = document.documentElement;
    var calm = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    root.classList.add('js');

    // Kolejne elementy siatki pojawiają się jeden po drugim.
    document.querySelectorAll('[data-stagger]').forEach(function (group) {
        Array.prototype.forEach.call(group.children, function (child, index) {
            child.style.setProperty('--i', String(Math.min(index, 12)));
        });
    });

    function countUp(element) {
        var target = parseInt(element.getAttribute('data-count'), 10);
        if (isNaN(target) || calm) {
            return;
        }
        var start = null;
        var duration = 1200;
        function frame(time) {
            start = start || time;
            var progress = Math.min(1, (time - start) / duration);
            var eased = 1 - Math.pow(1 - progress, 3);
            element.textContent = String(Math.round(target * eased));
            if (progress < 1) {
                window.requestAnimationFrame(frame);
            }
        }
        window.requestAnimationFrame(frame);
    }

    var revealed = document.querySelectorAll('[data-reveal]');
    if ('IntersectionObserver' in window && !calm) {
        var observer = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (!entry.isIntersecting) {
                    return;
                }
                entry.target.classList.add('is-visible');
                entry.target.querySelectorAll('[data-count]').forEach(countUp);
                observer.unobserve(entry.target);
            });
        }, {threshold: 0.12, rootMargin: '0px 0px -40px 0px'});
        revealed.forEach(function (element) {
            observer.observe(element);
        });
    } else {
        revealed.forEach(function (element) {
            element.classList.add('is-visible');
        });
    }

    // Nagłówek dostaje cień, gdy strona jest przewinięta.
    var header = document.querySelector('.site-header');
    function onScroll() {
        if (header) {
            header.classList.toggle('scrolled', window.scrollY > 8);
        }
    }
    window.addEventListener('scroll', onScroll, {passive: true});
    onScroll();

    // Karty produktów lekko się przechylają za kursorem (tylko mysz, nie ekran dotykowy).
    var finePointer = window.matchMedia && window.matchMedia('(pointer: fine)').matches;
    if (finePointer && !calm) {
        document.querySelectorAll('[data-tilt]').forEach(function (card) {
            card.addEventListener('pointermove', function (event) {
                var box = card.getBoundingClientRect();
                var x = (event.clientX - box.left) / box.width;
                var y = (event.clientY - box.top) / box.height;
                card.style.setProperty('--rx', ((0.5 - y) * 7).toFixed(2) + 'deg');
                card.style.setProperty('--ry', ((x - 0.5) * 9).toFixed(2) + 'deg');
                card.style.setProperty('--mx', (x * 100).toFixed(1) + '%');
                card.style.setProperty('--my', (y * 100).toFixed(1) + '%');
                card.classList.add('tilting');
            });
            card.addEventListener('pointerleave', function () {
                card.classList.remove('tilting');
                card.style.setProperty('--rx', '0deg');
                card.style.setProperty('--ry', '0deg');
            });
        });

        // Powiększenie zdjęcia produktu w miejscu kursora.
        var zoom = document.querySelector('.gallery-main');
        if (zoom) {
            zoom.addEventListener('pointermove', function (event) {
                var box = zoom.getBoundingClientRect();
                zoom.style.setProperty('--zx', ((event.clientX - box.left) / box.width * 100).toFixed(1) + '%');
                zoom.style.setProperty('--zy', ((event.clientY - box.top) / box.height * 100).toFixed(1) + '%');
            });
        }
    }

    // Strona oczekiwania na potwierdzenie płatności odświeża się sama.
    var refresh = document.querySelector('[data-auto-refresh]');
    if (refresh) {
        window.setTimeout(function () {
            window.location.reload();
        }, parseInt(refresh.getAttribute('data-auto-refresh'), 10) * 1000);
    }

    // Powiadomienie znika samo po kilku sekundach.
    var toast = document.querySelector('.toast');
    if (toast) {
        window.setTimeout(function () {
            toast.classList.add('leaving');
        }, 4200);
    }
}());
