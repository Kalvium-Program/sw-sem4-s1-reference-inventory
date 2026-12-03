/* Inventory and Purchase Management: demo screen for the backend API.
   Plain JavaScript, no build step. All data comes from the REST API under /api. */
const API = '';   // same origin
const $ = (s, r = document) => r.querySelector(s);
const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const money = n => '₹' + Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const when = s => s ? new Date(s).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' }) : '';

let session = JSON.parse(localStorage.getItem('session') || 'null');
const can = (...roles) => session && roles.some(r => session.roles.includes(r));
const isManager = () => can('MANAGER', 'ADMIN');

/* ---------- API helper ---------- */
async function api(path, { method = 'GET', body } = {}) {
  const res = await fetch(API + path, {
    method,
    headers: { ...(body ? { 'Content-Type': 'application/json' } : {}), ...(session ? { Authorization: 'Bearer ' + session.token } : {}) },
    body: body ? JSON.stringify(body) : undefined
  });
  if (res.status === 204) return null;
  let data = null;
  try { data = await res.json(); } catch { /* empty body */ }
  if (res.status === 401 && session) { logout(); throw new Error('Your session ended. Please log in again.'); }
  if (!res.ok) {
    const err = new Error(data?.detail || 'Something went wrong');
    err.fields = data?.errors; err.status = res.status; throw err;
  }
  return data;
}

function toast(msg, isErr = false) {
  const t = $('#toast'); t.textContent = msg; t.className = 'toast' + (isErr ? ' err' : ''); t.hidden = false;
  clearTimeout(toast.t); toast.t = setTimeout(() => t.hidden = true, 3500);
}

/* ---------- Login / logout ---------- */
document.querySelectorAll('.chip').forEach(b => b.addEventListener('click', () => {
  $('#login-user').value = b.dataset.user; $('#login-pass').value = 'Password@123'; $('#login-pass').focus();
}));
$('#login-form').addEventListener('submit', async e => {
  e.preventDefault();
  const err = $('#login-error'); err.hidden = true;
  const btn = $('#login-form button[type=submit]'), slow = setTimeout(() => { err.textContent = 'Still working. The free server may be waking up, which can take up to a minute.'; err.hidden = false; }, 4000);
  btn.disabled = true;
  try {
    const r = await api('/api/auth/login', { method: 'POST', body: { username: $('#login-user').value.trim(), password: $('#login-pass').value } });
    session = { token: r.token, username: r.username, fullName: r.fullName, roles: r.roles };
    localStorage.setItem('session', JSON.stringify(session));
    start();
  } catch (ex) { err.textContent = ex.message; err.hidden = false; }
  finally { clearTimeout(slow); btn.disabled = false; }
});
function logout() { session = null; localStorage.removeItem('session'); $('#app-view').hidden = true; $('#login-view').hidden = false; }
$('#logout').addEventListener('click', logout);

/* ---------- Navigation ---------- */
const PAGES = {
  dashboard: { label: 'Dashboard', render: renderDashboard },
  products: { label: 'Products', render: renderProducts },
  requests: { label: 'Purchase requests', render: renderRequests },
  lowstock: { label: 'Low stock', render: renderLowStock },
  movements: { label: 'Stock history', render: renderMovements },
  suppliers: { label: 'Suppliers', render: renderSuppliers },
  users: { label: 'Users', render: renderUsers, roles: ['ADMIN'] }
};
let current = 'dashboard';
function start() {
  $('#login-view').hidden = true; $('#app-view').hidden = false;
  $('#who-name').textContent = session.fullName; $('#who-role').textContent = session.roles.join(', ');
  $('#nav').innerHTML = Object.entries(PAGES).filter(([, p]) => !p.roles || can(...p.roles))
    .map(([k, p]) => `<button data-page="${k}">${p.label}</button>`).join('');
  $('#nav').querySelectorAll('button').forEach(b => b.addEventListener('click', () => go(b.dataset.page)));
  go(location.hash.slice(1) in PAGES ? location.hash.slice(1) : 'dashboard');
}
async function go(page) {
  current = page; location.hash = page;
  $('#nav').querySelectorAll('button').forEach(b => b.toggleAttribute('aria-current', b.dataset.page === page) || b.removeAttribute('aria-current'));
  $('#nav').querySelectorAll('button').forEach(b => { if (b.dataset.page === page) b.setAttribute('aria-current', 'page'); });
  const v = $('#view'); v.innerHTML = '<p class="muted">Loading…</p>';
  try { await PAGES[page].render(v); v.focus({ preventScroll: true }); }
  catch (e) { v.innerHTML = `<div class="card"><p class="error">${esc(e.message)}</p></div>`; }
}

