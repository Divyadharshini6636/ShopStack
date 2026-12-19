import { useMemo, useState } from "react";
import api from "./api";
import { cartSubtotal } from "./cart";

const DELIVERY_CHARGE = 5;
const money = (value) => `$${Number(value).toFixed(2)}`;

function orderErrorMessage(error) {
  const response = error.response;
  const serverMessage = response?.data?.message;
  if (serverMessage) return serverMessage;

  switch (response?.status) {
    case 400:
      return "Some delivery details or order items were rejected. Check the form and try again.";
    case 401:
      return "Your session has expired. Sign in again to place this order. Your cart is still saved.";
    case 403:
      return "This account is not permitted to place customer orders.";
    case 404:
      return "The running backend does not have the order endpoint loaded. Restart the ShopStack backend, then try again. Your cart is unchanged.";
    case 409:
      return "The requested stock or product is no longer available. Refresh the catalog and review your cart.";
    default:
      if (response?.status >= 500) {
        return `The backend could not save this order (HTTP ${response.status}). Check backend logs; your cart has been kept.`;
      }
      if (response) return `The order request failed (HTTP ${response.status}). Your cart has been kept.`;
      return "ShopStack could not be reached. Check that the backend is running; your cart has been kept.";
  }
}

export default function Checkout({ cart, onBack, onOrderPlaced }) {
  const [form, setForm] = useState({
    fullName: "",
    phone: "",
    email: "",
    address: "",
    city: "",
    state: "",
    pincode: "",
  });
  const [error, setError] = useState("");
  const [placingOrder, setPlacingOrder] = useState(false);
  const subtotal = useMemo(() => cartSubtotal(cart), [cart]);
  const total = subtotal + DELIVERY_CHARGE;

  function updateField(event) {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }));
  }

  async function placeOrder(event) {
    event.preventDefault();
    setError("");
    setPlacingOrder(true);
    try {
      const { data } = await api.post("/orders", {
        ...form,
        items: cart.map((item) => ({ productId: item.id, quantity: item.quantity })),
      });
      onOrderPlaced(data);
    } catch (requestError) {
      setError(orderErrorMessage(requestError));
    } finally {
      setPlacingOrder(false);
    }
  }

  if (cart.length === 0) {
    return (
      <main className="checkout-page">
        <button className="cart-back-link" type="button" onClick={onBack}>Back to cart</button>
        <section className="checkout-empty">
          <h1>Your cart is empty</h1>
          <p>Add products to your cart before checking out.</p>
          <button className="checkout-place-order" type="button" onClick={onBack}>Return to cart</button>
        </section>
      </main>
    );
  }

  return (
    <main className="checkout-page">
      <button className="cart-back-link" type="button" onClick={onBack}>← Back to cart</button>
      <div className="checkout-heading">
        <div className="eyebrow">DELIVERY AND PAYMENT</div>
        <h1>Complete your order</h1>
        <p>Enter your delivery details. Payment is collected when your order arrives.</p>
      </div>

      <form className="checkout-layout" onSubmit={placeOrder}>
        <section className="checkout-card">
          <h2>Delivery address</h2>
          <div className="checkout-fields">
            <label>Full name<input name="fullName" autoComplete="name" value={form.fullName} onChange={updateField} minLength={2} maxLength={120} required /></label>
            <label>Phone number<input name="phone" type="tel" autoComplete="tel" value={form.phone} onChange={updateField} pattern="[+0-9() .-]{7,24}" maxLength={24} required /></label>
            <label className="checkout-field-wide">Email<input name="email" type="email" autoComplete="email" value={form.email} onChange={updateField} maxLength={254} required /></label>
            <label className="checkout-field-wide">Address<input name="address" autoComplete="street-address" value={form.address} onChange={updateField} maxLength={300} required /></label>
            <label>City<input name="city" autoComplete="address-level2" value={form.city} onChange={updateField} maxLength={100} required /></label>
            <label>State<input name="state" autoComplete="address-level1" value={form.state} onChange={updateField} maxLength={100} required /></label>
            <label>Pincode<input name="pincode" autoComplete="postal-code" value={form.pincode} onChange={updateField} maxLength={20} required /></label>
          </div>
          <div className="checkout-payment">
            <span className="checkout-payment-mark">COD</span>
            <span><b>Cash on Delivery</b><small>Pay when your order is delivered</small></span>
          </div>
        </section>

        <aside className="checkout-card checkout-summary">
          <h2>Your order</h2>
          <div className="checkout-items">
            {cart.map((item) => (
              <article className="checkout-item" key={item.id}>
                {item.imageUrl ? <img src={item.imageUrl} alt="" onError={(event) => { event.currentTarget.src = "/favicon.svg"; }} /> : <div className="checkout-item-placeholder">S</div>}
                <div className="checkout-item-info">
                  <b>{item.name}</b>
                  <span>{item.quantity} × {money(item.price)}</span>
                </div>
                <strong>{money(item.quantity * Number(item.price))}</strong>
              </article>
            ))}
          </div>
          <div className="checkout-total-row"><span>Subtotal</span><strong>{money(subtotal)}</strong></div>
          <div className="checkout-total-row"><span>Delivery</span><strong>{money(DELIVERY_CHARGE)}</strong></div>
          <div className="checkout-grand-total"><span>Total</span><strong>{money(total)}</strong></div>
          <p className="checkout-price-note">Product prices and stock are confirmed when you place the order.</p>
          {error && <p className="checkout-error" role="alert">{error}</p>}
          <button className="checkout-place-order" type="submit" disabled={placingOrder}>
            {placingOrder ? "Placing order…" : "Place order"}
          </button>
        </aside>
      </form>
    </main>
  );
}
