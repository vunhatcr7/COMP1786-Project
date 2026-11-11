"use strict";

const get = id => document.getElementById(id);
const url = get("url");
const status = get("status");
const nameFilter = get("query");
const dateFilter = get("date");
const favouritesButton = get("favourites");
const list = get("events");
const basePattern = /^https:\/\/[a-z0-9-]+(?:\.firebaseio\.com|\.[a-z0-9-]+\.firebasedatabase\.app)$/;
let base = localStorage.getItem("catalogue-url") || "";
let events = [];
let favourites = new Set();
let favouritesOnly = false;
let loading;

function readStored(key, fallback) {
    try {
        return JSON.parse(localStorage.getItem(key)) ?? fallback;
    } catch {
        return fallback;
    }
}

function loadSavedCatalogue() {
    events = readStored("catalogue:" + base, []);
    favourites = new Set(readStored("favourites:" + base, []));
    render();
}

function append(parent, tag, text) {
    const child = document.createElement(tag);
    child.textContent = text;
    parent.append(child);
    return child;
}

function render() {
    list.replaceChildren();
    const query = nameFilter.value.trim().toLowerCase();
    const date = dateFilter.value.split("-").reverse().join("/");
    const matches = events.filter(event => event.name.toLowerCase().includes(query)
        && (!date || event.date === date) && (!favouritesOnly || favourites.has(event.id)));
    for (const event of matches) {
        const card = document.createElement("article");
        append(card, "h2", event.name);
        append(card, "p", event.date + " · " + event.location);
        append(card, "p", event.type + " · " + event.status);
        append(card, "p", "Organiser: " + event.organiser);
        if (event.description) append(card, "p", event.description);
        const selected = favourites.has(event.id);
        const button = append(card, "button", selected ? "Remove favourite" : "Add to favourites");
        button.type = "button";
        button.setAttribute("aria-pressed", String(selected));
        button.onclick = () => {
            if (selected) favourites.delete(event.id);
            else favourites.add(event.id);
            localStorage.setItem("favourites:" + base, JSON.stringify([...favourites]));
            render();
        };
        const sessions = Object.values(event.sessions || {}).sort((a, b) => a.time.localeCompare(b.time));
        if (sessions.length) {
            const schedule = document.createElement("details");
            append(schedule, "summary", "Sessions (" + sessions.length + ")");
            for (const session of sessions) {
                append(schedule, "p", session.time + " · " + session.name
                    + (session.room ? " · " + session.room : ""));
            }
            card.append(schedule);
        }
        list.append(card);
    }
    if (matches.length === 0) {
        append(list, "p", favouritesOnly ? "No matching favourites." : "No matching events.");
    }
}

async function refresh() {
    if (loading) loading.abort();
    const request = new AbortController();
    loading = request;
    const source = base;
    status.textContent = "Loading cloud events…";
    const timeout = setTimeout(() => request.abort(), 12000);
    try {
        const response = await fetch(source + "/comp1786/catalogue.json",
            {signal: request.signal, cache: "no-store", redirect: "error"});
        if (!response.ok) throw new Error("Catalogue unavailable");
        const catalogue = await response.json();
        if (loading !== request) return;
        events = Object.entries(catalogue || {})
            .filter(([, event]) => typeof event?.name === "string" && typeof event.date === "string")
            .map(([id, event]) => ({...event, id}));
        localStorage.setItem("catalogue:" + source, JSON.stringify(events));
        status.textContent = events.length ? "Cloud catalogue updated." : "The cloud catalogue is empty.";
        render();
    } catch {
        if (loading === request) {
            status.textContent = events.length
                ? "Could not connect. Showing the last saved catalogue."
                : "Could not connect. Check your internet connection and catalogue URL.";
        }
    } finally {
        clearTimeout(timeout);
        if (loading === request) loading = null;
    }
}

get("connection").onsubmit = event => {
    event.preventDefault();
    const entered = url.value.trim().replace(/\/+$/, "");
    if (!basePattern.test(entered)) {
        status.textContent = "Enter the HTTPS Realtime Database URL.";
        return;
    }
    base = entered;
    localStorage.setItem("catalogue-url", base);
    loadSavedCatalogue();
    refresh();
};
nameFilter.oninput = dateFilter.oninput = render;
get("clear").onclick = () => {
    nameFilter.value = dateFilter.value = "";
    render();
};
favouritesButton.onclick = () => {
    favouritesOnly = !favouritesOnly;
    favouritesButton.setAttribute("aria-pressed", String(favouritesOnly));
    render();
};
url.value = base;
loadSavedCatalogue();
if (basePattern.test(base)) refresh();
else {
    get("settings").open = true;
    status.textContent = "Connect to the Firebase catalogue to see events.";
}
