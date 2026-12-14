import { useState } from "react";
import { BarChart3, Pencil, Plus, Trash2 } from "lucide-react";
import { useAuth } from "../auth";
import { anneeCourante, api, errorMessage, fmt, SEMESTRES, type Filiere, type Matiere, type StatsMatiere, type User } from "../api";
import { Confirm, ErrorBox, Field, Loading, Modal, PageHead, useLoad, useToast } from "../components/ui";

type Form = { code: string; intitule: string; coefficient: string; semestre: string; filiereId: string; enseignantId: string };
const EMPTY: Form = { code: "", intitule: "", coefficient: "1", semestre: "S1", filiereId: "", enseignantId: "" };

/** Gestion des matieres (admin) / consultation de ses matieres (enseignant). */
export default function Matieres() {
  const { user } = useAuth();
  const admin = user?.role === "ADMIN";
  const toast = useToast();
  const [filiereId, setFiliereId] = useState("");
  const [semestre, setSemestre] = useState("");
  const refs = useLoad(() => Promise.all([
    api<Filiere[]>("/filieres"),
    admin ? api<User[]>("/users", { query: { role: "ENSEIGNANT" } }) : Promise.resolve([] as User[]),
  ]), []);
  const { data, error, loading, reload } = useLoad(
    () => api<Matiere[]>("/matieres", { query: { filiereId, semestre, enseignantId: admin ? undefined : user?.id } }),
    [filiereId, semestre]);
  const [edit, setEdit] = useState<{ id?: number; form: Form } | null>(null);
  const [del, setDel] = useState<Matiere | null>(null);
  const [stats, setStats] = useState<{ m: Matiere; s: StatsMatiere | null } | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const [filieres, enseignants] = refs.data ?? [[], []];

  const open = (m?: Matiere) => {
    setFormError(null);
    setEdit(m ? { id: m.id, form: { code: m.code, intitule: m.intitule, coefficient: String(m.coefficient), semestre: m.semestre, filiereId: String(m.filiereId), enseignantId: m.enseignantId ? String(m.enseignantId) : "" } }
      : { form: { ...EMPTY, filiereId: filiereId || String(filieres[0]?.id ?? "") } });
  };

  const save = async () => {
    if (!edit) return;
    const f = edit.form;
    const ens = enseignants.find((e) => String(e.id) === f.enseignantId);
    try {
      await api(edit.id ? `/matieres/${edit.id}` : "/matieres", {
        method: edit.id ? "PUT" : "POST",
        body: { code: f.code, intitule: f.intitule, coefficient: Number(f.coefficient), semestre: f.semestre, filiereId: Number(f.filiereId), enseignantId: ens?.id ?? null, enseignantNom: ens?.nomComplet ?? null },
      });
      toast.ok("Matière enregistrée");
      setEdit(null);
      reload();
    } catch (e) { setFormError(errorMessage(e)); }
  };

  const showStats = async (m: Matiere) => {
    setStats({ m, s: null });
    try { setStats({ m, s: await api<StatsMatiere>("/notes/statistiques", { query: { matiereId: m.id, annee: anneeCourante() } }) }); }
    catch (e) { toast.fail(e); setStats(null); }
  };

  const set = (k: keyof Form, v: string) => edit && setEdit({ ...edit, form: { ...edit.form, [k]: v } });

  return (
    <>
      <PageHead title={admin ? "Matières" : "Mes matières"} subtitle={admin ? "Créer, modifier et affecter les matières aux enseignants." : "Matières dont vous assurez l'évaluation."}>
        {admin && <button className="btn btn-dark" onClick={() => open()}><Plus size={18} /> Nouvelle matière</button>}
      </PageHead>
      <div className="filters">
        <Field label="Filière"><select className="select" value={filiereId} onChange={(e) => setFiliereId(e.target.value)}>
          <option value="">Toutes</option>{filieres.map((f) => <option key={f.id} value={f.id}>{f.code} · {f.nom}</option>)}</select></Field>
        <Field label="Semestre"><select className="select" value={semestre} onChange={(e) => setSemestre(e.target.value)}>
          <option value="">Tous</option>{SEMESTRES.map((s) => <option key={s}>{s}</option>)}</select></Field>
      </div>
      <ErrorBox message={error} />
      {loading ? <Loading /> : (
        <div className="card"><div className="table-wrap"><table>
          <thead><tr><th>Code</th><th>Intitulé</th><th>Filière</th><th>Semestre</th><th className="num">Coef.</th><th>Enseignant</th><th /></tr></thead>
          <tbody>
            {data?.map((m) => (
              <tr key={m.id}>
                <td className="mono">{m.code}</td><td><strong>{m.intitule}</strong></td><td><span className="badge primary">{m.filiereCode}</span></td>
                <td>{m.semestre}</td><td className="num">{m.coefficient}</td><td className="muted">{m.enseignantNom ?? "Non affecté"}</td>
                <td><div className="actions" style={{ justifyContent: "flex-end" }}>
                  <button className="btn btn-ghost btn-sm" onClick={() => showStats(m)}><BarChart3 size={15} /> Stats</button>
                  {admin && <button className="btn btn-ghost btn-sm btn-icon" aria-label="Modifier" onClick={() => open(m)}><Pencil size={15} /></button>}
                  {admin && <button className="btn btn-danger btn-sm btn-icon" aria-label="Supprimer" onClick={() => setDel(m)}><Trash2 size={15} /></button>}
                </div></td>
              </tr>
            ))}
            {data?.length === 0 && <tr><td colSpan={7} className="empty">Aucune matière.</td></tr>}
          </tbody>
        </table></div></div>
      )}

      {edit && (
        <Modal title={edit.id ? "Modifier la matière" : "Nouvelle matière"} onClose={() => setEdit(null)}
          footer={<><button className="btn btn-ghost" onClick={() => setEdit(null)}>Annuler</button><button className="btn btn-dark" onClick={save}>Enregistrer</button></>}>
          <ErrorBox message={formError} />
          <div className="form-grid">
            <Field label="Code"><input className="input" value={edit.form.code} onChange={(e) => set("code", e.target.value)} /></Field>
            <Field label="Coefficient"><input className="input" type="number" step="0.5" min="0.5" max="10" value={edit.form.coefficient} onChange={(e) => set("coefficient", e.target.value)} /></Field>
            <Field label="Intitulé" full><input className="input" value={edit.form.intitule} onChange={(e) => set("intitule", e.target.value)} /></Field>
            <Field label="Filière"><select className="select" value={edit.form.filiereId} onChange={(e) => set("filiereId", e.target.value)}>
              {filieres.map((f) => <option key={f.id} value={f.id}>{f.code}</option>)}</select></Field>
            <Field label="Semestre"><select className="select" value={edit.form.semestre} onChange={(e) => set("semestre", e.target.value)}>
              {SEMESTRES.map((s) => <option key={s}>{s}</option>)}</select></Field>
            <Field label="Enseignant responsable" full><select className="select" value={edit.form.enseignantId} onChange={(e) => set("enseignantId", e.target.value)}>
              <option value="">Non affecté (saisie par l'administration)</option>{enseignants.map((u) => <option key={u.id} value={u.id}>{u.nomComplet}</option>)}</select></Field>
          </div>
        </Modal>
      )}
      {del && <Confirm text={`Supprimer la matière ${del.code} ? (refusé si des notes existent)`} onClose={() => setDel(null)}
        onConfirm={async () => { try { await api(`/matieres/${del.id}`, { method: "DELETE" }); toast.ok("Matière supprimée"); reload(); } catch (e) { toast.fail(e); } }} />}
      {stats && (
        <Modal title={`${stats.m.code} · ${anneeCourante()}`} onClose={() => setStats(null)}>
          {!stats.s ? <Loading /> : stats.s.effectifNotes === 0 ? <p className="muted">Aucune note saisie pour cette année.</p> : (
            <div className="grid grid-3">
              {([["Moyenne", fmt(stats.s.moyenne)], ["Min", fmt(stats.s.min)], ["Max", fmt(stats.s.max)], ["Écart-type", fmt(stats.s.ecartType)], ["Notes", stats.s.effectifNotes], ["Réussite", `${stats.s.tauxReussite ?? 0} %`]] as const).map(([l, v]) => (
                <div className="stat" key={l}><span className="label">{l}</span><span className="value">{v}</span></div>
              ))}
            </div>
          )}
        </Modal>
      )}
    </>
  );
}