/* ---------- Small UI helpers ---------- */
function pager(p, onPage) {
  return `<div class="pager"><span class="muted small">${p.total} item${p.total === 1 ? '' : 's'} · page ${p.page + 1} of ${Math.max(p.totalPages, 1)}</span>
    <span class="actions"><button class="btn small" data-pg="${p.page - 1}" ${p.page <= 0 ? 'disabled' : ''}>Previous</button>
    <button class="btn small" data-pg="${p.page + 1}" ${p.page + 1 >= p.totalPages ? 'disabled' : ''}>Next</button></span></div>`;
}
function bindPager(root, onPage) { root.querySelectorAll('[data-pg]').forEach(b => b.addEventListener('click', () => onPage(+b.dataset.pg))); }

function openDialog(title, fieldsHtml, onSubmit, submitLabel = 'Save') {
  const d = $('#dialog'), f = $('#dialog-form');
  f.innerHTML = `<h3>${esc(title)}</h3>${fieldsHtml}<p class="error" id="dlg-err" hidden></p>
    <div class="row"><button type="button" class="btn" id="dlg-cancel">Cancel</button><button class="btn primary" id="dlg-ok" type="submit" value="ok">${esc(submitLabel)}</button></div>`;
  $('#dlg-cancel').onclick = () => d.close();
  f.onsubmit = async e => {
    e.preventDefault();
    const err = $('#dlg-err'); err.hidden = true; f.querySelectorAll('.fielderr').forEach(x => x.remove());
    $('#dlg-ok').disabled = true;
    try { await onSubmit(Object.fromEntries(new FormData(f))); d.close(); }
    catch (ex) {
      if (ex.fields) Object.entries(ex.fields).forEach(([k, m]) => { const el = f.querySelector(`[name="${k}"]`); if (el) el.insertAdjacentHTML('afterend', `<div class="fielderr">${esc(m)}</div>`); });
      err.textContent = ex.fields ? 'Please fix the highlighted fields.' : ex.message; err.hidden = false;
    } finally { $('#dlg-ok').disabled = false; }
  };
  d.showModal();
}

/* ---------- Dashboard ---------- */
async function renderDashboard(v) {
  const [s, low] = await Promise.all([api('/api/dashboard'), api('/api/reports/low-stock')]);
  v.innerHTML = `<div class="head"><h2>Dashboard</h2><span class="muted">Hello, ${esc(session.fullName)}</span></div>
  <div class="stats">
    <div class="stat"><b>${s.products}</b>Active products</div>
    <div class="stat ${s.lowStockProducts ? 'alert' : ''}"><b>${s.lowStockProducts}</b>Low on stock</div>
    <div class="stat"><b>${s.pendingRequests}</b>Requests waiting</div>
    <div class="stat"><b>${s.approvedRequests}</b>Approved, to receive</div>
    <div class="stat"><b>${s.receivedRequests}</b>Received</div>
    <div class="stat"><b>${s.suppliers}</b>Suppliers</div>
  </div>
  <h3>Needs attention</h3>
  ${low.length ? `<div class="tablewrap"><table><thead><tr><th>Product</th><th class="num">In stock</th><th class="num">Reorder at</th><th>Supplier</th><th></th></tr></thead><tbody>
  ${low.slice(0, 5).map(i => `<tr><td><b>${esc(i.name)}</b><br><span class="muted small">${esc(i.sku)}</span></td><td class="num">${i.stock}</td><td class="num">${i.reorderLevel}</td><td>${esc(i.supplierName)}</td>
  <td><button class="btn small" data-req="${i.productId}" data-name="${esc(i.name)}">Request stock</button></td></tr>`).join('')}</tbody></table></div>` : '<p class="empty card">Everything is above its reorder level.</p>'}`;
  v.querySelectorAll('[data-req]').forEach(b => b.addEventListener('click', () => newRequestDialog(+b.dataset.req, b.dataset.name)));
}

