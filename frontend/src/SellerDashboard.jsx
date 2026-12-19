import { useCallback, useEffect, useMemo, useState } from "react";
import api from "./api";
import "./SellerDashboard.css";

const blankProduct = { name: "", category: "", brand: "", description: "", imageUrl: "", price: "", stockQuantity: 0, active: true };
const navItems = [
  ["overview", "Overview", "home"], ["products", "Products", "package"], ["add", "Add product", "plus"],
  ["orders", "Orders", "receipt"], ["inventory", "Inventory", "boxes"], ["analytics", "Sales analytics", "chart"],
  ["profile", "Store profile", "store"], ["notifications", "Notifications", "bell"], ["settings", "Settings", "settings"], ["logout", "Log out", "logout"],
];
const currency = (value) => new Intl.NumberFormat("en-US", { style: "currency", currency: "USD" }).format(Number(value || 0));
const dateLabel = (value) => value ? new Date(value).toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" }) : "—";
const stockState = (product) => product.stockQuantity === 0 ? "Out of stock" : product.stockQuantity < 5 ? "Low stock" : "In stock";
const productRequest = (product, profile, changes = {}) => ({
  name: product.name, category: product.category, brand: product.brand, description: product.description,
  imageUrl: product.imageUrl, price: Number(product.price), stockQuantity: Number(product.stockQuantity),
  vendorName: profile.businessName, vendorDetails: profile.businessAddress,
  active: product.active !== false, ...changes,
});

function DashboardIcon({ name, size = 18, className = "" }) {
  const paths = {
    home: "m3 10 9-7 9 7v10a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z",
    package: "m12 3 9 5-9 5-9-5 9-5Zm-9 5v9l9 5 9-5V8m-9 5v9m-5-16 10 5",
    plus: "M12 5v14M5 12h14",
    receipt: "M4 3h16v18l-4-2-4 2-4-2-4 2V3Zm4 5h8m-8 4h8m-8 4h5",
    boxes: "m12 3 8 4.5v9L12 21l-8-4.5v-9L12 3Zm0 9 8-4.5M12 12 4 7.5m8 4.5v9m4-15.5-8 4.5",
    chart: "M3 3v18h18M7 14l4-4 4 3 6-7m-1 0h-5m5 0v5",
    store: "M3 10h18l-1.5-6h-15L3 10Zm1 0v10h16V10m-11 0v10m4-10v5h4v-5M3 10a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0",
    bell: "M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9m-8 12h4",
    settings: "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8Zm0-5v2m0 14v2m9-9h-2M5 12H3m15.36-6.36-1.42 1.42M7.06 16.94l-1.42 1.42m12.72 0-1.42-1.42M7.06 7.06 5.64 5.64",
    chevronDown: "m6 9 6 6 6-6",
    user: "M20 21a8 8 0 0 0-16 0m8-10a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z",
    search: "m20 20-4.5-4.5M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 0 1 15 0Z",
    arrowUpRight: "M7 17 17 7M7 7h10v10",
    arrowRight: "M4 12h16m-7-7 7 7-7 7",
    logout: "M10 17l5-5-5-5m5 5H3m9-9h6a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3h-6",
    close: "M18 6 6 18M6 6l12 12",
    pause: "M8 5v14m8-14v14",
    play: "m8 5 12 7-12 7V5Z",
    trash: "M3 6h18m-2 0-1 14H6L5 6m4 0V4h6v2m-5 4v6m4-6v6",
    image: "M4 4h16v16H4zM8 10h.01M20 16l-5-5L5 20",
    sparkles: "m12 3 1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8L12 3Zm7 11 .9 2.1L22 17l-2.1.9L19 20l-.9-2.1L16 17l2.1-.9L19 14Z",
  };
  return <svg className={className} width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false"><path d={paths[name] || paths.sparkles}/></svg>;
}

