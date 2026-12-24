import { useState } from 'react';
import { Form } from './lib.jsx';
import { Smartphone } from 'lucide-react';

const NETWORKS = ['Safaricom', 'Airtel', 'Equitel', 'Faiba', 'Telkom'];

export default function Airtime({ kes, send, setMessage }) {
  const [network, setNetwork] = useState('');

  function buy(v, key) {
    const phone = v.phone.replace(/\s/g, '');
    if (!/^(?:\+?254|0)[17]\d{8}$/.test(phone)) { setMessage('Enter a Kenyan number, such as 0712345678'); return false; }
    return send('/transactions/bill')({ accountNumber: v.accountNumber, amount: v.amount, biller: 'Airtime', reference: `${network}-${phone}` }, key);
  }

  return (
    <>
      <section>
        <h3>Choose a network</h3>
        <div className="products">{NETWORKS.map(n => <button key={n} aria-pressed={n === network} onClick={() => setNetwork(n)}>
          <i><Smartphone aria-hidden="true" size={26} strokeWidth={1.75} /></i>{n}</button>)}</div>
      </section>
      {network && <Form key={network} title={`${network} airtime (simulated)`} button="Buy" onSubmit={buy}
        ask={v => `Buy KES ${v.amount} ${network} airtime for ${v.phone}?`} fields={[kes, ['phone', 'Phone number'], ['amount', 'Amount (KES)', 'number']]} />}
    </>
  );
}
