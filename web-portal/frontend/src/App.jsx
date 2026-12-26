import React, { useEffect, useState } from "react";

const API = import.meta.env.VITE_API_BASE || "http://127.0.0.1:8000/api";
const DJANGO_ADMIN = import.meta.env.VITE_DJANGO_ADMIN_URL || "http://127.0.0.1:8000/admin/";
const GITHUB_REPO = (import.meta.env.VITE_GITHUB_REPO || "code-with-karthick/kkfoods").trim();
const APK_URL = (import.meta.env.VITE_APK_DOWNLOAD_URL || "").trim() ||
  (GITHUB_REPO ? `https://github.com/${GITHUB_REPO}/releases/latest/download/kk-foods-customer.apk` : "");

const ORDER_FLOW = ["PLACED", "ACCEPTED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED"];

export default function App() {
  const [portal, setPortal] = useState("admin");
  const [stats, setStats] = useState(null);
  const [categories, setCategories] = useState([]);
  const [hotels, setHotels] = useState([]);
  const [foods, setFoods] = useState([]);
  const [orders, setOrders] = useState([]);
  const [selectedHotelId, setSelectedHotelId] = useState("");
  const [error, setError] = useState("");

  const [newFood, setNewFood] = useState({
    hotel: "",
    category: "",
    name: "",
    price: 200,
    rating: 4.6,
    discount_percent: 15,
    is_veg: false,
    is_available: true,
    image_url: "",
  });

  async function loadAll() {
    try {
      const [s, c, h, f, o] = await Promise.all([
        fetch(`${API}/stats/`).then((r) => r.json()),
        fetch(`${API}/categories/`).then((r) => r.json()),
        fetch(`${API}/hotels/`).then((r) => r.json()),
        fetch(`${API}/foods/`).then((r) => r.json()),
        fetch(`${API}/orders/`).then((r) => r.json()),
      ]);
      setStats(s);
      setCategories(c);
      setHotels(h);
      setFoods(f);
      setOrders(o);
      if (!selectedHotelId && h.length) setSelectedHotelId(String(h[0].id));
      setNewFood((prev) => ({
        ...prev,
        hotel: prev.hotel || (h[0]?.id ?? ""),
        category: prev.category || (c[0]?.id ?? ""),
      }));
      setError("");
    } catch (e) {
      setError("Could not reach Django API. Start backend on http://127.0.0.1:8000");
    }
  }

  useEffect(() => {
    loadAll();
    const id = setInterval(loadAll, 8000);
    return () => clearInterval(id);
  }, []);

  async function patch(path, body) {
    await fetch(`${API}/${path}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });
    loadAll();
  }

  async function addFood(e) {
    e.preventDefault();
    if (!newFood.name.trim()) return;
    await fetch(`${API}/foods/`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(newFood),
    });
    setNewFood((prev) => ({ ...prev, name: "", image_url: "" }));
    loadAll();
  }

  async function deleteFood(id) {
    await fetch(`${API}/foods/${id}/`, { method: "DELETE" });
    loadAll();
  }

  const activeHotelFoods = portal === "hotel" && selectedHotelId
    ? foods.filter((f) => String(f.hotel) === String(selectedHotelId))
    : foods;

  const activeHotelOrders = portal === "hotel" && selectedHotelId
    ? orders.filter((o) => String(o.hotel) === String(selectedHotelId))
    : orders;

  const finalPreview = Math.round(
    Number(newFood.price || 0) * ((100 - Math.min(90, Math.max(0, Number(newFood.discount_percent || 0)))) / 100)
  );

  return (
    <div>
      <header className="topbar">
        <div className="brand">
          <div className="brand-dot">KK</div>
          <div>
            KK Foods <span className="muted">Admin &amp; Hotel Web Portal</span>
          </div>
        </div>
        <div className="nav-actions">
          <button className={`btn ${portal === "admin" ? "primary" : ""}`} onClick={() => setPortal("admin")}>
            Admin Portal
          </button>
          <button className={`btn ${portal === "hotel" ? "primary" : ""}`} onClick={() => setPortal("hotel")}>
            Hotel Portal
          </button>
          <a className="btn soft" href={DJANGO_ADMIN} target="_blank" rel="noreferrer">
            Open Django /admin/
          </a>
          {APK_URL && (
            <a className="btn primary" href={APK_URL} target="_blank" rel="noreferrer">
              Customer APK
            </a>
          )}
        </div>
      </header>

      <main className="container">
        {error && <div className="card" style={{ borderColor: "#fecaca", color: "#dc2626" }}>{error}</div>}

        {portal === "hotel" && (
          <div className="card row">
            <div>
              <strong>Active Hotel Dashboard</strong>
              <div className="muted">Switch hotel to manage availability, menu, and live order queue.</div>
            </div>
            <select
              style={{ maxWidth: 280 }}
              value={selectedHotelId}
              onChange={(e) => setSelectedHotelId(e.target.value)}
            >
              {hotels.map((h) => (
                <option key={h.id} value={h.id}>{h.name} ({h.area})</option>
              ))}
            </select>
          </div>
        )}

        {portal === "admin" && stats && (
          <>
            <div className="grid-kpi">
              <div className="card"><div className="muted">Total Orders</div><div className="kpi-value">{stats.total_orders}</div></div>
              <div className="card"><div className="muted">Revenue</div><div className="kpi-value">₹{Number(stats.revenue).toFixed(0)}</div></div>
              <div className="card"><div className="muted">Active Hotels</div><div className="kpi-value">{stats.active_hotels}</div></div>
              <div className="card"><div className="muted">Menu Items</div><div className="kpi-value">{stats.menu_items}</div></div>
            </div>

            <div className="card">
              <strong>Order Status Breakdown</strong>
              <div className="chart">
                {Object.entries(stats.status_breakdown || {}).map(([status, count]) => {
                  const max = Math.max(1, ...Object.values(stats.status_breakdown || {}));
                  const pct = Math.max(6, Math.round((count / max) * 100));
                  return (
                    <div className="bar-wrap" key={status}>
                      <div className="muted">{count}</div>
                      <div className="bar" style={{ height: `${pct}%` }} />
                      <div className="muted" style={{ fontSize: 10 }}>{status.replace("_", " ")}</div>
                    </div>
                  );
                })}
              </div>
            </div>
          </>
        )}

        <div className="card">
          <div className="row" style={{ marginBottom: 10 }}>
            <strong>Hotels ({hotels.length})</strong>
            <span className="muted">Toggle Open/Closed, Active, or Featured</span>
          </div>
          <table>
            <thead>
              <tr><th>Name</th><th>Area</th><th>Rating</th><th>Accepting</th>{portal === "admin" && <><th>Active</th><th>Featured</th></>}</tr>
            </thead>
            <tbody>
              {hotels.map((h) => (
                <tr key={h.id}>
                  <td><strong>{h.name}</strong></td>
                  <td>{h.area}</td>
                  <td>⭐ {h.rating}</td>
                  <td>
                    <button
                      className={`badge ${h.accepting_orders ? "green" : "red"}`}
                      style={{ border: "none", cursor: "pointer" }}
                      onClick={() => patch(`hotels/${h.id}/`, { accepting_orders: !h.accepting_orders })}
                    >
                      {h.accepting_orders ? "OPEN" : "CLOSED"}
                    </button>
                  </td>
                  {portal === "admin" && (
                    <>
                      <td><input type="checkbox" style={{ width: "auto" }} checked={h.is_active} onChange={() => patch(`hotels/${h.id}/`, { is_active: !h.is_active })} /></td>
                      <td><input type="checkbox" style={{ width: "auto" }} checked={h.is_featured} onChange={() => patch(`hotels/${h.id}/`, { is_featured: !h.is_featured })} /></td>
                    </>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div className="card">
          <strong>Add Food Item</strong>
          <form onSubmit={addFood} style={{ marginTop: 10 }}>
            <div className="form-grid">
              <select value={newFood.hotel} onChange={(e) => setNewFood({ ...newFood, hotel: Number(e.target.value) })}>
                {hotels.map((h) => <option key={h.id} value={h.id}>{h.name}</option>)}
              </select>
              <select value={newFood.category} onChange={(e) => setNewFood({ ...newFood, category: Number(e.target.value) })}>
                {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
              <input placeholder="Dish Name" value={newFood.name} onChange={(e) => setNewFood({ ...newFood, name: e.target.value })} required />
              <input type="number" placeholder="Price (₹)" value={newFood.price} onChange={(e) => setNewFood({ ...newFood, price: Number(e.target.value) })} />
              <input type="number" placeholder="Discount %" max={90} min={0} value={newFood.discount_percent} onChange={(e) => setNewFood({ ...newFood, discount_percent: Number(e.target.value) })} />
              <input type="number" step="0.1" max={5} min={0} placeholder="Rating" value={newFood.rating} onChange={(e) => setNewFood({ ...newFood, rating: Number(e.target.value) })} />
              <input placeholder="Optional Image URL" value={newFood.image_url} onChange={(e) => setNewFood({ ...newFood, image_url: e.target.value })} />
            </div>
            <div className="row">
              <label style={{ display: "flex", alignItems: "center", gap: 6 }}>
                <input type="checkbox" style={{ width: "auto" }} checked={newFood.is_veg} onChange={(e) => setNewFood({ ...newFood, is_veg: e.target.checked })} />
                Veg Dish — Auto Final Price: <strong style={{ color: "#ea580c" }}>₹{finalPreview}</strong>
              </label>
              <button className="btn primary" type="submit">+ Add Dish</button>
            </div>
          </form>
        </div>

        <div className="card">
          <strong>Menu Items ({activeHotelFoods.length})</strong>
          <table>
            <thead>
              <tr><th>Dish</th><th>Hotel</th><th>Price</th><th>Rating</th><th>Available</th><th></th></tr>
            </thead>
            <tbody>
              {activeHotelFoods.map((f) => (
                <tr key={f.id}>
                  <td>
                    <span className={`badge ${f.is_veg ? "green" : "red"}`} style={{ marginRight: 6 }}>{f.is_veg ? "VEG" : "NON"}</span>
                    <strong>{f.name}</strong>
                  </td>
                  <td className="muted">{f.hotel_name} ({f.hotel_area})</td>
                  <td>
                    <strong>₹{f.final_price}</strong>
                    {f.discount_percent > 0 && (
                      <>
                        <span className="strike">₹{f.price}</span>{" "}
                        <span className="badge">{f.discount_percent}% OFF</span>
                      </>
                    )}
                  </td>
                  <td>⭐ {f.rating}</td>
                  <td>
                    <input type="checkbox" style={{ width: "auto" }} checked={f.is_available} onChange={() => patch(`foods/${f.id}/`, { is_available: !f.is_available })} />
                  </td>
                  <td><button className="btn danger" onClick={() => deleteFood(f.id)}>Delete</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div className="card">
          <strong>Live Orders ({activeHotelOrders.length})</strong>
          <table>
            <thead>
              <tr><th>ID</th><th>Customer</th><th>Hotel</th><th>Items</th><th>Total</th><th>Status</th><th>Action</th></tr>
            </thead>
            <tbody>
              {activeHotelOrders.map((o) => {
                const idx = ORDER_FLOW.indexOf(o.status);
                const next = idx >= 0 && idx < ORDER_FLOW.length - 1 ? ORDER_FLOW[idx + 1] : null;
                return (
                  <tr key={o.id}>
                    <td>#{o.id}</td>
                    <td>{o.customer_name}</td>
                    <td>{o.hotel_name}</td>
                    <td className="muted">{o.items_summary}</td>
                    <td><strong>₹{o.total}</strong></td>
                    <td><span className="badge">{o.status}</span></td>
                    <td>
                      {next && (
                        <button className="btn soft" onClick={() => patch(`orders/${o.id}/`, { status: next })}>
                          Mark {next.replace("_", " ")}
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </main>
    </div>
  );
}
