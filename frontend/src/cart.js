export const CART_STORAGE_KEY = "shopstack-cart";

export function readCart(storage = globalThis.localStorage) {
  try {
    const parsed = JSON.parse(storage?.getItem(CART_STORAGE_KEY) || "[]");
    if (!Array.isArray(parsed)) return [];
    return parsed.filter((item) => item && item.id != null && Number(item.quantity) > 0)
      .map((item) => {
        const quantity = Math.max(1, Math.floor(Number(item.quantity)));
        const stockQuantity = Number.isFinite(Number(item.stockQuantity))
          ? Math.max(0, Math.floor(Number(item.stockQuantity)))
          : quantity;
        return {
          ...item,
          quantity: stockQuantity > 0 ? Math.min(quantity, stockQuantity) : quantity,
          price: Number(item.price) || 0,
          stockQuantity,
        };
      });
  } catch {
    return [];
  }
}

export function persistCart(cart, storage = globalThis.localStorage) {
  try {
    storage?.setItem(CART_STORAGE_KEY, JSON.stringify(cart));
  } catch {
    // Keep the in-memory cart usable when browser storage is unavailable.
  }
}

export function addProductToCart(cart, product) {
  const stock = Math.max(0, Number(product.stockQuantity) || 0);
  if (stock < 1) return { cart, added: false, reason: "out-of-stock" };

  const current = cart.find((item) => item.id === product.id);
  if (current?.quantity >= stock) return { cart, added: false, reason: "stock-limit" };

  const detail = {
    id: product.id,
    name: product.name,
    price: Number(product.price),
    category: product.category,
    brand: product.brand,
    imageUrl: product.imageUrl,
    stockQuantity: stock,
    demoProduct: Boolean(product.demoProduct),
  };

  if (current) {
    return {
      cart: cart.map((item) => item.id === product.id
        ? { ...item, ...detail, quantity: item.quantity + 1 }
        : item),
      added: true,
    };
  }
  return { cart: [...cart, { ...detail, quantity: 1 }], added: true };
}

export function changeCartQuantity(cart, productId, change) {
  return cart.map((item) => {
    if (item.id !== productId) return item;
    const maximum = Math.max(1, Number(item.stockQuantity) || 0);
    return { ...item, quantity: Math.min(maximum, Math.max(1, item.quantity + change)) };
  });
}

export function removeCartItem(cart, productId) {
  return cart.filter((item) => item.id !== productId);
}

export function cartItemCount(cart) {
  return cart.reduce((total, item) => total + item.quantity, 0);
}

export function cartSubtotal(cart) {
  const cents = cart.reduce((total, item) => total + Math.round(item.price * 100) * item.quantity, 0);
  return cents / 100;
}
