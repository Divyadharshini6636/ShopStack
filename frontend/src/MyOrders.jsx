import { useEffect, useState } from "react";
import api from "./api";
import OrderStatus from "./OrderStatus";

const money = (amount) => `$${Number(amount).toFixed(2)}`;
const orderDate = (value) => {
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? "Date unavailable"
    : new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(date);
};

function ProductImage({ item, className = "orders-item-image" }) {
  return item.imageUrl ? (
    <img
      className={className}
      src={item.imageUrl}
      alt={item.productName}
      loading="lazy"
      onError={(event) => { event.currentTarget.src = "/favicon.svg"; }}
    />
  ) : (
    <div className={`${className} orders-image-placeholder`} aria-hidden="true">S</div>
  );
}

export default function MyOrders({ orderId, onViewOrder, onBackToOrders, onBackToAccount, onContinueShopping }) {
  const [orders, setOrders] = useState([]);
  const [order, setOrder] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let current = true;
    setLoading(true);
    setError("");
    setOrder(null);

    const request = orderId
      ? api.get(`/orders/${orderId}`)
      : api.get("/orders");
    request
      .then(({ data }) => {
        if (!current) return;
        if (orderId) setOrder(data);
        else if (Array.isArray(data)) setOrders(data);
        else throw new Error("Unexpected orders response");
      })
      .catch((requestError) => {
        if (current) {
          setError(
            requestError.response?.data?.message ||
              (requestError.response?.status === 404
                ? "We couldn't find that order in your account."
                : "We couldn't load your orders. Please try again.")
          );
        }
      })
      .finally(() => { if (current) setLoading(false); });

    return () => { current = false; };
  }, [orderId, attempt]);

  return (
    <main className="my-orders-page">
      {orderId ? (
        <button className="cart-back-link" type="button" onClick={onBackToOrders}>Back to My Orders</button>
      ) : (
        <button className="cart-back-link" type="button" onClick={onBackToAccount}>Back to My Account</button>
      )}

      <div className="orders-heading">
        <div>
          <div className="eyebrow">YOUR SHOPSTACK ACCOUNT</div>
          <h1>{orderId ? `Order #${orderId}` : "My Orders"}</h1>
          <p>{orderId ? "Order items, delivery address and payment details." : "Your purchases, all in one place."}</p>
        </div>
        {!orderId && <span className="orders-count">{orders.length} {orders.length === 1 ? "order" : "orders"}</span>}
      </div>

      {loading ? (
        <div className="orders-message" role="status">Loading your orders…</div>
      ) : error ? (
        <div className="orders-message orders-error" role="alert">
          <p>{error}</p>
          <button type="button" onClick={() => setAttempt((value) => value + 1)}>Try again</button>
        </div>
      ) : orderId && order ? (
        <OrderDetails order={order} />
      ) : orders.length === 0 ? (
        <section className="orders-empty" role="status">
          <div className="orders-empty-mark" aria-hidden="true">S</div>
          <h2>No orders yet</h2>
          <p>When you place an order, its details and delivery status will appear here.</p>
          <button className="orders-primary-button" type="button" onClick={onContinueShopping}>Continue shopping</button>
        </section>
      ) : (
        <section className="orders-list" aria-label="Your orders">
          {orders.map((customerOrder) => (
            <article className="orders-card" key={customerOrder.id}>
              <div className="orders-card-header">
                <div><span>Order</span><strong>#{customerOrder.id}</strong></div>
                <div><span>Placed</span><strong>{orderDate(customerOrder.createdAt)}</strong></div>
              </div>
              <div className="orders-status-row"><OrderStatus status={customerOrder.status} /></div>
              <div className="orders-card-items">
                {customerOrder.items.map((item) => (
                  <div className="orders-list-item" key={item.productId}>
                    <ProductImage item={item} />
                    <div className="orders-list-item-info">
                      <strong>{item.productName}</strong>
                      <span>Qty {item.quantity} · {money(item.unitPrice)} each</span>
                      {item.fulfillmentStatus && <small style={{ color: "#53664f", fontWeight: 700 }}>Seller fulfillment: {item.fulfillmentStatus.toLowerCase()}</small>}
                    </div>
                    <b>{money(item.lineTotal)}</b>
                  </div>
                ))}
              </div>
              <div className="orders-card-footer">
                <div className="orders-total-preview">
                  <span>Payment: {customerOrder.paymentMethod.replaceAll("_", " ")}</span>
                  <div className="orders-order-amounts">
                    <span>Subtotal <b>{money(customerOrder.subtotal)}</b></span>
                    <span>Delivery <b>{money(customerOrder.deliveryCharge)}</b></span>
                    <strong>Total <b>{money(customerOrder.total)}</b></strong>
                  </div>
                </div>
                <button type="button" className="orders-detail-button" onClick={() => onViewOrder(customerOrder.id)}>
                  View details
                </button>
              </div>
            </article>
          ))}
        </section>
      )}
    </main>
  );
}

function OrderDetails({ order }) {
  return (
    <div className="order-detail-layout">
      <section className="orders-card order-detail-items">
        <div className="orders-card-header">
          <div><span>Order</span><strong>#{order.id}</strong></div>
          <div><span>Placed</span><strong>{orderDate(order.createdAt)}</strong></div>
        </div>
        <div className="orders-status-row"><OrderStatus status={order.status} /></div>
        <h2>Items in this order</h2>
        {order.items.map((item) => (
          <div className="orders-detail-item" key={item.productId}>
            <ProductImage item={item} className="orders-detail-image" />
            <div><strong>{item.productName}</strong><span>{item.brand}</span><small>Quantity: {item.quantity}</small><small style={{ color: "#53664f", fontWeight: 700 }}>Seller fulfillment: {(item.fulfillmentStatus || "PLACED").toLowerCase()}</small></div>
            <div className="orders-detail-prices"><span>{money(item.unitPrice)} each</span><strong>{money(item.lineTotal)}</strong></div>
          </div>
        ))}
      </section>

      <aside className="orders-card order-detail-summary">
        <h2>Delivery address</h2>
        <address>
          <strong>{order.fullName}</strong>
          <span>{order.address}</span>
          <span>{order.city}, {order.state} {order.pincode}</span>
          <span>{order.phone}</span>
          <span>{order.email}</span>
        </address>
        <h2>Payment</h2>
        <p>{order.paymentMethod.replaceAll("_", " ")}</p>
        <h2>Order summary</h2>
        <div className="orders-summary-row"><span>Subtotal</span><strong>{money(order.subtotal)}</strong></div>
        <div className="orders-summary-row"><span>Delivery charge</span><strong>{money(order.deliveryCharge)}</strong></div>
        <div className="orders-summary-total"><span>Total</span><strong>{money(order.total)}</strong></div>
      </aside>
    </div>
  );
}