/* ---------- Products ---------- */
const prodState = { page: 0, size: 8, category: '', search: '', sortBy: 'name', direction: 'asc' };
async function renderProducts(v) {
  const q = new URLSearchParams({ page: prodState.page, size: prodState.size, sortBy: prodState.sortBy, direction: prodState.direction });
  if (prodState.category) q.set('category', prodState.category); else if (prodState.search) q.set('search', prodState.search);
  const p = await api('/api/products?' + q);
  const cats = ['', 'STATIONERY', 'ELECTRONICS', 'CLEANING', 'PANTRY', 'FURNITURE'];
  v.innerHTML = `<div class="head"><h2>Products</h2>${isManager() ? '<button class="btn primary" id="add">Add product</button>' : ''}</div>
  <div class="tools card" style="margin-bottom:.8rem">
    <label>Search by name<input id="f-search" value="${esc(prodState.search)}" placeholder="e.g. cable"></label>
    <label>Category<select id="f-cat">${cats.map(c => `<option value="${c}" ${c === prodState.category ? 'selected' : ''}>${c || 'All'}</option>`).join('')}</select></label>
    <label>Sort by<select id="f-sort">${['name', 'price', 'stock', 'category'].map(c => `<option ${c === prodState.sortBy ? 'selected' : ''}>${c}</option>`).join('')}</select></label>
    <label>Order<select id="f-dir"><option value="asc" ${prodState.direction === 'asc' ? 'selected' : ''}>Ascending</option><option value="desc" ${prodState.direction === 'desc' ? 'selected' : ''}>Descending</option></select></label>
    <button class="btn" id="f-go">Apply</button></div>
  ${p.content.length ? `<div class="tablewrap"><table><thead><tr><th>Product</th><th>Category</th><th class="num">Price</th><th class="num">Stock</th><th>Supplier</th><th>Status</th><th></th></tr></thead><tbody>
  ${p.content.map(x => `<tr><td><b>${esc(x.name)}</b><br><span class="muted small">${esc(x.sku)}</span></td><td>${esc(x.category)}</td><td class="num">${money(x.price)}</td>
  <td class="num">${x.stock}</td><td>${esc(x.supplierName)}</td><td><span class="tag ${x.lowStock ? 'low' : 'ok'}">${x.lowStock ? 'Low' : 'OK'}</span></td>
  <td><div class="actions"><button class="btn small" data-req="${x.id}" data-name="${esc(x.name)}">Request</button>
  ${isManager() ? `<button class="btn small" data-adj="${x.id}" data-name="${esc(x.name)}">Adjust</button><button class="btn small" data-issue="${x.id}" data-name="${esc(x.name)}">Issue</button><button class="btn small" data-edit="${x.id}">Edit</button><button class="btn small danger" data-del="${x.id}" data-name="${esc(x.name)}">Remove</button>` : ''}</div></td></tr>`).join('')}
  </tbody></table></div>${pager(p)}` : '<p class="empty card">No products match.</p>'}`;
  $('#f-go').onclick = () => { prodState.search = $('#f-search').value.trim(); prodState.category = $('#f-cat').value; prodState.sortBy = $('#f-sort').value; prodState.direction = $('#f-dir').value; prodState.page = 0; go('products'); };
  $('#f-search').addEventListener('keydown', e => { if (e.key === 'Enter') $('#f-go').click(); });
  bindPager(v, n => { prodState.page = n; go('products'); });
  v.querySelectorAll('[data-req]').forEach(b => b.onclick = () => newRequestDialog(+b.dataset.req, b.dataset.name));
  v.querySelectorAll('[data-adj]').forEach(b => b.onclick = () => adjustDialog(+b.dataset.adj, b.dataset.name));
  v.querySelectorAll('[data-issue]').forEach(b => b.onclick = () => issueDialog(+b.dataset.issue, b.dataset.name));
  v.querySelectorAll('[data-edit]').forEach(b => b.onclick = () => productDialog(p.content.find(x => x.id === +b.dataset.edit)));
  v.querySelectorAll('[data-del]').forEach(b => b.onclick = async () => {
    if (!confirm(`Remove "${b.dataset.name}"? It will no longer appear in the list.`)) return;
    try { await api('/api/products/' + b.dataset.del, { method: 'DELETE' }); toast('Product removed'); go('products'); } catch (e) { toast(e.message, true); }
  });
  const add = $('#add'); if (add) add.onclick = () => productDialog(null);
}
async function productDialog(p) {
  const sup = await api('/api/suppliers');
  const opts = sup.map(s => `<option value="${s.id}" ${p && p.supplierId === s.id ? 'selected' : ''}>${esc(s.name)}</option>`).join('');
  openDialog(p ? 'Edit product' : 'Add product', `
    ${p ? '' : '<label>SKU<input name="sku" required maxlength="30" placeholder="e.g. STN-006"></label>'}
    <label>Name<input name="name" required maxlength="120" value="${esc(p?.name)}"></label>
    <div class="grid2"><label>Category<input name="category" required maxlength="40" value="${esc(p?.category)}" placeholder="e.g. STATIONERY"></label>
    <label>Price (₹)<input name="price" type="number" step="0.01" min="0.01" required value="${esc(p?.price)}"></label></div>
    <div class="grid2">${p ? '' : '<label>Opening stock<input name="stock" type="number" min="0" required value="0"></label>'}
    <label>Reorder level<input name="reorderLevel" type="number" min="0" required value="${esc(p?.reorderLevel ?? 0)}"></label></div>
    <label>Supplier<select name="supplierId" required>${opts}</select></label>`,
    async f => {
      const body = { ...f, price: +f.price, reorderLevel: +f.reorderLevel, supplierId: +f.supplierId };
      if (!p) body.stock = +f.stock;
      await api(p ? '/api/products/' + p.id : '/api/products', { method: p ? 'PUT' : 'POST', body });
      toast(p ? 'Product updated' : 'Product added'); go('products');
    });
}
function adjustDialog(id, name) {
  openDialog('Adjust stock: ' + name, `<p class="muted small">Use a positive number to add stock and a negative number to remove it.</p>
    <label>Change<input name="change" type="number" required placeholder="e.g. -3 or 10"></label>
    <label>Reason<input name="note" required maxlength="200" placeholder="e.g. Damaged in storage"></label>`,
    async f => { await api(`/api/products/${id}/adjust-stock`, { method: 'POST', body: { change: +f.change, note: f.note } }); toast('Stock updated'); go(current); });
}
function issueDialog(id, name) {
  openDialog('Issue stock: ' + name, `<p class="muted small">Takes stock out, for example items handed to a team. Stock cannot go below zero.</p>
    <label>Quantity<input name="quantity" type="number" min="1" required value="1"></label>
    <label>Reason<input name="note" required maxlength="200" placeholder="e.g. Handed to the lab team"></label>`,
    async f => { await api(`/api/products/${id}/issue-stock`, { method: 'POST', body: { quantity: +f.quantity, note: f.note } }); toast('Stock issued'); go(current); }, 'Issue');
}
function newRequestDialog(productId, name) {
  openDialog('Request stock: ' + name, `<label>Quantity<input name="quantity" type="number" min="1" max="10000" required value="10"></label>
    <label>Reason<textarea name="reason" required maxlength="300" rows="3" placeholder="Why do we need this?"></textarea></label>`,
    async f => { await api('/api/purchase-requests', { method: 'POST', body: { productId, quantity: +f.quantity, reason: f.reason } }); toast('Request sent for approval'); go('requests'); }, 'Send request');
}

