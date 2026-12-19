import { useEffect, useState } from "react";
import api from "./api";
import "./MarketplaceModules.css";
import "./AdminDashboard.css";

const money = (n) => `$${Number(n || 0).toFixed(2)}`;

export default function AdminDashboard({ onBackToAccount, onOrderManagement }) {
  const [overview, setOverview] = useState(null);
  const [vendors, setVendors] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [products, setProducts] = useState([]);
  const [tab, setTab] = useState("overview");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [busyId, setBusyId] = useState(null);
  const [productDraft, setProductDraft] = useState(null);
  const [editingProductId, setEditingProductId] = useState(null);

  async function load() {
    setError("");
    try {
      const [stats, sellers, shoppers, catalog] = await Promise.all([
        api.get("/admin/overview"), api.get("/admin/vendors"), api.get("/admin/customers"), api.get("/products"),
      ]);
      setOverview(stats.data); setVendors(sellers.data); setCustomers(shoppers.data); setProducts(catalog.data);
    } catch (e) { setError(e.response?.data?.message || "Unable to load administrator workspace."); }
  }
  useEffect(() => { load(); }, []);

  async function review(vendor, status) {
    setBusyId(vendor.id); setError(""); setMessage("");
    try { await api.patch(`/admin/vendors/${vendor.id}/review`, { status }); setMessage(`${vendor.businessName} ${status.toLowerCase()}.`); await load(); }
    catch (e) { setError(e.response?.data?.message || "Could not review this seller application."); }
    finally { setBusyId(null); }
  }
  async function commission(vendor, raw) {
    setBusyId(vendor.id); setError("");
    try { await api.patch(`/admin/vendors/${vendor.id}/commission`, { commissionRate: Number(raw) }); setMessage("Seller commission updated."); await load(); }
    catch (e) { setError(e.response?.data?.message || "Could not update commission."); }
    finally { setBusyId(null); }
  }
  async function toggleCustomer(customer) {
    setBusyId(customer.id); setError("");
    try { await api.patch(`/admin/customers/${customer.id}/enabled`, { enabled: !customer.enabled }); setMessage(`Customer account ${customer.enabled ? "disabled" : "enabled"}.`); await load(); }
    catch (e) { setError(e.response?.data?.message || "Could not update customer account."); }
    finally { setBusyId(null); }
  }
  async function removeProduct(product) {
    if (!window.confirm(`Remove ${product.name} from the marketplace?`)) return;
    try { await api.delete(`/products/${product.id}`); setMessage("Product removed from catalog."); await load(); }
    catch (e) { setError(e.response?.data?.message || "Could not remove product."); }
  }
  async function saveProduct(event) {
    event.preventDefault(); setError(""); setMessage("");
    try {
      const payload = { ...productDraft, price: Number(productDraft.price), stockQuantity: Number(productDraft.stockQuantity) };
      if (editingProductId) await api.put(`/products/${editingProductId}`, payload);
      else await api.post("/products", payload);
      setProductDraft(null); setEditingProductId(null); setMessage("Marketplace product saved."); await load();
    } catch (e) { setError(e.response?.data?.message || "Could not save marketplace product."); }
  }
  function editProduct(product) {
    setProductDraft({ name: product.name, category: product.category, brand: product.brand, description: product.description,
      imageUrl: product.imageUrl, price: String(product.price), stockQuantity: product.stockQuantity,
      vendorName: product.vendorName, vendorDetails: product.vendorDetails });
    setEditingProductId(product.id);
  }
  async function downloadReport() {
    try {
      const { data: orders } = await api.get("/orders/admin");
      const rows = [["Order ID","Date","Customer","Status","Payment","Subtotal","Delivery","Total"], ...orders.map(o=>[o.id,o.createdAt,o.fullName,o.status,o.paymentMethod,o.subtotal,o.deliveryCharge,o.total])];
      const csv = rows.map(row=>row.map(value=>`"${String(value??"").replaceAll('"','""')}"`).join(",")).join("\r\n");
      const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
      const link = document.createElement("a"); link.href = url; link.download = "shopstack-orders-report.csv"; link.click(); URL.revokeObjectURL(url);
    } catch (e) { setError(e.response?.data?.message || "Could not export the order report."); }
  }

  return <main className="module-page">
    <header className="module-heading"><div><span className="module-eyebrow">MARKETPLACE OPERATIONS</span><h1>Administrator dashboard</h1><p>Review sellers and monitor marketplace activity.</p></div><button className="module-secondary" onClick={onBackToAccount}>My Account</button></header>
    <nav className="module-tabs">{[["overview","Overview"],["sellers","Seller applications"],["customers","Customers"],["products","Products"],["orders","Orders & reports"]].map(([key,label])=><button className={tab===key?"active":""} key={key} onClick={()=>setTab(key)}>{label}</button>)}</nav>
    {error&&<p className="module-alert error" role="alert">{error}</p>}{message&&<p className="module-alert success" role="status">{message}</p>}
    {tab==="overview"&&<section className="module-stats">{[["Customers",overview?.customerCount],["Pending sellers",overview?.pendingSellerApplications],["Approved sellers",overview?.approvedSellers],["Products",overview?.productCount],["Orders",overview?.orderCount],["Gross order value",money(overview?.grossOrderValue)]].map(([label,value])=><article key={label}><span>{label}</span><strong>{value??"—"}</strong></article>)}<div className="module-panel module-wide"><h2>Marketplace controls</h2><div className="module-actions"><button className="module-primary" onClick={()=>setTab("sellers")}>Review seller applications</button><button className="module-secondary" onClick={onOrderManagement}>Manage order status</button><button className="module-secondary" onClick={downloadReport}>Download order report</button></div></div></section>}
    {tab==="sellers"&&<section className="module-panel"><h2>Seller applications and vendor management <small>{vendors.length} sellers</small></h2>{vendors.length===0?<p className="module-empty">No seller applications yet.</p>:<div className="module-table-wrap"><table className="module-table"><thead><tr><th>Business</th><th>Contact</th><th>Status</th><th>Commission</th><th>Review</th></tr></thead><tbody>{vendors.map(v=><tr key={v.id}><td><strong>{v.businessName}</strong><small>{v.businessType} · {v.fullName}</small><small>{v.businessAddress}</small></td><td>{v.email}<small>{v.contactPhone}</small></td><td><b className="module-badge">{v.status}</b></td><td><label className="module-inline-field"><input aria-label={`Commission rate for ${v.businessName}`} type="number" min="0" max="100" step="0.01" defaultValue={v.commissionRate} onBlur={e=>Number(e.target.value)!==Number(v.commissionRate)&&commission(v,e.target.value)}/><span>%</span></label></td><td>{v.status==="PENDING"?<div className="module-actions"><button disabled={busyId===v.id} className="module-primary compact" onClick={()=>review(v,"APPROVED")}>Approve</button><button disabled={busyId===v.id} className="module-danger compact" onClick={()=>review(v,"REJECTED")}>Reject</button></div>:<span>{v.reviewNote||"Reviewed"}</span>}</td></tr>)}</tbody></table></div>}</section>}
    {tab==="customers"&&<section className="module-panel"><h2>Customer accounts</h2><div className="module-table-wrap"><table className="module-table"><thead><tr><th>Customer</th><th>Joined</th><th>Access</th><th>Action</th></tr></thead><tbody>{customers.map(c=><tr key={c.id}><td><strong>{c.fullName}</strong><small>{c.email}</small></td><td>{new Date(c.createdAt).toLocaleDateString()}</td><td><b className={`module-badge ${c.enabled?"":"muted"}`}>{c.enabled?"Enabled":"Disabled"}</b></td><td><button className="module-secondary compact" disabled={busyId===c.id} onClick={()=>toggleCustomer(c)}>{c.enabled?"Disable":"Enable"}</button></td></tr>)}</tbody></table></div></section>}
    {tab==="products"&&<section className="module-panel"><div className="module-section-title"><h2>Marketplace catalog <small>{products.length} products</small></h2><button className="module-primary compact" onClick={()=>{setProductDraft({name:"",category:"",brand:"",description:"",imageUrl:"",price:"",stockQuantity:0,vendorName:"ShopStack",vendorDetails:"Marketplace"});setEditingProductId(null)}}>Add product</button></div>{productDraft&&<form className="module-product-editor" onSubmit={saveProduct}><h3>{editingProductId?"Edit catalog product":"Add catalog product"}</h3>{[["name","Product name"],["category","Category"],["brand","Brand"],["description","Description"],["imageUrl","Image URL"],["price","Price"],["stockQuantity","Stock quantity"],["vendorName","Seller name"],["vendorDetails","Seller details"]].map(([key,label])=><label key={key}>{label}<input required type={key==="price"?"number":key==="stockQuantity"?"number":"text"} min={key==="price"?"0.01":key==="stockQuantity"?"0":undefined} step={key==="price"?"0.01":undefined} value={productDraft[key]} onChange={e=>setProductDraft({...productDraft,[key]:e.target.value})}/></label>)}<div className="module-actions"><button className="module-primary">Save product</button><button type="button" className="module-secondary" onClick={()=>{setProductDraft(null);setEditingProductId(null)}}>Cancel</button></div></form>}<div className="module-table-wrap"><table className="module-table"><thead><tr><th>Product</th><th>Seller</th><th>Category</th><th>Price</th><th>Stock</th><th>Action</th></tr></thead><tbody>{products.map(p=><tr key={p.id}><td className="module-table-product"><img src={p.imageUrl} alt=""/><span>{p.name}<small>{p.brand}</small></span></td><td>{p.vendorName}</td><td>{p.category}</td><td>{money(p.price)}</td><td>{p.stockQuantity}</td><td><div className="module-actions"><button className="module-secondary compact" onClick={()=>editProduct(p)}>Edit</button><button className="module-danger compact" onClick={()=>removeProduct(p)}>Remove</button></div></td></tr>)}</tbody></table></div></section>}
    {tab==="orders"&&<section className="module-panel"><h2>Orders and business reports</h2><p>Review marketplace orders and update their status through the existing protected order management.</p><div className="module-actions"><button className="module-primary" onClick={onOrderManagement}>Open order management</button><button className="module-secondary" onClick={downloadReport}>Export orders to CSV</button></div></section>}
  </main>;
}
