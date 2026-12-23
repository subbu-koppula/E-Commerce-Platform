if (!account || admin) location.replace("/");
else api("orders").then(renderOrders).catch(showError);
