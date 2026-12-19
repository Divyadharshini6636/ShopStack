
import { useEffect, useRef, useState } from "react";
import api from "./api";
import {
  addProductToCart,
  cartItemCount,
  cartSubtotal,
  changeCartQuantity,
  persistCart,
  readCart,
  removeCartItem,
} from "./cart";
import "./App.css";
import Auth from "./Auth";
import Checkout from "./Checkout";
import MyOrders from "./MyOrders";
import OrderManagement from "./OrderManagement";
import SellerDashboard from "./SellerDashboard";
import AdminDashboard from "./AdminDashboard";
import Wishlist from "./Wishlist";
import { normalizeWishlistItems, removeWishlistProduct, upsertWishlistItem, wishlistProductId } from "./wishlistState";

const baseCategories = ["All products"];

function Icon({ name, size = 20 }) {
  const paths = {
    search: (
      <>
        <circle cx="11" cy="11" r="7" />
        <path d="m20 20-4-4" />
      </>
    ),
    bag: (
      <>
        <path d="M5 8h14l1 13H4L5 8Z" />
        <path d="M9 9V6a3 3 0 0 1 6 0v3" />
      </>
    ),
    heart: (
      <path d="M20.8 8.8c0 5.5-8.8 10.2-8.8 10.2S3.2 14.3 3.2 8.8A4.6 4.6 0 0 1 12 6.2a4.6 4.6 0 0 1 8.8 2.6Z" />
    ),
    user: (
      <>
        <circle cx="12" cy="8" r="4" />
        <path d="M4 21a8 8 0 0 1 16 0" />
      </>
    ),
    arrow: (
      <>
        <path d="M5 12h14" />
        <path d="m13 6 6 6-6 6" />
      </>
    ),
    check: <path d="m5 12 4 4L19 6" />,
  };

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {paths[name]}
    </svg>
  );
}

function HeartIcon({ filled = false, size = 21 }) {
  return <svg width={size} height={size} viewBox="0 0 24 24" aria-hidden="true" focusable="false">
    <path d="M20.8 8.8c0 5.5-8.8 10.2-8.8 10.2S3.2 14.3 3.2 8.8A4.6 4.6 0 0 1 12 6.2a4.6 4.6 0 0 1 8.8 2.6Z" fill={filled ? "currentColor" : "none"} stroke="currentColor" strokeWidth="1.7" strokeLinejoin="round" />
  </svg>;
}

