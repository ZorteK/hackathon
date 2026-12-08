const stationSelect = document.querySelector("#station");
const dateInput = document.querySelector("#date");
const availabilityBox = document.querySelector("#availability");
const reserveButton = document.querySelector("#reserve-button");
const reservationsList = document.querySelector("#reservations");
const reservationCount = document.querySelector("#reservation-count");
const form = document.querySelector("#booking-form");
let availabilityRequestId = 0;

const today = new Date();
const localToday = new Date(today.getTime() - today.getTimezoneOffset() * 60_000).toISOString().slice(0, 10);
dateInput.min = localToday;
dateInput.value = localToday;

async function request(path, options = {}) {
    const response = await fetch(path, {
        ...options,
        headers: { "Content-Type": "application/json", ...options.headers }
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
        throw new Error(data.message || data.error || "Une erreur est survenue. Réessayez.");
    }
    return data;
}

function showAvailability(text, state = "") {
    availabilityBox.className = `availability${state ? ` ${state}` : ""}`;
    availabilityBox.lastElementChild.textContent = text;
}

async function refreshAvailability() {
    const requestId = ++availabilityRequestId;
    reserveButton.disabled = true;
    if (!stationSelect.value || !dateInput.value) {
        showAvailability("Sélectionnez une gare et une date.");
        return;
    }
    try {
        const query = new URLSearchParams({ stationId: stationSelect.value, date: dateInput.value });
        const availability = await request(`/api/availability?${query}`);
        if (requestId !== availabilityRequestId) return;
        if (availability.available > 0) {
            const plural = availability.available > 1 ? "places disponibles" : "place disponible";
            showAvailability(`${availability.available} ${plural} sur ${availability.capacity}`, "is-available");
            reserveButton.disabled = false;
        } else {
            showAvailability("Complet pour cette date. Essayez un autre jour.", "is-full");
        }
    } catch (error) {
        if (requestId !== availabilityRequestId) return;
        showAvailability(error.message, "is-error");
    }
}

function formatDate(date) {
    return new Intl.DateTimeFormat("fr-FR", {
        weekday: "long", day: "numeric", month: "long", year: "numeric"
    }).format(new Date(`${date}T12:00:00`));
}

function renderReservations(reservations) {
    reservationCount.textContent = reservations.length;
    if (reservations.length === 0) {
        reservationsList.innerHTML = '<div class="empty-state">Vous n’avez pas encore de réservation. Choisissez une gare pour commencer.</div>';
        return;
    }

    reservationsList.innerHTML = reservations.map(reservation => `
        <article class="reservation-card">
            <div class="reservation-place">
                <span class="reservation-symbol" aria-hidden="true">⌖</span>
                <div>
                    <strong>${escapeHtml(reservation.stationName)}</strong>
                    <span>${escapeHtml(formatDate(reservation.date))}</span>
                </div>
            </div>
            <div class="reservation-number">Votre emplacement <strong>n° ${reservation.placeNumber}</strong></div>
            <button class="release-button" type="button" data-reservation-id="${reservation.id}">Libérer ma place</button>
        </article>
    `).join("");
}

function escapeHtml(value) {
    return String(value).replace(/[&<>"']/g, character => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);
}

async function refreshReservations() {
    try {
        renderReservations(await request("/api/reservations"));
    } catch (error) {
        reservationsList.innerHTML = `<div class="empty-state">${escapeHtml(error.message)}</div>`;
    }
}

stationSelect.addEventListener("change", refreshAvailability);
dateInput.addEventListener("change", refreshAvailability);

form.addEventListener("submit", async event => {
    event.preventDefault();
    reserveButton.disabled = true;
    reserveButton.firstChild.textContent = "Réservation en cours… ";
    try {
        const reservation = await request("/api/reservations", {
            method: "POST",
            body: JSON.stringify({ stationId: stationSelect.value, date: dateInput.value })
        });
        showAvailability(`Place n° ${reservation.placeNumber} réservée pour ${formatDate(reservation.date)}.`, "is-available");
        await Promise.all([refreshReservations(), refreshAvailability()]);
    } catch (error) {
        showAvailability(error.message, "is-error");
        await refreshAvailability();
    } finally {
        reserveButton.firstChild.textContent = "Réserver ma place ";
    }
});

reservationsList.addEventListener("click", async event => {
    const button = event.target.closest("[data-reservation-id]");
    if (!button) return;
    if (!window.confirm("Confirmez-vous la libération de cet emplacement ?")) return;

    button.disabled = true;
    button.textContent = "Libération…";
    try {
        await request(`/api/reservations/${button.dataset.reservationId}`, { method: "DELETE" });
        await Promise.all([refreshReservations(), refreshAvailability()]);
    } catch (error) {
        window.alert(error.message);
        button.disabled = false;
        button.textContent = "Libérer ma place";
    }
});

async function initialize() {
    try {
        const stations = await request("/api/stations");
        stationSelect.innerHTML = stations.map(station => `
            <option value="${escapeHtml(station.id)}">${escapeHtml(station.name)} — ${escapeHtml(station.city)}</option>
        `).join("");
        await Promise.all([refreshAvailability(), refreshReservations()]);
    } catch (error) {
        showAvailability(error.message, "is-error");
    }
}

initialize();
