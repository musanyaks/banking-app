import { useState } from 'react';
import { Zap, Siren, GraduationCap, Sprout, Wallet, UserRound, Briefcase, Truck, House } from 'lucide-react';
import { Form, List, useData } from './lib.jsx';

const ICONS = { QUICK: Zap, EMERGENCY: Siren, EDUCATION: GraduationCap, FARMING: Sprout, SALARY: Wallet, PERSONAL: UserRound, BUSINESS: Briefcase, ASSET: Truck, MORTGAGE: House };
const WORK = [['EMPLOYED', 'Employed'], ['SELF_EMPLOYED', 'Self-employed'], ['UNEMPLOYED', 'Not employed or student']];
const kesText = n => 'KES ' + Number(n).toLocaleString('en-KE', { minimumFractionDigits: 2 });

export default function Loans({ loans, run, send, kes, token }) {
  const products = useData('/loans/products', token, 0) || [];
  const [work, setWork] = useState('EMPLOYED');
  const [code, setCode] = useState('');
  const open = products.filter(p => p.eligible.includes(work));
  const chosen = open.find(p => p.code === code);
  const [amount, setAmount] = useState('');
  const [view, setView] = useState('Apply');
  const active = loans.find(l => l.status === 'ACTIVE');
  const pending = loans.find(l => l.status === 'PENDING');
  const total = active ? Number(active.total ?? active.amount * 1.1) : 0;
  const id = active && ['loanId', 'Loan', [[active.id, `Owing ${kesText(active.outstanding)}`]]];

  if (chosen) {
    const n = Number(amount) || 0;
    const total = n * (1 + chosen.rate / 100);
    const Icon = ICONS[chosen.code] || Wallet;
    return (
      <>
        <button onClick={() => setCode('')}>Back to products</button>
        <section>
          <div className="products"><span /><i><Icon aria-hidden="true" size={26} /></i></div>
          <h3>{chosen.title}</h3>
          {[['Amount', `${kesText(chosen.min)} to ${kesText(chosen.max)}`], ['Charge', `${chosen.rate}% flat`], ['Period', `${chosen.months} months`],
            ['Open to', WORK.filter(([v]) => chosen.eligible.includes(v)).map(w => w[1]).join(', ')], ['Approval', 'Reviewed by bank staff'],
            ['Repayment', 'In parts, in full or automatically each month']].map(([k, v]) => <div className="row" key={k}><span>{k}</span><b>{v}</b></div>)}
        </section>
        <section>
          <h3>Calculator</h3>
          <label>How much do you need?<input type="number" value={amount} onChange={e => setAmount(e.target.value)} placeholder={`${chosen.min} to ${chosen.max}`} /></label>
          {n > 0 && <>
            <div className="row"><span>Charge</span><b>{kesText(total - n)}</b></div>
            <div className="row"><span>Total to repay</span><b>{kesText(total)}</b></div>
            <div className="row"><span>About per month</span><b>{kesText(total / chosen.months)}</b></div>
          </>}
        </section>
        {active || pending
          ? <section><p>You can apply once your current loan {active ? 'is repaid' : 'application is decided'}.</p></section>
          : <Form title="Apply now" button="Apply" fields={[kes, ['amount', 'Amount', 'number']]} ask={v => `Apply for KES ${v.amount}?`}
              onSubmit={async (v, key) => { const ok = await send('/loans')({ ...v, product: chosen.code, employment: work }, key); if (ok) setCode(''); return ok; }} />}
      </>
    );
  }

  return (
    <>
      <section>
        {active ? <>
          <small>Still to repay</small>
          <h2>{kesText(active.outstanding)}</h2>
          <progress value={total - active.outstanding} max={total} />
          <p>Repaid {kesText(total - active.outstanding)} of {kesText(total)}</p>
          {active.nextDue && <p>Automatic: {kesText(active.autoAmount)} on {active.nextDue}</p>}
        </> : <>
          <small>Loan status</small>
          <h2>{pending ? 'Awaiting approval' : 'No active loan'}</h2>
          <p>{pending ? `Application for ${kesText(pending.amount)}.` : 'Choose a product below. One loan at a time, subject to approval.'}</p>
        </>}
      </section>

      <div className="segments">
        {['Apply', 'Repay', 'Automatic'].map(v => <button key={v} aria-pressed={v === view} onClick={() => setView(v)}>{v}</button>)}
      </div>

      {view === 'Apply' && <>
        <section>
          <h3>Loan products</h3>
          {(active || pending) && <p>You can browse now and apply once your current loan is finished.</p>}
          <label>I am<select value={work} onChange={e => setWork(e.target.value)}>{WORK.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></label>
          {products.length === 0 && <p>Products could not be loaded. Rebuild the backend.</p>}
          <div className="products">{open.map(p => {
            const Icon = ICONS[p.code] || Wallet;
            return <button key={p.code} onClick={() => { setCode(p.code); setAmount(''); window.scrollTo(0, 0); }}>
              <i><Icon aria-hidden="true" size={26} strokeWidth={1.75} /></i>{p.title}
            </button>;
          })}</div>
        </section>
      </>}
      {view !== 'Apply' && !active && <section><p>You have no active loan.</p></section>}
      {view === 'Repay' && active && <Form title="Repay your loan" button="Repay" ask={v => `Repay KES ${v.amount}?`}
        onSubmit={(v, key) => send('/transactions/loan-repay')(v, key)} fields={[id, ['amount', 'Amount', 'number']]} />}
      {view === 'Automatic' && active && <>
        <Form title="Repay automatically every month" button="Save" onSubmit={v => run(`/loans/${active.id}/auto`, v)} fields={[['amount', 'Monthly amount', 'number']]} />
        {active.nextDue && <button onClick={() => run(`/loans/${active.id}/auto`, { amount: '0' })}>Turn off</button>}
      </>}

      <List title="Loan history" rows={loans} render={l => <><span>{products.find(p => p.code === l.product)?.title || 'Loan'} · {kesText(l.amount)}</span><b>{l.status}</b></>} />
    </>
  );
}