/* ---------- Purchase requests ---------- */
const reqState = { page: 0, status: '' };
async function renderRequests(v) {
  const q = new URLSearchParams({ page: reqState.page, size: 8 }); if (reqState.status) q.set('status', reqState.status);
  const p = await api('/api/purchase-requests?' + q);
  const sts = ['', 'PENDING', 'APPROVED', 'RECEIVED', 'REJECTED', 'CANCELLED'];
  v.innerHTML = `<div class="head"><h2>Purchase requests</h2>
    <span class="muted small">${isManager() ? 'You can see every request.' : 'You can see your own requests.'}</span></div>
  ${isManager() ? `<div class="tools card" style="margin-bottom:.8rem"><label>Status<select id="r-status">${sts.map(s => `<option value="${s}" ${s === reqState.status ? 'selected' : ''}>${s || 'All'}</option>`).join('')}</select></label></div>` : ''}
  ${p.content.length ? `<div class="tablewrap"><table><thead><tr><th>#</th><th>Product</th><th class="num">Qty</th><th>Status</th><th>Requested by</th><th>Reason / decision</th><th></th></tr></thead><tbody>
  ${p.content.map(r => `<tr><td>${r.id}</td><td><b>${esc(r.productName)}</b><br><span class="muted small">${esc(r.sku)}</span></td><td class="num">${r.quantity}</td>
  <td><span class="tag ${r.status}">${r.status}</span></td><td>${esc(r.requestedBy)}<br><span class="muted small">${when(r.createdAt)}</span></td>
  <td>${esc(r.reason)}${r.decisionNote ? `<br><span class="muted small">${esc(r.decidedBy)}: ${esc(r.decisionNote)}</span>` : ''}</td>
  <td><div class="actions">${actionsFor(r)}</div></td></tr>`).join('')}</tbody></table></div>${pager(p)}` : '<p class="empty card">No requests yet.</p>'}`;
  const st = $('#r-status'); if (st) st.onchange = () => { reqState.status = st.value; reqState.page = 0; go('requests'); };
  bindPager(v, n => { reqState.page = n; go('requests'); });
  v.querySelectorAll('[data-act]').forEach(b => b.onclick = () => requestAction(b.dataset.act, +b.dataset.id));
}
function actionsFor(r) {
  const own = r.requestedBy === session.username, out = [];
  if (r.status === 'PENDING' && isManager()) {
    out.push(`<button class="btn small good" data-act="approve" data-id="${r.id}" ${own ? 'disabled title="You cannot decide your own request"' : ''}>Approve</button>`);
    out.push(`<button class="btn small danger" data-act="reject" data-id="${r.id}" ${own ? 'disabled title="You cannot decide your own request"' : ''}>Reject</button>`);
  }
  if (r.status === 'PENDING' && own) out.push(`<button class="btn small" data-act="cancel" data-id="${r.id}">Cancel</button>`);
  if (r.status === 'APPROVED' && isManager()) out.push(`<button class="btn small primary" data-act="receive" data-id="${r.id}">Receive goods</button>`);
  return out.join('');
}
function requestAction(act, id) {
  const done = msg => { toast(msg); go('requests'); };
  if (act === 'approve' || act === 'reject') {
    return openDialog((act === 'approve' ? 'Approve' : 'Reject') + ' request #' + id,
      `<label>Note (optional)<input name="note" maxlength="300" placeholder="Add a short note for the requester"></label>`,
      async f => { await api(`/api/purchase-requests/${id}/${act}`, { method: 'POST', body: { note: f.note || null } }); done(act === 'approve' ? 'Request approved' : 'Request rejected'); },
      act === 'approve' ? 'Approve' : 'Reject');
  }
  api(`/api/purchase-requests/${id}/${act}`, { method: 'POST' }).then(() => done(act === 'receive' ? 'Goods received. Stock updated.' : 'Request cancelled')).catch(e => toast(e.message, true));
}

