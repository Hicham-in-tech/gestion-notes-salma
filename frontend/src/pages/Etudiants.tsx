import { useState } from "react";
import { Pencil, Plus, Search, Trash2 } from "lucide-react";
import { anneeCourante, api, errorMessage, type Etudiant, type Filiere } from "../api";
import { Confirm, ErrorBox, Field, Loading, Modal, PageHead, useLoad, useToast } from "../components/ui";

type Form = { cne: string; nom: string; prenom: string; email: string; dateNaissance: string; filiereId: string; promotion: string; creerCompte: boolean };

export default function Etudiants() {
  const toast = useToast();
  const [filiereId, setFiliereId] = useState("");
  const [q, setQ] = useState("");
  const filieres = useLoad(() => api<Filiere[]>("/filieres"), []);
  const { data, error, loading, reload } = useLoad(() => api<Etudiant[]>("/etudiants", { query: { filiereId, q } }), [filiereId, q]);
  const [edit, setEdit] = useState<{ id?: number; form: Form } | null>(null);
  const [del, setDel] = useState<Etudiant | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const open = (e?: Etudiant) => {
    setFormError(null);
    setEdit(e ? { id: e.id, form: { cne: e.cne, nom: e.nom, prenom: e.prenom, email: e.email ?? "", dateNaissance: e.dateNaissance ?? "", filiereId: String(e.filiereId), promotion: e.promotion ?? "", creerCompte: false } }
      : { form: { cne: "", nom: "", prenom: "", email: "", dateNaissance: "", filiereId: filiereId || String(filieres.data?.[0]?.id ?? ""), promotion: anneeCourante(), creerCompte: true } });
  };
  const set = (k: keyof Form, v: string | boolean) => edit && setEdit({ ...edit, form: { ...edit.form, [k]: v } });

  const save = async () => {
    if (!edit) return;
    const f = edit.form;
    try {
      const res = await api<Etudiant>(edit.id ? `/etudiants/${edit.id}` : "/etudiants", {
        method: edit.id ? "PUT" : "POST",
        body: { ...f, filiereId: Number(f.filiereId), dateNaissance: f.dateNaissance || null, email: f.email || null, promotion: f.promotion || null },
      });
      toast.ok(!edit.id && f.creerCompte ? (res.userId ? `Étudiant créé · compte « ${res.cne.toLowerCase()} » (mot de passe : CNE)` : "Étudiant créé, mais le compte n'a pas pu être créé") : "Étudiant enregistré");
      setEdit(null);
      reload();
    } catch (e) { setFormError(errorMessage(e)); }
  };

  return (
    <>
      <PageHead title="Étudiants" subtitle="Inscriptions par filière. La création peut ouvrir automatiquement un compte étudiant.">
        <button className="btn btn-dark" onClick={() => open()}><Plus size={18} /> Nouvel étudiant</button>
      </PageHead>
      <div className="filters">
        <Field label="Filière"><select className="select" value={filiereId} onChange={(e) => setFiliereId(e.target.value)}>
          <option value="">Toutes</option>{filieres.data?.map((f) => <option key={f.id} value={f.id}>{f.code} · {f.nom}</option>)}</select></Field>
        <Field label="Recherche"><label className="search" style={{ display: "flex", width: 280 }}><Search size={18} />
          <input placeholder="Nom, prénom ou CNE" value={q} onChange={(e) => setQ(e.target.value)} /></label></Field>
      </div>
      <ErrorBox message={error} />
      {loading ? <Loading /> : (
        <div className="card"><div className="table-wrap"><table>
          <thead><tr><th>CNE</th><th>Nom</th><th>Prénom</th><th>Filière</th><th>Promotion</th><th>Compte</th><th /></tr></thead>
          <tbody>
            {data?.map((e) => (
              <tr key={e.id}>
                <td className="mono">{e.cne}</td><td><strong>{e.nom}</strong></td><td>{e.prenom}</td><td><span className="badge primary">{e.filiereCode}</span></td>
                <td>{e.promotion ?? "—"}</td><td>{e.userId ? <span className="badge success">Actif</span> : <span className="badge neutral">Aucun</span>}</td>
                <td><div className="actions" style={{ justifyContent: "flex-end" }}>
                  <button className="btn btn-ghost btn-sm btn-icon" aria-label="Modifier" onClick={() => open(e)}><Pencil size={15} /></button>
                  <button className="btn btn-danger btn-sm btn-icon" aria-label="Supprimer" onClick={() => setDel(e)}><Trash2 size={15} /></button>
                </div></td>
              </tr>
            ))}
            {data?.length === 0 && <tr><td colSpan={7} className="empty">Aucun étudiant.</td></tr>}
          </tbody>
        </table></div></div>
      )}
      {edit && (
        <Modal title={edit.id ? "Modifier l'étudiant" : "Nouvel étudiant"} onClose={() => setEdit(null)}
          footer={<><button className="btn btn-ghost" onClick={() => setEdit(null)}>Annuler</button><button className="btn btn-dark" onClick={save}>Enregistrer</button></>}>
          <ErrorBox message={formError} />
          <div className="form-grid">
            <Field label="CNE"><input className="input" value={edit.form.cne} onChange={(e) => set("cne", e.target.value)} /></Field>
            <Field label="Filière"><select className="select" value={edit.form.filiereId} onChange={(e) => set("filiereId", e.target.value)}>
              {filieres.data?.map((f) => <option key={f.id} value={f.id}>{f.code}</option>)}</select></Field>
            <Field label="Nom"><input className="input" value={edit.form.nom} onChange={(e) => set("nom", e.target.value)} /></Field>
            <Field label="Prénom"><input className="input" value={edit.form.prenom} onChange={(e) => set("prenom", e.target.value)} /></Field>
            <Field label="E-mail"><input className="input" type="email" value={edit.form.email} onChange={(e) => set("email", e.target.value)} /></Field>
            <Field label="Date de naissance"><input className="input" type="date" value={edit.form.dateNaissance} onChange={(e) => set("dateNaissance", e.target.value)} /></Field>
            <Field label="Promotion"><input className="input" placeholder="2025/2026" value={edit.form.promotion} onChange={(e) => set("promotion", e.target.value)} /></Field>
            {!edit.id && <label className="checkbox full"><input type="checkbox" checked={edit.form.creerCompte} onChange={(e) => set("creerCompte", e.target.checked)} /> Créer le compte de connexion (identifiant et mot de passe = CNE)</label>}
          </div>
        </Modal>
      )}
      {del && <Confirm text={`Supprimer ${del.prenom} ${del.nom} et son compte ? (refusé si des notes existent)`} onClose={() => setDel(null)}
        onConfirm={async () => { try { await api(`/etudiants/${del.id}`, { method: "DELETE" }); toast.ok("Étudiant supprimé"); reload(); } catch (e) { toast.fail(e); } }} />}
    </>
  );
}
