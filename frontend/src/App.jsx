import { useState } from 'react'
import { Routes, Route, Link } from 'react-router-dom'
import MenuPage from './pages/MenuPage'
import OrderPage from './pages/OrderPage'
import ReviewsPage from './pages/ReviewsPage'
import OrderStatusPage from './pages/OrderStatusPage'
import ExploitPanel from './exploit/ExploitPanel'

export default function App() {
  const [demoMode, setDemoMode] = useState(false)

  return (
    <div className="app">
      <header className="header">
        <Link to="/" className="logo">🧁 Bailey's Bakery</Link>
        <nav>
          <Link to="/">Menu</Link>
          <Link to="/reviews">Reviews</Link>
          <Link to="/order-status">Order Status</Link>
        </nav>
        <button
          className={`demo-toggle ${demoMode ? 'active' : ''}`}
          onClick={() => setDemoMode(!demoMode)}
          title="Toggle Exploit Demo Panel"
        >
          {demoMode ? '🔓' : '🔒'}
        </button>
      </header>

      <div className="layout">
        <main className={`main ${demoMode ? 'shrunk' : ''}`}>
          <Routes>
            <Route path="/" element={<MenuPage />} />
            <Route path="/order/:recipeId" element={<OrderPage />} />
            <Route path="/reviews" element={<ReviewsPage />} />
            <Route path="/order-status" element={<OrderStatusPage />} />
          </Routes>
        </main>
        {demoMode && <ExploitPanel />}
      </div>
    </div>
  )
}