/* ---------- Low stock ---------- */
async function renderLowStock(v) {
  const rows = await api('/api/reports/low-stock');
  v.innerHTML = `<div class="head"><h2>Low stock report</h2><span class="muted small">Products at or below their reorder level, biggest shortage first</span></div>
  ${rows.length ? `<div class="tablewrap"><table><thead><tr><th>Product</th><th>Category</th><th class="num">In stock</th><th class="num">Reorder at</th><th class="num">Short by</th><th>Supplier</th><th></th></tr></thead><tbody>
  ${rows.map(i => `<tr><td><b>${esc(i.name)}</b><br><span class="muted small">${esc(i.sku)}</span></td><td>${esc(i.category)}</td><td class="num">${i.stock}</td><td class="num">${i.reorderLevel}</td>
  <td class="num"><span class="tag low">${i.shortBy}</span></td><td>${esc(i.supplierName)}</td><td><button class="btn small" data-req="${i.productId}" data-name="${esc(i.name)}">Request stock</button></td></tr>`).join('')}</tbody></table></div>` : '<p class="empty card">Nothing is low on stock.</p>'}`;
  v.querySelectorAll('[data-req]').forEach(b => b.onclick = () => newRequestDialog(+b.dataset.req, b.dataset.name));
}

/* ---------- Stock history ---------- */
const movState = { page: 0 };
async function renderMovements(v) {
  const p = await api(`/api/stock-movements?page=${movState.page}&size=10`);
  v.innerHTML = `<div class="head"><h2>Stock history</h2><span class="muted small">Every change to stock is recorded here, newest first</span></div>
  ${p.content.length ? `<div class="tablewrap"><table><thead><tr><th>When</th><th>Product</th><th>Type</th><th class="num">Change</th><th class="num">Balance</th><th>Note</th><th>By</th></tr></thead><tbody>
  ${p.content.map(m => `<tr><td>${when(m.createdAt)}</td><td>${esc(m.productName)}</td><td><span class="tag ${m.type}">${m.type}</span></td>
  <td class="num">${m.quantityChange > 0 ? '+' : ''}${m.quantityChange}</td><td class="num">${m.balanceAfter}</td><td>${esc(m.note)}${m.requestId ? ` <span class="muted small">(request #${m.requestId})</span>` : ''}</td><td>${esc(m.createdBy)}</td></tr>`).join('')}</tbody></table></div>${pager(p)}` : '<p class="empty card">No stock movements yet.</p>'}`;
  bindPager(v, n => { movState.page = n; go('movements'); });
}

/* ---------- Suppliers ---------- */
async function renderSuppliers(v) {
  const rows = await api('/api/suppliers');
  v.innerHTML = `<div class="head"><h2>Suppliers</h2>${isManager() ? '<button class="btn primary" id="add">Add supplier</button>' : ''}</div>
  <div class="tablewrap"><table><thead><tr><th>Name</th><th>Email</th><th>Phone</th><th></th></tr></thead><tbody>
  ${rows.map(s => `<tr><td><b>${esc(s.name)}</b></td><td>${esc(s.email)}</td><td>${esc(s.phone)}</td>
  <td>${isManager() ? `<div class="actions"><button class="btn small" data-edit="${s.id}">Edit</button><button class="btn small danger" data-del="${s.id}" data-name="${esc(s.name)}">Remove</button></div>` : ''}</td></tr>`).join('')}</tbody></table></div>`;
  const add = $('#add'); if (add) add.onclick = () => supplierDialog(null);
  v.querySelectorAll('[data-edit]').forEach(b => b.onclick = () => supplierDialog(rows.find(s => s.id === +b.dataset.edit)));
  v.querySelectorAll('[data-del]').forEach(b => b.onclick = async () => {
    if (!confirm(`Remove supplier "${b.dataset.name}"?`)) return;
    try { await api('/api/suppliers/' + b.dataset.del, { method: 'DELETE' }); toast('Supplier removed'); go('suppliers'); } catch (e) { toast(e.message, true); }
  });
}
function supplierDialog(s) {
  openDialog(s ? 'Edit supplier' : 'Add supplier', `<label>Name<input name="name" required maxlength="100" value="${esc(s?.name)}"></label>
    <label>Email<input name="email" type="email" maxlength="120" value="${esc(s?.email)}"></label>
    <label>Phone<input name="phone" maxlength="20" value="${esc(s?.phone)}"></label>`,
    async f => { await api(s ? '/api/suppliers/' + s.id : '/api/suppliers', { method: s ? 'PUT' : 'POST', body: { name: f.name, email: f.email || null, phone: f.phone || null } }); toast('Supplier saved'); go('suppliers'); });
}

/* ---------- Users (ADMIN) ---------- */
async function renderUsers(v) {
  const rows = await api('/api/users');
  v.innerHTML = `<div class="head"><h2>Users</h2><span class="actions"><span class="muted small">Only an ADMIN can change roles. New sign-ups start as STAFF.</span>
    <button class="btn small danger" id="reset-demo">Reset demo data</button></span></div>
  <p class="muted small">The four demo accounts are shared by everyone, so their roles are locked. Sign up with your own username to try changing a role. The demo data is reset every night.</p>
  <div class="tablewrap"><table><thead><tr><th>Username</th><th>Name</th><th>Role</th><th></th></tr></thead><tbody>
  ${rows.map(u => `<tr><td><b>${esc(u.username)}</b></td><td>${esc(u.fullName)}</td><td><span class="badge">${u.roles.join(', ')}</span></td>
  <td>${u.demo ? '<span class="muted small">Shared demo account (locked)</span>' : `<select data-role="${u.id}" aria-label="Role for ${esc(u.username)}">${['STAFF', 'MANAGER', 'ADMIN'].map(r => `<option ${u.roles.includes(r) ? 'selected' : ''}>${r}</option>`).join('')}</select>`}</td></tr>`).join('')}</tbody></table></div>
  <div class="perm"><h3>Who can do what</h3><div class="tablewrap" style="border:0"><table><thead><tr><th>Action</th><th>STAFF</th><th>MANAGER</th><th>ADMIN</th></tr></thead><tbody>
  <tr><td>View products, stock and reports</td><td>Yes</td><td>Yes</td><td>Yes</td></tr>
  <tr><td>Raise a purchase request</td><td>Yes</td><td>Yes</td><td>Yes</td></tr>
  <tr><td>Approve, reject or receive (not your own)</td><td>No</td><td>Yes</td><td>Yes</td></tr>
  <tr><td>Add or edit products and suppliers, adjust stock</td><td>No</td><td>Yes</td><td>Yes</td></tr>
  <tr><td>Manage users and roles</td><td>No</td><td>No</td><td>Yes</td></tr></tbody></table></div></div>`;
  $('#reset-demo').onclick = async () => {
    if (!confirm('Reset all demo data? Every change made by everyone will be removed.')) return;
    try { await api('/api/admin/reset-demo', { method: 'POST' }); toast('Demo data was reset'); go('users'); } catch (e) { toast(e.message, true); }
  };
  v.querySelectorAll('[data-role]').forEach(s => s.onchange = async () => {
    try { await api(`/api/users/${s.dataset.role}/role`, { method: 'PUT', body: { role: s.value } }); toast('Role updated'); go('users'); } catch (e) { toast(e.message, true); }
  });
}

/* ---------- Boot ---------- */
if (session) { api('/api/auth/me').then(start).catch(logout); }
