import { useState } from 'react';
import { ArrowLeftRight, Store, Smartphone, ReceiptText, CirclePlus, Download, PiggyBank, HandCoins, Umbrella, CreditCard, CalendarClock, Headset,
  House, Send, History, Bell, UserRound } from 'lucide-react';
import { api, Form, List, useData } from './lib.jsx';

// service menu: [tab, label, icon, group]
const SERVICES = [['Transfer', 'Send money', ArrowLeftRight, 'Pay'], ['Pay shop', 'Pay a shop', Store, 'Pay'], ['Airtime', 'Buy airtime', Smartphone, 'Pay'], ['Bills', 'Pay bills', ReceiptText, 'Pay'],
  ['Top up', 'Top up', CirclePlus, 'Money'], ['Receive', 'Receive', Download, 'Money'], ['Goals', 'Save', PiggyBank, 'Money'], ['Loans', 'Borrow', HandCoins, 'Money'],
  ['Insure', 'Insure', Umbrella, 'More'], ['Cards', 'Cards', CreditCard, 'More'], ['Standing orders', 'Schedule', CalendarClock, 'More'], ['Support', 'Help', Headset, 'More']];
const BOTTOM = [['Accounts', House, 'Home'], ['Transfer', Send, 'Send'], ['History', History, 'History'], ['Alerts', Bell, 'Alerts'], ['Profile', UserRound, 'Profile']];

