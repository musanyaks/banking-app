import { useState } from 'react';
import { Form, List } from './lib.jsx';
import { Target, Siren, GraduationCap, Plane, House, Briefcase, Lock, CalendarClock } from 'lucide-react';

// [code, title, icon, description]
const PLANS = [
  ['goal', 'My own goal', Target, 'Name anything you are saving for.'],
  ['emergency', 'Emergency fund', Siren, 'Money set aside for surprises.'],
  ['school', 'School fees', GraduationCap, 'Build up fees before the term starts.'],
  ['holiday', 'Holiday', Plane, 'Save for travel and festive seasons.'],
  ['home', 'Home', House, 'Rent deposit, building or furniture.'],
  ['business', 'Business', Briefcase, 'Stock, equipment or starting capital.'],
  ['fixed', 'Fixed deposit', Lock, 'A separate account for money you want to keep apart. This demo pays no interest and does not lock it.'],
  ['auto', 'Automatic saving', CalendarClock, 'Move money into a goal every day, week or month.']
];

export default function Savings({ goals, accounts, from, usable, options, send, run, askAmount }) {
  const [code, setCode] = useState('');
  const plan = PLANS.find(p => p[0] === code);
  const fixed = accounts.filter(a => a.accountType === 'FIXED_DEPOSIT' && !a.goal);

  if (!plan) return (
    <>
      <section>
        <h3>Ways to save</h3>
        <div className="products">{PLANS.map(([c, title, Icon]) => <button key={c} onClick={() => { setCode(c); window.scrollTo(0, 0); }}>
          <i><Icon aria-hidden="true" size={26} strokeWidth={1.75} /></i>{title}</button>)}</div>
      </section>
      <List title="My savings goals" rows={goals} render={g => <><span>{g.name}: {g.saved} of {g.target} <progress value={g.saved} max={g.target} /></span><span>
        <button onClick={() => askAmount('Save how much?', amount => run(`/goals/${g.id}/move`, { amount }))}>Save</button>{' '}
        <button onClick={() => askAmount('Release how much?', amount => run(`/goals/${g.id}/move`, { amount: '-' + amount }))}>Release</button></span></>} />
    </>
  );

  const [, title, , about] = plan;
  const done = ok => { if (ok) setCode(''); return ok; };
  return (
    <>
      <button onClick={() => setCode('')}>Back to savings</button>
      <section><h3>{title}</h3><p>{about}</p></section>

      {code === 'fixed' && <>
        <List title="My fixed deposit accounts" rows={fixed} render={a => <><span>{a.accountNumber}</span><b>{a.currency} {a.balance}</b></>} />
        <Form title="Open a fixed deposit account" button="Open" ask={() => 'Open a new account?'} fields={[['currency', 'Currency', [['KES', 'KES'], ['USD', 'USD']]]]}
          onSubmit={async v => done(await send('/accounts')({ ...v, accountType: 'FIXED_DEPOSIT' }))} />
      </>}

      {code === 'auto' && (goals.length === 0 ? <section><p>Create a goal first, then come back here.</p></section>
        : <Form title="Save automatically" button="Start" fields={[['fromAccount', 'From', options(usable)],
            ['toAccount', 'Into goal', goals.map(g => [g.goalAccountNumber, g.name])], ['amount', 'Amount', 'number'],
            ['frequency', 'Every', ['DAILY', 'WEEKLY', 'MONTHLY'].map(x => [x, x])], ['startDate', 'Start date', 'date']]}
            onSubmit={async (v, key) => done(await send('/standing-orders')(v, key))} />)}

      {code !== 'fixed' && code !== 'auto' && (code === 'goal'
        ? <Form title="Create goal" button="Create" fields={[['name', 'Goal name'], ['target', 'Target', 'number'], from]}
            onSubmit={async v => done(await send('/goals')(v))} />
        : <Form title={`Start: ${title}`} button="Create" fields={[['target', 'Target', 'number'], from]}
            onSubmit={async v => done(await send('/goals')({ ...v, name: title }))} />)}
    </>
  );
}
