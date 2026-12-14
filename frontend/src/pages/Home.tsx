import { useNavigate } from "react-router-dom";
import { BarChart3, BookOpen, Check, ChevronRight, ClipboardEdit, GraduationCap, Layers, Trophy, UserRound, Users } from "lucide-react";
import { useAuth } from "../auth";
import { anneeCourante, api, fmt, type Etudiant, type Filiere, type Matiere, type Resultat, type User } from "../api";
import { DecisionBadge, Gauge, Loading, Rings, useLoad } from "../components/ui";

type TileDef = { label: string; to: string; icon: typeof BookOpen };

function Tiles({ tiles, cols = 4 }: { tiles: TileDef[]; cols?: number }) {
  const nav = useNavigate();
  return (
    <div className="grid grid-4" style={cols !== 4 ? { gridTemplateColumns: `repeat(${cols}, 1fr)` } : undefined}>
      {tiles.map((t, i) => (
        <div key={t.to} className={"tile" + (i === 0 ? " dark" : "")} onClick={() => nav(t.to)} role="link" tabIndex={0}
          onKeyDown={(e) => e.key === "Enter" && nav(t.to)}>
          <t.icon size={30} strokeWidth={1.7} />
          <div className="tile-foot">{t.label} <ChevronRight size={20} /></div>
        </div>
      ))}
    </div>
  );
}

function Greeting({ name, annee }: { name: string; annee: string }) {
  return (
    <div className="page-head">
      <div>
        <h1>Bonjour, {name.toUpperCase()}</h1>
        <p>Retrouvez votre parcours et vos démarches en un seul endroit.</p>
      </div>
      <div className="btn btn-ghost" style={{ height: 48, padding: "0 30px", fontWeight: 700, fontSize: 17 }}>{annee}</div>
    </div>
  );
}

export default function Home() {
  const { user } = useAuth();
  if (!user) return null;
  if (user.role === "ETUDIANT") return <StudentHome user={user} />;
  return <StaffHome user={user} />;
}

function StudentHome({ user }: { user: User }) {
  const nav = useNavigate();
  const { data, loading } = useLoad(() => Promise.all([
    api<Etudiant>("/etudiants/me").catch(() => null),
    api<Resultat[]>("/resultats/me"),
  ]), []);
  if (loading || !data) return <Loading />;
  const [etudiant, resultats] = data;
  const dernier = resultats[0];

  return (
    <>
      <Greeting name={user.nomComplet} annee={etudiant?.promotion ?? anneeCourante()} />
      <div className="grid grid-hero">
        <div className="hero">
          <div className="eyebrow">Mon parcours</div>
          <h2>{etudiant?.filiereNom ?? "Mon cursus"}</h2>
          <p>FEG · Promotion {etudiant?.promotion ?? anneeCourante()}</p>
          <div><button className="btn btn-light" onClick={() => nav("/profil")}><Check size={18} /> Espace étudiant</button></div>
          <Rings />
        </div>
        <div className="dark-card">
          <h2>Votre semestre</h2>
          <div className="split">
            <Gauge value={dernier?.moyenne ?? null} label={dernier ? `Moyenne ${dernier.semestre} · ${dernier.anneeUniversitaire}` : "Aucun résultat publié"} />
            <div className="links">
              <a onClick={() => nav("/mes-resultats")} style={{ cursor: "pointer" }}><Check size={18} /> {dernier ? <>Décision : {dernier.decision === "ADMIS" ? "Admis" : dernier.decision.toLowerCase()}</> : "Résultats à consulter"}</a>
              <a onClick={() => nav("/mes-resultats")} style={{ cursor: "pointer" }}><GraduationCap size={18} /> Voir mes notes</a>
            </div>
          </div>
        </div>
      </div>

      <div className="grid grid-main" style={{ marginTop: 18 }}>
        <div>
          <h2 className="section-title" style={{ marginTop: 18 }}>Vos essentiels</h2>
          <Tiles cols={2} tiles={[{ label: "Résultats", to: "/mes-resultats", icon: BarChart3 }, { label: "Mon profil", to: "/profil", icon: UserRound }]} />
        </div>
        <div className="lavender" style={{ marginTop: 18 }}>
          <h2>{resultats.length} résultat{resultats.length > 1 ? "s" : ""} publié{resultats.length > 1 ? "s" : ""}</h2>
          <p>{dernier ? <>Dernière publication : {dernier.semestre} {dernier.anneeUniversitaire} {dernier.mention ? `· mention ${dernier.mention}` : ""}</> : "Vos résultats apparaîtront ici dès leur publication."}</p>
          <div><button className="btn btn-dark" onClick={() => nav("/mes-resultats")}>Consulter mes résultats →</button></div>
        </div>
      </div>
    </>
  );
}

