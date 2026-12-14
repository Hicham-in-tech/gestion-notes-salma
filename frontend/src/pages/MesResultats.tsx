import { api, type Resultat } from "../api";
import { ErrorBox, Loading, PageHead, useLoad } from "../components/ui";
import { ResultatDetail } from "./Resultats";

export default function MesResultats() {
  const { data, error, loading } = useLoad(() => api<Resultat[]>("/resultats/me"), []);
  return (
    <>
      <PageHead title="Mes résultats" subtitle="Résultats publiés par l'administration, par semestre." />
      <ErrorBox message={error} />
      {loading ? <Loading /> : data?.length === 0 ? (
        <div className="card empty">Aucun résultat publié pour le moment.</div>
      ) : (
        <div className="grid">
          {data?.map((r) => (
            <div className="card" key={r.id}>
              <div className="card-head">
                <h2>{r.semestre} · {r.anneeUniversitaire}</h2>
                <span className="muted">{r.filiereNom} · publié le {r.datePublication ? new Date(r.datePublication).toLocaleDateString("fr-FR") : "—"}</span>
              </div>
              <ResultatDetail r={r} />
            </div>
          ))}
        </div>
      )}
    </>
  );
}
