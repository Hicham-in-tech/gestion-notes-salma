import { useEffect, useMemo, useState } from "react";
import { History, Lock, RotateCcw, Save } from "lucide-react";
import { useAuth } from "../auth";
import { anneeCourante, anneesDisponibles, api, fmt, type Etudiant, type Historique, type Matiere, type Note } from "../api";
import { ErrorBox, Field, Loading, Modal, PageHead, useLoad, useToast } from "../components/ui";

type Champ = "noteControle" | "noteExamen" | "noteRattrapage";
type Ligne = Record<Champ, string>;
const CHAMPS: [Champ, string][] = [["noteControle", "Contrôle"], ["noteExamen", "Examen"], ["noteRattrapage", "Rattrapage"]];

const toStr = (n: number | null | undefined) => (n === null || n === undefined ? "" : String(n));
const parse = (s: string): number | null => (s.trim() === "" ? null : Number(s.replace(",", ".")));
const invalide = (s: string) => { const v = parse(s); return v !== null && (Number.isNaN(v) || v < 0 || v > 20); };

export default function SaisieNotes() {
  const { user } = useAuth();
  const toast = useToast();
  const admin = user?.role === "ADMIN";
  const [matiereId, setMatiereId] = useState("");
  const [annee, setAnnee] = useState(anneeCourante());
  const [lignes, setLignes] = useState<Record<number, Ligne>>({});
  const [motif, setMotif] = useState<string | null>(null);
  const [histo, setHisto] = useState<{ e: Etudiant; items: Historique[] | null } | null>(null);
  const [saving, setSaving] = useState(false);

  const refs = useLoad(() => Promise.all([
    api<Matiere[]>("/matieres", { query: admin ? {} : { enseignantId: user?.id } }),
    api<{ poidsControle: number }>("/notes/regle-calcul"),
  ]), []);
  const matieres = refs.data?.[0] ?? [];
  const poids = refs.data?.[1]?.poidsControle ?? 0.4;
  const matiere = matieres.find((m) => String(m.id) === matiereId);

  useEffect(() => { if (!matiereId && matieres.length) setMatiereId(String(matieres[0].id)); }, [matieres, matiereId]);

  const grid = useLoad(async () => {
    if (!matiere) return null;
    const [etudiants, notes] = await Promise.all([
      api<Etudiant[]>("/etudiants", { query: { filiereId: matiere.filiereId } }),
      api<Note[]>("/notes", { query: { matiereId: matiere.id, annee } }),
    ]);
    return { etudiants, notes: new Map(notes.map((n) => [n.etudiantId, n])) };
  }, [matiere?.id, annee]);

  const initial = useMemo(() => {
    const map: Record<number, Ligne> = {};
    grid.data?.etudiants.forEach((e) => {
      const n = grid.data!.notes.get(e.id);
      map[e.id] = { noteControle: toStr(n?.noteControle), noteExamen: toStr(n?.noteExamen), noteRattrapage: toStr(n?.noteRattrapage) };
    });
    return map;
  }, [grid.data]);
  useEffect(() => setLignes(initial), [initial]);

  const dirtyIds = Object.keys(lignes).map(Number).filter((id) => CHAMPS.some(([c]) => parse(lignes[id][c]) !== parse(initial[id]?.[c] ?? "")));
  const hasInvalid = Object.values(lignes).some((l) => CHAMPS.some(([c]) => invalide(l[c])));
  const modifiesExistantes = dirtyIds.some((id) => grid.data?.notes.has(id));
  const verrouille = [...(grid.data?.notes.values() ?? [])].some((n) => n.verrouille);

  const finale = (l: Ligne) => {
    const cc = parse(l.noteControle), ex = parse(l.noteExamen), ra = parse(l.noteRattrapage);
    let normale: number | null = null;
    if (ex !== null) normale = cc === null ? ex : cc * poids + ex * (1 - poids);
    const f = ra !== null ? Math.max(normale ?? 0, ra) : normale;
    return f === null || Number.isNaN(f) ? null : Math.round(f * 100) / 100;
  };

  const enregistrer = async (m?: string) => {
    if (!matiere) return;
    setSaving(true);
    try {
      const res = await api<{ crees: number; modifies: number }>("/notes/saisie-groupee", {
        method: "POST",
        body: { matiereId: matiere.id, anneeUniversitaire: annee, motif: m, notes: dirtyIds.map((id) => ({ etudiantId: id, noteControle: parse(lignes[id].noteControle), noteExamen: parse(lignes[id].noteExamen), noteRattrapage: parse(lignes[id].noteRattrapage) })) },
      });
      toast.ok(`${res.crees} note(s) créée(s), ${res.modifies} modifiée(s)`);
      setMotif(null);
      grid.reload();
    } catch (e) { toast.fail(e); } finally { setSaving(false); }
  };

  const ouvrirHisto = async (e: Etudiant) => {
    const n = grid.data?.notes.get(e.id);
    if (!n) return;
    setHisto({ e, items: null });
    try { setHisto({ e, items: await api<Historique[]>(`/notes/${n.id}/historique`) }); } catch (err) { toast.fail(err); setHisto(null); }
  };

  return (
    <>
      <PageHead title="Saisie des notes" subtitle={`Note finale = max(Contrôle × ${poids} + Examen × ${(1 - poids).toFixed(1)}, Rattrapage). Notes sur 20.`}>
        <button className="btn btn-ghost" disabled={!dirtyIds.length} onClick={() => setLignes(initial)}><RotateCcw size={16} /> Annuler</button>
        <button className="btn btn-dark" disabled={!dirtyIds.length || hasInvalid || saving || verrouille}
          onClick={() => (modifiesExistantes ? setMotif("") : enregistrer())}><Save size={16} /> Enregistrer ({dirtyIds.length})</button>
      </PageHead>
      <ErrorBox message={refs.error} />
      <div className="filters">
        <Field label="Matière"><select className="select" style={{ minWidth: 320 }} value={matiereId} onChange={(e) => setMatiereId(e.target.value)}>
          {matieres.map((m) => <option key={m.id} value={m.id}>{m.filiereCode} · {m.semestre} · {m.code} — {m.intitule}</option>)}</select></Field>
        <Field label="Année universitaire"><select className="select" value={annee} onChange={(e) => setAnnee(e.target.value)}>
          {anneesDisponibles().map((a) => <option key={a}>{a}</option>)}</select></Field>
        {matiere && <div className="muted" style={{ paddingBottom: 10 }}>Coefficient {matiere.coefficient} · {matiere.enseignantNom ?? "sans enseignant"}</div>}
      </div>
      {!refs.loading && matieres.length === 0 && <div className="alert info">Aucune matière ne vous est affectée.</div>}
      {verrouille && <div className="alert warn"><Lock size={14} style={{ verticalAlign: -2 }} /> Résultats publiés : les notes de cette session sont verrouillées. L'administration doit dépublier pour autoriser une correction.</div>}
      {hasInvalid && <div className="alert error">Certaines valeurs sont invalides (attendu : nombre entre 0 et 20).</div>}
      <ErrorBox message={grid.error} />
      {grid.loading ? <Loading /> : grid.data && (
        <div className="card"><div className="table-wrap"><table>
          <thead><tr><th>CNE</th><th>Étudiant</th>{CHAMPS.map(([, l]) => <th key={l} className="num">{l}</th>)}<th className="num">Finale</th><th /></tr></thead>
          <tbody>
            {grid.data.etudiants.map((e) => {
              const l = lignes[e.id];
              if (!l) return null;
              const f = finale(l);
              const existante = grid.data!.notes.get(e.id);
              return (
                <tr key={e.id}>
                  <td className="mono">{e.cne}</td><td><strong>{e.nom}</strong> {e.prenom}</td>
                  {CHAMPS.map(([c, label]) => (
                    <td key={c} className="num">
                      <input aria-label={`${label} ${e.nom}`} inputMode="decimal" disabled={verrouille}
                        className={"note-input" + (invalide(l[c]) ? " invalid" : parse(l[c]) !== parse(initial[e.id]?.[c] ?? "") ? " dirty" : "")}
                        value={l[c]} onChange={(ev) => setLignes({ ...lignes, [e.id]: { ...l, [c]: ev.target.value } })} />
                    </td>
                  ))}
                  <td className="num"><strong style={{ color: f !== null && f < 10 ? "var(--danger)" : undefined }}>{fmt(f)}</strong></td>
                  <td>{existante && <button className="btn btn-ghost btn-sm btn-icon" aria-label="Historique" title="Historique des modifications" onClick={() => ouvrirHisto(e)}><History size={15} /></button>}</td>
                </tr>
              );
            })}
            {grid.data.etudiants.length === 0 && <tr><td colSpan={7} className="empty">Aucun étudiant inscrit dans cette filière.</td></tr>}
          </tbody>
        </table></div></div>
      )}

      {motif !== null && (
        <Modal title="Motif de modification" onClose={() => setMotif(null)}
          footer={<><button className="btn btn-ghost" onClick={() => setMotif(null)}>Annuler</button><button className="btn btn-dark" disabled={!motif.trim() || saving} onClick={() => enregistrer(motif.trim())}>Confirmer</button></>}>
          <p className="muted">Des notes déjà enregistrées vont être modifiées. Le motif est conservé dans l'historique.</p>
          <textarea className="input" autoFocus value={motif} onChange={(e) => setMotif(e.target.value)} placeholder="Ex. : erreur de report, double correction…" />
        </Modal>
      )}
      {histo && (
        <Modal title={`Historique · ${histo.e.nom} ${histo.e.prenom}`} wide onClose={() => setHisto(null)}>
          {!histo.items ? <Loading /> : histo.items.length === 0 ? <p className="muted">Aucune modification depuis la saisie initiale.</p> : (
            <div className="table-wrap"><table>
              <thead><tr><th>Date</th><th>Avant</th><th>Après</th><th>Motif</th><th>Par</th></tr></thead>
              <tbody>{histo.items.map((h) => (
                <tr key={h.id}><td>{new Date(h.dateModification).toLocaleString("fr-FR")}</td><td className="mono">{h.anciennesValeurs}</td><td className="mono">{h.nouvellesValeurs}</td><td>{h.motif}</td><td>{h.modifiePar}</td></tr>
              ))}</tbody>
            </table></div>
          )}
        </Modal>
      )}
    </>
  );
}
