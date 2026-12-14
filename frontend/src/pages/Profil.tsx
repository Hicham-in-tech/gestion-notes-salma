import { useAuth } from "../auth";
import { api, type Etudiant } from "../api";
import { ErrorBox, Loading, PageHead, useLoad } from "../components/ui";

export default function Profil() {
  const { user } = useAuth();
  const { data, error, loading } = useLoad(() => api<Etudiant>("/etudiants/me"), []);
  const rows: [string, string | undefined][] = data ? [
    ["CNE", data.cne], ["Nom", data.nom], ["Prénom", data.prenom], ["E-mail", data.email], ["Date de naissance", data.dateNaissance],
    ["Filière", `${data.filiereCode} · ${data.filiereNom}`], ["Promotion", data.promotion], ["Identifiant", user?.username],
  ] : [];
  return (
    <>
      <PageHead title="Mon profil" subtitle="Informations de votre dossier étudiant." />
      <ErrorBox message={error} />
      {loading ? <Loading /> : data && (
        <div className="card" style={{ maxWidth: 720 }}>
          <div className="table-wrap"><table><tbody>
            {rows.map(([k, v]) => <tr key={k}><th style={{ width: 220 }}>{k}</th><td>{v || "—"}</td></tr>)}
          </tbody></table></div>
        </div>
      )}
    </>
  );
}
