import { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

async function api(path, token, body, key) {
  const res = await fetch('/api' + path, {
    method: body ? 'POST' : 'GET',
    headers: {
      'Content-Type': 'application/json',
      ...(token && { Authorization: 'Bearer ' + token }),
      ...(key && { 'Idempotency-Key': key })
    },
    body: body && JSON.stringify(body)
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw Error(data.message || 'Request failed (' + res.status + ')');
  return data;
}

const values = e => { e.preventDefault(); return Object.fromEntries(new FormData(e.target)); };
const newKey = () => Date.now() + '-' + Math.random().toString(36).slice(2);

function Login({ onLogin }) {
  const [error, setError] = useState('');
  const submit = e => api('/auth/login', null, values(e)).then(onLogin, x => setError(x.message));
  return (
    <section>
      <h2>Log in</h2>
      <form onSubmit={submit}>
        <input name="username" placeholder="Username" required />
        <input name="password" type="password" placeholder="Password" required />
        <input name="code" placeholder="2FA or recovery code (if on)" />
        <button>Log in</button>
      </form>
      <p role="alert">{error}</p>
    </section>
  );
}

function Home({ user, onLogout }) {
  const [accounts, setAccounts] = useState([]);
  const [history, setHistory] = useState([]);
  const [message, setMessage] = useState('');
  const [key, setKey] = useState(newKey);

  const load = () => Promise.all([
    api('/accounts', user.token),
    api('/transactions/user?size=20', user.token)
  ]).then(([a, t]) => { setAccounts(a.data); setHistory(t.data.content); }, x => setMessage(x.message));
  useEffect(() => { load(); }, []);

  async function send(e) {
    const form = e.target, body = values(e);
    if (!confirm(`Send ${body.amount} to ${body.toAccountNumber}?`)) return;
    try {
      await api('/transactions/transfer', user.token, body, key);
      form.reset(); setKey(newKey()); setMessage('Transfer sent'); load();
    } catch (x) { setMessage(x.message); }
  }

  return (
    <>
      <div className="row"><b>{user.username}</b><button onClick={onLogout}>Log out</button></div>
      <p role="status">{message}</p>
      <section>
        <h3>Accounts</h3>
        {accounts.map(a => (
          <div className="row" key={a.accountNumber}>
            <span>{a.accountNumber}</span><b>{a.currency} {a.balance}</b>
          </div>
        ))}
      </section>
      <section>
        <h3>Send money</h3>
        <form onSubmit={send}>
          <select name="fromAccountNumber">
            {accounts.map(a => <option key={a.accountNumber}>{a.accountNumber}</option>)}
          </select>
          <input name="toAccountNumber" placeholder="To account number" required />
          <input name="amount" type="number" min="0.01" step="0.01" placeholder="Amount" required />
          <button disabled={!accounts.length}>Transfer</button>
        </form>
      </section>
      <section>
        <h3>Recent activity</h3>
        {history.map(t => (
          <div className="row" key={t.transactionReference}>
            <span>{t.createdAt.slice(0, 10)} {t.description}</span><b>{t.amount}</b>
          </div>
        ))}
      </section>
    </>
  );
}

function App() {
  const [user, setUser] = useState(() => JSON.parse(sessionStorage.getItem('user') || 'null'));
  const login = u => { sessionStorage.setItem('user', JSON.stringify(u)); setUser(u); };
  const logout = () => { sessionStorage.removeItem('user'); setUser(null); };
  return <><h1>Banking</h1>{user ? <Home user={user} onLogout={logout} /> : <Login onLogin={login} />}</>;
}

createRoot(document.getElementById('root')).render(<App />);
