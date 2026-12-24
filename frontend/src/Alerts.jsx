import { useState } from 'react';
import { BellOff, Settings } from 'lucide-react';
import { useData } from './lib.jsx';

const TYPES = ['Account', 'Transactions', 'Reminders', 'Updates'];
const typeOf = m => /^Money (in|out)/.test(m) ? 'Transactions'
  : /^Account |security settings|identity/i.test(m) ? 'Account' : 'Updates';

export default function Alerts({ user, loans, orders }) {
  const list = useData('/notifications', user.token, 0) || [];
  const stored = (name) => JSON.parse(localStorage.getItem(`${name}:${user.username}`) || '[]');
  const keep = (name, value) => localStorage.setItem(`${name}:${user.username}`, JSON.stringify(value));
  const [read, setRead] = useState(() => stored('read'));
  const [off, setOff] = useState(() => stored('off'));
  const [filter, setFilter] = useState('All');
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [settings, setSettings] = useState(false);

  // reminders come from scheduled payments and loan instalments
  const reminders = [
    ...orders.map(o => ({ id: `so-${o.id}-${o.nextRun}`, message: `Scheduled payment of ${o.amount} to ${o.toAccount} on ${o.nextRun}`, createdAt: o.nextRun, type: 'Reminders' })),
    ...loans.filter(l => l.nextDue).map(l => ({ id: `loan-${l.id}-${l.nextDue}`, message: `Automatic loan repayment of ${l.autoAmount} on ${l.nextDue}`, createdAt: l.nextDue, type: 'Reminders' }))
  ];
  const all = [...reminders, ...list.map(n => ({ ...n, type: typeOf(n.message) }))].filter(n => !off.includes(n.type));
  const unread = all.filter(n => !read.includes(n.id));
  const shown = (unreadOnly ? unread : all).filter(n => filter === 'All' || n.type === filter);

  const mark = ids => { const next = [...new Set([...read, ...ids])].slice(-300); setRead(next); keep('read', next); };
  const toggle = type => { const next = off.includes(type) ? off.filter(t => t !== type) : [...off, type]; setOff(next); keep('off', next); setFilter('All'); };

  return (
    <>
      <div className="row">
        <span>You have <b>{unread.length} unread</b></span>
        <button aria-label="Notification settings" aria-expanded={settings} onClick={() => setSettings(s => !s)}><Settings size={20} aria-hidden="true" /></button>
      </div>

      {settings && <section><h3>Show me</h3>
        {TYPES.map(t => <label className="check" key={t}><input type="checkbox" checked={!off.includes(t)} onChange={() => toggle(t)} /> {t}</label>)}
      </section>}

      <div className="chips">{['All', ...TYPES.filter(t => !off.includes(t))].map(t => <button key={t} aria-pressed={t === filter} onClick={() => setFilter(t)}>{t}</button>)}</div>

      <div className="row">
        <label className="check"><input type="checkbox" checked={unreadOnly} onChange={e => setUnreadOnly(e.target.checked)} /> Unread only</label>
        <button disabled={!unread.length} onClick={() => mark(all.map(n => n.id))}>Mark all as read</button>
      </div>

      {shown.length === 0 ? <section className="empty"><BellOff size={48} aria-hidden="true" /><h3>Nothing new</h3><p>Your notifications will appear here.</p></section>
        : <section>{shown.map(n => <div className={read.includes(n.id) ? 'row seen' : 'row'} key={n.id} onClick={() => mark([n.id])}>
            <span>{read.includes(n.id) ? '' : <b>• </b>}{n.message}<br /><small>{n.type} · {(n.createdAt || '').slice(0, 16).replace('T', ' ')}</small></span>
          </div>)}</section>}
    </>
  );
}