export default function SellerDashboard({ onBackToAccount, onLogout }) {
  const [section, setSection] = useState("overview");
  const [summary, setSummary] = useState(null);
  const [analytics, setAnalytics] = useState(null);
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState(blankProduct);
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [productQuery, setProductQuery] = useState("");
  const [productFilter, setProductFilter] = useState("all");
  const [orderQuery, setOrderQuery] = useState("");
  const [orderFilter, setOrderFilter] = useState("all");
  const [period, setPeriod] = useState("month");
  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");
  const [expandedOrder, setExpandedOrder] = useState(null);

  const load = useCallback(async () => {
    setError("");
    setLoading(true);
    try {
      const [stats, productRows, orderRows, sellerProfile, alerts] = await Promise.all([
        api.get("/vendor/dashboard"), api.get("/vendor/products"), api.get("/vendor/orders"),
        api.get("/vendor/profile"), api.get("/vendor/notifications"),
      ]);
      setSummary(stats.data); setProducts(productRows.data); setOrders(orderRows.data);
      setProfile(sellerProfile.data); setNotifications(alerts.data);
    } catch (e) {
      setError(e.response?.data?.message || "Unable to load the seller workspace. Please retry.");
    } finally { setLoading(false); }
  }, []);

  const loadAnalytics = useCallback(async () => {
    try {
      const params = { period };
      if (dateFrom) params.from = dateFrom;
      if (dateTo) params.to = dateTo;
      const { data } = await api.get("/vendor/analytics", { params });
      setAnalytics(data);
    } catch (e) { setError(e.response?.data?.message || "Unable to load sales analytics."); }
  }, [period, dateFrom, dateTo]);

  useEffect(() => { void load(); }, [load]);
  useEffect(() => { void loadAnalytics(); }, [loadAnalytics]);

  const filteredProducts = useMemo(() => products.filter((p) => {
    const queryMatch = `${p.name} ${p.category} ${p.brand}`.toLowerCase().includes(productQuery.toLowerCase());
    const filterMatch = productFilter === "all" || (productFilter === "active" && p.active) ||
      (productFilter === "inactive" && !p.active) || (productFilter === "stock" && p.stockQuantity < 5);
    return queryMatch && filterMatch;
  }), [products, productQuery, productFilter]);
  const filteredOrders = useMemo(() => orders.filter((o) => {
    const queryMatch = `${o.orderId} ${o.productName} ${o.customerName} ${o.fulfillmentStatus}`.toLowerCase().includes(orderQuery.toLowerCase());
    return queryMatch && (orderFilter === "all" || o.fulfillmentStatus === orderFilter);
  }), [orders, orderQuery, orderFilter]);
  const lowStock = products.filter((p) => p.active && p.stockQuantity < 5);

  function editProduct(product) {
    setForm({ ...product, price: String(product.price), stockQuantity: product.stockQuantity });
    setEditingId(product.id); setSection("add"); setMessage(""); setError("");
  }
  async function uploadImage(file, target) {
    if (!file) return;
    if (!/^image\/(jpeg|png|gif)$/.test(file.type) || file.size > 5 * 1024 * 1024) {
      setError("Choose a JPEG, PNG or GIF image up to 5 MB."); return;
    }
    const data = new FormData(); data.append("file", file);
    setBusy(true); setError("");
    try {
      const { data: result } = await api.post("/vendor/product-images", data, { headers: { "Content-Type": "multipart/form-data" } });
      const imageUrl = `${api.defaults.baseURL.replace(/\/api$/, "")}${result.imageUrl}`;
      if (target === "product") setForm((current) => ({ ...current, imageUrl }));
      else setProfile((current) => ({ ...current, logoUrl: imageUrl }));
      setMessage("Image uploaded. Save your changes to publish it.");
    } catch (e) { setError(e.response?.data?.message || "Image upload failed."); }
    finally { setBusy(false); }
  }
  async function saveProduct(event) {
    event.preventDefault(); setBusy(true); setError(""); setMessage("");
    try {
      const payload = productRequest(form, profile);
      if (editingId) await api.put(`/vendor/products/${editingId}`, payload);
      else await api.post("/vendor/products", payload);
      setForm(blankProduct); setEditingId(null); setMessage(editingId ? "Product changes saved." : "Product added to your catalog.");
      setSection("products"); await load();
    } catch (e) { setError(e.response?.data?.message || "Could not save this product."); }
    finally { setBusy(false); }
  }
  async function removeProduct(product) {
    if (!window.confirm(`Delete ${product.name}?`)) return;
    setBusy(true); setError("");
    try { await api.delete(`/vendor/products/${product.id}`); setMessage("Product removed."); await load(); }
    catch (e) { setError(e.response?.data?.message || "Could not remove this product. Products in existing orders can be set inactive instead."); }
    finally { setBusy(false); }
  }
  async function updateProduct(product, changes, successText) {
    setBusy(true); setError("");
    try {
      await api.put(`/vendor/products/${product.id}`, productRequest(product, profile, changes));
      setMessage(successText); await load();
    } catch (e) { setError(e.response?.data?.message || "Could not update this product."); }
    finally { setBusy(false); }
  }
  async function changeFulfillment(item, status) {
    setBusy(true); setError("");
    try { await api.patch(`/vendor/order-items/${item.itemId}/status`, { status }); setMessage(`Order #${item.orderId} updated to ${status.toLowerCase()}.`); await load(); }
    catch (e) { setError(e.response?.data?.message || "Could not update this order item."); }
    finally { setBusy(false); }
  }
  async function saveProfile(event) {
    event.preventDefault(); setBusy(true); setError(""); setMessage("");
    try { const { data } = await api.put("/vendor/profile", profile); setProfile(data); setMessage("Store profile saved."); await load(); }
    catch (e) { setError(e.response?.data?.message || "Could not save store profile."); }
    finally { setBusy(false); }
  }

  return <div className="vendor-shell">
    <aside className="vendor-sidebar">
      <div className="vendor-brand"><span className="vendor-brand-mark">S</span><span>shopstack<small>SELLER STUDIO</small></span></div>
      <div className="vendor-side-label">WORKSPACE</div>
      <nav aria-label="Seller dashboard navigation" className="vendor-nav">
        {navItems.map(([key, label, icon]) => <button key={key} className={`${section === key ? "selected" : ""} ${key === "logout" ? "vendor-nav-logout" : ""}`} onClick={() => { if (key === "logout") { onLogout?.(); return; } setSection(key); setMessage(""); setError(""); if (key === "analytics") void loadAnalytics(); }}>
          <span className="vendor-nav-icon"><DashboardIcon name={icon} /></span><span>{label}</span>
          {key === "notifications" && notifications.length > 0 && <i>{notifications.length}</i>}
        </button>)}
      </nav>
      <div className="vendor-sidebar-bottom"><div className="vendor-help-card"><span>Need a hand?</span><small>Manage your store with confidence.</small><button onClick={onBackToAccount}>Contact support <span>↗</span></button></div>
        <button className="vendor-account-link" onClick={onBackToAccount}><span className="vendor-avatar">{(profile?.businessName || "S").slice(0, 1).toUpperCase()}</span><span>{profile?.businessName || "Your store"}<small>Store account</small></span><DashboardIcon name="chevronDown" size={15}/></button>
      </div>
    </aside>

    <div className="vendor-main">
      <header className="vendor-topbar"><div className="vendor-breadcrumb">Seller workspace <span>/</span> <b>{navItems.find(([key]) => key === section)?.[1] || "Overview"}</b></div>
        <div className="vendor-top-actions"><button className="vendor-icon-button" aria-label="Notifications" onClick={() => setSection("notifications")}><DashboardIcon name="bell" size={18}/>{notifications.length > 0 && <i />}</button><div className="vendor-top-user"><span className="vendor-avatar">{(profile?.fullName || "S").slice(0, 1).toUpperCase()}</span><span>{profile?.fullName || "Seller"}<small>{profile?.email || ""}</small></span></div><button className="vendor-text-link" onClick={onBackToAccount}>My account</button></div>
      </header>
      <main className="vendor-content">
        {(error || message) && <div className={`vendor-flash ${error ? "error" : "success"}`} role={error ? "alert" : "status"}><span>{error || message}</span><button onClick={() => { setError(""); setMessage(""); }} aria-label="Dismiss message"><DashboardIcon name="close" size={16}/></button></div>}
        {loading ? <div className="vendor-loading" role="status">Loading your store workspace…</div> : <>
          {section === "overview" && <Overview profile={profile} summary={summary} analytics={analytics} orders={orders} lowStock={lowStock} onOpen={setSection} onStatus={changeFulfillment} />}
          {section === "products" && <Products products={filteredProducts} query={productQuery} setQuery={setProductQuery} filter={productFilter} setFilter={setProductFilter} onAdd={() => { setForm(blankProduct); setEditingId(null); setSection("add"); }} onEdit={editProduct} onDelete={removeProduct} onToggle={(p) => updateProduct(p, { active: !p.active }, p.active ? "Product paused." : "Product is active again.")} busy={busy} />}
          {section === "add" && <ProductForm form={form} setForm={setForm} editing={Boolean(editingId)} busy={busy} onSubmit={saveProduct} onCancel={() => { setEditingId(null); setForm(blankProduct); setSection("products"); }} onUpload={(file) => uploadImage(file, "product")} />}
          {section === "inventory" && <Inventory products={products} busy={busy} onAdjust={(p, stock) => updateProduct(p, { stockQuantity: stock }, `Inventory for ${p.name} updated.`)} />}
          {section === "orders" && <Orders orders={filteredOrders} query={orderQuery} setQuery={setOrderQuery} filter={orderFilter} setFilter={setOrderFilter} expanded={expandedOrder} setExpanded={setExpandedOrder} onStatus={changeFulfillment} busy={busy} />}
          {section === "analytics" && <Analytics data={analytics} period={period} setPeriod={setPeriod} from={dateFrom} setFrom={setDateFrom} to={dateTo} setTo={setDateTo} onRefresh={loadAnalytics} />}
          {section === "profile" && profile && <Profile profile={profile} setProfile={setProfile} busy={busy} onSubmit={saveProfile} onUpload={(file) => uploadImage(file, "logo")} />}
          {section === "notifications" && <Notifications items={notifications} onOrders={() => setSection("orders")} onInventory={() => setSection("inventory")} />}
          {section === "settings" && <Settings profile={profile} onLogout={onLogout} />}
        </>}
      </main>
    </div>
  </div>;
}

