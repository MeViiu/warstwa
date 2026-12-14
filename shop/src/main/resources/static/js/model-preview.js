// Podgląd 3D modelu STL lub 3MF jeszcze przed wysłaniem: plik czyta przeglądarka klienta, nic nie trafia na serwer,
// dopóki klient nie kliknie „Oblicz cenę”. Rysujemy na zwykłym płótnie 2D, bez zewnętrznych bibliotek.
(function () {
    'use strict';
    var input = document.getElementById('file');
    var zone = document.querySelector('.dropzone');
    var canvas = document.getElementById('stl-preview');
    if (!input || !zone || !canvas) {
        return;
    }
    var MAX_DRAWN = 25000;
    var info = document.getElementById('stl-info');
    var nameLabel = document.getElementById('stl-name');
    var calm = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    var frameId = null;

    ['dragenter', 'dragover'].forEach(function (type) {
        zone.addEventListener(type, function (event) {
            event.preventDefault();
            zone.classList.add('dragging');
        });
    });
    ['dragleave', 'drop'].forEach(function (type) {
        zone.addEventListener(type, function (event) {
            event.preventDefault();
            zone.classList.remove('dragging');
        });
    });
    zone.addEventListener('drop', function (event) {
        if (event.dataTransfer && event.dataTransfer.files.length) {
            input.files = event.dataTransfer.files;
            input.dispatchEvent(new Event('change'));
        }
    });

    input.addEventListener('change', function () {
        var file = input.files && input.files[0];
        if (!file) {
            return;
        }
        nameLabel.textContent = file.name + ' · ' + (file.size / 1048576).toFixed(1) + ' MB';
        zone.classList.add('has-file');
        var reader = new FileReader();
        reader.onload = function () {
            var buffer = reader.result;
            var bytes = new Uint8Array(buffer, 0, Math.min(4, buffer.byteLength));
            var isZip = bytes[0] === 0x50 && bytes[1] === 0x4b && bytes[2] === 3 && bytes[3] === 4;
            (isZip ? parseThreeMf(buffer) : Promise.resolve().then(function () { return parse(buffer); }))
                .then(show)
                .catch(function () {
                    canvas.hidden = true;
                    info.textContent = info.getAttribute('data-unreadable');
                });
        };
        reader.readAsArrayBuffer(file);
    });

    var form = input.form;
    if (form) {
        form.addEventListener('submit', function () {
            form.classList.add('working');
        });
    }

    function parse(buffer) {
        var view = new DataView(buffer);
        var count = buffer.byteLength >= 84 ? view.getUint32(80, true) : 0;
        var triangles = [];
        if (84 + count * 50 === buffer.byteLength) {
            var step = Math.max(1, Math.ceil(count / MAX_DRAWN));
            for (var t = 0; t < count; t += step) {
                var offset = 84 + t * 50 + 12;
                var tri = [];
                for (var i = 0; i < 9; i++) {
                    tri.push(view.getFloat32(offset + i * 4, true));
                }
                triangles.push(tri);
            }
        } else {
            var text = new TextDecoder('ascii').decode(buffer);
            var pattern = /vertex\s+(\S+)\s+(\S+)\s+(\S+)/gi;
            var match;
            var corner = [];
            while ((match = pattern.exec(text)) !== null) {
                corner.push(parseFloat(match[1]), parseFloat(match[2]), parseFloat(match[3]));
                if (corner.length === 9) {
                    triangles.push(corner);
                    corner = [];
                }
            }
            if (triangles.length > MAX_DRAWN) {
                var keep = Math.ceil(triangles.length / MAX_DRAWN);
                triangles = triangles.filter(function (unused, index) { return index % keep === 0; });
            }
        }
        if (!triangles.length) {
            throw new Error('empty');
        }
        return triangles;
    }

    // ----- 3MF: archiwum ZIP z modelem w XML. Rozpakowujemy tylko pliki *.model, z limitem rozmiaru. -----
    var MAX_UNZIPPED = 150 * 1024 * 1024;

    function zipEntries(buffer) {
        var view = new DataView(buffer);
        var end = -1;
        for (var i = buffer.byteLength - 22; i >= Math.max(0, buffer.byteLength - 65557); i--) {
            if (view.getUint32(i, true) === 0x06054b50) {
                end = i;
                break;
            }
        }
        if (end < 0) {
            throw new Error('not zip');
        }
        var count = view.getUint16(end + 10, true);
        var offset = view.getUint32(end + 16, true);
        var entries = [];
        for (var n = 0; n < count && n < 2000; n++) {
            if (view.getUint32(offset, true) !== 0x02014b50) {
                break;
            }
            var method = view.getUint16(offset + 10, true);
            var compressed = view.getUint32(offset + 20, true);
            var nameLength = view.getUint16(offset + 28, true);
            var extraLength = view.getUint16(offset + 30, true);
            var commentLength = view.getUint16(offset + 32, true);
            var local = view.getUint32(offset + 42, true);
            var name = new TextDecoder().decode(new Uint8Array(buffer, offset + 46, nameLength));
            entries.push({name: name.replace(/^\/+/, '').toLowerCase(), method: method, compressed: compressed, local: local});
            offset += 46 + nameLength + extraLength + commentLength;
        }
        return entries;
    }

    function readEntry(buffer, entry) {
        var view = new DataView(buffer);
        var start = entry.local + 30 + view.getUint16(entry.local + 26, true) + view.getUint16(entry.local + 28, true);
        var data = new Uint8Array(buffer, start, entry.compressed);
        if (entry.method === 0) {
            return Promise.resolve(new TextDecoder().decode(data));
        }
        if (entry.method !== 8 || !window.DecompressionStream) {
            return Promise.reject(new Error('unsupported'));
        }
        var stream = new Blob([data]).stream().pipeThrough(new DecompressionStream('deflate-raw'));
        return new Response(stream).arrayBuffer().then(function (unzipped) {
            if (unzipped.byteLength > MAX_UNZIPPED) {
                throw new Error('too large');
            }
            return new TextDecoder().decode(unzipped);
        });
    }

    function parseThreeMf(buffer) {
        var models = zipEntries(buffer).filter(function (entry) { return /\.model$/.test(entry.name); });
        return Promise.all(models.map(function (entry) {
            return readEntry(buffer, entry).then(function (text) {
                return {name: entry.name, doc: new DOMParser().parseFromString(text, 'application/xml')};
            });
        })).then(function (parsed) {
            var documents = {};
            parsed.forEach(function (item) { documents[item.name] = item.doc; });
            var rootName = documents['3d/3dmodel.model'] ? '3d/3dmodel.model' : parsed.length ? parsed[0].name : null;
            if (!rootName) {
                throw new Error('no model');
            }
            var triangles = [];
            var items = documents[rootName].getElementsByTagNameNS('*', 'item');
            for (var i = 0; i < items.length; i++) {
                collect(documents, rootName, items[i], identity(), 0, triangles);
            }
            if (!triangles.length) {
                throw new Error('empty');
            }
            if (triangles.length > MAX_DRAWN) {
                var keep = Math.ceil(triangles.length / MAX_DRAWN);
                triangles = triangles.filter(function (unused, index) { return index % keep === 0; });
            }
            var unit = documents[rootName].documentElement.getAttribute('unit') || 'millimeter';
            var scale = {micron: 0.001, millimeter: 1, centimeter: 10, inch: 25.4, foot: 304.8, meter: 1000}[unit] || 1;
            return triangles.map(function (tri) { return tri.map(function (value) { return value * scale; }); });
        });
    }

    function identity() {
        return [1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0];
    }

    function matrix(element) {
        var text = element.getAttribute('transform');
        var values = text ? text.trim().split(/\s+/).map(Number) : null;
        return values && values.length === 12 ? values : identity();
    }

    // Najpierw przekształcenie części, potem jej rodzica (jak w specyfikacji 3MF).
    function combine(first, then) {
        var result = [];
        for (var row = 0; row < 4; row++) {
            for (var col = 0; col < 3; col++) {
                var value = row === 3 ? then[9 + col] : 0;
                for (var k = 0; k < 3; k++) {
                    value += first[row * 3 + k] * then[k * 3 + col];
                }
                result.push(value);
            }
        }
        return result;
    }

    function collect(documents, docName, reference, parent, depth, out) {
        if (depth > 8 || out.length > MAX_DRAWN * 8) {
            return;
        }
        var path = null;
        for (var a = 0; a < reference.attributes.length; a++) {
            if (reference.attributes[a].localName === 'path') {
                path = reference.attributes[a].value;
            }
        }
        var name = path ? path.replace(/^\/+/, '').toLowerCase() : docName;
        var doc = documents[name];
        if (!doc) {
            return;
        }
        var transform = combine(matrix(reference), parent);
        var objects = doc.getElementsByTagNameNS('*', 'object');
        var object = null;
        for (var i = 0; i < objects.length; i++) {
            if (objects[i].getAttribute('id') === reference.getAttribute('objectid')) {
                object = objects[i];
                break;
            }
        }
        if (!object) {
            return;
        }
        var components = object.getElementsByTagNameNS('*', 'component');
        if (components.length) {
            for (var c = 0; c < components.length; c++) {
                collect(documents, name, components[c], transform, depth + 1, out);
            }
            return;
        }
        var vertexElements = object.getElementsByTagNameNS('*', 'vertex');
        var vertices = new Float64Array(vertexElements.length * 3);
        for (var v = 0; v < vertexElements.length; v++) {
            var x = +vertexElements[v].getAttribute('x');
            var y = +vertexElements[v].getAttribute('y');
            var z = +vertexElements[v].getAttribute('z');
            vertices[v * 3] = x * transform[0] + y * transform[3] + z * transform[6] + transform[9];
            vertices[v * 3 + 1] = x * transform[1] + y * transform[4] + z * transform[7] + transform[10];
            vertices[v * 3 + 2] = x * transform[2] + y * transform[5] + z * transform[8] + transform[11];
        }
        var triangleElements = object.getElementsByTagNameNS('*', 'triangle');
        for (var t = 0; t < triangleElements.length; t++) {
            var tri = [];
            ['v1', 'v2', 'v3'].forEach(function (attribute) {
                var index = +triangleElements[t].getAttribute(attribute);
                tri.push(vertices[index * 3], vertices[index * 3 + 1], vertices[index * 3 + 2]);
            });
            out.push(tri);
        }
    }

    function show(triangles) {
        var min = [Infinity, Infinity, Infinity];
        var max = [-Infinity, -Infinity, -Infinity];
        triangles.forEach(function (tri) {
            for (var i = 0; i < 9; i++) {
                min[i % 3] = Math.min(min[i % 3], tri[i]);
                max[i % 3] = Math.max(max[i % 3], tri[i]);
            }
        });
        var size = [max[0] - min[0], max[1] - min[1], max[2] - min[2]];
        var scale = 1 / Math.max(size[0], size[1], size[2]);
        var centre = [(min[0] + max[0]) / 2, (min[1] + max[1]) / 2, (min[2] + max[2]) / 2];
        info.textContent = size.map(function (s) { return s.toFixed(1); }).join(' × ') + ' mm';
        canvas.hidden = false;
        var colour = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim() || '#e2550f';
        var rgb = toRgb(colour);
        var angle = 0.6;
        if (frameId) {
            window.cancelAnimationFrame(frameId);
        }
        function draw() {
            var context = canvas.getContext('2d');
            var ratio = window.devicePixelRatio || 1;
            var width = canvas.clientWidth;
            var height = canvas.clientHeight;
            canvas.width = width * ratio;
            canvas.height = height * ratio;
            context.setTransform(ratio, 0, 0, ratio, 0, 0);
            context.clearRect(0, 0, width, height);
            var cos = Math.cos(angle);
            var sin = Math.sin(angle);
            var tilt = 0.45;
            var ct = Math.cos(tilt);
            var st = Math.sin(tilt);
            var zoom = Math.min(width, height) * 0.62;
            var faces = triangles.map(function (tri) {
                var p = [];
                for (var i = 0; i < 9; i += 3) {
                    var x = (tri[i] - centre[0]) * scale;
                    var y = (tri[i + 1] - centre[1]) * scale;
                    var z = (tri[i + 2] - centre[2]) * scale;
                    var rx = x * cos - y * sin;
                    var ry = x * sin + y * cos;
                    // Oś Z modelu (wysokość wydruku) jest pionowo na ekranie.
                    var sy = z * ct - ry * st;
                    var depth = z * st + ry * ct;
                    p.push(rx, sy, depth);
                }
                var ux = p[3] - p[0], uy = p[4] - p[1], uz = p[5] - p[2];
                var vx = p[6] - p[0], vy = p[7] - p[1], vz = p[8] - p[2];
                var nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
                var length = Math.sqrt(nx * nx + ny * ny + nz * nz) || 1;
                var light = Math.abs((nx * -0.4 + ny * 0.6 + nz * -0.7) / length);
                return {p: p, depth: (p[2] + p[5] + p[8]) / 3, light: 0.35 + 0.65 * light};
            });
            faces.sort(function (a, b) { return b.depth - a.depth; });
            faces.forEach(function (face) {
                var p = face.p;
                context.beginPath();
                context.moveTo(width / 2 + p[0] * zoom, height / 2 - p[1] * zoom);
                context.lineTo(width / 2 + p[3] * zoom, height / 2 - p[4] * zoom);
                context.lineTo(width / 2 + p[6] * zoom, height / 2 - p[7] * zoom);
                context.closePath();
                context.fillStyle = 'rgb(' + Math.round(rgb[0] * face.light) + ',' + Math.round(rgb[1] * face.light)
                    + ',' + Math.round(rgb[2] * face.light) + ')';
                context.fill();
            });
            if (!calm) {
                angle += 0.012;
                frameId = window.requestAnimationFrame(draw);
            }
        }
        draw();
    }

    function toRgb(colour) {
        var hex = colour.replace('#', '');
        if (hex.length !== 6) {
            return [226, 85, 15];
        }
        return [parseInt(hex.slice(0, 2), 16), parseInt(hex.slice(2, 4), 16), parseInt(hex.slice(4, 6), 16)];
    }
}());
