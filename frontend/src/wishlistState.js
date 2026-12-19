export function normalizeWishlistItems(items) {
  const unique = new Map();
  for (const item of Array.isArray(items) ? items : []) {
    const productId = Number(item?.productId);
    if (!Number.isSafeInteger(productId) || productId < 1) continue;
    unique.set(productId, { ...item, productId });
  }
  return [...unique.values()];
}

export function wishlistProductId(item) {
  const productId = Number(item?.productId ?? item?.id);
  return Number.isSafeInteger(productId) && productId > 0 ? productId : null;
}

export function upsertWishlistItem(items, item) {
  const productId = Number(item?.productId);
  if (!Number.isSafeInteger(productId) || productId < 1) return normalizeWishlistItems(items);
  const current = normalizeWishlistItems(items).filter((entry) => entry.productId !== productId);
  return normalizeWishlistItems([{ ...item, productId }, ...current]);
}

export function removeWishlistProduct(items, productId) {
  const selectedId = Number(productId);
  return normalizeWishlistItems(items).filter((item) => item.productId !== selectedId);
}