export default function Home({ user, onLogout }) {
  const [tab, setTab] = useState('Accounts');
  const [message, setMessage] = useState('');
  const [version, setVersion] = useState(0);
  const token = user.token;
  const get = (name, path) => useData(tab === name || !name ? path : null, token, version);

  const goals = get(null, '/goals') || [];
  const accounts = (get(null, '/accounts') || []).map(a => ({ ...a, goal: goals.find(g => g.goalAccountNumber === a.accountNumber)?.name }));
  const saved = get('Transfer', '/beneficiaries') || [];
  const orders = get('Standing orders', '/standing-orders') || [];
  const loans = get('Loans', '/loans') || [];
  const cards = get('Cards', '/cards') || [];
  const history = get('History', '/transactions/user?size=100')?.content || [];
  const chat = get('Support', '/support') || [];
  const alerts = get('Alerts', '/notifications') || [];
  const kyc = get('Profile', '/kyc');
  const [search, setSearch] = useState('');
  const [hidden, setHidden] = useState(true);
  const [secret, setSecret] = useState('');

  async function run(path, body, { key, method, done } = {}) {
    try {
      const r = await api(path, { token, body, key, method: method || 'POST' });
      setMessage(done || r.message); setVersion(v => v + 1); return r;
    } catch (e) { setMessage(e.message); return false; }
  }
  const send = (path, extra) => (v, key) => run(path, v, { key, ...extra });
  const askAmount = (label, then) => { const n = prompt(label); if (n) then(n.trim()); };

  const usable = accounts.filter(a => a.status === 'ACTIVE' && !a.goal);
  const options = list => list.map(a => [a.accountNumber, `${a.accountNumber} (${a.currency} ${a.availableBalance})`]);
  const from = ['accountNumber', 'Account', options(usable)];
  const kes = ['accountNumber', 'KES account', options(usable.filter(a => a.currency === 'KES'))];
  const shown = history.filter(t => `${t.description} ${t.transactionType} ${t.amount} ${t.createdAt}`.toLowerCase().includes(search.toLowerCase()));

  function download() {
    const q = v => { let s = String(v ?? ''); if (/^[=+@]|^-(?!\d)/.test(s)) s = "'" + s; return `"${s.replace(/"/g, '""')}"`; };
    const csv = [['Date', 'Account', 'Amount', 'Details'], ...shown.map(t => [t.createdAt, t.accountNumber, t.amount, t.description])].map(r => r.map(q).join(',')).join('\n');
    const a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv' })); a.download = 'statement.csv'; a.click();
  }

  const go = t => { setTab(t); setMessage(''); setVersion(v => v + 1); window.scrollTo(0, 0); };
  const totals = accounts.reduce((sum, a) => ({ ...sum, [a.currency]: (sum[a.currency] || 0) + Number(a.balance) }), {});
  const money = n => hidden ? '••••••' : n.toLocaleString('en-KE', { minimumFractionDigits: 2 });

  return (
    <>
      <header>
        <div><small>{new Date().getHours() < 12 ? 'Good morning' : new Date().getHours() < 17 ? 'Good afternoon' : 'Good evening'}</small><b>{user.username}</b></div>
        <button onClick={onLogout}>Log out</button>
      </header>
      {tab === 'Accounts' && <>
        <div className="balance">
          <small>Total balance</small>
          {(Object.keys(totals).length ? Object.entries(totals) : [['KES', 0]]).map(([c, n]) => <strong key={c}>{c} {money(n)}</strong>)}
          <button onClick={() => setHidden(h => !h)}>{hidden ? 'Show' : 'Hide'}</button>
        </div>
        {['Pay', 'Money', 'More'].map(group => <section key={group}><h3>{group === 'Money' ? 'My money' : group}</h3>
          <div className="tiles">{SERVICES.filter(x => x[3] === group).map(([t, label, Icon]) => <button key={t} onClick={() => go(t)}><Icon aria-hidden="true" size={24} strokeWidth={1.75} />{label}</button>)}</div></section>)}
      </>}
      {tab !== 'Accounts' && <h2>{tab === 'Alerts' ? 'Notifications' : tab}</h2>}
      <p role="status">{message}</p>

      {tab === 'Accounts' && <>
        <List title="My accounts" rows={accounts} render={a => <><span>{a.goal ? `Goal: ${a.goal}` : a.accountType} · {a.accountNumber} · {a.status}</span><b>{a.currency} {money(Number(a.balance))}</b></>} />
        <Form title="Open an account" button="Open" onSubmit={send('/accounts')} fields={[
          ['accountType', 'Type', ['SAVINGS', 'CHECKING', 'BUSINESS', 'FIXED_DEPOSIT'].map(x => [x, x])], ['currency', 'Currency', [['KES', 'KES'], ['USD', 'USD']]]]} />
      </>}

      {tab === 'Transfer' && <>
        <Form title="Send money" button="Transfer" ask={v => `Send ${v.amount} to ${v.toAccountNumber}?`} onSubmit={send('/transactions/transfer')}
          fields={[['fromAccountNumber', 'From', options(usable)], ['toAccountNumber', 'To account number'], ['amount', 'Amount', 'number'], ['description', 'Note']]} />
        <List title="Beneficiaries" rows={saved} render={b => <><span>{b.name} · {b.accountNumber}</span><button onClick={() => run('/beneficiaries/' + b.id, null, { method: 'DELETE' })}>Remove</button></>} />
        <Form title="Save a beneficiary" button="Save" onSubmit={send('/beneficiaries')} fields={[['name', 'Name'], ['accountNumber', 'Account number']]} />
      </>}

      {tab === 'Top up' && <>
        <Form title="M-Pesa top-up (sandbox)" button="Top up" onSubmit={send('/mpesa/topup')} fields={[kes, ['phone', 'Phone 2547XXXXXXXX'], ['amount', 'Amount', 'number']]} />
        <button onClick={() => run('/mpesa/check')}>Check pending top-ups</button>
      </>}

      {tab === 'Pay shop' && <Form title="Pay a shop by its account number" button="Pay" ask={v => `Pay ${v.amount} to ${v.toAccountNumber}?`} onSubmit={send('/transactions/transfer')}
        fields={[['fromAccountNumber', 'From', options(usable)], ['toAccountNumber', 'Shop account number'], ['amount', 'Amount', 'number'], ['description', 'What for']]} />}

      {tab === 'Airtime' && <Form title="Buy airtime (simulated)" button="Buy" ask={v => `Buy ${v.amount} airtime for ${v.reference}?`} onSubmit={(v, key) => send('/transactions/bill')({ ...v, biller: 'Airtime' }, key)}
        fields={[kes, ['reference', 'Phone number'], ['amount', 'Amount', 'number']]} />}

      {tab === 'Insure' && <Form title="Pay an insurance premium (simulated)" button="Pay premium" ask={v => `Pay ${v.amount} for policy ${v.reference}?`} onSubmit={(v, key) => send('/transactions/bill')({ ...v, biller: 'Insurance' }, key)}
        fields={[kes, ['reference', 'Policy number'], ['amount', 'Premium', 'number']]} />}

      {tab === 'Receive' && <List title="Share an account number to get paid" rows={usable} render={a => <><span>{a.currency} · {a.accountNumber}</span><button onClick={() => navigator.clipboard.writeText(a.accountNumber).then(() => setMessage('Copied'))}>Copy</button></>} />}

      {tab === 'Bills' && <Form title="Bills and airtime (simulated)" button="Pay" ask={v => `Pay ${v.amount} to ${v.biller}?`} onSubmit={send('/transactions/bill')}
        fields={[kes, ['biller', 'Biller', ['Airtime', 'Electricity', 'Water', 'Internet', 'TV'].map(x => [x, x])], ['reference', 'Phone or meter number'], ['amount', 'Amount', 'number']]} />}

      {tab === 'Standing orders' && <>
        <List title="Standing orders" rows={orders} render={o => <><span>{o.amount} to {o.toAccount}, {o.frequency}, next {o.nextRun}. {o.lastResult}</span><button onClick={() => run('/standing-orders/' + o.id, null, { method: 'DELETE' })}>Cancel</button></>} />
        <Form title="New standing order" button="Create" onSubmit={send('/standing-orders')} fields={[['fromAccount', 'From', options(usable)], ['toAccount', 'To account number'], ['amount', 'Amount', 'number'],
          ['frequency', 'Every', ['DAILY', 'WEEKLY', 'MONTHLY'].map(x => [x, x])], ['startDate', 'Start date', 'date']]} />
      </>}

      {tab === 'Goals' && <>
        <List title="Savings goals" rows={goals} render={g => <><span>{g.name}: {g.saved} of {g.target} <progress value={g.saved} max={g.target} /></span><span>
          <button onClick={() => askAmount('Save how much?', amount => run(`/goals/${g.id}/move`, { amount }))}>Save</button>{' '}
          <button onClick={() => askAmount('Release how much?', amount => run(`/goals/${g.id}/move`, { amount: '-' + amount }))}>Release</button></span></>} />
        <Form title="New goal" button="Create" onSubmit={send('/goals')} fields={[['name', 'Goal name'], ['target', 'Target', 'number'], from]} />
      </>}

      {tab === 'Loans' && <>
        <List title="My loans" rows={loans} render={l => <><span>Borrowed {l.amount}, owing {l.outstanding} · {l.status}</span>
          {l.status === 'ACTIVE' && <button onClick={() => askAmount('Repay how much?', amount => run('/transactions/loan-repay', { loanId: String(l.id), amount }))}>Repay</button>}</>} />
        <Form title="Apply (KES 500 to 50,000, flat 10%)" button="Apply" onSubmit={send('/loans')} fields={[kes, ['amount', 'Amount', 'number']]} />
      </>}

      {tab === 'Cards' && <>
        <List title="Virtual cards (simulated)" rows={cards} render={c => <><span>{c.masked} · limit {c.purchaseLimit} · {c.frozen ? 'FROZEN' : 'ACTIVE'}</span>
          <button onClick={() => run(`/cards/${c.id}/freeze`)}>{c.frozen ? 'Unfreeze' : 'Freeze'}</button></>} />
        <Form title="New card" button="Create" onSubmit={send('/cards')} fields={[from, ['limit', 'Limit per purchase', 'number']]} />
        {cards.length > 0 && <Form title="Test purchase" button="Pay" onSubmit={send('/transactions/card')} fields={[['cardId', 'Card', cards.map(c => [c.id, c.masked])], ['merchant', 'Shop'], ['amount', 'Amount', 'number']]} />}
      </>}

      {tab === 'History' && <List title="Latest 100 transactions" rows={shown} render={t => <><span>{day(t.createdAt)} · {t.description}</span><b>{t.amount}</b></>}>
        <input placeholder="Search" aria-label="Search" value={search} onChange={e => setSearch(e.target.value)} />{' '}
        <button onClick={download}>CSV</button>{' '}<button onClick={() => window.print()}>Print / PDF</button>
      </List>}

      {tab === 'Support' && <>
        <List title="Messages" rows={chat} render={m => <span><b>{m.sender}</b> {day(m.createdAt)}: {m.text}</span>} />
        <Form title="Contact the bank" button="Send" onSubmit={send('/support')} fields={[['text', 'Message']]} />
      </>}

      {tab === 'Alerts' && <List title="Notifications" rows={alerts} render={n => <span>{day(n.createdAt)} · {n.message}</span>} />}

      {tab === 'Profile' && <>
        <section><h3>Identity check: {kyc || '…'}</h3></section>
        {kyc !== 'VERIFIED' && <Form title="Verify identity (made-up details only)" button="Submit" onSubmit={send('/kyc')} fields={[['fullName', 'Full name'], ['idNumber', 'Made-up ID number']]} />}
        <Form title="Change password" button="Change" onSubmit={send('/me/password', { method: 'PUT' })} fields={[['currentPassword', 'Current password', 'password'], ['newPassword', 'New password', 'password']]} />
        <section><h3>Two-factor login</h3><button onClick={async () => { const r = await run('/me/2fa/setup'); if (r) setSecret('Setup key: ' + r.data); }}>Get setup key</button></section>
        <Form title="Turn 2FA on or off" button="Confirm" onSubmit={send('/me/2fa')} fields={[['code', '6-digit code'], ['on', 'Action', [['true', 'Turn on'], ['false', 'Turn off']]]]} />
        <Form title="Recovery codes" button="Create codes" onSubmit={async v => { const r = await run('/me/recovery-codes', v); if (r) setSecret('Save these now:\n' + r.data.join('\n')); return r; }} fields={[['password', 'Your password', 'password']]} />
        <pre>{secret}</pre>
      </>}
      <nav>{BOTTOM.map(([t, Icon, label]) => <button key={t} aria-current={t === tab} onClick={() => go(t)}><Icon aria-hidden="true" size={24} strokeWidth={1.75} />{label}</button>)}</nav>
    </>
  );
}
