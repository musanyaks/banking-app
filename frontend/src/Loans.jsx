import { useState } from 'react';
import { Form, List } from './lib.jsx';

const LIMIT = 50000;
const kesText = n => 'KES ' + Number(n).toLocaleString('en-KE', { minimumFractionDigits: 2 });

export default function Loans({ loans, run, send, kes }) {
  const [view, setView] = useState('Apply');
  const active = loans.find(l => l.status === 'ACTIVE');
  const pending = loans.find(l => l.status === 'PENDING');
  const total = active ? active.amount * 1.1 : 0;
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
          <small>You can apply for</small>
          <h2>{kesText(pending ? 0 : LIMIT)}</h2>
          <p>{pending ? `Your application for ${kesText(pending.amount)} is awaiting approval.` : 'Flat 10% charge. One loan at a time. Subject to approval.'}</p>
        </>}
      </section>

      <div className="segments">
        {['Apply', 'Repay', 'Automatic'].map(v => <button key={v} aria-pressed={v === view} onClick={() => setView(v)}>{v}</button>)}
      </div>

      {view === 'Apply' && (active || pending
        ? <section><p>You can apply again once your current loan is finished.</p></section>
        : <Form title="Apply for a loan" button="Apply" onSubmit={send('/loans')} fields={[kes, ['amount', 'Amount (500 to 50,000)', 'number']]} />)}

      {view !== 'Apply' && !active && <section><p>You have no active loan.</p></section>}
      {view === 'Repay' && active && <Form title="Repay your loan" button="Repay" ask={v => `Repay KES ${v.amount}?`}
        onSubmit={(v, key) => send('/transactions/loan-repay')(v, key)} fields={[id, ['amount', 'Amount', 'number']]} />}
      {view === 'Automatic' && active && <>
        <Form title="Repay automatically every month" button="Save" onSubmit={v => run(`/loans/${active.id}/auto`, v)} fields={[['amount', 'Monthly amount', 'number']]} />
        {active.nextDue && <button onClick={() => run(`/loans/${active.id}/auto`, { amount: '0' })}>Turn off</button>}
      </>}

      <List title="Loan history" rows={loans} render={l => <><span>{kesText(l.amount)}</span><b>{l.status}</b></>} />
    </>
  );
}
