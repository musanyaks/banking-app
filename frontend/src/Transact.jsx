import { useState } from 'react';
import { Form } from './lib.jsx';
import { ArrowLeftRight, UserRound, Smartphone, CalendarClock, ReceiptText, Store, Star, CirclePlus, Download, CreditCard, Headset } from 'lucide-react';

// [group, tab to open, label, icon, hint]
const ITEMS = [
  ['Send', 'Own', 'Between my accounts', ArrowLeftRight, 'Move your own money'],
  ['Send', 'Transfer', 'To another customer', UserRound, 'By account number'],
  ['Send', 'Mobile', 'Mobile money', Smartphone, 'To a phone wallet'],
  ['Pay', 'Bills', 'Pay bills', ReceiptText, 'Paybill numbers'],
  ['Pay', 'Pay shop', 'Pay a shop', Store, 'By account number'],
  ['Pay', 'Airtime', 'Buy airtime', Smartphone, 'Any network'],
  ['More', 'Top up', 'Top up', CirclePlus, 'M-Pesa sandbox'],
  ['More', 'Receive', 'Receive money', Download, 'Share your account number'],
  ['More', 'Cards', 'Cards', CreditCard, 'Virtual cards'],
  ['More', 'Support', 'Help', Headset, 'Message the bank']
];

export default function Transact({ go, saved, usable, options, send, start = 'All' }) {
  const [filter, setFilter] = useState(start);
  const [favourite, setFavourite] = useState(null);

  return (
    <>
      <div className="chips">{['All', 'Send', 'Pay', 'More'].map(f => <button key={f} aria-pressed={f === filter} onClick={() => setFilter(f)}>{f}</button>)}</div>

      {['Send', 'Pay', 'More'].filter(g => filter === 'All' || filter === g).map(group => <section key={group}>
        <h3>{({ Send: 'Send money', Pay: 'Make a payment', More: 'More services' })[group]}</h3>
        {ITEMS.filter(i => i[0] === group).map(([, tab, label, Icon, hint]) => <button className="menu" key={label} onClick={() => go(tab)}>
          <Icon aria-hidden="true" size={24} strokeWidth={1.75} /><span><b>{label}</b><small>{hint}</small></span><em aria-hidden="true">›</em>
        </button>)}
      </section>)}

      <section>
        <div className="row"><h3>Favourites</h3><button onClick={() => go('Transfer')}>Manage</button></div>
        {saved.length === 0 && <p>Save people you pay often under Manage.</p>}
        <div className="products">{saved.map(b => <button key={b.id} aria-pressed={favourite?.id === b.id} onClick={() => setFavourite(b)}>
          <i><Star aria-hidden="true" size={24} /></i>{b.name}</button>)}</div>
      </section>

      {favourite && saved.some(b => b.id === favourite.id) && <Form key={favourite.id} title={`Send to ${favourite.name}`} button="Send"
        ask={v => `Send ${v.amount} to ${favourite.name}?`} onSubmit={send('/transactions/transfer')}
        fields={[['fromAccountNumber', 'From', options(usable)], ['toAccountNumber', 'To', [[favourite.accountNumber, favourite.accountNumber]]], ['amount', 'Amount', 'number']]} />}

      <button className="menu banner" onClick={() => go('Standing orders')}>
        <CalendarClock aria-hidden="true" size={28} /><span><b>Scheduled payments</b><small>Set up and cancel repeating transfers</small></span><em aria-hidden="true">›</em>
      </button>
    </>
  );
}