function StaffHome({ user }: { user: User }) {
  const admin = user.role === "ADMIN";
  const nav = useNavigate();
  const annee = anneeCourante();
  const { data, loading } = useLoad(() => Promise.all([
    api<Filiere[]>("/filieres"),
    api<Matiere[]>("/matieres", { query: admin ? {} : { enseignantId: user.id } }),
    admin ? api<Etudiant[]>("/etudiants") : Promise.resolve([] as Etudiant[]),
    api<Resultat[]>("/resultats", { query: { annee } }),
  ]), [user.id]);
  if (loading || !data) return <Loading />;
  const [filieres, matieres, etudiants, resultats] = data;
  const moyennes = resultats.map((r) => r.moyenne).filter((m): m is number => m !== null);
  const moyenne = moyennes.length ? moyennes.reduce((a, b) => a + b, 0) / moyennes.length : null;
  const admis = resultats.filter((r) => r.decision === "ADMIS").length;
  const publies = resultats.filter((r) => r.statut === "PUBLIE").length;

  const tiles: TileDef[] = admin
    ? [{ label: "Saisie des notes", to: "/notes", icon: ClipboardEdit }, { label: "Matières", to: "/matieres", icon: BookOpen },
      { label: "Résultats", to: "/resultats", icon: BarChart3 }, { label: "Étudiants", to: "/etudiants", icon: GraduationCap }]
    : [{ label: "Saisie des notes", to: "/notes", icon: ClipboardEdit }, { label: "Mes matières", to: "/matieres", icon: BookOpen },
      { label: "Résultats", to: "/resultats", icon: BarChart3 }];

  return (
    <>
      <Greeting name={user.nomComplet} annee={annee} />
      <div className="grid grid-hero">
        <div className="hero">
          <div className="eyebrow">{admin ? "Administration" : "Espace enseignant"}</div>
          <h2>{admin ? "Notes et résultats de la faculté" : `${matieres.length} matière${matieres.length > 1 ? "s" : ""} à évaluer`}</h2>
          <p>{admin ? `${filieres.length} filières · ${matieres.length} matières · ${etudiants.length} étudiants` : matieres.map((m) => m.code).join(" · ") || "Aucune matière assignée"}</p>
          <div><button className="btn btn-light" onClick={() => nav("/notes")}><Check size={18} /> Saisir des notes</button></div>
          <Rings />
        </div>
        <div className="dark-card">
          <h2>Année {annee}</h2>
          <div className="split">
            <Gauge value={moyenne} label="Moyenne générale" />
            <div className="links">
              <div><Trophy size={18} /> {moyennes.length ? `${Math.round((100 * admis) / moyennes.length)} % d'admis` : "Aucun résultat calculé"}</div>
              <div><Check size={18} /> {publies} / {resultats.length} publiés</div>
            </div>
          </div>
        </div>
      </div>

      <h2 className="section-title">Vos essentiels</h2>
      <Tiles tiles={tiles} />

      {admin && (
        <>
          <h2 className="section-title">Vue d'ensemble</h2>
          <div className="grid grid-4">
            {([["Filières", filieres.length, Layers], ["Matières", matieres.length, BookOpen], ["Étudiants", etudiants.length, Users], ["Résultats calculés", resultats.length, BarChart3]] as const).map(([l, v, I]) => (
              <div className="card stat" key={l}><span className="label"><I size={14} style={{ verticalAlign: -2 }} /> {l}</span><span className="value">{v}</span></div>
            ))}
          </div>
        </>
      )}

      {resultats.length > 0 && (
        <div className="card" style={{ marginTop: 24 }}>
          <div className="card-head"><h2>Meilleures moyennes {annee}</h2><button className="btn btn-ghost btn-sm" onClick={() => nav("/resultats")}>Tout voir</button></div>
          <div className="table-wrap"><table>
            <thead><tr><th>Rang</th><th>Étudiant</th><th>Filière</th><th>Semestre</th><th className="num">Moyenne</th><th>Décision</th></tr></thead>
            <tbody>
              {[...resultats].filter((r) => r.moyenne !== null).sort((a, b) => (b.moyenne ?? 0) - (a.moyenne ?? 0)).slice(0, 5).map((r) => (
                <tr key={r.id}><td>{r.rang ?? "—"}</td><td>{r.etudiantNom}</td><td>{r.filiereCode}</td><td>{r.semestre}</td><td className="num"><strong>{fmt(r.moyenne)}</strong></td><td><DecisionBadge d={r.decision} /></td></tr>
              ))}
            </tbody>
          </table></div>
        </div>
      )}
    </>
  );
}
