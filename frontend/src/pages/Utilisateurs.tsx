import { useState } from "react";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { useAuth } from "../auth";
import { api, errorMessage, type Role, type User } from "../api";
import { Confirm, ErrorBox, Field, Loading, Modal, PageHead, useLoad, useToast } from "../components/ui";

type Form = { username: string; email: string; nomComplet: string; password: string; role: Role; etudiantId: string; actif: boolean };
const ROLES: Role[] = ["ADMIN", "ENSEIGNANT", "ETUDIANT"];
const TONE: Record<Role, string> = { ADMIN: "danger", ENSEIGNANT: "primary", ETUDIANT: "neutral" };

export default function Utilisateurs() {
  const { user: me } = useAuth();
  const toast = useToast();
  const [role, setRole] = useState("");
  const { data, error, loading, reload } = useLoad(() => api<User[]>("/users", { query: { role } }), [role]);
  const [edit, setEdit] = useState<{ id?: number; form: Form } | null>(null);
  const [del, setDel] = useState<User | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const open = (u?: User) => {
    setFormError(null);
    setEdit(u ? { id: u.id, form: { username: u.username, email: u.email ?? "", nomComplet: u.nomComplet, password: "", role: u.role, etudiantId: u.etudiantId ? String(u.etudiantId) : "", actif: u.actif } }
      : { form: { username: "", email: "", nomComplet: "", password: "", role: "ENSEIGNANT", etudiantId: "", actif: true } });
  };
  const set = (k: keyof Form, v: string | boolean) => edit && setEdit({ ...edit, form: { ...edit.form, [k]: v } });

  const save = async () => {
    if (!edit) return;
    const f = edit.form;
    try {
      await api(edit.id ? `/users/${edit.id}` : "/users", {
        method: edit.id ? "PUT" : "POST",
        body: { ...f, email: f.email || null, password: f.password || null, etudiantId: f.etudiantId ? Number(f.etudiantId) : null },
      });
      toast.ok("Utilisateur enregistré");
      setEdit(null);
      reload();
    } catch (e) { setFormError(errorMessage(e)); }
  };

  return (
    <>
      <PageHead title="Utilisateurs" subtitle="Comptes et rôles : administrateur, enseignant, étudiant.">
        <button className="btn btn-dark" onClick={() => open()}><Plus size={18} /> Nouvel utilisateur</button>
      </PageHead>
      <div className="filters">
        <Field label="Rôle"><select className="select" value={role} onChange={(e) => setRole(e.target.value)}>
          <option value="">Tous</option>{ROLES.map((r) => <option key={r}>{r}</option>)}</select></Field>
      </div>
      <ErrorBox message={error} />
      {loading ? <Loading /> : (
        <div className="card"><div className="table-wrap"><table>
          <thead><tr><th>Nom</th><th>Identifiant</th><th>E-mail</th><th>Rôle</th><th>Statut</th><th /></tr></thead>
          <tbody>
            {data?.map((u) => (
              <tr key={u.id}>
                <td><strong>{u.nomComplet}</strong></td><td className="mono">{u.username}</td><td className="muted">{u.email ?? "—"}</td>
                <td><span className={"badge " + TONE[u.role]}>{u.role}</span></td>
                <td>{u.actif ? <span className="badge success">Actif</span> : <span className="badge neutral">Désactivé</span>}</td>
                <td><div className="actions" style={{ justifyContent: "flex-end" }}>
                  <button className="btn btn-ghost btn-sm btn-icon" aria-label="Modifier" onClick={() => open(u)}><Pencil size={15} /></button>
                  {u.id !== me?.id && <button className="btn btn-danger btn-sm btn-icon" aria-label="Supprimer" onClick={() => setDel(u)}><Trash2 size={15} /></button>}
                </div></td>
              </tr>
            ))}
          </tbody>
        </table></div></div>
      )}
      {edit && (
        <Modal title={edit.id ? "Modifier l'utilisateur" : "Nouvel utilisateur"} onClose={() => setEdit(null)}
          footer={<><button className="btn btn-ghost" onClick={() => setEdit(null)}>Annuler</button><button className="btn btn-dark" onClick={save}>Enregistrer</button></>}>
          <ErrorBox message={formError} />
          <div className="form-grid">
            <Field label="Nom complet" full><input className="input" value={edit.form.nomComplet} onChange={(e) => set("nomComplet", e.target.value)} /></Field>
            <Field label="Identifiant"><input className="input" value={edit.form.username} onChange={(e) => set("username", e.target.value)} /></Field>
            <Field label="E-mail"><input className="input" type="email" value={edit.form.email} onChange={(e) => set("email", e.target.value)} /></Field>
            <Field label={edit.id ? "Nouveau mot de passe (optionnel)" : "Mot de passe"}><input className="input" type="password" value={edit.form.password} onChange={(e) => set("password", e.target.value)} /></Field>
            <Field label="Rôle"><select className="select" value={edit.form.role} onChange={(e) => set("role", e.target.value)}>{ROLES.map((r) => <option key={r}>{r}</option>)}</select></Field>
            {edit.form.role === "ETUDIANT" && <Field label="ID étudiant (academic-service)"><input className="input" type="number" value={edit.form.etudiantId} onChange={(e) => set("etudiantId", e.target.value)} /></Field>}
            <label className="checkbox full"><input type="checkbox" checked={edit.form.actif} onChange={(e) => set("actif", e.target.checked)} /> Compte actif</label>
          </div>
        </Modal>
      )}
      {del && <Confirm text={`Supprimer le compte ${del.username} ?`} onClose={() => setDel(null)}
        onConfirm={async () => { try { await api(`/users/${del.id}`, { method: "DELETE" }); toast.ok("Compte supprimé"); reload(); } catch (e) { toast.fail(e); } }} />}
    </>
  );
}
