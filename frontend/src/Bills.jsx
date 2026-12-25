import { useState } from 'react';
import { Form } from './lib.jsx';
import { Zap, Droplets, Tv, Wifi, Landmark, GraduationCap, ReceiptText } from 'lucide-react';

// [biller category, name, paybill, account number to enter]. Numbers come from public directories (Dec 2026): confirm before real use.
const PAYBILLS = [
  ['Electricity', 'Kenya Power prepaid', '888880', 'Meter number'],
  ['Electricity', 'Kenya Power postpaid', '888888', 'Account number'],
  ['Water', 'Nairobi Water', '444400', 'Account number'],
  ['Water', 'Kisumu Water (KIWASCO)', '517000', 'Account number'],
  ['Water', 'Mombasa Water', '895500', 'Account number'],
  ['Water', 'Nakuru Water', '111444', 'Account number'],
  ['TV', 'DStv', '444900', 'Smartcard number'],
  ['TV', 'GOtv', '423655', 'IUC number'],
  ['TV', 'StarTimes', '585858', 'Smartcard number'],
  ['Internet', 'Zuku Fibre', '320320', 'Account number'],
  ['Government', 'SHA health cover', '200222', 'National ID (made-up here)'],
  ['Government', 'KRA taxes', '222222', 'Payment registration number'],
  ['Government', 'eCitizen services', '222222', 'Invoice number'],
  ['Education', 'HELB loan', '200800', 'National ID (made-up here)']
];
const ICONS = { Electricity: Zap, Water: Droplets, TV: Tv, Internet: Wifi, Government: Landmark, Education: GraduationCap, Other: ReceiptText };
const OTHER = ['Other', 'Other paybill', '', 'Account number'];

export default function Bills({ kes, send, setMessage }) {
  const [chosen, setChosen] = useState(null);
  const [search, setSearch] = useState('');
  const open = item => { setChosen(item); setMessage(''); window.scrollTo(0, 0); };

  if (!chosen) {
    const found = PAYBILLS.filter(p => p.join(' ').toLowerCase().includes(search.toLowerCase()));
    return (
      <>
        <input placeholder="Search name or paybill" aria-label="Search paybills" value={search} onChange={e => setSearch(e.target.value)} />
        {[...new Set(found.map(p => p[0]))].map(group => <section key={group}>
          <h3>{group}</h3>
          <div className="products">{found.filter(p => p[0] === group).map(p => {
            const Icon = ICONS[group];
            return <button key={p[1]} onClick={() => open(p)}><i><Icon aria-hidden="true" size={26} strokeWidth={1.75} /></i>{p[1]}</button>;
          })}</div>
        </section>)}
        <button onClick={() => open(OTHER)}>Enter another paybill number</button>
      </>
    );
  }

  const [biller, name, number, label] = chosen;
  async function pay(v, key) {
    const paybill = number || v.paybill.trim();
    const account = v.account.replace(/[^A-Za-z0-9-]/g, '');
    if (!/^\d{5,7}$/.test(paybill) || !account || account.length > 20) { setMessage('Check the paybill and account number'); return false; }
    return send('/transactions/bill')({ accountNumber: v.accountNumber, amount: v.amount, biller, reference: `PB${paybill}-${account}` }, key);
  }

  return (
    <>
      <button onClick={() => open(null)}>Back to bills</button>
      <Form key={name} title={number ? `${name} · Paybill ${number}` : name} button="Pay" onSubmit={pay}
        ask={v => `Pay KES ${v.amount} to ${name}, account ${v.account}?`}
        fields={[kes, ...(number ? [] : [['paybill', 'Paybill number']]), ['account', label], ['amount', 'Amount (KES)', 'number']]} />
      <p><small>Simulated: no money reaches this company.</small></p>
    </>
  );
}
