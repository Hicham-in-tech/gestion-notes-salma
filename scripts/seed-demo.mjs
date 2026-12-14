// Jeu de donnees de demonstration : notes GEMD S1, calcul et publication des resultats.
// Usage (Windows / Linux / macOS) : node scripts/seed-demo.mjs [http://localhost:8080] [annee]
// Par defaut : annee universitaire courante (septembre -> aout), comme dans l'interface.
const BASE = process.argv[2] ?? "http://localhost:8080";
const now = new Date();
const debut = now.getMonth() >= 8 ? now.getFullYear() : now.getFullYear() - 1;
const ANNEE = process.argv[3] ?? `${debut}/${debut + 1}`;
console.log(`Annee universitaire : ${ANNEE}`);

async function call(path, { method = "GET", body, token } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: { "Content-Type": "application/json", ...(token ? { Authorization: "Bearer " + token } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  if (!res.ok) throw new Error(`${method} ${path} -> ${res.status} ${text}`);
  return text ? JSON.parse(text) : null;
}

// [controle, examen, rattrapage] par etudiant (CNE) et par matiere (code)
const NOTES = {
  R130045871: { GEMD101: [16, 15.5], GEMD102: [15, 14], GEMD103: [13, 12], GEMD104: [17, 16], GEMD105: [15, 16] }, // Jamila
  R130077412: { GEMD101: [9, 11], GEMD102: [12, 10.5], GEMD103: [8, 9.5], GEMD104: [11, 12], GEMD105: [13, 12] },
  R130012398: { GEMD101: [14, 13.5], GEMD102: [13, 12], GEMD103: [15, 16.5], GEMD104: [12, 13], GEMD105: [14, 15] },
  R130098123: { GEMD101: [11, 12], GEMD102: [10, 11], GEMD103: [5, 3.5], GEMD104: [12, 14], GEMD105: [11, 12] },
  R130066540: { GEMD101: [18, 17], GEMD102: [17, 16.5], GEMD103: [16, 17], GEMD104: [18, 17.5], GEMD105: [16, 17] },
  R130033219: { GEMD101: [6, 5], GEMD102: [7, 6.5], GEMD103: [5, 7], GEMD104: [8, 6], GEMD105: [9, 8] },
};

const { token } = await call("/api/auth/login", { method: "POST", body: { username: "admin", password: "admin123" } });
const filiere = (await call("/api/filieres", { token })).find((f) => f.code === "GEMD");
const matieres = await call(`/api/matieres?filiereId=${filiere.id}&semestre=S1`, { token });
const etudiants = await call(`/api/etudiants?filiereId=${filiere.id}`, { token });
const session = { filiereId: filiere.id, semestre: "S1", anneeUniversitaire: ANNEE };

const stats = await call(`/api/resultats/statistiques?filiereId=${filiere.id}&semestre=S1&annee=${ANNEE}`, { token });
if (stats.statut === "PUBLIE") await call("/api/resultats/depublier", { method: "POST", body: session, token });

for (const m of matieres) {
  const notes = etudiants.filter((e) => NOTES[e.cne]?.[m.code]).map((e) => {
    const [noteControle, noteExamen, noteRattrapage = null] = NOTES[e.cne][m.code];
    return { etudiantId: e.id, noteControle, noteExamen, noteRattrapage };
  });
  const r = await call("/api/notes/saisie-groupee", { method: "POST", token, body: { matiereId: m.id, anneeUniversitaire: ANNEE, motif: "Jeu de demonstration", notes } });
  console.log(`${m.code} : ${r.crees} creee(s), ${r.modifies} modifiee(s)`);
}
// Exemple de modification tracee : double correction de l'examen de Jamila en GEMD103
const jamila = etudiants.find((e) => e.cne === "R130045871");
const stat = matieres.find((m) => m.code === "GEMD103");
const [note] = await call(`/api/notes?matiereId=${stat.id}&etudiantId=${jamila.id}&annee=${ANNEE}`, { token });
await call(`/api/notes/${note.id}`, { method: "PUT", token, body: { noteControle: 13, noteExamen: 11, motif: "Erreur de report" } });
await call(`/api/notes/${note.id}`, { method: "PUT", token, body: { noteControle: 13, noteExamen: 12, motif: "Double correction de la copie" } });
console.log("GEMD103 : 2 modifications tracees dans l'historique (Jamila)");

console.log((await call("/api/resultats/calculer", { method: "POST", body: session, token })).message);
console.log((await call("/api/resultats/publier", { method: "POST", body: { ...session, force: true }, token })).message);
for (const r of await call(`/api/resultats?filiereId=${filiere.id}&semestre=S1&annee=${ANNEE}`, { token })) {
  console.log(`  #${r.rang ?? "-"} ${r.etudiantNom.padEnd(22)} ${String(r.moyenne).padStart(6)}  ${r.decision}${r.mention ? " (" + r.mention + ")" : ""}`);
}