function PageTitle({ eyebrow, title, description, action }) { return <div className="vendor-page-title"><div><span>{eyebrow}</span><h1>{title}</h1><p>{description}</p></div>{action}</div>; }
function Overview({ profile, summary, analytics, orders, lowStock, onOpen, onStatus }) {
  const cards = [["Total products", summary?.productCount ?? 0, "package", "products"], ["Total orders", summary?.totalOrders ?? 0, "receipt", "orders"], ["Units sold", summary?.totalUnitsSold ?? 0, "chart", "analytics"], ["Total revenue", currency(summary?.sales), "store", "analytics"], ["Pending orders", summary?.pendingOrders ?? 0, "bell", "orders"], ["Completed orders", summary?.completedOrders ?? 0, "chart", "orders"], ["Low stock listings", summary?.lowStockProducts ?? 0, "boxes", "inventory"]];
  return <>
    <PageTitle eyebrow="STORE OVERVIEW" title={`Good to see you, ${profile?.fullName?.split(" ")[0] || "seller"}`} description="Here’s what’s happening with your store today." action={<button className="vendor-primary" onClick={() => onOpen("add")}>＋ Add product</button>} />
    <div className="vendor-metric-grid">{cards.map(([label, value, icon, target]) => <button className="vendor-metric" key={label} onClick={() => onOpen(target)}><span className="vendor-metric-icon"><DashboardIcon name={icon} size={17}/></span><span className="vendor-metric-label">{label}</span><strong>{value}</strong><small>View details <DashboardIcon name="arrowUpRight" size={12}/></small></button>)}</div>
    <div className="vendor-overview-grid"><section className="vendor-card vendor-chart-card"><div className="vendor-card-heading"><div><h2>Sales overview</h2><p>Revenue by month from your fulfilled orders</p></div><button className="vendor-inline-link" onClick={() => onOpen("analytics")}>View analytics ↗</button></div><SalesChart points={analytics?.trend || []} /></section>
      <section className="vendor-card vendor-stock-card"><div className="vendor-card-heading"><div><h2>Inventory health</h2><p>Keep popular products in stock</p></div><button className="vendor-inline-link" onClick={() => onOpen("inventory")}>Manage ↗</button></div><div className="vendor-stock-total"><strong>{summary?.unitsInStock ?? 0}</strong><span>units available</span></div><div className="vendor-stock-alert"><span className="vendor-stock-dot" />{lowStock.length} products need attention</div>{lowStock.slice(0, 3).map((p) => <div className="vendor-low-row" key={p.id}><img src={p.imageUrl} alt=""/><span>{p.name}<small>{p.stockQuantity} left</small></span><b>{stockState(p)}</b></div>)}{!lowStock.length && <p className="vendor-muted-copy">Your active listings are well stocked.</p>}</section>
      <section className="vendor-card vendor-recent-card"><div className="vendor-card-heading"><div><h2>Recent orders</h2><p>Latest activity from your customers</p></div><button className="vendor-inline-link" onClick={() => onOpen("orders")}>All orders ↗</button></div><OrdersTable orders={orders.slice(0, 5)} onStatus={onStatus} compact /></section>
      <section className="vendor-card vendor-quick-card"><div className="vendor-card-heading"><div><h2>Quick actions</h2><p>Get things done in fewer steps</p></div></div><button onClick={() => onOpen("add")}><span><DashboardIcon name="plus" size={17}/></span><span>Add a new product<small>List an item in your store</small></span><b><DashboardIcon name="arrowRight" size={15}/></b></button><button onClick={() => onOpen("inventory")}><span><DashboardIcon name="boxes" size={17}/></span><span>Update inventory<small>Review stock levels</small></span><b><DashboardIcon name="arrowRight" size={15}/></b></button><button onClick={() => onOpen("profile")}><span><DashboardIcon name="store" size={17}/></span><span>Edit store profile<small>Keep your details current</small></span><b><DashboardIcon name="arrowRight" size={15}/></b></button></section>
    </div>
  </>;
}
function SalesChart({ points }) {
  if (!points.length) return <div className="vendor-chart-empty">Sales trends will appear here when your store has orders.</div>;
  const values = points.map((p) => Number(p.revenue)); const max = Math.max(...values, 1); const width = 640; const height = 210; const pad = 18;
  const coords = values.map((value, index) => `${pad + (index * (width - pad * 2)) / Math.max(values.length - 1, 1)},${height - pad - (value / max) * (height - pad * 2)}`).join(" ");
  return <div className="vendor-chart-wrap"><svg viewBox={`0 0 ${width} ${height}`} role="img" aria-label="Revenue trend chart"><line x1="18" y1="192" x2="622" y2="192"/><line x1="18" y1="120" x2="622" y2="120"/><line x1="18" y1="48" x2="622" y2="48"/><polyline points={coords}/>{values.map((value, index) => { const x = pad + (index * (width - pad * 2)) / Math.max(values.length - 1, 1); const y = height - pad - (value / max) * (height - pad * 2); return <circle key={`${points[index].period}-${index}`} cx={x} cy={y} r="4"><title>{points[index].period}: {currency(value)}</title></circle>; })}</svg><div className="vendor-chart-labels">{points.map((point) => <span key={point.period}>{new Date(`${point.period}T00:00:00`).toLocaleDateString(undefined, { month: "short", day: "numeric" })}</span>)}</div></div>;
}
function Products({ products, query, setQuery, filter, setFilter, onAdd, onEdit, onDelete, onToggle, busy }) {
  return <><PageTitle eyebrow="CATALOG" title="Products" description="Create, organize and maintain your store listings." action={<button className="vendor-primary" onClick={onAdd}>＋ Add product</button>} />
    <section className="vendor-card"><div className="vendor-toolbar"><label className="vendor-search"><DashboardIcon name="search" size={16}/><input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search your products" /></label><select value={filter} onChange={(e) => setFilter(e.target.value)} aria-label="Filter products"><option value="all">All products</option><option value="active">Active</option><option value="inactive">Inactive</option><option value="stock">Low stock</option></select></div>
      {!products.length ? <Empty title="No products found" text="Try another search or add your first listing." action={onAdd} actionText="Add product"/> : <div className="vendor-product-grid">{products.map((p) => <article className="vendor-product-card" key={p.id}><div className="vendor-product-image"><img src={p.imageUrl} alt={p.name}/><span className={`vendor-status ${p.active ? "active" : "inactive"}`}>{p.active ? "Active" : "Inactive"}</span><button title={`Set ${p.name} ${p.active ? "inactive" : "active"}`} disabled={busy} onClick={() => onToggle(p)} aria-label={`${p.active ? "Deactivate" : "Activate"} ${p.name}`}><DashboardIcon name={p.active ? "pause" : "play"} size={15}/></button></div><div className="vendor-product-info"><small>{p.category} · {p.brand}</small><h3>{p.name}</h3><div><b>{currency(p.price)}</b><span className={p.stockQuantity < 5 ? "warning" : ""}>{p.stockQuantity} in stock</span></div></div><div className="vendor-product-actions"><button onClick={() => onEdit(p)}>Edit listing</button><button disabled={busy} onClick={() => onDelete(p)} aria-label={`Delete ${p.name}`}><DashboardIcon name="trash" size={13}/> Delete</button></div></article>)}</div>}
    </section></>;
}
function ProductForm({ form, setForm, editing, busy, onSubmit, onCancel, onUpload }) {
  const field = (key, value) => setForm((current) => ({ ...current, [key]: value }));
  return <><PageTitle eyebrow="PRODUCT CATALOG" title={editing ? "Edit product" : "Add a product"} description="Complete the details below to keep your catalog accurate." />
    <form className="vendor-card vendor-editor" onSubmit={onSubmit}><div className="vendor-form-grid"><label>Product name<input required maxLength="160" value={form.name} onChange={(e) => field("name", e.target.value)} placeholder="e.g. Handmade ceramic mug"/></label><label>Category<input required maxLength="80" value={form.category} onChange={(e) => field("category", e.target.value)} placeholder="Home & living"/></label><label>Brand<input required maxLength="120" value={form.brand} onChange={(e) => field("brand", e.target.value)} placeholder="Brand name"/></label><label>Price<input required type="number" min="0.01" step="0.01" value={form.price} onChange={(e) => field("price", e.target.value)} placeholder="0.00"/></label><label>Available quantity<input required type="number" min="0" step="1" value={form.stockQuantity} onChange={(e) => field("stockQuantity", e.target.value)} /></label><label className="vendor-full-field">Description<textarea required maxLength="2000" rows="4" value={form.description} onChange={(e) => field("description", e.target.value)} placeholder="Describe the product and what makes it special."/></label>
      <div className="vendor-full-field"><span className="vendor-label">Product image</span><div className="vendor-image-upload">{form.imageUrl ? <img src={form.imageUrl} alt="Product preview"/> : <span className="vendor-upload-placeholder"><DashboardIcon name="image" size={20}/></span>}<div><label className="vendor-upload-button">Upload image<input type="file" accept="image/jpeg,image/png,image/gif" onChange={(e) => onUpload(e.target.files?.[0])}/></label><small>JPEG, PNG or GIF · up to 5 MB</small></div><label className="vendor-url-input">Or paste image URL<input required maxLength="1000" type="url" value={form.imageUrl} onChange={(e) => field("imageUrl", e.target.value)} placeholder="https://…"/></label></div></div>
      <label className="vendor-checkbox vendor-full-field"><input type="checkbox" checked={form.active !== false} onChange={(e) => field("active", e.target.checked)}/> Publish this product in my store</label></div><div className="vendor-form-footer"><button type="button" className="vendor-secondary" onClick={onCancel}>Cancel</button><button className="vendor-primary" disabled={busy}>{busy ? "Saving…" : editing ? "Save changes" : "Add product"}</button></div></form></>;
}
function Inventory({ products, busy, onAdjust }) {
  return <><PageTitle eyebrow="STOCK CONTROL" title="Inventory" description="Track available units and update stock for your listings." />
    <section className="vendor-card"><div className="vendor-card-heading"><div><h2>Stock levels</h2><p>Low stock is flagged when fewer than five units remain.</p></div><span className="vendor-count-chip">{products.length} listings</span></div>{!products.length ? <Empty title="No inventory yet" text="Add products to start managing stock."/> : <div className="vendor-table-scroll"><table className="vendor-table"><thead><tr><th>Product</th><th>Availability</th><th>Stock status</th><th>Update quantity</th></tr></thead><tbody>{products.map((p) => <InventoryRow key={p.id} product={p} busy={busy} onAdjust={onAdjust}/>)}</tbody></table></div>}</section></>;
}
function InventoryRow({ product, busy, onAdjust }) {
  const [quantity, setQuantity] = useState(String(product.stockQuantity));
  useEffect(() => setQuantity(String(product.stockQuantity)), [product.stockQuantity]);
  return <tr><td className="vendor-table-product"><img src={product.imageUrl} alt=""/><span>{product.name}<small>{product.category} · {product.brand}</small></span></td><td><b>{product.stockQuantity} units</b></td><td><span className={`vendor-pill ${product.stockQuantity === 0 ? "danger" : product.stockQuantity < 5 ? "warning" : "success"}`}>{stockState(product)}</span></td><td><div className="vendor-stock-edit"><input aria-label={`Quantity for ${product.name}`} type="number" min="0" value={quantity} onChange={(e) => setQuantity(e.target.value)}/><button disabled={busy || Number(quantity) === product.stockQuantity} onClick={() => onAdjust(product, Number(quantity))}>Save</button></div></td></tr>;
}
function Orders({ orders, query, setQuery, filter, setFilter, expanded, setExpanded, onStatus, busy }) {
  return <><PageTitle eyebrow="FULFILLMENT" title="Orders" description="Review purchases containing your products and manage fulfillment." />
    <section className="vendor-card"><div className="vendor-toolbar"><label className="vendor-search"><DashboardIcon name="search" size={16}/><input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search order, product or customer"/></label><select value={filter} onChange={(e) => setFilter(e.target.value)} aria-label="Filter orders"><option value="all">All statuses</option>{["PLACED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED"].map((s) => <option key={s}>{s}</option>)}</select></div><OrdersTable orders={orders} onStatus={onStatus} expanded={expanded} setExpanded={setExpanded} busy={busy}/></section></>;
}
function OrdersTable({ orders, onStatus, expanded, setExpanded, busy, compact = false }) {
  if (!orders.length) return <Empty title="No orders to show" text="Orders containing your products will appear here."/>;
  return <div className="vendor-table-scroll"><table className={`vendor-table ${compact ? "compact" : ""}`}><thead><tr><th>Order</th><th>Customer & item</th><th>Amount</th><th>Status</th>{!compact && <th>Payment</th>}<th>Fulfillment</th><th></th></tr></thead><tbody>{orders.map((o) => <OrderRow key={o.itemId} item={o} onStatus={onStatus} expanded={expanded} setExpanded={setExpanded} busy={busy} compact={compact}/>)}</tbody></table></div>;
}
function OrderRow({ item, onStatus, expanded, setExpanded, busy, compact }) {
  const transitions = item.fulfillmentStatus === "PLACED" ? ["CONFIRMED", "CANCELLED"] : item.fulfillmentStatus === "CONFIRMED" ? ["PROCESSING", "CANCELLED"] : item.fulfillmentStatus === "PROCESSING" ? ["SHIPPED", "CANCELLED"] : item.fulfillmentStatus === "SHIPPED" ? ["DELIVERED"] : [];
  const isExpanded = expanded === item.itemId;
  return <>
    <tr><td><b>#{item.orderId}</b><small>{dateLabel(item.orderDate)}</small></td><td className="vendor-table-product"><img src={item.imageUrl} alt=""/><span>{item.productName}<small>{item.customerName} · Qty {item.quantity}</small></span></td><td><b>{currency(item.lineTotal)}</b><small>{currency(item.unitPrice)} each</small></td><td><span className={`vendor-pill ${item.fulfillmentStatus === "CANCELLED" ? "danger" : item.fulfillmentStatus === "DELIVERED" ? "success" : "neutral"}`}>{item.fulfillmentStatus}</span></td>{!compact && <td>{item.paymentMethod?.replaceAll("_", " ") || "—"}</td>}<td>{transitions.length ? <select disabled={busy} defaultValue="" aria-label={`Update order item ${item.itemId}`} onChange={(e) => e.target.value && onStatus(item, e.target.value)}><option value="">Update…</option>{transitions.map((s) => <option key={s}>{s}</option>)}</select> : <span className="vendor-muted-copy">—</span>}</td><td><button className="vendor-row-action" disabled={!setExpanded} onClick={() => setExpanded?.(isExpanded ? null : item.itemId)}>{isExpanded ? "Close" : "Details"}</button></td></tr>
    {isExpanded && <tr className="vendor-detail-row"><td colSpan={compact ? 6 : 7}><div><span><small>Deliver to</small>{item.customerName} · {item.customerPhone}</span><span><small>Address</small>{[item.deliveryAddress, item.deliveryCity, item.deliveryState, item.deliveryPincode].filter(Boolean).join(", ")}</span><span><small>Order status</small>{item.orderStatus}</span></div></td></tr>}
  </>;
}
function Analytics({ data, period, setPeriod, from, setFrom, to, setTo, onRefresh }) {
  return <><PageTitle eyebrow="PERFORMANCE" title="Sales analytics" description="Understand order and revenue trends from your marketplace sales." />
    <section className="vendor-card"><div className="vendor-analytics-controls"><div className="vendor-period-tabs">{[["day", "Daily"], ["week", "Weekly"], ["month", "Monthly"]].map(([key, label]) => <button className={period === key ? "active" : ""} key={key} onClick={() => setPeriod(key)}>{label}</button>)}</div><label>From<input type="date" value={from} onChange={(e) => setFrom(e.target.value)}/></label><label>To<input type="date" value={to} onChange={(e) => setTo(e.target.value)}/></label><button className="vendor-secondary" onClick={onRefresh}>Apply dates</button></div>
      <div className="vendor-analytics-kpis"><div><small>Revenue in range</small><b>{currency(data?.revenue)}</b></div><div><small>Orders</small><b>{data?.totalOrders ?? "—"}</b></div><div><small>Pending</small><b>{data?.pendingOrders ?? "—"}</b></div><div><small>Completed</small><b>{data?.completedOrders ?? "—"}</b></div><div><small>Low stock</small><b>{data?.lowStockProducts ?? "—"}</b></div></div>
      <div className="vendor-analytics-chart"><div className="vendor-card-heading"><div><h2>Revenue trend</h2><p>Cancelled items are excluded.</p></div></div><SalesChart points={data?.trend || []}/></div>
    </section><section className="vendor-card vendor-best-sellers"><div className="vendor-card-heading"><div><h2>Best-selling products</h2><p>Ranked by units sold in the selected date range</p></div></div>{!data?.bestSellers?.length ? <Empty title="No sales in this date range" text="Best sellers will appear here as orders are completed."/> : data.bestSellers.map((item, i) => <div className="vendor-best-row" key={item.productId}><b className="vendor-rank">{String(i + 1).padStart(2, "0")}</b><img src={item.imageUrl} alt=""/><span>{item.productName}<small>{item.units} units sold</small></span><b>{currency(item.revenue)}</b></div>)}</section>
  </>;
}
function Profile({ profile, setProfile, busy, onSubmit, onUpload }) {
  const field = (key, value) => setProfile((current) => ({ ...current, [key]: value }));
  return <><PageTitle eyebrow="YOUR BUSINESS" title="Store profile" description="Keep your business details and customer-facing store information up to date." />
    <form className="vendor-card vendor-editor" onSubmit={onSubmit}><div className="vendor-profile-banner"><div className="vendor-logo-preview">{profile.logoUrl ? <img src={profile.logoUrl} alt="Store logo"/> : <span>{profile.businessName?.slice(0, 1).toUpperCase()}</span>}</div><div><b>{profile.businessName}</b><small>Store logo</small></div><label className="vendor-upload-button">Upload logo<input type="file" accept="image/jpeg,image/png,image/gif" onChange={(e) => onUpload(e.target.files?.[0])}/></label></div>
      <div className="vendor-form-grid"><label>Store name<input required maxLength="160" value={profile.businessName || ""} onChange={(e) => field("businessName", e.target.value)}/></label><label>Business type<input required maxLength="80" value={profile.businessType || ""} onChange={(e) => field("businessType", e.target.value)}/></label><label>Contact phone<input required pattern="[+0-9() .-]{7,32}" value={profile.contactPhone || ""} onChange={(e) => field("contactPhone", e.target.value)}/></label><label>Business address<input required minLength="5" maxLength="500" value={profile.businessAddress || ""} onChange={(e) => field("businessAddress", e.target.value)}/></label><label className="vendor-full-field">Store description<textarea maxLength="2000" rows="5" value={profile.businessDescription || ""} onChange={(e) => field("businessDescription", e.target.value)} placeholder="Introduce your store to ShopStack shoppers."/></label></div>
      <div className="vendor-profile-meta"><span>Application status <b className="vendor-pill success">{profile.status}</b></span><span>Marketplace commission <b>{profile.commissionRate}%</b></span></div><div className="vendor-form-footer"><button className="vendor-primary" disabled={busy}>{busy ? "Saving…" : "Save profile"}</button></div>
    </form></>;
}
function Notifications({ items, onOrders, onInventory }) {
  return <><PageTitle eyebrow="ACTIVITY" title="Notifications" description="Recent order activity and inventory alerts from your store." />
    <section className="vendor-card vendor-notification-list">{!items.length ? <Empty title="You’re all caught up" text="New order activity and low-stock alerts will show here."/> : items.map((item) => <article key={item.id}><span className={`vendor-notice-icon ${item.type === "LOW_STOCK" ? "warning" : "order"}`}><DashboardIcon name={item.type === "LOW_STOCK" ? "boxes" : "receipt"} size={16}/></span><div><b>{item.title}</b><p>{item.message}</p><small>{dateLabel(item.createdAt)}</small></div><button className="vendor-row-action" onClick={item.type === "LOW_STOCK" ? onInventory : onOrders}>{item.type === "LOW_STOCK" ? "Inventory" : "Orders"} <DashboardIcon name="arrowRight" size={12}/></button></article>)}</section>
  </>;
}
function Settings({ profile, onLogout }) {
  return <><PageTitle eyebrow="PREFERENCES" title="Settings" description="Review your seller account and secure session."/><section className="vendor-card vendor-settings-card"><div><span className="vendor-settings-symbol"><DashboardIcon name="settings" size={18}/></span><div><h2>Seller account</h2><p>{profile?.fullName} · {profile?.email}</p><p>Seller access is protected by your ShopStack sign-in and administrator approval.</p></div></div><button className="vendor-danger-outline" onClick={onLogout}><DashboardIcon name="logout" size={15}/> Log out of ShopStack</button></section></>;
}
function Empty({ title, text, action, actionText }) { return <div className="vendor-empty"><span><DashboardIcon name="sparkles" size={19}/></span><b>{title}</b><p>{text}</p>{action && <button className="vendor-secondary" onClick={action}>{actionText}</button>}</div>; }
