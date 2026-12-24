import { useState } from 'react';
import { Form, List, useData } from './lib.jsx';

const WORK = [['EMPLOYED', 'Employed'], ['SELF_EMPLOYED', 'Self-employed'], ['UNEMPLOYED', 'Not employed or student']];
const kesText = n => 'KES ' + Number(n).toLocaleString('en-KE', { minimumFractionDigits: 2 });

export default function Loans({ loans, run, send, kes, token }) {
  const products = useData('/loans/products', token, 0) || [];
  const [work, setWork] = useState('EMPLOYED');
  const [code, setCode] = useState('');
  const open = products.filter(p => p.eligible.includes(work));
  const chosen = open.find(p => p.code === code) || open[0];
  const [view, setView] = useState('Apply');
  const active = loans.find(l => l.status === 'ACTIVE');
  const pending = loans.find(l => l.status === 'PENDING');
  const total = active ? Number(active.total ?? active.amount * 1.1) : 0;
  const id = active && ['loanId', 'Loan', [[active.id, `Owing ${kesText(active.outstanding)}`]]];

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
          {open.map(p => <div className="row" key={p.code}>
            <span><b>{p.title}</b><br /><small>{kesText(p.min)} to {kesText(p.max)} · {p.rate}% flat · {p.months} months</small></span>
            {!active && !pending && <button aria-pressed={p.code === chosen?.code} onClick={() => setCode(p.code)}>{p.code === chosen?.code ? 'Selected' : 'Choose'}</button>}
          </div>)}
        </section>
        {!active && !pending && chosen && <Form title={`Apply: ${chosen.title}`} button="Apply" fields={[kes, ['amount', 'Amount', 'number']]}
          onSubmit={(v, key) => send('/loans')({ ...v, product: chosen.code, employment: work }, key)} />}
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
