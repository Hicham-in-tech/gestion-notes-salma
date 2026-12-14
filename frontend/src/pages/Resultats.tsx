import { useEffect, useState } from "react";
import { Calculator, Eye, EyeOff, Send } from "lucide-react";
import { useAuth } from "../auth";
import { anneeCourante, anneesDisponibles, api, fmt, SEMESTRES, type Filiere, type Resultat, type StatsResultats } from "../api";
import { Confirm, DecisionBadge, ErrorBox, Field, LigneBadge, Loading, Modal, PageHead, useLoad, useToast } from "../components/ui";

export default function Resultats() {
  const { user } = useAuth();
  const admin = user?.role === "ADMIN";
  const toast = useToast();
  const filieres = useLoad(() => api<Filiere[]>("/filieres"), []);
  const [filiereId, setFiliereId] = useState("");
  const [semestre, setSemestre] = useState("S1");
  const [annee, setAnnee] = useState(anneeCourante());
  const [detail, setDetail] = useState<Resultat | null>(null);
  const [confirm, setConfirm] = useState<null | "publier" | "depublier" | "forcer">(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => { if (!filiereId && filieres.data?.length) setFiliereId(String(filieres.data[0].id)); }, [filieres.data, filiereId]);

  const data = useLoad(async () => {
    if (!filiereId) return null;
    const query = { filiereId, semestre, annee };
    const [liste, stats] = await Promise.all([
      api<Resultat[]>("/resultats", { query }),
      api<StatsResultats>("/resultats/statistiques", { query }),
    ]);
    return { liste, stats };
  }, [filiereId, semestre, annee]);

  const session = { filiereId: Number(filiereId), semestre, anneeUniversitaire: annee };
  const run = async (op: string, body: object) => {
    setBusy(true);
    try {
      const res = await api<{ message: string }>(`/resultats/${op}`, { method: "POST", body });
      toast.ok(res.message);
      data.reload();
    } catch (e) {
      toast.fail(e);
      throw e;
    } finally { setBusy(false); }
  };

  const stats = data.data?.stats;
  const liste = data.data?.liste ?? [];
  const publie = stats?.statut === "PUBLIE";

  return (
    <>
      <PageHead title="Résultats" subtitle="Calcul des moyennes pondérées, délibération et publication aux étudiants.">
        {admin && <>
          <button className="btn btn-ghost" disabled={busy || publie || !filiereId} onClick={() => run("calculer", session).catch(() => {})}><Calculator size={16} /> {liste.length ? "Recalculer" : "Calculer"}</button>
          {publie
            ? <button className="btn btn-ghost" disabled={busy} onClick={() => setConfirm("depublier")}><EyeOff size={16} /> Dépublier</button>
            : <button className="btn btn-primary" disabled={busy || !liste.length} onClick={() => setConfirm(stats && stats.incomplets > 0 ? "forcer" : "publier")}><Send size={16} /> Publier</button>}
        </>}
      </PageHead>
      <div className="filters">
        <Field label="Filière"><select className="select" value={filiereId} onChange={(e) => setFiliereId(e.target.value)}>
          {filieres.data?.map((f) => <option key={f.id} value={f.id}>{f.code} · {f.nom}</option>)}</select></Field>
        <Field label="Semestre"><select className="select" value={semestre} onChange={(e) => setSemestre(e.target.value)}>{SEMESTRES.map((s) => <option key={s}>{s}</option>)}</select></Field>
        <Field label="Année"><select className="select" value={annee} onChange={(e) => setAnnee(e.target.value)}>{anneesDisponibles().map((a) => <option key={a}>{a}</option>)}</select></Field>
        {stats?.statut && <div style={{ paddingBottom: 10 }}>{publie ? <span className="badge success"><Eye size={12} /> Publiés</span> : <span className="badge warning">Brouillon (non visible par les étudiants)</span>}</div>}
      </div>
      <ErrorBox message={data.error} />
      {data.loading ? <Loading /> : (
        <>
          {stats && stats.effectif > 0 && (
            <div className="grid grid-4" style={{ marginBottom: 18 }}>
              <div className="card stat"><span className="label">Moyenne de la promotion</span><span className="value">{fmt(stats.moyenneGenerale)}</span><span className="hint">min {fmt(stats.plusFaible)} · max {fmt(stats.meilleure)}</span></div>
              <div className="card stat"><span className="label">Taux de réussite</span><span className="value">{stats.tauxReussite ?? 0} %</span><div className="bar"><span style={{ width: `${stats.tauxReussite ?? 0}%` }} /></div></div>
              <div className="card stat"><span className="label">Décisions</span><span className="hint" style={{ fontSize: 14, lineHeight: 1.8 }}>
                <span className="badge success">{stats.admis} admis</span> <span className="badge warning">{stats.rattrapage} ratt.</span><br />
                <span className="badge danger">{stats.ajournes} ajournés</span> <span className="badge neutral">{stats.incomplets} incompl.</span></span></div>
              <div className="card stat"><span className="label">Mentions</span><span className="hint" style={{ lineHeight: 1.7 }}>
                {Object.entries(stats.mentions).map(([m, n]) => <div key={m}>{m} : <strong>{n}</strong></div>)}</span></div>
            </div>
          )}
          <div className="card">
            {liste.length === 0 ? (
              <div className="empty">Aucun résultat pour cette session.{admin && " Saisissez les notes puis cliquez sur « Calculer »."}</div>
            ) : (
              <div className="table-wrap"><table>
                <thead><tr><th className="num">Rang</th><th>CNE</th><th>Étudiant</th><th className="num">Moyenne</th><th>Mention</th><th>Décision</th><th /></tr></thead>
                <tbody>{liste.map((r) => (
                  <tr key={r.id}>
                    <td className="num">{r.rang ?? "—"}</td><td className="mono">{r.cne}</td><td><strong>{r.etudiantNom}</strong></td>
                    <td className="num"><strong>{fmt(r.moyenne)}</strong></td><td>{r.mention ?? "—"}</td><td><DecisionBadge d={r.decision} /></td>
                    <td><button className="btn btn-ghost btn-sm" onClick={() => setDetail(r)}>Détail</button></td>
                  </tr>
                ))}</tbody>
              </table></div>
            )}
          </div>
        </>
      )}
      {detail && <DetailModal r={detail} onClose={() => setDetail(null)} />}
      {confirm === "publier" && <Confirm text="Publier les résultats ? Les étudiants pourront les consulter et les notes seront verrouillées." onClose={() => setConfirm(null)} onConfirm={() => run("publier", session).catch(() => {})} />}
      {confirm === "forcer" && <Confirm text={`${stats?.incomplets} résultat(s) sont incomplets (notes manquantes). Publier quand même ?`} onClose={() => setConfirm(null)} onConfirm={() => run("publier", { ...session, force: true }).catch(() => {})} />}
      {confirm === "depublier" && <Confirm text="Dépublier ? Les étudiants ne verront plus ces résultats et les notes seront à nouveau modifiables." onClose={() => setConfirm(null)} onConfirm={() => run("depublier", session).catch(() => {})} />}
    </>
  );
}

