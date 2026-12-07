// =========================================================
// booking.js - Availability & Booking page
//   - live summary and total while the user picks slots / equipment
//   - +/- buttons for equipment quantity
//   - validation before the form is sent
// The server checks everything again, this is only for a better experience.
// =========================================================

(function () {
    "use strict";

    var MAX_QTY = 10;

    // ---------- Step 1: facility + date ----------
    var searchForm = document.getElementById("searchForm");
    if (searchForm) {
        var facilitySelect = document.getElementById("facilityId");
        var dateInput = document.getElementById("date");

        // reload the grid as soon as the facility or date changes
        facilitySelect.addEventListener("change", function () {
            if (facilitySelect.value) searchForm.submit();
        });
        dateInput.addEventListener("change", function () {
            if (facilitySelect.value && isDateInRange(dateInput)) searchForm.submit();
        });

        searchForm.addEventListener("submit", function (e) {
            if (!facilitySelect.value) {
                e.preventDefault();
                alert("Please choose a facility.");
            } else if (!isDateInRange(dateInput)) {
                e.preventDefault();
                alert("Please choose a date between " + dateInput.min + " and " + dateInput.max + ".");
            }
        });
    }

    function isDateInRange(input) {
        // yyyy-mm-dd strings compare correctly as text
        return input.value !== "" && input.value >= input.min && input.value <= input.max;
    }

    // ---------- any form with data-confirm (Pay, Cancel) asks first ----------
    document.querySelectorAll("form[data-confirm]").forEach(function (f) {
        f.addEventListener("submit", function (e) {
            if (!confirm(f.dataset.confirm)) {
                e.preventDefault();
                return;
            }
            var btn = f.querySelector("button[type=submit]");
            if (btn) btn.disabled = true;   // no double submit
        });
    });

    // ---------- Step 2 + 3: slots, equipment, summary ----------
    var form = document.getElementById("bookingForm");
    if (!form) return;

    var slotInputs = form.querySelectorAll(".slot-input");
    var qtyInputs = form.querySelectorAll(".qty-input");
    var summarySlots = document.getElementById("summarySlots");
    var summaryEquipment = document.getElementById("summaryEquipment");
    var summaryTotal = document.getElementById("summaryTotal");
    var bookBtn = document.getElementById("bookBtn");
    var formError = document.getElementById("formError");

    slotInputs.forEach(function (input) {
        input.addEventListener("change", updateSummary);
    });

    qtyInputs.forEach(function (input) {
        input.addEventListener("input", updateSummary);
        input.addEventListener("blur", function () {
            input.value = clampQty(input.value);
            updateSummary();
        });
    });

    form.querySelectorAll(".qty-btn").forEach(function (btn) {
        btn.addEventListener("click", function () {
            var input = btn.parentElement.querySelector(".qty-input");
            input.value = clampQty(Number(input.value || 0) + Number(btn.dataset.step));
            updateSummary();
        });
    });

    form.addEventListener("submit", function (e) {
        var problem = validate();
        if (problem) {
            e.preventDefault();
            showError(problem);
            return;
        }
        var total = summaryTotal.textContent;
        var ok = confirm("Reserve " + form.dataset.facility + " on " + form.dataset.date
                         + "\nTotal: RM " + total
                         + "\n\nYou will then have 24 hours to pay before the booking is cancelled.");
        if (!ok) {
            e.preventDefault();
            return;
        }
        // stop double-clicks from sending the form twice
        if (bookBtn) {
            bookBtn.disabled = true;
            bookBtn.textContent = "Reserving...";
        }
    });

    function selectedSlots() {
        return Array.prototype.filter.call(slotInputs, function (i) { return i.checked; });
    }

    function clampQty(value) {
        var n = Math.floor(Number(value));
        if (isNaN(n) || n < 0) return 0;
        return n > MAX_QTY ? MAX_QTY : n;
    }

    function validate() {
        if (selectedSlots().length === 0) {
            return "Please select at least one time slot.";
        }
        for (var i = 0; i < qtyInputs.length; i++) {
            var raw = qtyInputs[i].value.trim();
            var n = Number(raw);
            if (raw !== "" && (!Number.isInteger(n) || n < 0 || n > MAX_QTY)) {
                return "Quantity of " + qtyInputs[i].dataset.name + " must be a whole number from 0 to " + MAX_QTY + ".";
            }
        }
        return null;
    }

    function updateSummary() {
        var total = 0;

        // time slots
        var slots = selectedSlots();
        clear(summarySlots);
        if (slots.length === 0) {
            summarySlots.textContent = "No slot selected";
            summarySlots.classList.add("text-secondary");
        } else {
            summarySlots.classList.remove("text-secondary");
            slots.forEach(function (s) {
                total += Number(s.dataset.price);
                addLine(summarySlots, s.dataset.label);
            });
        }

        // equipment
        clear(summaryEquipment);
        var anyEquipment = false;
        qtyInputs.forEach(function (q) {
            var n = Number(q.value);
            if (Number.isInteger(n) && n > 0 && n <= MAX_QTY) {
                anyEquipment = true;
                total += n * Number(q.dataset.fee);
                addLine(summaryEquipment, q.dataset.name + " × " + n);
            }
        });
        if (!anyEquipment) {
            summaryEquipment.textContent = "None";
            summaryEquipment.classList.add("text-secondary");
        } else {
            summaryEquipment.classList.remove("text-secondary");
        }

        summaryTotal.textContent = total.toFixed(2);

        var problem = validate();
        if (bookBtn) bookBtn.disabled = problem !== null;
        if (!problem || slots.length === 0) hideError();
        else showError(problem);
    }

    function addLine(parent, text) {
        var div = document.createElement("div");
        div.textContent = text;
        parent.appendChild(div);
    }

    function clear(el) {
        while (el.firstChild) el.removeChild(el.firstChild);
    }

    function showError(msg) {
        formError.textContent = msg;
        formError.hidden = false;
    }

    function hideError() {
        formError.hidden = true;
    }

    updateSummary();
})();
