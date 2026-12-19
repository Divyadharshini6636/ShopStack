import { useEffect, useState } from "react";
import api from "./api";
import OrderStatus, { allowedNextStatuses } from "./OrderStatus";

const money = (amount) => `$${Number(amount).toFixed(2)}`;
const formatDate = (value) => {
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? "Date unavailable"
    : new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(date);
};

export default function OrderManagement({ onBackToAccount }) {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let current = true;
    setLoading(true);
    setError("");
    api.get("/orders/admin")
      .then(({ data }) => {
        if (!Array.isArray(data)) throw new Error("Unexpected orders response");
        if (current) setOrders(data);
      })
      .catch((requestError) => {
        if (current) setError(requestError.response?.data?.message || "We couldn't load customer orders.");
      })
      .finally(() => { if (current) setLoading(false); });
    return () => { current = false; };
  }, [attempt]);

  function updateOrder(updatedOrder) {
    setOrders((current) => current.map((order) => order.id === updatedOrder.id ? updatedOrder : order));
  }

  return (
    <main className="my-orders-page">
      <button className="cart-back-link" type="button" onClick={onBackToAccount}>Back to My Account</button>
      <div className="orders-heading">
        <div>
          <div className="eyebrow">ADMINISTRATOR</div>
          <h1>Order management</h1>
          <p>Review customer orders and move them through valid status steps.</p>
        </div>
        {!loading && !error && <span className="orders-count">{orders.length} {orders.length === 1 ? "order" : "orders"}</span>}
      </div>

      {loading ? (
        <div className="orders-message" role="status">Loading customer orders…</div>
      ) : error ? (
        <div className="orders-message orders-error" role="alert">
          <p>{error}</p>
          <button type="button" onClick={() => setAttempt((value) => value + 1)}>Try again</button>
        </div>
      ) : orders.length === 0 ? (
        <section className="orders-empty" role="status">
          <h2>No customer orders yet</h2>
          <p>New orders will appear here when customers place them.</p>
        </section>
      ) : (
        <section className="orders-list" aria-label="All customer orders">
          {orders.map((order) => <AdminOrderCard key={order.id} order={order} onUpdated={updateOrder} />)}
        </section>
      )}
    </main>
  );
}

function AdminOrderCard({ order, onUpdated }) {
  const [nextStatus, setNextStatus] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const options = allowedNextStatuses(order.status);

  useEffect(() => {
    setNextStatus("");
  }, [order.status]);

  async function saveStatus(event) {
    event.preventDefault();
    if (!nextStatus) return;
    setSaving(true);
    setError("");
    try {
      const { data } = await api.patch(`/orders/admin/${order.id}/status`, { status: nextStatus });
      onUpdated(data);
      setNextStatus("");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "The status could not be updated. Refresh and try again.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <article className="orders-card admin-order-card">
      <div className="orders-card-header">
        <div><span>Order</span><strong>#{order.id}</strong></div>
        <div><span>Placed</span><strong>{formatDate(order.createdAt)}</strong></div>
        <div><span>Customer</span><strong>{order.fullName}</strong></div>
        <span className="admin-order-total">{money(order.total)}</span>
      </div>
      <div className="admin-order-body">
        <div className="admin-order-customer"><span>{order.email}</span><span>{order.phone}</span></div>
        <div className="admin-order-items">
          {order.items.map((item) => (
            <div className="admin-order-item" key={item.productId}>
              {item.imageUrl ? <img src={item.imageUrl} alt={item.productName} onError={(event) => { event.currentTarget.src = "/favicon.svg"; }} /> : <div className="admin-order-image-placeholder">S</div>}
              <span>{item.productName} · Qty {item.quantity}</span>
              <strong>{money(item.lineTotal)}</strong>
            </div>
          ))}
        </div>
        <div className="admin-order-address"><b>Deliver to</b><span>{order.address}, {order.city}, {order.state} {order.pincode}</span></div>
        <div className="admin-order-summary">
          <span>{order.paymentMethod.replaceAll("_", " ")}</span>
          <span>Subtotal {money(order.subtotal)}</span>
          <span>Delivery {money(order.deliveryCharge)}</span>
          <strong>Total {money(order.total)}</strong>
        </div>
        <div className="admin-order-status">
          <OrderStatus status={order.status} />
          {options.length ? (
            <form className="admin-status-form" onSubmit={saveStatus}>
              <label htmlFor={`status-${order.id}`}>Update status</label>
              <select id={`status-${order.id}`} value={nextStatus} onChange={(event) => setNextStatus(event.target.value)} required>
                <option value="">Choose next status</option>
                {options.map((status) => <option key={status} value={status}>{status}</option>)}
              </select>
              <button type="submit" disabled={saving || !nextStatus}>{saving ? "Saving…" : "Update"}</button>
            </form>
          ) : (
            <p className="admin-status-terminal">No further status changes are allowed.</p>
          )}
          {error && <p className="orders-error-text" role="alert">{error}</p>}
        </div>
      </div>
    </article>
  );
}