export function DetailModal({ r, onClose }: { r: Resultat; onClose: () => void }) {
  return (
    <Modal title={`${r.etudiantNom} · ${r.semestre} ${r.anneeUniversitaire}`} wide onClose={onClose}>
      <ResultatDetail r={r} />
    </Modal>
  );
}

export function ResultatDetail({ r }: { r: Resultat }) {
  return (
    <>
      <div className="row" style={{ marginBottom: 16 }}>
        <DecisionBadge d={r.decision} />
        <span>Moyenne <strong>{fmt(r.moyenne)}</strong> / 20</span>
        {r.mention && <span className="badge primary">Mention {r.mention}</span>}
        {r.rang && <span className="muted">Rang {r.rang}</span>}
      </div>
      <div className="table-wrap"><table>
        <thead><tr><th>Code</th><th>Matière</th><th className="num">Coef.</th><th className="num">Note</th><th>Statut</th></tr></thead>
        <tbody>{r.lignes.map((l) => (
          <tr key={l.matiereId}><td className="mono">{l.matiereCode}</td><td>{l.intitule}</td><td className="num">{l.coefficient}</td><td className="num"><strong>{fmt(l.noteFinale)}</strong></td><td><LigneBadge s={l.statut} /></td></tr>
        ))}</tbody>
      </table></div>
    </>
  );
}

