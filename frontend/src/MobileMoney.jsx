import { useState } from 'react';
import { Form } from './lib.jsx';
import { Smartphone } from 'lucide-react';

const WALLETS = ['M-Pesa', 'Airtel Money', 'T-Kash', 'Equitel'];

/** Accepts 07.., 01.., 254.. or +254.. and returns 254XXXXXXXXX, or null. */
function kenyan(phone) {
  const m = phone.replace(/\s/g, '').match(/^(?:\+?254|0)([17]\d{8})$/);
  return m && '254' + m[1];
}

export default function MobileMoney({ kes, send, run, setMessage }) {
  const [way, setWay] = useState('Send');
  const [wallet, setWallet] = useState('');

  function submit(v, key) {
    const phone = kenyan(v.phone);
    if (!phone) { setMessage('Enter a Kenyan number, such as 0712345678'); return false; }
    if (way === 'Receive') return send('/mpesa/topup')({ accountNumber: v.accountNumber, phone, amount: v.amount }, key);
    return send('/transactions/bill')({ accountNumber: v.accountNumber, amount: v.amount, biller: 'Mobile money', reference: `${wallet.replace(/\W/g, '')}-${phone}` }, key);
  }

  return (
    <>
      <div className="segments two">
        {['Send', 'Receive'].map(w => <button key={w} aria-pressed={w === way} onClick={() => setWay(w)}>{w}</button>)}
      </div>
      <section>
        <h3>{way === 'Send' ? 'Send to' : 'Receive from'}</h3>
        <div className="products">{WALLETS.map(n => <button key={n} aria-pressed={n === wallet} onClick={() => setWallet(n)}>
          <i><Smartphone aria-hidden="true" size={26} strokeWidth={1.75} /></i>{n}</button>)}</div>
      </section>

      {wallet && way === 'Send' && <Form key={'s' + wallet} title={`Send to ${wallet} (simulated)`} button="Send" onSubmit={submit}
        ask={v => `Send KES ${v.amount} to ${wallet} ${v.phone}?`} fields={[kes, ['phone', 'Phone number'], ['amount', 'Amount (KES)', 'number']]} />}

      {wallet === 'M-Pesa' && way === 'Receive' && <>
        <Form title="Receive from M-Pesa (sandbox)" button="Request" onSubmit={submit} fields={[kes, ['phone', 'M-Pesa number'], ['amount', 'Whole shillings', 'number']]} />
        <button onClick={() => run('/mpesa/check')}>Check pending payments</button>
      </>}

      {wallet && wallet !== 'M-Pesa' && way === 'Receive' &&
        <section><p>Receiving from {wallet} isn't connected. Only the M-Pesa sandbox can add money.</p></section>}
    </>
  );
}
