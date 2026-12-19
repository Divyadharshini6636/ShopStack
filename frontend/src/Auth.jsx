
import { useState } from "react";
import api from "./api";

export default function Auth({ onAuthenticated, onBack, user, onLogout, onMyOrders, onOrderManagement, onAdminDashboard, onSellerDashboard, initialSellerApplication = false }) {
  const [isLogin, setIsLogin] = useState(!initialSellerApplication);
  const [sellerApplication, setSellerApplication] = useState(initialSellerApplication);
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [businessName, setBusinessName] = useState("");
  const [businessType, setBusinessType] = useState("");
  const [contactPhone, setContactPhone] = useState("");
  const [businessAddress, setBusinessAddress] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  if (user) {
    return (
      <section className="auth-page">
        <div className="auth-card">
          <button type="button" className="auth-back" onClick={onBack}>← Back to store</button>
          <h2>Your account</h2>
          <p className="auth-success">Signed in as {user.fullName}.</p>
          <dl className="account-details">
            <dt>Full name</dt><dd>{user.fullName}</dd>
            <dt>Email</dt><dd>{user.email}</dd>
            <dt>Role</dt><dd>{user.role}</dd>
          </dl>
          {user.role === "CUSTOMER" && (
            <button type="button" className="auth-orders" onClick={onMyOrders}>
              My Orders
            </button>
          )}
          {user.role === "ADMINISTRATOR" && (
            <>
              <button type="button" className="auth-orders" onClick={onAdminDashboard}>Administrator Dashboard</button>
              <button type="button" className="auth-orders" onClick={onOrderManagement}>Order Management</button>
            </>
          )}
          {user.role === "VENDOR" && user.sellerStatus === "APPROVED" && (
            <button type="button" className="auth-orders" onClick={onSellerDashboard}>Seller Dashboard</button>
          )}
          {user.role === "VENDOR" && user.sellerStatus !== "APPROVED" && (
            <p className={`auth-${user.sellerStatus === "REJECTED" ? "error" : "success"}`}>
              Seller application status: {user.sellerStatus || "PENDING"}. Seller tools are available after administrator approval.
            </p>
          )}
          <button type="button" className="auth-logout" onClick={onLogout}>Log out</button>
        </div>
      </section>
    );
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setLoading(true);

    try {
      const endpoint = isLogin ? "/auth/login" : sellerApplication ? "/auth/register/vendor" : "/auth/register";

      const payload = isLogin
        ? { email: email.trim(), password }
        : sellerApplication
          ? { fullName: fullName.trim(), email: email.trim(), password, businessName: businessName.trim(), businessType: businessType.trim(), contactPhone: contactPhone.trim(), businessAddress: businessAddress.trim() }
          : { fullName: fullName.trim(), email: email.trim(), password };

      const response = await api.post(endpoint, payload);
      const token = response.data.accessToken;
      if (!token) throw new Error("The server did not return an access token.");

      localStorage.setItem("shopstack_token", token);

      const profile = await api.get("/users/me", {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });

      onAuthenticated(profile.data, token, { sellerApplication: !isLogin && sellerApplication });
    } catch (err) {
      setError(
        err.response?.data?.message || err.response?.data?.error || err.message ||
        "Something went wrong. Please check your details and try again."
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="auth-page">
      <div className="auth-card">
        <button type="button" className="auth-back" onClick={onBack}>
          ← Back to store
        </button>

        <h2>{isLogin ? "Welcome back" : sellerApplication ? "Apply to sell on ShopStack" : "Create your account"}</h2>
        <p>
          {isLogin
            ? "Sign in to continue to ShopStack."
            : sellerApplication ? "Tell us about your business. Your seller account will be reviewed before you can list products." : "Join ShopStack and start shopping."}
        </p>

        <form onSubmit={handleSubmit}>
          {!isLogin && (
            <label>
              Full name
              <input
                type="text"
                minLength={2}
                maxLength={120}
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="Enter your full name"
                required
              />
            </label>
          )}

          {!isLogin && sellerApplication && (
            <>
              <label>Business name<input value={businessName} onChange={(e) => setBusinessName(e.target.value)} required maxLength={160} /></label>
              <label>Business type<input value={businessType} onChange={(e) => setBusinessType(e.target.value)} required maxLength={80} placeholder="Retail, artisan, brand..." /></label>
              <label>Contact phone<input type="tel" value={contactPhone} onChange={(e) => setContactPhone(e.target.value)} required minLength={7} maxLength={32} /></label>
              <label>Business address<textarea value={businessAddress} onChange={(e) => setBusinessAddress(e.target.value)} required minLength={5} maxLength={500} rows={3} /></label>
            </>
          )}

          <label>
            Email address
            <input
              type="email"
              autoComplete="email"
              maxLength={254}
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="Enter your email"
              required
            />
          </label>

          <label>
            Password
            <input
              type="password"
              autoComplete={isLogin ? "current-password" : "new-password"}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter your password"
              minLength={12}
              maxLength={72}
              required
            />
          </label>

          {error && <p className="auth-error">{error}</p>}

          <button className="auth-submit" type="submit" disabled={loading}>
            {loading
              ? "Please wait..."
              : isLogin
                ? "Sign in"
                : "Create account"}
          </button>
        </form>

        <p className="auth-switch">
          {isLogin ? "New to ShopStack?" : "Already have an account?"}{" "}
          <button
            type="button"
            onClick={() => {
              setIsLogin(!isLogin);
              setError("");
              setSellerApplication(false);
            }}
          >
            {isLogin ? "Create account" : "Sign in"}
          </button>
        </p>
        {!isLogin && (
          <p className="auth-switch">
            {sellerApplication ? "Shopping instead?" : "Selling your products?"}{" "}
            <button type="button" onClick={() => { setSellerApplication(!sellerApplication); setError(""); }}>
              {sellerApplication ? "Create customer account" : "Apply as a seller"}
            </button>
          </p>
        )}
        {isLogin && <p className="auth-switch">Want to sell on ShopStack? <button type="button" onClick={() => { setIsLogin(false); setSellerApplication(true); setError(""); }}>Apply as a seller</button></p>}
      </div>
    </section>
  );
}
