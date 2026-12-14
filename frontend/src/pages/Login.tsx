import { useState, type FormEvent } from "react";
import { LogIn } from "lucide-react";
import { useAuth } from "../auth";
import { errorMessage } from "../api";
import { Rings } from "../components/ui";

const DEMO = [
  ["admin", "admin123", "Administratrice"],
  ["prof.alami", "prof123", "Enseignant"],
  ["jamila.alahian", "etudiant123", "Étudiante"],
];

export default function Login() {
  const { login } = useAuth();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try { await login(username, password); } catch (err) { setError(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <div className="login">
      <section className="login-art">
        <div style={{ fontWeight: 700, letterSpacing: "0.06em", textTransform: "uppercase", fontSize: 13 }}>FEG · Taroudant</div>
        <div>
          <h1>Gestion des notes et des résultats</h1>
          <p>Matières, saisie des notes, calcul des moyennes et publication des résultats, au même endroit.</p>
        </div>
        <Rings />
      </section>
      <section className="login-form">
        <form onSubmit={submit}>
          <h2>Connexion</h2>
          <p className="muted" style={{ margin: 0 }}>Utilisez vos identifiants universitaires.</p>
          {error && <div className="alert error">{error}</div>}
          <div className="field"><label htmlFor="u">Nom d'utilisateur</label>
            <input id="u" className="input" autoComplete="username" value={username} onChange={(e) => setUsername(e.target.value)} required autoFocus /></div>
          <div className="field"><label htmlFor="p">Mot de passe</label>
            <input id="p" className="input" type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required /></div>
          <button className="btn btn-dark" style={{ justifyContent: "center", height: 48 }} disabled={busy}><LogIn size={18} /> Se connecter</button>
          <div className="demo">
            Comptes de démonstration :
            {DEMO.map(([u, p, r]) => (
              <div key={u}><button type="button" onClick={() => { setUsername(u); setPassword(p); }}>{u}</button> / {p} <span>· {r}</span></div>
            ))}
          </div>
        </form>
      </section>
    </div>
  );
}
