import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import api from '../api'

export default function MenuPage() {
  const [recipes, setRecipes] = useState([])
  const [query, setQuery] = useState('')

  const search = async (q) => {
    try {
      const { data } = await api.get('/api/menu/search', { params: { query: q || '' } })
      setRecipes(data)
    } catch {
      setRecipes([])
    }
  }

  useEffect(() => { search('') }, [])

  const handleSearch = (e) => {
    e.preventDefault()
    search(query)
  }

  return (
    <div>
      <h1 className="page-title">Our Menu</h1>
      <form className="search-bar" onSubmit={handleSearch}>
        <input
          value={query}
          onChange={e => setQuery(e.target.value)}
          placeholder="Search recipes..."
        />
        <button className="btn btn-primary" type="submit">Search</button>
      </form>
      <div className="recipe-grid">
        {recipes.map(r => (
          <div key={r.id} className="card recipe-card">
            <div className="category">{r.category}</div>
            <h3>{r.name}</h3>
            <p className="desc">{r.description}</p>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span className="price">${r.price?.toFixed(2)}</span>
              <Link to={`/order/${r.id}`} className="btn btn-primary btn-sm">Order</Link>
            </div>
          </div>
        ))}
        {recipes.length === 0 && <p style={{ color: '#999' }}>No recipes found.</p>}
      </div>
    </div>
  )
}
