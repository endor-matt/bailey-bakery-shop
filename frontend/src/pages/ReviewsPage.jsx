import { useState, useEffect } from 'react'
import api from '../api'

export default function ReviewsPage() {
  const [reviews, setReviews] = useState([])
  const [content, setContent] = useState('')
  const [rating, setRating] = useState(5)
  const [recipeId, setRecipeId] = useState(1)

  const load = () => api.get('/api/reviews').then(r => setReviews(r.data)).catch(() => {})

  useEffect(() => { load() }, [])

  const submit = async (e) => {
    e.preventDefault()
    await api.post('/api/reviews', { userId: 3, recipeId, content, rating })
    setContent('')
    load()
  }

  return (
    <div style={{ maxWidth: 650 }}>
      <h1 className="page-title">Customer Reviews</h1>

      {reviews.map(r => (
        <div key={r.id} className="review-card">
          <div className="stars">{'★'.repeat(r.rating)}{'☆'.repeat(5 - r.rating)}</div>
          {/* Intentionally renders raw HTML for XSS demo */}
          <div className="content" dangerouslySetInnerHTML={{ __html: r.content }} />
          <div className="meta">Recipe #{r.recipeId} &middot; {r.createdAt?.split('T')[0]}</div>
        </div>
      ))}

      <div className="card" style={{ marginTop: 24 }}>
        <h3 style={{ marginBottom: 12 }}>Leave a Review</h3>
        <form onSubmit={submit}>
          <div className="form-group">
            <label>Recipe</label>
            <select value={recipeId} onChange={e => setRecipeId(Number(e.target.value))}>
              {[1,2,3,4,5,6,7,8].map(i => <option key={i} value={i}>Recipe #{i}</option>)}
            </select>
          </div>
          <div className="form-group">
            <label>Rating</label>
            <select value={rating} onChange={e => setRating(Number(e.target.value))}>
              {[5,4,3,2,1].map(i => <option key={i} value={i}>{i} star{i > 1 ? 's' : ''}</option>)}
            </select>
          </div>
          <div className="form-group">
            <label>Your Review</label>
            <textarea value={content} onChange={e => setContent(e.target.value)}
                      placeholder="Write your review..." />
          </div>
          <button className="btn btn-primary" type="submit">Submit Review</button>
        </form>
      </div>
    </div>
  )
}
