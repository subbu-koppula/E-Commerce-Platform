const editor = byId("editor");
let editingId;
let version;

function edit(product) {
    editingId = product?.productId;
    version = product?.version;
    editor.reset();
    if (product) {
        for (const field of editor.querySelectorAll("input, select")) {
            field.value = product[field.name] ?? "";
        }
    }
    editor.hidden = false;
    editor.querySelector("input").focus();
}

byId("add").onclick = () => edit();
byId("cancel").onclick = () => editor.hidden = true;

editor.onsubmit = async event => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(editor));
    data.version = version;
    data.price = Number(data.price);
    data.stockQty = Number(data.stockQty);
    try {
        if (editingId) await api("admin/products/" + editingId, "PUT", data);
        else await api("admin/products", "POST", data);
        editor.hidden = true;
        await refresh();
    } catch (error) {
        showError(error);
    }
};

async function refresh() {
    byId("error").textContent = "";
    const products = await api("products");
    byId("inventory").innerHTML = products.map((p, i) => `
        <div class="rowline">
            <img width="60" src="images/${p.imageKey}.svg" alt="">
            <b>${escapeText(p.title)}</b>
            <span>${money(p.price)} · ${p.stockQty} in stock</span>
            <button class="btn btn-light" data-edit="${i}">Edit</button>
            <button class="remove" data-remove="${p.productId}">Remove</button>
        </div>`).join("");
    byId("inventory").onclick = async event => {
        const {edit: index, remove} = event.target.dataset;
        if (index !== undefined) {
            try {
                const latest = await api("products");
                const product = latest.find(p => p.productId === products[index].productId);
                if (!product) throw Error("Product unavailable. Refresh the page.");
                edit(product);
            } catch (error) {
                showError(error);
            }
        }
        if (remove && confirm("Remove this product from the store?")) {
            editor.hidden = true;
            api("admin/products/" + remove, "DELETE").then(refresh).catch(showError);
        }
    };

    renderOrders(await api("admin/orders"));
    const users = await api("admin/users");
    byId("users").innerHTML = users.map(u => `
        <div class="rowline"><b>${escapeText(u.name)}</b>
            <span>${escapeText(u.email)}</span> ${u.role}
            ${u.role === "ADMIN" ? "" : `<button class="btn btn-light" data-user="${u.userId}"
                data-enabled="${u.enabled}">${u.enabled ? "Disable" : "Enable"}</button>`}
        </div>`).join("");
}

byId("orders").onclick = event => {
    const id = event.target.dataset.ship;
    if (id) api("admin/orders/" + id + "/ship", "PATCH").then(refresh).catch(showError);
};
byId("users").onclick = event => {
    const {user, enabled} = event.target.dataset;
    if (user) api("admin/users/" + user, "PATCH", {enabled: enabled !== "true"}).then(refresh).catch(showError);
};

if (admin) refresh().catch(showError);
else location.replace("/");
