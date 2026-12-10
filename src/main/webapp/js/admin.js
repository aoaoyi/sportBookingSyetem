/* =========================================================
   admin.js - Admin Dashboard and management pages (member D)
   1. Usage chart on the dashboard (Chart.js)
   2. Helpers for the management pages (used from the next step on):
      - confirm before delete
      - fill the "Edit" pop-up (Bootstrap modal) with the row's values
      - simple form checks
   ========================================================= */

(function () {
    'use strict';

    /* -----------------------------------------------------
       1. Usage chart
       ----------------------------------------------------- */
    var dataTag = document.getElementById('chart-data');
    if (dataTag && window.Chart) {
        initUsageChart(JSON.parse(dataTag.textContent));
    }

    function initUsageChart(data) {
        var MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July',
                      'August', 'September', 'October', 'November', 'December'];
        var BRAND = getComputedStyle(document.documentElement).getPropertyValue('--brand').trim() || '#1b5e30';

        var btnCompare = document.getElementById('btn-compare');
        var btnSingle = document.getElementById('btn-single');
        var btnSingleLabel = document.getElementById('btn-single-label');
        var menu = document.getElementById('facility-menu');
        var monthSelect = document.getElementById('month-select');
        var yearSelect = document.getElementById('year-select');
        var title = document.getElementById('chart-title');
        var canvas = document.getElementById('usage-chart');

        var mode = 'compare';     // 'compare' = bar chart, 'single' = line chart
        var facilityId = null;    // chosen facility in 'single' mode
        var chart = null;

        // drop-down list of facilities
        data.facilities.forEach(function (f) {
            var li = document.createElement('li');
            var a = document.createElement('button');
            a.type = 'button';
            a.className = 'dropdown-item';
            a.textContent = f.name;
            a.dataset.id = f.id;
            a.addEventListener('click', function () {
                mode = 'single';
                facilityId = f.id;
                btnSingleLabel.textContent = f.name;     // button shows the chosen facility
                menu.querySelectorAll('.dropdown-item').forEach(function (x) {
                    x.classList.toggle('active', x === a);
                });
                draw();
            });
            li.appendChild(a);
            menu.appendChild(li);
        });

        btnCompare.addEventListener('click', function () {
            mode = 'compare';
            draw();
        });
        monthSelect.addEventListener('change', draw);
        yearSelect.addEventListener('change', function () {
            yearSelect.form.submit();                    // other year = reload with that year's data
        });

        function facilityName(id) {
            for (var i = 0; i < data.facilities.length; i++) {
                if (data.facilities[i].id === id) return data.facilities[i].name;
            }
            return '';
        }

        function sum(list) {
            return list.reduce(function (a, b) { return a + b; }, 0);
        }

        function draw() {
            var m = parseInt(monthSelect.value, 10) - 1;           // 0..11
            var monthText = MONTHS[m] + ' ' + data.year;

            // highlight the active button (filled green), the other one outlined
            btnCompare.classList.toggle('btn-brand', mode === 'compare');
            btnCompare.classList.toggle('btn-outline-brand', mode !== 'compare');
            btnSingle.classList.toggle('btn-brand', mode === 'single');
            btnSingle.classList.toggle('btn-outline-brand', mode !== 'single');

            var config;
            if (mode === 'compare') {
                // bar chart: one bar per facility = bookings in the chosen month
                title.textContent = 'Bookings per facility - ' + monthText;
                config = {
                    type: 'bar',
                    data: {
                        labels: data.facilities.map(function (f) { return f.name; }),
                        datasets: [{
                            label: 'Bookings',
                            data: data.facilities.map(function (f) { return sum(data.counts[f.id][m]); }),
                            backgroundColor: BRAND,
                            borderRadius: 6,
                            maxBarThickness: 48
                        }]
                    }
                };
            } else {
                // line chart: bookings of one facility on every day of the chosen month
                var days = data.counts[facilityId][m];
                title.textContent = facilityName(facilityId) + ' - daily bookings, ' + monthText;
                config = {
                    type: 'line',
                    data: {
                        labels: days.map(function (_, i) { return i + 1; }),
                        datasets: [{
                            label: 'Bookings',
                            data: days,
                            borderColor: BRAND,
                            backgroundColor: 'rgba(27, 94, 48, .12)',
                            fill: true,
                            tension: .3,
                            pointRadius: 3
                        }]
                    }
                };
            }

            config.options = {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { display: false } },
                scales: {
                    y: { beginAtZero: true, ticks: { precision: 0 }, title: { display: true, text: 'Bookings' } },
                    x: { title: { display: true, text: mode === 'compare' ? 'Facility' : 'Day of month' } }
                }
            };

            if (chart) chart.destroy();
            chart = new Chart(canvas, config);
        }

        draw();
    }

    /* -----------------------------------------------------
       2a. Confirm before delete
       <form data-confirm="Delete this category?"> ... </form>
       ----------------------------------------------------- */
    document.querySelectorAll('form[data-confirm]').forEach(function (form) {
        form.addEventListener('submit', function (e) {
            if (!window.confirm(form.dataset.confirm)) {
                e.preventDefault();
            }
        });
    });

    /* -----------------------------------------------------
       2b. Edit pop-up
       The Edit button carries the row's values in data-field-* attributes:
         <button data-bs-toggle="modal" data-bs-target="#editModal"
                 data-field-id="3" data-field-name="Aquatic">Edit</button>
       When the modal opens, each value is copied into the form field
       with the same name (name="id", name="name", ...).
       ----------------------------------------------------- */
    document.querySelectorAll('.modal').forEach(function (modal) {
        modal.addEventListener('show.bs.modal', function (event) {
            var button = event.relatedTarget;
            if (!button) return;
            var form = modal.querySelector('form');
            if (!form) return;
            // data-modal-title="Edit category" -> heading of the pop-up
            var heading = modal.querySelector('.modal-title');
            if (heading && button.dataset.modalTitle) {
                heading.textContent = button.dataset.modalTitle;
            }
            Object.keys(button.dataset).forEach(function (key) {
                if (key.indexOf('field') !== 0) return;
                // data-field-rate-per-hour -> fieldRatePerHour -> ratePerHour
                var name = key.charAt(5).toLowerCase() + key.slice(6);
                var input = form.elements[name];
                if (!input) return;
                if (input.type === 'checkbox') {
                    input.checked = button.dataset[key] === 'true';
                } else {
                    input.value = button.dataset[key];
                }
            });
            form.classList.remove('was-validated');
        });
    });

    /* -----------------------------------------------------
       2c. <select data-autosubmit> sends its form as soon as it changes
           (e.g. choosing another facility on the time slot page)
       ----------------------------------------------------- */
    document.querySelectorAll('select[data-autosubmit]').forEach(function (select) {
        select.addEventListener('change', function () {
            select.form.submit();
        });
    });

    /* -----------------------------------------------------
       2d. Form checks (JavaScript validation)
       Forms with class "needs-validation" are checked before sending.
       Extra rules: data-after="otherField" -> this time/date must be after that field;
                    data-not-before="otherField" -> it may be the same, but not earlier.
       ----------------------------------------------------- */
    document.querySelectorAll('form.needs-validation').forEach(function (form) {
        form.addEventListener('submit', function (e) {
            form.querySelectorAll('[data-after]').forEach(function (input) {
                var other = form.elements[input.dataset.after];
                var ok = !other || !input.value || !other.value || input.value > other.value;
                input.setCustomValidity(ok ? '' : 'Must be after ' + input.dataset.after.replace(/([A-Z])/g, ' $1').toLowerCase());
            });
            // data-not-before="otherField" -> same day is fine, earlier is not (e.g. end date)
            form.querySelectorAll('[data-not-before]').forEach(function (input) {
                var other = form.elements[input.dataset.notBefore];
                var ok = !other || !input.value || !other.value || input.value >= other.value;
                input.setCustomValidity(ok ? '' : 'Cannot be before ' + input.dataset.notBefore.replace(/([A-Z])/g, ' $1').toLowerCase());
            });
            if (!form.checkValidity()) {
                e.preventDefault();
                e.stopPropagation();
            }
            form.classList.add('was-validated');
        });
    });
})();
