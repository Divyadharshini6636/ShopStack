import test from "node:test";
import assert from "node:assert/strict";
import { normalizeWishlistItems, removeWishlistProduct, upsertWishlistItem, wishlistProductId } from "./wishlistState.js";

const item = (productId, productName = `Product ${productId}`) => ({ productId, productName });

test("adding the same product twice keeps one wishlist item", () => {
  const once = upsertWishlistItem([], item(4));
  const twice = upsertWishlistItem(once, item("4"));
  assert.equal(once.length, 1);
  assert.equal(twice.length, 1);
  assert.equal(twice[0].productId, 4);
});

test("removing by product ID preserves other products and reaches zero", () => {
  const twoItems = upsertWishlistItem(upsertWishlistItem([], item(4)), item(8));
  const afterFirstRemoval = removeWishlistProduct(twoItems, "4");
  assert.deepEqual(afterFirstRemoval.map((entry) => entry.productId), [8]);
  assert.equal(afterFirstRemoval.length, 1);
  assert.equal(removeWishlistProduct(afterFirstRemoval, 8).length, 0);
});

test("normalization removes accidental duplicate and invalid product IDs", () => {
  const normalized = normalizeWishlistItems([item(4, "Old"), item("4", "Current"), item(0), item("bad")]);
  assert.deepEqual(normalized, [item(4, "Current")]);
});

test("wishlist actions prefer the catalog product ID over the wishlist row ID", () => {
  assert.equal(wishlistProductId({ id: 17, productId: 4 }), 4);
  assert.equal(wishlistProductId({ id: 4, name: "Catalog product" }), 4);
});
