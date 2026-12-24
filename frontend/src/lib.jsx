import { useEffect, useState } from 'react';

export async function api(path, { method, body, token, key } = {}) {
  const res = await fetch('/api' + path, {
    method: method || (body ? 'POST' : 'GET'),
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: 'Bearer ' + token }), ...(key && { 'Idempotency-Key': key }) },
    body: body && JSON.stringify(body)
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw Error(data.data ? Object.values(data.data).join('. ') : data.message || `Request failed (${res.status})`);
  return data;
}

const newKey = () => Date.now() + '-' + Math.random().toString(36).slice(2);

/** fields: [name, label, type] or [name, label, [[value, text], ...]] */
export function Form({ title, fields, button, onSubmit, ask }) {
  const [show, setShow] = useState(false);
  const [key, setKey] = useState(newKey);
  const [busy, setBusy] = useState(false);
  async function submit(e) {
    e.preventDefault();
    const form = e.target;
    const values = Object.fromEntries(new FormData(form));
    if (ask && !confirm(ask(values))) return;
    setBusy(true);
    if (await onSubmit(values, key)) { form.reset(); setKey(newKey()); }
    setBusy(false);
  }
  return (
    <section>
      <h3>{title}</h3>
      <form onSubmit={submit}>
        {fields.map(([name, label, type = 'text']) => Array.isArray(type)
          ? <label key={name}>{label}<select name={name} required>{type.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></label>
          : <label key={name}>{label}<input name={name} type={type === 'password' && show ? 'text' : type} step={type === 'number' ? '0.01' : undefined} min={type === 'number' ? '0.01' : undefined}
              required={name !== 'description' && !(name === 'code' && button === 'Log in')} /></label>)}
        {fields.some(f => f[2] === 'password') && <label className="check"><input type="checkbox" checked={show} onChange={e => setShow(e.target.checked)} /> Show password</label>}
        <button disabled={busy}>{button}</button>
      </form>
    </section>
  );
}

export function List({ title, rows, render, children }) {
  return (
    <section>
      <h3>{title}</h3>
      {children}
      {rows.length === 0 && <p>Nothing yet.</p>}
      {rows.map((r, i) => <div className="row" key={r.id ?? r.accountNumber ?? r.transactionReference ?? i}>{render(r)}</div>)}
    </section>
  );
}

export function useData(path, token, version) {
  const [data, setData] = useState(null);
  useEffect(() => { if (path) api(path, { token }).then(r => setData(r.data), () => setData(null)); }, [path, version]);
  return data;
}
