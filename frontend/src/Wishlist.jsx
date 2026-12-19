import "./Wishlist.css";

const money = (amount) => `$${Number(amount || 0).toFixed(2)}`;

export default function Wishlist({ items, loading, error, onRetry, onRemove, onAddToCart, busyProductIds, onContinueShopping }) {
  return (
    <main className="wishlist-page">
      <button className="cart-back-link" type="button" onClick={onContinueShopping}>← Continue shopping</button>
      <header className="wishlist-heading">
        <div><span className="eyebrow">YOUR PERSONAL EDIT</span><h1>My Wishlist</h1><p>Keep the finds you love close at hand.</p></div>
        {!loading && !error && <span className="wishlist-count">{items.length} {items.length === 1 ? "saved item" : "saved items"}</span>}
      </header>
      {loading ? <div className="wishlist-state" role="status">Loading your wishlist…</div> : error ? (
        <div className="wishlist-state wishlist-error" role="alert"><p>{error}</p><button type="button" onClick={onRetry}>Try again</button></div>
      ) : items.length === 0 ? (
        <section className="wishlist-empty" role="status"><span className="wishlist-empty-heart">♡</span><h2>Your wishlist is waiting for a good find.</h2><p>Tap the heart on a product to save it here. Your list stays with your account.</p><button type="button" className="wishlist-primary" onClick={onContinueShopping}>Explore the marketplace</button></section>
      ) : (
        <section className="wishlist-grid" aria-label="Wishlist products">
          {items.map((item) => {
            const busy = busyProductIds.has(item.productId);
            const available = item.stockQuantity > 0;
            return <article className="wishlist-card" key={item.productId}>
              <div className="wishlist-image-wrap"><img src={item.imageUrl} alt={item.productName} loading="lazy" onError={(event) => { event.currentTarget.src = "/favicon.svg"; }} /><span className={available ? "wishlist-availability available" : "wishlist-availability unavailable"}>{available ? `${item.stockQuantity} in stock` : "Out of stock"}</span></div>
              <div className="wishlist-card-body"><span className="wishlist-category">{item.category} · {item.brand}</span><h2>{item.productName}</h2><strong className="wishlist-price">{money(item.price)}</strong>
                <div className="wishlist-actions"><button type="button" className="wishlist-primary" disabled={!available || busy} onClick={() => onAddToCart(item)}>{available ? "Add to bag" : "Unavailable"}</button><button type="button" className="wishlist-remove" disabled={busy} onClick={() => onRemove(item)}>{busy ? "Please wait…" : "Remove"}</button></div>
              </div>
            </article>;
          })}
        </section>
      )}
    </main>
  );
}
