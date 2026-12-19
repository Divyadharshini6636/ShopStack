import assert from "node:assert/strict";
import test from "node:test";
import {
  CART_STORAGE_KEY,
  addProductToCart,
  cartItemCount,
  cartSubtotal,
  changeCartQuantity,
  persistCart,
  readCart,
  removeCartItem,
} from "./cart.js";

function storage(initial = null) {
  let value = initial;
  return {
    getItem: (key) => key === CART_STORAGE_KEY ? value : null,
    setItem: (key, next) => { if (key === CART_STORAGE_KEY) value = next; },
  };
}

const mug = { id: 7, name: "Demo mug", category: "Home", brand: "Field", price: "24.00", stockQuantity: 2, imageUrl: "/mug.jpg" };

test("adding products persists all cart details and restores them after refresh", () => {
  const store = storage();
  const result = addProductToCart([], mug);
  assert.equal(result.added, true);
  persistCart(result.cart, store);
  assert.deepEqual(readCart(store), [{ ...mug, price: 24, stockQuantity: 2, demoProduct: false, quantity: 1 }]);
});

test("quantity changes respect available stock and subtotal/count update", () => {
  const once = addProductToCart([], mug).cart;
  const twice = addProductToCart(once, mug).cart;
  const capped = addProductToCart(twice, mug);
  assert.equal(capped.added, false);
  assert.equal(capped.reason, "stock-limit");
  assert.equal(cartItemCount(twice), 2);
  assert.equal(cartSubtotal(twice), 48);
  assert.equal(cartItemCount(changeCartQuantity(twice, mug.id, -1)), 1);
});

test("out-of-stock products cannot be added and cart lines can be removed", () => {
  assert.equal(addProductToCart([], { ...mug, stockQuantity: 0 }).reason, "out-of-stock");
  const cart = addProductToCart([], mug).cart;
  assert.deepEqual(removeCartItem(cart, mug.id), []);
});

test("restoring old cart data caps quantity to the recorded stock", () => {
  const store = storage(JSON.stringify([{ id: 7, name: "Demo mug", price: 24, quantity: 5, stockQuantity: 2 }]));
  assert.equal(readCart(store)[0].quantity, 2);
});
