const byId = id => document.getElementById(id);
const account = JSON.parse(sessionStorage.getItem("account"));
const admin = account?.role === "ADMIN";
const cartKey = "cart:" + account?.email;
const money = value => "₹" + value.toLocaleString("en-IN", {maximumFractionDigits: 2});

// Escape database text before inserting it into HTML.
function escapeText(value) {
    const span = document.createElement("span");
    span.textContent = value;
    return span.innerHTML;
}

function logout() {
    sessionStorage.removeItem(cartKey);
    sessionStorage.removeItem("account");
    location.replace("/");
}

if (account) {
    const links = admin ? '<a href="admin.html">Admin</a>' :
        '<a href="/">Store</a><a href="orders.html">My orders</a>';
    byId("nav").innerHTML = links + '<button id="logout" class="btn btn-light">Log out</button>';
    byId("logout").onclick = logout;
}

async function api(path, method = "GET", body) {
    const headers = {"Content-Type": "application/json"};
    if (account) headers.Authorization = "Bearer " + account.token;
    const response = await fetch("/api/" + path, {method, headers, body: JSON.stringify(body)});
    const data = await response.json().catch(() => null);
    if (response.status === 401 && account) {
        sessionStorage.removeItem("account");
        location.replace("/?expired");
        throw Error("Please sign in again.");
    }
    if (!response.ok) throw Error(data?.message || "Request failed (" + response.status + ").");
    return data;
}

function showError(error) {
    byId("error").textContent = error.message;
    byId("error").scrollIntoView();
}

function renderOrders(orders) {
    byId("orders").innerHTML = orders.map(order => {
        const lines = order.items.map(i =>
            `<div class="between"><span>${escapeText(i.title)}</span>
             <span>${i.quantity} × ${money(i.unitPrice)}</span></div>`).join("");
        const ship = admin && order.status === "CONFIRMED"
            ? `<button class="btn btn-primary" data-ship="${order.orderId}">Mark shipped</button>` : "";
        return `<article>
            <div class="between"><h3>Order #${order.orderId}</h3><span class="status ${order.status}">${order.status}</span></div>
            <p class="muted">${new Date(order.createdAt).toLocaleString("en-IN")}
                ${admin ? " · " + escapeText(order.customer) : ""}</p>
            ${lines}
            <div class="between total">Total <strong>${money(order.totalAmount)}</strong></div>
            ${ship}
        </article>`;
    }).join("") || "<p>No orders yet.</p>";
}

// Back navigation may restore an old cart or a page from before logout.
window.addEventListener("pageshow", event => {
    if (event.persisted) location.reload();
});
