import { useState } from 'react';
import { createRoot } from 'react-dom/client';
import { api, Form } from './lib.jsx';
import Home from './Home.jsx';
import { Landmark } from 'lucide-react';
import './style.css';

function Welcome({ onLogin }) {
  const [message, setMessage] = useState('');
  const call = async (path, body, then) => {
    try { const r = await api(path, { body }); then(r); return true; }
    catch (e) { setMessage(e.message); return false; }
  };
  return (
    <>
      <p role="alert">{message}</p>
      <Form title="Log in" button="Log in" onSubmit={v => call('/auth/login', v, onLogin)}
        fields={[['username', 'Username'], ['password', 'Password', 'password'], ['code', '2FA or recovery code (if on)']]} />
      <Form title="Open a profile" button="Register" onSubmit={v => call('/auth/register', v, () => setMessage('Registered. Now log in.'))}
        fields={[['firstName', 'First name'], ['lastName', 'Last name'], ['username', 'Username'], ['email', 'Email', 'email'], ['phoneNumber', 'Phone'], ['password', 'Password', 'password']]} />
      <Form title="Forgot password" button="Reset" onSubmit={v => call('/auth/reset', v, () => setMessage('Password changed. Now log in.'))}
        fields={[['username', 'Username'], ['code', 'Recovery code'], ['newPassword', 'New password', 'password']]} />
    </>
  );
}

function App() {
  const [user, setUser] = useState(() => JSON.parse(sessionStorage.getItem('user') || 'null'));
  const login = u => { sessionStorage.setItem('user', JSON.stringify(u)); setUser(u); };
  const logout = () => { sessionStorage.removeItem('user'); setUser(null); };
  const staff = user?.roles?.some(r => r !== 'ROLE_CUSTOMER');
  return (
    <>
      {(!user || staff) && <h1 className="logo"><Landmark aria-hidden="true" /> Banking App</h1>}
      {!user ? <Welcome onLogin={login} />
        : staff ? <p>Staff use the <a href="http://localhost:8081/dashboard.html">staff dashboard</a>. <button onClick={logout}>Log out</button></p>
        : <Home user={user} onLogout={logout} />}
    </>
  );
}

createRoot(document.getElementById('root')).render(<App />);
