import { useState } from "react";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { api, errorMessage, type Filiere } from "../api";
import { Confirm, ErrorBox, Field, Loading, Modal, PageHead, useLoad, useToast } from "../components/ui";

const EMPTY = { code: "", nom: "", departement: "" };

export default function Filieres() {
  const toast = useToast();
  const { data, error, loading, reload } = useLoad(() => api<Filiere[]>("/filieres"), []);
  const [edit, setEdit] = useState<{ id?: number; form: typeof EMPTY } | null>(null);
  const [del, setDel] = useState<Filiere | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const save = async () => {
    if (!edit) return;
    try {
      await api(edit.id ? `/filieres/${edit.id}` : "/filieres", { method: edit.id ? "PUT" : "POST", body: edit.form });
      toast.ok("Filière enregistrée");
      setEdit(null);
      reload();
    } catch (e) { setFormError(errorMessage(e)); }
  };

  return (
    <>
      <PageHead title="Filières" subtitle="Les filières regroupent les matières et les étudiants.">
        <button className="btn btn-dark" onClick={() => { setFormError(null); setEdit({ form: { ...EMPTY } }); }}><Plus size={18} /> Nouvelle filière</button>
      </PageHead>
      <ErrorBox message={error} />
      {loading ? <Loading /> : (
        <div className="card"><div className="table-wrap"><table>
          <thead><tr><th>Code</th><th>Nom</th><th>Département</th><th /></tr></thead>
          <tbody>
            {data?.map((f) => (
              <tr key={f.id}>
                <td><span className="badge primary">{f.code}</span></td><td><strong>{f.nom}</strong></td><td className="muted">{f.departement ?? "—"}</td>
                <td><div className="actions" style={{ justifyContent: "flex-end" }}>
                  <button className="btn btn-ghost btn-sm btn-icon" aria-label="Modifier" onClick={() => { setFormError(null); setEdit({ id: f.id, form: { code: f.code, nom: f.nom, departement: f.departement ?? "" } }); }}><Pencil size={15} /></button>
                  <button className="btn btn-danger btn-sm btn-icon" aria-label="Supprimer" onClick={() => setDel(f)}><Trash2 size={15} /></button>
                </div></td>
              </tr>
            ))}
            {data?.length === 0 && <tr><td colSpan={4} className="empty">Aucune filière.</td></tr>}
          </tbody>
        </table></div></div>
      )}
      {edit && (
        <Modal title={edit.id ? "Modifier la filière" : "Nouvelle filière"} onClose={() => setEdit(null)}
          footer={<><button className="btn btn-ghost" onClick={() => setEdit(null)}>Annuler</button><button className="btn btn-dark" onClick={save}>Enregistrer</button></>}>
          <ErrorBox message={formError} />
          <div className="form-grid">
            <Field label="Code"><input className="input" value={edit.form.code} onChange={(e) => setEdit({ ...edit, form: { ...edit.form, code: e.target.value } })} /></Field>
            <Field label="Département"><input className="input" value={edit.form.departement} onChange={(e) => setEdit({ ...edit, form: { ...edit.form, departement: e.target.value } })} /></Field>
            <Field label="Nom" full><input className="input" value={edit.form.nom} onChange={(e) => setEdit({ ...edit, form: { ...edit.form, nom: e.target.value } })} /></Field>
          </div>
        </Modal>
      )}
      {del && <Confirm text={`Supprimer la filière ${del.code} ?`} onClose={() => setDel(null)}
        onConfirm={async () => { try { await api(`/filieres/${del.id}`, { method: "DELETE" }); toast.ok("Filière supprimée"); reload(); } catch (e) { toast.fail(e); } }} />}
    </>
  );
}