function App() {
  const [backendStatus, setBackendStatus] = useState("checking");
  const [query, setQuery] = useState("");
  const [activeCategory, setActiveCategory] = useState("All products");
  const [products, setProducts] = useState([]);
  const [availableCategories, setAvailableCategories] = useState([]);
  const [catalogAttempt, setCatalogAttempt] = useState(0);
  const [searchScrollPending, setSearchScrollPending] = useState(false);
  const [loadingProducts, setLoadingProducts] = useState(true);
  const [catalogError, setCatalogError] = useState("");
  const [minPrice, setMinPrice] = useState("");
  const [maxPrice, setMaxPrice] = useState("");
  const [selectedProduct, setSelectedProduct] = useState(null);
  const [cart, setCart] = useState(() => readCart());
  const [wishlist, setWishlist] = useState([]);
  const [wishlistLoading, setWishlistLoading] = useState(false);
  const [wishlistError, setWishlistError] = useState("");
  const [wishlistAttempt, setWishlistAttempt] = useState(0);
  const [wishlistBusy, setWishlistBusy] = useState(() => new Set());
  const wishlistItemsRef = useRef([]);
  const wishlistBusyRef = useRef(new Set());
  const wishlistLoadRef = useRef(null);
  const wishlistRequestVersionRef = useRef(0);
  const wishlistOwnerRef = useRef(null);
  const [orderId, setOrderId] = useState(() => {
    const match = window.location.hash.match(/^#order\/(\d+)$/);
    return match ? Number(match[1]) : null;
  });
  const [order, setOrder] = useState(null);
  const [orderError, setOrderError] = useState("");
  const [authReturnPage, setAuthReturnPage] = useState("store");
  const [sessionRestoring, setSessionRestoring] = useState(() => Boolean(localStorage.getItem("shopstack_token")));
  const [selectedOrderId, setSelectedOrderId] = useState(() => {
    const match = window.location.hash.match(/^#my-orders\/(\d+)$/);
    return match ? Number(match[1]) : null;
  });

  const [page, setPage] = useState(() => {
    if (window.location.hash === "#cart") return "cart";
    if (window.location.hash === "#account") return "auth";
    if (window.location.hash === "#checkout") return "checkout";
    if (/^#order\/\d+$/.test(window.location.hash)) return "confirmation";
    if (window.location.hash === "#my-orders") return "orders";
    if (/^#my-orders\/\d+$/.test(window.location.hash)) return "orderDetails";
    if (window.location.hash === "#admin-orders") return "adminOrders";
    if (window.location.hash === "#seller") return "seller";
    if (window.location.hash === "#admin") return "admin";
    if (window.location.hash === "#wishlist") return "wishlist";
    return "store";
  });

  const [notice, setNotice] = useState("");
  const [user, setUser] = useState(null);

  useEffect(() => {
    let current = true;
    const token = localStorage.getItem("shopstack_token");
    const clearUser = () => setUser(null);
    window.addEventListener("shopstack:session-expired", clearUser);
    if (token) api.get("/users/me")
      .then(({ data }) => { if (current) setUser(data); })
      .catch(() => { if (current) setUser(null); })
      .finally(() => { if (current) setSessionRestoring(false); });
    else setSessionRestoring(false);
    return () => {
      current = false;
      window.removeEventListener("shopstack:session-expired", clearUser);
    };
  }, []);

  function applyWishlistItems(items) {
    const uniqueItems = normalizeWishlistItems(items);
    wishlistItemsRef.current = uniqueItems;
    setWishlist(uniqueItems);
  }

  async function reloadWishlist(force = false) {
    const customerId = user?.id;
    if (user?.role !== "CUSTOMER" || customerId == null) return [];
    const activeRequest = wishlistLoadRef.current;
    if (!force && activeRequest?.customerId === customerId) return activeRequest.promise;

    const version = ++wishlistRequestVersionRef.current;
    setWishlistError("");
    const promise = api.get("/wishlist")
      .then(({ data }) => {
        if (version === wishlistRequestVersionRef.current && wishlistOwnerRef.current === customerId) {
          applyWishlistItems(data);
        }
        return data;
      })
      .catch((error) => {
        if (version === wishlistRequestVersionRef.current && wishlistOwnerRef.current === customerId) {
          setWishlistError(error.response?.data?.message || "We couldn't load your wishlist. Please try again.");
        }
        throw error;
      })
      .finally(() => {
        if (version === wishlistRequestVersionRef.current && wishlistOwnerRef.current === customerId) {
          wishlistLoadRef.current = null;
          setWishlistLoading(false);
        }
      });
    wishlistLoadRef.current = { customerId, promise };
    setWishlistLoading(true);
    return promise;
  }

  useEffect(() => {
    const customerId = user?.role === "CUSTOMER" ? user.id : null;
    if (wishlistOwnerRef.current !== customerId) {
      wishlistOwnerRef.current = customerId;
      wishlistRequestVersionRef.current += 1;
      wishlistLoadRef.current = null;
      wishlistBusyRef.current.clear();
      setWishlistBusy(new Set());
      applyWishlistItems([]);
      setWishlistError("");
    }
    if (customerId == null) {
      setWishlistLoading(false);
      return;
    }
    void reloadWishlist().catch(() => {});
  }, [user?.id, user?.role, wishlistAttempt]);

  useEffect(() => {
    api.get("/products/categories")
      .then(({ data }) => {
        if (Array.isArray(data)) setAvailableCategories(data);
      })
      .catch(() => setAvailableCategories([]));
  }, []);

  useEffect(() => {
    api
      .get("/health")
      .then(({ data }) =>
        setBackendStatus(data.status === "ok" ? "online" : "unavailable")
      )
      .catch(() => setBackendStatus("unavailable"));
  }, []);

  useEffect(() => {
    let current = true;

    if (minPrice !== "" && maxPrice !== "" && Number(minPrice) > Number(maxPrice)) {
      setCatalogError("Minimum price must be less than or equal to maximum price.");
      setLoadingProducts(false);
      return () => { current = false; };
    }

    setLoadingProducts(true);
    setCatalogError("");

    const timer = window.setTimeout(() => {
      const params = {};

      if (query.trim()) params.q = query.trim();
      if (activeCategory !== "All products") {
        params.category = activeCategory;
      }
      if (minPrice !== "") params.minPrice = minPrice;
      if (maxPrice !== "") params.maxPrice = maxPrice;

      api
        .get("/products", { params })
        .then(({ data }) => {
          if (current) {
            if (!Array.isArray(data)) throw new Error("Unexpected product catalog response");
            setProducts(data);
          }
        })
        .catch(() => {
          if (current) {
            setCatalogError(
              "We couldn't load the product catalog. Check that the backend and database are available, then try again."
            );
          }
        })
        .finally(() => {
          if (current) setLoadingProducts(false);
        });
    }, 180);

    return () => {
      current = false;
      window.clearTimeout(timer);
    };
  }, [query, activeCategory, minPrice, maxPrice, catalogAttempt]);

  useEffect(() => {
    if (!searchScrollPending || loadingProducts) return undefined;

    const frame = window.requestAnimationFrame(() => {
      document.getElementById("catalog")?.scrollIntoView({
        behavior: "smooth",
        block: "start",
      });
      setSearchScrollPending(false);
    });

    return () => window.cancelAnimationFrame(frame);
  }, [searchScrollPending, loadingProducts]);

  useEffect(() => {
    persistCart(cart);
  }, [cart]);

  useEffect(() => {
    const syncPage = () => {
      const hash = window.location.hash;

      if (hash === "#cart") {
        setPage("cart");
      } else if (hash === "#account") {
        setPage("auth");
      } else if (hash === "#checkout") {
        setPage("checkout");
      } else if (/^#order\/\d+$/.test(hash)) {
        setOrderId(Number(hash.slice("#order/".length)));
        setOrder(null);
        setOrderError("");
        setPage("confirmation");
      } else if (hash === "#my-orders") {
        setSelectedOrderId(null);
        setPage("orders");
      } else if (/^#my-orders\/\d+$/.test(hash)) {
        setSelectedOrderId(Number(hash.slice("#my-orders/".length)));
        setPage("orderDetails");
      } else if (hash === "#admin-orders") {
        setPage("adminOrders");
      } else if (hash === "#seller") {
        setPage("seller");
      } else if (hash === "#admin") {
        setPage("admin");
      } else if (hash === "#wishlist") {
        setPage("wishlist");
      } else {
        setPage("store");
      }
    };

    window.addEventListener("hashchange", syncPage);

    return () => {
      window.removeEventListener("hashchange", syncPage);
    };
  }, []);

  useEffect(() => {
    if (page !== "confirmation" || !orderId || order?.id === orderId) return undefined;
    let current = true;
    api.get(`/orders/${orderId}`)
      .then(({ data }) => { if (current) setOrder(data); })
      .catch((error) => {
        if (current) setOrderError(error.response?.data?.message || "We couldn't load this order.");
      });
    return () => { current = false; };
  }, [page, orderId, order]);

  const categories = [...baseCategories, ...new Set([
    ...availableCategories,
    ...products.map((product) => product.category).filter(Boolean),
  ])];

  function submitSearch(event) {
    event.preventDefault();
    setSearchScrollPending(true);
  }

  function addToCart(product) {
    setCart((items) => addProductToCart(items, product).cart);

    if (Number(product.stockQuantity) < 1) {
      setNotice("This item is currently out of stock.");
    } else if (
      cart.find((item) => item.id === product.id)?.quantity >=
      Number(product.stockQuantity)
    ) {
      setNotice("You have added all available stock to your bag.");
    } else {
      setNotice(`${product.name} added to your bag.`);
    }

    window.setTimeout(() => setNotice(""), 2800);
  }

  function openWishlist() {
    window.location.hash = "wishlist";
    setPage("wishlist");
  }

  async function toggleWishlist(product) {
    if (!user) {
      setAuthReturnPage("wishlist");
      window.location.hash = "account";
      setPage("auth");
      setNotice("Sign in to save products to your wishlist.");
      return;
    }
    if (user.role !== "CUSTOMER") {
      setNotice("Wishlist is available to customer accounts.");
      window.setTimeout(() => setNotice(""), 2800);
      return;
    }
    const productId = wishlistProductId(product);
    if (productId == null || wishlistBusyRef.current.has(productId)) return;
    const customerId = user.id;
    wishlistBusyRef.current.add(productId);
    setWishlistBusy(new Set(wishlistBusyRef.current));
    setWishlistError("");
    // Invalidate any older list response so it cannot overwrite this confirmed mutation.
    wishlistRequestVersionRef.current += 1;
    wishlistLoadRef.current = null;
    try {
      const savedItem = wishlistItemsRef.current.some((item) => Number(item.productId) === productId);
      if (savedItem) {
        await api.delete(`/wishlist/${productId}`);
        if (wishlistOwnerRef.current === customerId) {
          applyWishlistItems(removeWishlistProduct(wishlistItemsRef.current, productId));
        }
        setNotice(`${product.name ?? product.productName} removed from your wishlist.`);
      } else {
        const response = await api.post(`/wishlist/${productId}`);
        const savedItem = { ...response.data, productId: Number(response.data.productId) };
        if (wishlistOwnerRef.current === customerId) {
          applyWishlistItems(upsertWishlistItem(wishlistItemsRef.current, savedItem));
        }
        setNotice(response.status === 200 ? "This product is already in your wishlist." : `${product.name ?? product.productName} added to your wishlist.`);
      }
      window.setTimeout(() => setNotice(""), 2800);
    } catch (error) {
      // A network failure may occur after the server committed; reconcile from the database.
      if (wishlistOwnerRef.current === customerId) void reloadWishlist(true).catch(() => {});
      const message = error.response?.data?.message || "We couldn't update your wishlist. Please try again.";
      if (wishlistOwnerRef.current === customerId) setWishlistError(message);
      setNotice(message);
      window.setTimeout(() => setNotice(""), 3200);
    } finally {
      wishlistBusyRef.current.delete(productId);
      setWishlistBusy(new Set(wishlistBusyRef.current));
    }
  }

  function openCart() {
    window.location.hash = "cart";
    setPage("cart");
  }

  function continueShopping() {
    window.location.hash = "home";
    setPage("store");
  }

  function beginCheckout() {
    if (!cart.length) return;
    if (!user) {
      setAuthReturnPage("checkout");
      window.location.hash = "account";
      setPage("auth");
      return;
    }
    window.location.hash = "checkout";
    setPage("checkout");
  }

  function finishOrder(placedOrder) {
    setOrder(placedOrder);
    setOrderId(placedOrder.id);
    setOrderError("");
    setCart([]);
    window.location.hash = `order/${placedOrder.id}`;
    setPage("confirmation");
  }

  function openMyOrders() {
    window.location.hash = "my-orders";
    setSelectedOrderId(null);
    setPage("orders");
  }

  function viewMyOrder(id) {
    window.location.hash = `my-orders/${id}`;
    setSelectedOrderId(id);
    setPage("orderDetails");
  }

  function backToMyOrders() {
    window.location.hash = "my-orders";
    setSelectedOrderId(null);
    setPage("orders");
  }

  function backToAccount() {
    window.location.hash = "account";
    setPage("auth");
  }

  function openOrderManagement() {
    window.location.hash = "admin-orders";
    setPage("adminOrders");
  }

  function openSellerDashboard() {
    window.location.hash = "seller";
    setPage("seller");
  }

  function openAdminDashboard() {
    window.location.hash = "admin";
    setPage("admin");
  }

  function updateQuantity(productId, amount) {
    setCart((items) =>
      changeCartQuantity(items, productId, amount)
    );
  }

  function removeFromCart(productId) {
    setCart((items) => removeCartItem(items, productId));
  }

  function showNotReady(feature) {
    setNotice(`${feature} is not available yet.`);
    window.setTimeout(() => setNotice(""), 2800);
  }

  const wishlistIsReady = user?.role === "CUSTOMER" && wishlistOwnerRef.current === user.id && !wishlistLoading;
  const activeCustomerWishlist = wishlistOwnerRef.current === user?.id && user?.role === "CUSTOMER" ? wishlist : [];

  return (
    <div className="shopstack">
      <div className="announcement">
        A better way to shop independent brands
        <span>
          Discover something new <Icon name="arrow" size={15} />
        </span>
      </div>

      <header className="site-header">
        <a className="brand" href="#home" aria-label="ShopStack home">
          <span className="brand-mark">S</span>
          <span>
            shopstack<span className="brand-period">.</span>
          </span>
        </a>

        <form
          className="search-box"
          onSubmit={submitSearch}
          role="search"
        >
          <Icon name="search" />
          <input
            aria-label="Search products"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Search for products, brands and more"
          />
          <button type="submit">Search</button>
        </form>

        <nav className="header-actions" aria-label="Account and shopping">
          <button
            type="button"
            onClick={() => {
              window.location.hash = "account";
              setPage("auth");
            }}
          >
            <Icon name="user" />
            <span>{user ? "My Account" : "Account"}</span>
          </button>

          <button
            type="button"
            onClick={openWishlist}
            aria-label={`Open wishlist, ${activeCustomerWishlist.length} items`}
          >
            <Icon name="heart" />
            <span>Wishlist</span>
            {user?.role === "CUSTOMER" && <b className="wishlist-count-badge">{activeCustomerWishlist.length}</b>}
          </button>

          <button
            type="button"
            onClick={openCart}
            aria-label={`Open cart, ${cartItemCount(cart)} items`}
          >
            <Icon name="bag" />
            <span>Cart</span>
            <b className="bag-count">{cartItemCount(cart)}</b>
          </button>
        </nav>
      </header>

      <nav className="category-nav" aria-label="Product categories">
        {categories.map((category) => (
          <button
            key={category}
            className={
              activeCategory === category
                ? "category-link active"
                : "category-link"
            }
            onClick={() => setActiveCategory(category)}
          >
            {category}
          </button>
        ))}

        <button
          type="button"
          onClick={() => {
            window.location.hash = "account";
            setPage("auth");
          }}
          className="sell-link"
        >
          Sell on ShopStack <Icon name="arrow" size={16} />
        </button>
      </nav>

      {page === "auth" ? (
        <Auth
          onAuthenticated={(profile, _token, context) => {
            setUser(profile);
            if (context?.sellerApplication) {
              window.location.hash = "account";
              setPage("auth");
              setNotice("Seller application submitted. Your account is pending administrator approval.");
              return;
            }
            const destination = authReturnPage;
            setAuthReturnPage("store");
            window.location.hash = destination === "checkout" ? "checkout" : destination === "wishlist" ? "wishlist" : "home";
            setPage(destination === "wishlist" ? "wishlist" : destination);
            if (destination !== "checkout") setNotice("Welcome to ShopStack!");
          }}
          user={user}
          onLogout={() => {
            localStorage.removeItem("shopstack_token");
            setUser(null);
            setPage("store");
            window.location.hash = "home";
            setNotice("You have been logged out.");
          }}
          onBack={continueShopping}
          onMyOrders={openMyOrders}
          onOrderManagement={openOrderManagement}
          onSellerDashboard={openSellerDashboard}
          onAdminDashboard={openAdminDashboard}
        />
      ) : page === "cart" ? (
        <CartPage
          cart={cart}
          onIncrease={(id) => updateQuantity(id, 1)}
          onDecrease={(id) => updateQuantity(id, -1)}
          onRemove={removeFromCart}
          onContinue={continueShopping}
          onCheckout={beginCheckout}
        />
      ) : page === "checkout" ? (
        user ? (
          <Checkout cart={cart} onBack={openCart} onOrderPlaced={finishOrder} />
        ) : sessionRestoring ? (
          <main className="checkout-page" role="status">Restoring your account…</main>
        ) : (
          <Auth
            onAuthenticated={(profile) => {
              setUser(profile);
              window.location.hash = "checkout";
              setPage("checkout");
            }}
            onBack={openCart}
          />
        )
      ) : page === "orders" || page === "orderDetails" ? (
        user?.role === "CUSTOMER" ? (
          <MyOrders
            orderId={page === "orderDetails" ? selectedOrderId : null}
            onViewOrder={viewMyOrder}
            onBackToOrders={backToMyOrders}
            onBackToAccount={backToAccount}
            onContinueShopping={continueShopping}
          />
        ) : sessionRestoring ? (
          <main className="orders-message" role="status">Restoring your account…</main>
        ) : user ? (
          <main className="orders-message orders-error" role="alert">My Orders is available to customer accounts.</main>
        ) : (
          <Auth
            onAuthenticated={(profile) => {
              setUser(profile);
              window.location.hash = page === "orderDetails" && selectedOrderId
                ? `my-orders/${selectedOrderId}`
                : "my-orders";
              setPage(page);
            }}
            onBack={backToAccount}
          />
        )
      ) : page === "wishlist" ? (
        user?.role === "CUSTOMER" ? (
          <Wishlist
            items={activeCustomerWishlist}
            loading={!wishlistIsReady}
            error={wishlistError}
            onRetry={() => setWishlistAttempt((attempt) => attempt + 1)}
            onRemove={toggleWishlist}
            onAddToCart={(item) => addToCart({ ...item, id: item.productId, name: item.productName })}
            busyProductIds={wishlistBusy}
            onContinueShopping={continueShopping}
          />
        ) : sessionRestoring ? (
          <main className="orders-message" role="status">Restoring your account…</main>
        ) : user ? (
          <main className="orders-message orders-error" role="alert">Wishlist is available to customer accounts.</main>
        ) : (
          <Auth
            onAuthenticated={(profile) => {
              setUser(profile);
              const allowed = profile.role === "CUSTOMER";
              window.location.hash = allowed ? "wishlist" : "account";
              setPage(allowed ? "wishlist" : "auth");
            }}
            onBack={continueShopping}
          />
        )
      ) : page === "seller" ? (
        user?.role === "VENDOR" && user.sellerStatus === "APPROVED" ? (
          <SellerDashboard onBackToAccount={backToAccount} onLogout={() => {
            localStorage.removeItem("shopstack_token");
            setUser(null);
            setPage("store");
            window.location.hash = "home";
            setNotice("You have been logged out.");
          }} />
        ) : sessionRestoring ? (
          <main className="orders-message" role="status">Restoring your account…</main>
        ) : user ? (
          <main className="orders-message orders-error" role="alert">Seller tools are available only to approved sellers. Your application status is {user.sellerStatus || "PENDING"}.</main>
        ) : (
          <Auth onAuthenticated={(profile) => { setUser(profile); const allowed = profile.role === "VENDOR" && profile.sellerStatus === "APPROVED"; window.location.hash = allowed ? "seller" : "account"; setPage(allowed ? "seller" : "auth"); }} onBack={backToAccount} />
        )
      ) : page === "admin" ? (
        user?.role === "ADMINISTRATOR" ? (
          <AdminDashboard onBackToAccount={backToAccount} onOrderManagement={openOrderManagement} />
        ) : sessionRestoring ? (
          <main className="orders-message" role="status">Restoring your account…</main>
        ) : user ? (
          <main className="orders-message orders-error" role="alert">Administrator access is required.</main>
        ) : (
          <Auth onAuthenticated={(profile) => { setUser(profile); const allowed = profile.role === "ADMINISTRATOR"; window.location.hash = allowed ? "admin" : "account"; setPage(allowed ? "admin" : "auth"); }} onBack={backToAccount} />
        )
      ) : page === "adminOrders" ? (
        user?.role === "ADMINISTRATOR" ? (
          <OrderManagement onBackToAccount={backToAccount} />
        ) : sessionRestoring ? (
          <main className="orders-message" role="status">Restoring your account…</main>
        ) : user ? (
          <main className="orders-message orders-error" role="alert">Order management is only available to administrators.</main>
        ) : (
          <Auth
            onAuthenticated={(profile) => {
              setUser(profile);
              window.location.hash = "admin-orders";
              setPage("adminOrders");
            }}
            onBack={backToAccount}
          />
        )
      ) : page === "confirmation" ? (
        <OrderConfirmation order={order} orderId={orderId} error={orderError} onContinue={continueShopping} />
      ) : (
        <main id="home">
          <section className="hero-wrap">
            <div className="hero-copy">
              <div className="eyebrow">
                <span className="eyebrow-dot" />
                THE MARKETPLACE FOR WHAT'S NEXT
              </div>

              <h1>
                Good finds.
                <br />
                <em>Great stories.</em>
              </h1>

              <p>
                Shop thoughtful picks from independent brands and sellers,
                all in one place.
              </p>

              <a className="primary-button" href="#catalog">
                Explore the marketplace <Icon name="arrow" size={17} />
              </a>

              <div className="hero-proof">
                <span className="proof-avatars">
                  <i>A</i>
                  <i>M</i>
                  <i>J</i>
                </span>
                <span>Made for curious shoppers</span>
              </div>
            </div>

            <div
              className="hero-art"
              role="img"
              aria-label="Warm-toned editorial still life of home and lifestyle finds"
            >
              <div className="hero-orbit orbit-one" />
              <div className="hero-orbit orbit-two" />

              <div className="hero-tile tile-orange">
                <span>
                  objects
                  <br />
                  with a point
                  <br />
                  of view
                </span>
                <b>01</b>
              </div>

              <div className="hero-tile tile-cream">
                <span className="vase vase-one" />
                <span className="vase vase-two" />
                <span className="hero-sun" />
              </div>

              <div className="hero-caption">
                <span>THE GOOD EDIT</span>
                <b>Small brands, big ideas</b>
              </div>

              <div className="hero-sticker">
                GOOD
                <br />
                THINGS
                <br />
                <span>LIVE HERE</span>
              </div>
            </div>
          </section>

          <section className="trust-strip" aria-label="Marketplace benefits">
            <div>
              <span className="trust-icon">
                <Icon name="check" />
              </span>
              <span>
                <b>Independent sellers</b>
                <small>One-of-a-kind finds</small>
              </span>
            </div>

            <div>
              <span className="trust-icon">✳</span>
              <span>
                <b>Thoughtfully picked</b>
                <small>Quality over quantity</small>
              </span>
            </div>

            <div>
              <span className="trust-icon">↗</span>
              <span>
                <b>Easy, all in one place</b>
                <small>From discovery to delivery</small>
              </span>
            </div>

            <div className="api-indicator">
              <span className={`status-dot ${backendStatus}`} />
              <span>
                <b>Marketplace services</b>
                <small>
                  {backendStatus === "checking"
                    ? "Connecting to ShopStack…"
                    : backendStatus === "online"
                      ? "Store services are online"
                      : "Store services unavailable"}
                </small>
              </span>
            </div>
          </section>

          <section className="section catalog-section" id="catalog">
            <div className="section-heading">
              <div>
                <div className="eyebrow">A LITTLE BIT OF EVERYTHING</div>
                <h2>
                  Find your next <em>favorite.</em>
                </h2>
              </div>

              <button
                className="text-link"
                onClick={() => {
                  setActiveCategory("All products");
                  setQuery("");
                  setMinPrice("");
                  setMaxPrice("");
                }}
              >
                Browse all <Icon name="arrow" size={17} />
              </button>
            </div>

            <div className="catalog-controls">
              <div
                className="catalog-categories"
                aria-label="Filter products by category"
              >
                {categories.map((category) => (
                  <button
                    type="button"
                    key={category}
                    className={
                      activeCategory === category
                        ? "filter-chip selected"
                        : "filter-chip"
                    }
                    onClick={() => setActiveCategory(category)}
                  >
                    {category}
                  </button>
                ))}
              </div>

              <div className="price-filter">
                <label>
                  Price <span>from</span>
                  <input
                    aria-label="Minimum price"
                    inputMode="decimal"
                    type="number"
                    min="0"
                    placeholder="0"
                    value={minPrice}
                    onChange={(event) => setMinPrice(event.target.value)}
                  />
                </label>

                <span>to</span>

                <input
                  aria-label="Maximum price"
                  inputMode="decimal"
                  type="number"
                  min="0"
                  placeholder="Any"
                  value={maxPrice}
                  onChange={(event) => setMaxPrice(event.target.value)}
                />
              </div>
            </div>

            {loadingProducts ? (
              <div className="catalog-message" role="status">
                Finding good things…
              </div>
            ) : catalogError ? (
              <div className="catalog-message error" role="alert">
                {catalogError}{" "}
                <button onClick={() => setCatalogAttempt((attempt) => attempt + 1)}>
                  Try again
                </button>
              </div>
            ) : products.length === 0 ? (
              <div className="catalog-empty" role="status">
                <div className="empty-art">
                  <span />
                  <span />
                  <span />
                </div>

                <div>
                  <h3>
                    {query || activeCategory !== "All products" || minPrice !== "" || maxPrice !== ""
                      ? "No products found"
                      : "No products are available yet."}
                  </h3>
                  <p>
                    Try a different search or category. Demo catalog listings
                    are labelled clearly when available.
                  </p>
                </div>

                <span className="catalog-badge">LIVE CATALOG</span>
              </div>
            ) : (
              <div className="product-grid">
                {products.map((product) => (
                  <article className="product-card" key={product.id}>
                    <button
                      className="product-image-button"
                      onClick={() => setSelectedProduct(product)}
                      aria-label={`View ${product.name} details`}
                    >
                      <img
                        src={product.imageUrl}
                        alt={product.name}
                        loading="lazy"
                        onError={(event) => { event.currentTarget.src = "/favicon.svg"; }}
                      />
                      <span
                        className={
                          product.demoProduct
                            ? "demo-tag"
                            : "demo-tag real-tag"
                        }
                      >
                        {product.demoProduct
                          ? "DEMO ITEM"
                          : "INDEPENDENT SELLER"}
                      </span>
                    </button>
                    <button
                      type="button"
                      className={`wishlist-heart ${activeCustomerWishlist.some((item) => item.productId === Number(product.id)) ? "is-saved" : ""}`}
                      aria-label={`${activeCustomerWishlist.some((item) => item.productId === Number(product.id)) ? "Remove from" : "Add to"} wishlist: ${product.name}`}
                      aria-pressed={activeCustomerWishlist.some((item) => item.productId === Number(product.id))}
                      disabled={(user?.role === "CUSTOMER" && !wishlistIsReady) || wishlistBusy.has(Number(product.id))}
                      onClick={() => toggleWishlist(product)}
                    >
                      <HeartIcon filled={activeCustomerWishlist.some((item) => item.productId === Number(product.id))} />
                    </button>

                    <div className="product-card-content">
                      <span className="product-category">
                        {product.category} · {product.brand}
                      </span>

                      <button
                        className="product-name"
                        onClick={() => setSelectedProduct(product)}
                      >
                        {product.name}
                      </button>

                      <div className="product-meta">
                        <strong>
                          ${Number(product.price).toFixed(2)}
                        </strong>
                        <span
                          className={
                            product.stockQuantity > 0
                              ? "stock in-stock"
                              : "stock out-stock"
                          }
                        >
                          {product.stockQuantity > 0
                            ? `${product.stockQuantity} in stock`
                            : "Out of stock"}
                        </span>
                      </div>

                      <button
                        className="add-cart-button"
                        disabled={product.stockQuantity < 1}
                        onClick={() => addToCart(product)}
                      >
                        {product.stockQuantity > 0 ? "Add to bag" : "Sold out"}
                      </button>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>

          <section className="seller-cta" id="sell">
            <div>
              <div className="eyebrow">YOUR BRAND BELONGS HERE</div>
              <h2>
                Make room for
                <br />
                <em>good things.</em>
              </h2>
              <p>
                Have something special to share? Bring your shop to ShopStack.
              </p>
            </div>

            <a
              className="secondary-button"
              href="mailto:hello@shopstack.example?subject=Sell%20on%20ShopStack"
            >
              Become a seller <Icon name="arrow" size={17} />
            </a>

            <div className="cta-decoration">
              S<span>.</span>
            </div>
          </section>
        </main>
      )}

      {notice && (
        <div className="notice-toast" role="status">
          {notice}
        </div>
      )}

      {selectedProduct && (
        <div
          className="modal-backdrop"
          role="presentation"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) {
              setSelectedProduct(null);
            }
          }}
        >
          <section
            className="product-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="detail-title"
          >
            <button
              className="modal-close"
              aria-label="Close product details"
              onClick={() => setSelectedProduct(null)}
            >
              ×
            </button>

            <img
              src={selectedProduct.imageUrl}
              alt={selectedProduct.name}
              onError={(event) => { event.currentTarget.src = "/favicon.svg"; }}
            />

            <div>
              <span className="product-category">
                {selectedProduct.demoProduct
                  ? "DEMO CATALOG ITEM"
                  : selectedProduct.category}
              </span>

              <h2 id="detail-title">{selectedProduct.name}</h2>
              <p>{selectedProduct.description}</p>

              <p>
                <b>Brand</b> · {selectedProduct.brand}
                <br />
                <b>Seller</b> · {selectedProduct.vendorName}
                <br />
                <b>Availability</b> ·{" "}
                {selectedProduct.stockQuantity > 0
                  ? `${selectedProduct.stockQuantity} in stock`
                  : "Out of stock"}
              </p>

              <strong className="detail-price">
                ${Number(selectedProduct.price).toFixed(2)}
              </strong>

              <button
                className="add-cart-button"
                disabled={selectedProduct.stockQuantity < 1}
                onClick={() => addToCart(selectedProduct)}
              >
                Add to bag
              </button>
            </div>
          </section>
        </div>
      )}

      <footer className="site-footer">
        <a className="brand footer-brand" href="#home">
          <span className="brand-mark">S</span>
          <span>
            shopstack<span className="brand-period">.</span>
          </span>
        </a>
        <span>Good finds, from good people.</span>
        <span>© 2026 ShopStack</span>
      </footer>
    </div>
  );
}

function CartPage({
  cart,
  onIncrease,
  onDecrease,
  onRemove,
  onContinue,
  onCheckout,
}) {
  const subtotal = cartSubtotal(cart);
  const money = (amount) => `$${amount.toFixed(2)}`;

  return (
    <main className="cart-page">
      <button className="cart-back-link" onClick={onContinue}>
        ← Continue shopping
      </button>

      <div className="cart-heading">
        <div>
          <div className="eyebrow">YOUR SHOPPING BAG</div>
          <h1>
            Your cart <span>({cartItemCount(cart)} items)</span>
          </h1>
        </div>
        <span className="cart-save-note">
          Your cart is saved on this device
        </span>
      </div>

      {cart.length === 0 ? (
        <section className="cart-empty" role="status">
          <div className="cart-empty-icon">
            <Icon name="bag" size={28} />
          </div>
          <h2>Your bag is taking a little break.</h2>
          <p>
            When you find something you love, add it here and it will be
            waiting for you.
          </p>
          <button className="primary-button" onClick={onContinue}>
            Explore the marketplace <Icon name="arrow" size={16} />
          </button>
        </section>
      ) : (
        <div className="cart-layout">
          <section className="cart-lines" aria-label="Items in your cart">
            {cart.map((item) => (
              <article className="cart-line" key={item.id}>
                {item.imageUrl ? (
                  <img
                    className="cart-line-image"
                    src={item.imageUrl}
                    alt=""
                  />
                ) : (
                  <div className="cart-line-image cart-image-placeholder">
                    S
                  </div>
                )}

                <div className="cart-line-info">
                  <span className="product-category">
                    {item.category || "ShopStack find"}
                    {item.brand ? ` · ${item.brand}` : ""}
                  </span>

                  <h2>{item.name}</h2>

                  <span
                    className={
                      item.stockQuantity > 0
                        ? "stock in-stock"
                        : "stock out-stock"
                    }
                  >
                    {item.stockQuantity > 0
                      ? `${item.stockQuantity} available`
                      : "Out of stock"}
                  </span>

                  <button
                    className="remove-cart-item"
                    onClick={() => onRemove(item.id)}
                  >
                    Remove
                  </button>
                </div>

                <div className="cart-line-quantity">
                  <span className="quantity-label">Quantity</span>
                  <div className="quantity-control">
                    <button
                      aria-label={`Decrease ${item.name} quantity`}
                      disabled={item.quantity <= 1}
                      onClick={() => onDecrease(item.id)}
                    >
                      −
                    </button>

                    <span>{item.quantity}</span>

                    <button
                      aria-label={`Increase ${item.name} quantity`}
                      disabled={item.quantity >= item.stockQuantity}
                      onClick={() => onIncrease(item.id)}
                    >
                      +
                    </button>
                  </div>
                </div>

                <strong className="cart-line-total">
                  {money(Number(item.price) * item.quantity)}
                </strong>
              </article>
            ))}
          </section>

          <aside className="cart-summary">
            <h2>Order summary</h2>

            <div className="summary-row">
              <span>Subtotal</span>
              <span>{money(subtotal)}</span>
            </div>

            <div className="summary-row">
              <span>Shipping</span>
              <span className="summary-muted">
                Calculated at checkout
              </span>
            </div>

            <div className="summary-total">
              <span>Total before shipping</span>
              <strong>{money(subtotal)}</strong>
            </div>

            <button className="checkout-button" type="button" onClick={onCheckout}>
              Proceed to checkout
            </button>

            <p>
              Product prices and stock are checked again when you place your order.
            </p>
          </aside>
        </div>
      )}
    </main>
  );
}

function OrderConfirmation({ order, orderId, error, onContinue }) {
  const money = (amount) => `$${Number(amount).toFixed(2)}`;

  return (
    <main className="order-confirmation">
      <section className="order-confirmation-card">
        <span className="order-confirmation-check" aria-hidden="true">✓</span>
        <div className="eyebrow">ORDER CONFIRMATION</div>
        <h1>Thank you for your order</h1>
        <p className="order-confirmation-intro">Your order has been placed with Cash on Delivery.</p>
        {orderId && <p className="order-confirmation-id">Order number <strong>#{orderId}</strong></p>}
        {error ? <p className="checkout-error" role="alert">{error}</p> : !order ? (
          <p className="order-loading" role="status">Loading your order details…</p>
        ) : (
          <>
            <div className="confirmation-items">
              {order.items.map((item) => (
                <div className="confirmation-item" key={item.productId}>
                  <span>{item.quantity} × {item.productName}</span>
                  <strong>{money(item.lineTotal)}</strong>
                </div>
              ))}
            </div>
            <div className="confirmation-item"><span>Subtotal</span><strong>{money(order.subtotal)}</strong></div>
            <div className="confirmation-item"><span>Delivery</span><strong>{money(order.deliveryCharge)}</strong></div>
            <div className="confirmation-total"><span>Order total</span><strong>{money(order.total)}</strong></div>
          </>
        )}
        <button className="checkout-button" type="button" onClick={onContinue}>Continue shopping</button>
      </section>
    </main>
  );
}

export default App;
