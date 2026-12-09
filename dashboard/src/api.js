// Backend: Spring Boot API. Change with VITE_API if you run it elsewhere.
const BASE = import.meta.env.VITE_API || 'http://localhost:8080/api';

async function json(res) {
  if (!res.ok) { const e = new Error('HTTP ' + res.status); e.status = res.status; throw e; }
  return res.status === 204 ? null : res.json();
}

export const api = {
  book: (s, levels = 8) => fetch(`${BASE}/book/${encodeURIComponent(s)}?levels=${levels}`).then(json),
  stats: (s) => fetch(`${BASE}/stats/${encodeURIComponent(s)}`).then(json),
  trades: () => fetch(`${BASE}/trades`).then(json),
  order: (id) => fetch(`${BASE}/orders/${id}`).then(json),
  submit: (body) =>
    fetch(`${BASE}/orders`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }).then(json),
  cancel: (id) => fetch(`${BASE}/orders/${id}`, { method: 'DELETE' }).then(json),
};
