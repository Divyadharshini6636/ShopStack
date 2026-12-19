const ORDER_STEPS = ["PLACED", "CONFIRMED", "PROCESSING", "SHIPPED", "DELIVERED"];

export function allowedNextStatuses(status) {
  switch (status) {
    case "PLACED": return ["CONFIRMED", "CANCELLED"];
    case "CONFIRMED": return ["PROCESSING", "CANCELLED"];
    case "PROCESSING": return ["SHIPPED", "CANCELLED"];
    case "SHIPPED": return ["DELIVERED"];
    default: return [];
  }
}

export default function OrderStatus({ status }) {
  if (status === "CANCELLED") {
    return (
      <div className="order-status-block" aria-label="Order status: cancelled">
        <span className="orders-status status-cancelled">Cancelled</span>
        <p className="order-cancelled-note">This order was cancelled.</p>
      </div>
    );
  }

  const activeIndex = ORDER_STEPS.indexOf(status);
  return (
    <div className="order-status-block">
      <span className={`orders-status status-${String(status).toLowerCase()}`}>{status}</span>
      <div className="order-progress" role="img" aria-label={`Order progress: ${status.toLowerCase()}`}>
        <ol>
          {ORDER_STEPS.map((step, index) => (
            <li
              className={index < activeIndex ? "progress-complete" : index === activeIndex ? "progress-current" : "progress-upcoming"}
              key={step}
            >
              <span className="progress-dot" />
              <span className="progress-label">{step}</span>
            </li>
          ))}
        </ol>
      </div>
    </div>
  );
}
