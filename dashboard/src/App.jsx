import { useEffect, useRef, useState } from 'react';
import { api } from './api.js';

// The API sends prices in paise (1 rupee = 100 paise) in the book and trades.
const rupees = (paise) => (paise / 100).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const num = (n) => Number(n).toLocaleString('en-IN');

function toLevels(obj, side) {
  const rows = Object.entries(obj || {}).map(([p, q]) => ({ price: Number(p), qty: q }));
  rows.sort((a, b) => (side === 'bids' ? b.price - a.price : a.price - b.price)); // JS reorders numeric keys, so sort here
  return rows;
}

export default function App() {
  const [symbol, setSymbol] = useState('INFY');
  const [side, setSide] = useState('BUY');
  const [price, setPrice] = useState('100');
  const [qty, setQty] = useState('10');
  const [book, setBook] = useState({ bids: {}, asks: {} });
  const [stats, setStats] = useState({});
  const [trades, setTrades] = useState([]);
  const [mine, setMine] = useState([]);          // orders placed in this session
  const [notice, setNotice] = useState(null);    // { kind: 'ok' | 'error', text }
  const [online, setOnline] = useState(true);
  const [busy, setBusy] = useState(false);

  const mineRef = useRef([]);
  mineRef.current = mine;
  const sym = symbol.trim().toUpperCase();

  async function refresh() {
    try {
      const [b, s, t] = await Promise.all([api.book(sym), api.stats(sym), api.trades()]);
      setBook(b); setStats(s); setTrades(t); setOnline(true);
      setMine(await Promise.all(mineRef.current.map((o) => api.order(o.id).catch(() => o))));
    } catch { setOnline(false); }
  }
  useEffect(() => {
    if (!sym) return;
    refresh();
    const t = setInterval(refresh, 1500);
    return () => clearInterval(t);
  }, [sym]);

  const asks = toLevels(book.asks, 'asks');
  const bids = toLevels(book.bids, 'bids');
  const maxQty = Math.max(1, ...asks.map((r) => r.qty), ...bids.map((r) => r.qty));
  const symTrades = trades.filter((t) => t.symbol === sym).slice(-12).reverse();

  async function place(e) {
    e.preventDefault();
    setBusy(true);
    try {
      const res = await api.submit({ symbol: sym, side, price: Number(price), quantity: Number(qty) });
      const o = await api.order(res.orderId);
      setMine((m) => [o, ...m]);
      const fills = res.trades.map((t) => `${num(t.quantity)} @ ₹${rupees(t.price)}`).join(', ');
      const text = res.trades.length
        ? `Order #${res.orderId} ${res.status.toLowerCase().replace('_', ' ')}. Traded ${fills}.` + (res.remaining ? ` ${num(res.remaining)} still waiting.` : '')
        : `Order #${res.orderId} is waiting in the book. Nothing matched yet.`;
      setNotice({ kind: 'ok', text });
    } catch {
      setNotice({ kind: 'error', text: 'Could not place the order. Check that the API is running on port 8080 and that price and quantity are above 0.' });
    }
    setBusy(false);
  }

  async function cancel(id) {
    try {
      await api.cancel(id);
      setNotice({ kind: 'ok', text: `Order #${id} cancelled.` });
    } catch (err) {
      setNotice({ kind: 'error', text: err.status === 404 ? `Order #${id} can't be cancelled. It is already filled or cancelled.` : 'Could not cancel the order.' });
    }
    refresh();
  }

  const bestAsk = stats.bestAsk, bestBid = stats.bestBid;

  return (
    <div className="app">
      <header className="top">
        <h1>Order book</h1>
        <label className="symbol">
          <span>Stock</span>
          <input value={symbol} onChange={(e) => setSymbol(e.target.value)} maxLength={12} aria-label="Stock symbol" />
        </label>
        <p className={'status ' + (online ? 'on' : 'off')} role="status">
          {online ? 'Live. Updating every 1.5 seconds' : 'Cannot reach the API at localhost:8080'}
        </p>
      </header>

      <main className="grid">
        <section className="panel ticket" aria-labelledby="t-h">
          <h2 id="t-h">Place an order</h2>
          <form onSubmit={place}>
            <div className="seg" role="group" aria-label="Buy or sell">
              <button type="button" className={side === 'BUY' ? 'on buy' : ''} aria-pressed={side === 'BUY'} onClick={() => setSide('BUY')}>Buy</button>
              <button type="button" className={side === 'SELL' ? 'on sell' : ''} aria-pressed={side === 'SELL'} onClick={() => setSide('SELL')}>Sell</button>
            </div>
            <label>Price per share (₹)
              <input type="number" min="0.01" step="0.01" value={price} onChange={(e) => setPrice(e.target.value)} required />
            </label>
            <label>Quantity
              <input type="number" min="1" step="1" value={qty} onChange={(e) => setQty(e.target.value)} required />
            </label>
            <button className={'submit ' + side.toLowerCase()} disabled={busy || !online}>
              {side === 'BUY' ? 'Buy' : 'Sell'} {qty || 0} {sym || 'shares'}
            </button>
          </form>
          {notice && <p className={'notice ' + notice.kind} role="status">{notice.text}</p>}
        </section>

        <section className="panel ladder" aria-labelledby="l-h">
          <h2 id="l-h">Waiting orders for {sym}</h2>
          <div className="cols head"><span>Price (₹)</span><span>Shares</span></div>
          {asks.length === 0 && bids.length === 0 && <p className="empty">The book is empty. Place a buy or sell order to start.</p>}
          <ul className="rows">
            {[...asks].reverse().map((r) => (
              <li key={'a' + r.price} className="ask">
                <i style={{ width: (r.qty / maxQty) * 100 + '%' }} />
                <span>{rupees(r.price)}</span><span>{num(r.qty)}</span>
              </li>
            ))}
          </ul>
          <div className="spread">
            {stats.spread !== undefined
              ? <>Gap between best buy and best sell: <b>₹{stats.spread.toFixed(2)}</b></>
              : 'Gap shows once there is both a buy and a sell waiting'}
          </div>
          <ul className="rows">
            {bids.map((r) => (
              <li key={'b' + r.price} className="bid">
                <i style={{ width: (r.qty / maxQty) * 100 + '%' }} />
                <span>{rupees(r.price)}</span><span>{num(r.qty)}</span>
              </li>
            ))}
          </ul>
        </section>

        <aside className="side">
          <section className="panel" aria-labelledby="s-h">
            <h2 id="s-h">Market numbers</h2>
            <dl className="stats">
              <div><dt>Best buy price</dt><dd className="bid-t">{bestBid !== undefined ? '₹' + bestBid.toFixed(2) : 'none yet'}</dd></div>
              <div><dt>Best sell price</dt><dd className="ask-t">{bestAsk !== undefined ? '₹' + bestAsk.toFixed(2) : 'none yet'}</dd></div>
              <div><dt>Middle price</dt><dd>{stats.midPrice !== undefined ? '₹' + stats.midPrice.toFixed(2) : 'none yet'}</dd></div>
              <div><dt>Shares traded (all stocks)</dt><dd>{num(stats.totalVolume ?? 0)}</dd></div>
            </dl>
          </section>

          <section className="panel" aria-labelledby="m-h">
            <h2 id="m-h">Your orders</h2>
            {mine.length === 0 ? <p className="empty">Orders you place here show up with their status.</p> : (
              <ul className="list">
                {mine.slice(0, 8).map((o) => (
                  <li key={o.id}>
                    <span>#{o.id} {o.side === 'BUY' ? 'Buy' : 'Sell'} {o.symbol} · ₹{Number(o.price).toFixed(2)}</span>
                    <span className="meta">{num(o.quantity - o.remaining)}/{num(o.quantity)} filled · {String(o.status).toLowerCase().replace('_', ' ')}</span>
                    {(o.status === 'PENDING' || o.status === 'PARTIALLY_FILLED') && (
                      <button className="link" onClick={() => cancel(o.id)}>Cancel order #{o.id}</button>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </section>
        </aside>

        <section className="panel trades" aria-labelledby="h-h">
          <h2 id="h-h">Completed trades for {sym}</h2>
          {symTrades.length === 0 ? <p className="empty">No trades yet.</p> : (
            <table>
              <thead><tr><th>Trade</th><th>Shares</th><th>Price (₹)</th><th>Buyer order</th><th>Seller order</th></tr></thead>
              <tbody>
                {symTrades.map((t) => (
                  <tr key={t.id}><td>#{t.id}</td><td>{num(t.quantity)}</td><td>{rupees(t.price)}</td><td>#{t.buyOrderId}</td><td>#{t.sellOrderId}</td></tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      </main>
    </div>
  );
}
