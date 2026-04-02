import { useState, useEffect } from 'react'
import { useParams } from 'react-router-dom'
import api from '../api'

export default function OrderPage() {
  const { recipeId } = useParams()
  const [recipe, setRecipe] = useState(null)
  const [qty, setQty] = useState(1)
  const [name, setName] = useState('Sam Thompson')
  const [order, setOrder] = useState(null)
  const [promoCode, setPromoCode] = useState('WELCOME10')
  const [msg, setMsg] = useState('')

  useEffect(() => {
    api.get(`/api/recipes/${recipeId}`).then(r => setRecipe(r.data)).catch(() => {})
  }, [recipeId])

  const placeOrder = async () => {
    try {
      const { data } = await api.post('/api/orders', {
        recipeId: Number(recipeId), quantity: qty, customerName: name
      })
      setOrder(data)
      setMsg('')
    } catch (e) {
      setMsg('Error placing order')
    }
  }

  const applyPromo = async () => {
    try {
      const { data } = await api.post(`/api/orders/${order.id}/apply-promo?code=${promoCode}`)
      setOrder(data)
      setMsg(`Promo ${promoCode} applied!`)
    } catch (e) {
      setMsg(e.response?.data?.message || 'Promo failed')
    }
  }

  if (!recipe) return <p>Loading recipe...</p>

  return (
    <div style={{ maxWidth: 500 }}>
      <h1 className="page-title">Order: {recipe.name}</h1>
      <div className="card" style={{ marginBottom: 20 }}>
        <p>{recipe.description}</p>
        <p className="price" style={{ margin: '12px 0' }}>${recipe.price?.toFixed(2)} each</p>
      </div>

      {!order ? (
        <div className="card">
          <div className="form-group">
            <label>Your Name</label>
            <input value={name} onChange={e => setName(e.target.value)} />
          </div>
          <div className="form-group">
            <label>Quantity</label>
            <input type="number" value={qty} onChange={e => setQty(Number(e.target.value))} />
          </div>
          <button className="btn btn-primary" onClick={placeOrder}>Place Order</button>
        </div>
      ) : (
        <div className="card">
          <h3 style={{ marginBottom: 12 }}>Order Placed!</h3>
          <dl className="order-summary">
            <dt>Order ID</dt><dd>#{order.id}</dd>
            <dt>Status</dt><dd>{order.status}</dd>
            <dt>Quantity</dt><dd>{order.quantity}</dd>
            <dt>Customer</dt><dd>{order.customerName}</dd>
          </dl>
          <div className="order-total">Total: ${order.total?.toFixed(2)}</div>

          <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
            <input value={promoCode} onChange={e => setPromoCode(e.target.value)}
                   placeholder="Promo code" style={{ flex: 1, padding: '8px 12px', border: '2px solid #e0d5c9', borderRadius: 6 }} />
            <button className="btn btn-primary btn-sm" onClick={applyPromo}>Apply</button>
          </div>
          {msg && <p style={{ marginTop: 8, fontSize: '0.85rem', color: '#666' }}>{msg}</p>}
        </div>
      )}
    </div>
  )
}
