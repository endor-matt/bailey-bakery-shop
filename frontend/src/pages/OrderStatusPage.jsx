import { useState } from 'react'
import api from '../api'

export default function OrderStatusPage() {
  const [orderId, setOrderId] = useState('1')
  const [order, setOrder] = useState(null)
  const [error, setError] = useState('')

  const lookup = async (e) => {
    e.preventDefault()
    setError('')
    setOrder(null)
    try {
      const { data } = await api.get(`/api/orders/${orderId}`)
      setOrder(data)
    } catch (e) {
      setError(e.response?.data?.message || 'Order not found')
    }
  }

  return (
    <div style={{ maxWidth: 500 }}>
      <h1 className="page-title">Order Status</h1>
      <form className="search-bar" onSubmit={lookup}>
        <input value={orderId} onChange={e => setOrderId(e.target.value)} placeholder="Order ID" />
        <button className="btn btn-primary" type="submit">Look Up</button>
      </form>

      {error && <p style={{ color: 'var(--danger)', marginTop: 12 }}>{error}</p>}

      {order && (
        <div className="card" style={{ marginTop: 16 }}>
          <dl className="order-summary">
            <dt>Order ID</dt><dd>#{order.id}</dd>
            <dt>Customer</dt><dd>{order.customerName}</dd>
            <dt>Recipe ID</dt><dd>{order.recipeId}</dd>
            <dt>Quantity</dt><dd>{order.quantity}</dd>
            <dt>Status</dt><dd>{order.status}</dd>
          </dl>
          <div className="order-total">Total: ${order.total?.toFixed(2)}</div>
        </div>
      )}
    </div>
  )
}
