const login = byId("login");
const tabs = login.querySelectorAll(".switch button");
let registering = false;

tabs.forEach((tab, index) => tab.onclick = () => {
    registering = index === 1;
    tabs.forEach(button => button.classList.toggle("active", button === tab));
    const name = login.elements.namedItem("name");
    name.parentElement.hidden = !registering;
    name.required = registering;
    login.elements.password.autocomplete = registering ? "new-password" : "current-password";
    login.querySelector("h1").textContent = registering ? "Create account" : "Welcome back";
    login.querySelector(".btn").textContent = tab.textContent;
    byId("loginError").textContent = "";
});

login.onsubmit = async event => {
    event.preventDefault();
    const fields = Object.fromEntries(new FormData(login));
    try {
        if (registering) await api("auth/register", "POST", fields);
        const result = await api("auth/login", "POST", fields);
        result.email = fields.email.trim().toLowerCase();
        sessionStorage.setItem("account", JSON.stringify(result));
        location.replace(result.role === "ADMIN" ? "admin.html" : "/");
    } catch (error) {
        byId("loginError").textContent = error.message;
    }
};

let cart = JSON.parse(sessionStorage.getItem(cartKey)) || [];
let submitting = false;

async function loadProducts() {
    const products = await api("products");
    byId("catalog").innerHTML = products.map(p => `
        <article>
            <div class="picture"><img src="images/${p.imageKey}.svg" alt=""></div>
            <small>${escapeText(p.category)}</small>
            <h3>${escapeText(p.title)}</h3>
            <div class="between"><strong>${money(p.price)}</strong>
                <span class="muted">${p.stockQty} in stock</span></div>
            <button class="btn btn-primary w-100" ${p.stockQty ? "" : "disabled"}>
                ${p.stockQty ? "+ Add" : "Sold out"}</button>
        </article>`).join("");
    byId("catalog").querySelectorAll("button").forEach((button, i) => {
        button.onclick = () => {
            if (submitting) return;
            const product = products[i];
            const line = cart.find(item => item.productId === product.productId);
            if (line) line.quantity++;
            else cart.push({...product, quantity: 1});
            renderCart();
        };
    });
    for (const line of cart) {
        const current = products.find(p => p.productId === line.productId);
        if (current) Object.assign(line, current);
    }
    renderCart();
}

function renderCart() {
    sessionStorage.setItem(cartKey, JSON.stringify(cart));
    byId("cartError").textContent = "";
    byId("count").textContent = cart.reduce((sum, line) => sum + line.quantity, 0);
    let total = 0;
    byId("lines").innerHTML = cart.map((line, i) => {
        const amount = line.quantity * Math.round(line.price * 100);
        total += amount;
        return `<div class="line">
            <div class="between"><b>${escapeText(line.title)}</b> ${money(amount / 100)}</div>
            <div class="between">
                <div class="qty">
                    <button data-index="${i}" data-change="-1" aria-label="Decrease">−</button>
                    ${line.quantity}
                    <button data-index="${i}" data-change="1" aria-label="Increase">+</button>
                </div>
                <button data-index="${i}" class="remove">Remove</button>
            </div>
        </div>`;
    }).join("") || '<p class="muted py-4 text-center">Your cart is empty.</p>';
    byId("total").textContent = money(total / 100);
    byId("place").disabled = !cart.length || submitting;
}

byId("lines").onclick = event => {
    const {index, change} = event.target.dataset;
    if (index === undefined || submitting) return;
    if (change) cart[index].quantity = Math.max(1, cart[index].quantity + Number(change));
    else cart.splice(index, 1);
    renderCart();
};

byId("place").onclick = async () => {
    submitting = true;
    byId("place").disabled = true;
    const items = cart.map(({productId, quantity}) => ({productId, quantity}));
    const query = byId("decline").checked ? "?simulateFailure=true" : "";
    try {
        await api("orders" + query, "POST", {items});
        sessionStorage.removeItem(cartKey);
        location.href = "orders.html";
    } catch (error) {
        submitting = false;
        byId("place").disabled = false;
        byId("cartError").textContent = error.message;
    }
};

if (!account) {
    byId("auth").hidden = false;
    if (location.search === "?expired") byId("loginError").textContent = "Session expired or account disabled.";
} else if (admin) location.replace("admin.html");
else {
    byId("store").hidden = false;
    loadProducts().catch(showError);
}
