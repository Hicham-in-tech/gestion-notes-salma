// Client HTTP : toutes les requetes passent par l'API Gateway (/api/...).
export type Role = "ADMIN" | "ENSEIGNANT" | "ETUDIANT";

export interface User {
  id: number;
  username: string;
  email?: string;
  nomComplet: string;
  role: Role;
  etudiantId?: number | null;
  actif: boolean;
}
export interface Filiere { id: number; code: string; nom: string; departement?: string }
export interface Matiere {
  id: number; code: string; intitule: string; coefficient: number; semestre: string;
  filiereId: number; filiereCode: string; filiereNom: string; enseignantId?: number | null; enseignantNom?: string | null;
}
export interface Etudiant {
  id: number; cne: string; nom: string; prenom: string; email?: string; dateNaissance?: string;
  filiereId: number; filiereCode: string; filiereNom: string; promotion?: string; userId?: number | null;
}
export interface Note {
  id: number; etudiantId: number; matiereId: number; anneeUniversitaire: string;
  noteControle: number | null; noteExamen: number | null; noteRattrapage: number | null; noteFinale: number | null;
  verrouille: boolean; saisiePar?: string; updatedAt: string;
}
export interface Historique { id: number; anciennesValeurs: string; nouvellesValeurs: string; motif: string; modifiePar: string; dateModification: string }
export interface StatsMatiere { effectifNotes: number; moyenne: number | null; min: number | null; max: number | null; ecartType: number | null; nbValides: number; tauxReussite: number | null }
export type Decision = "ADMIS" | "RATTRAPAGE" | "AJOURNE" | "INCOMPLET";
export interface Ligne { matiereId: number; matiereCode: string; intitule: string; coefficient: number; noteFinale: number | null; statut: string }
export interface Resultat {
  id: number; etudiantId: number; cne: string; etudiantNom: string; filiereId: number; filiereCode: string; filiereNom: string;
  semestre: string; anneeUniversitaire: string; moyenne: number | null; mention: string | null; decision: Decision;
  rang: number | null; complet: boolean; statut: "BROUILLON" | "PUBLIE"; dateCalcul: string; datePublication: string | null; lignes: Ligne[];
}
export interface StatsResultats {
  effectif: number; admis: number; rattrapage: number; ajournes: number; incomplets: number;
  moyenneGenerale: number | null; meilleure: number | null; plusFaible: number | null; tauxReussite: number | null;
  mentions: Record<string, number>; statut: "BROUILLON" | "PUBLIE" | null;
}

const TOKEN_KEY = "gn.token";

export const tokenStore = {
  get(): string | null {
    try { return localStorage.getItem(TOKEN_KEY); } catch { return null; }
  },
  set(token: string | null) {
    try { token ? localStorage.setItem(TOKEN_KEY, token) : localStorage.removeItem(TOKEN_KEY); } catch { /* stockage indisponible */ }
  },
};

export class ApiError extends Error {
  constructor(public status: number, message: string, public details?: Record<string, string>) { super(message); }
}

let onUnauthorized: () => void = () => {};
export const setUnauthorizedHandler = (fn: () => void) => { onUnauthorized = fn; };

export async function api<T = unknown>(path: string, options: { method?: string; body?: unknown; query?: Record<string, unknown> } = {}): Promise<T> {
  const params = new URLSearchParams();
  Object.entries(options.query ?? {}).forEach(([k, v]) => { if (v !== undefined && v !== null && v !== "") params.set(k, String(v)); });
  const url = "/api" + path + (params.toString() ? "?" + params : "");
  const headers: Record<string, string> = {};
  const token = tokenStore.get();
  if (token) headers.Authorization = "Bearer " + token;
  if (options.body !== undefined) headers["Content-Type"] = "application/json";

  let res: Response;
  try {
    res = await fetch(url, { method: options.method ?? "GET", headers, body: options.body !== undefined ? JSON.stringify(options.body) : undefined });
  } catch {
    throw new ApiError(0, "Serveur injoignable. Vérifiez que l'API Gateway est démarrée.");
  }
  if (res.status === 401 && !path.startsWith("/auth/login")) onUnauthorized();
  if (res.status === 204) return undefined as T;
  const text = await res.text();
  const data = text ? safeJson(text) : null;
  if (!res.ok) {
    const message = (data && typeof data === "object" && "message" in data ? String((data as { message: unknown }).message) : null)
      ?? (res.status === 503 ? "Service momentanément indisponible (démarrage en cours ?)" : `Erreur ${res.status}`);
    throw new ApiError(res.status, message, (data as { details?: Record<string, string> } | null)?.details);
  }
  return data as T;
}

function safeJson(text: string): unknown {
  try { return JSON.parse(text); } catch { return { message: text }; }
}

export function errorMessage(e: unknown): string {
  if (e instanceof ApiError) {
    return e.details ? e.message + " : " + Object.entries(e.details).map(([k, v]) => `${k} ${v}`).join(", ") : e.message;
  }
  return e instanceof Error ? e.message : String(e);
}

export const fmt = (n: number | null | undefined) => (n === null || n === undefined ? "—" : n.toFixed(2));

export function anneeCourante(): string {
  const d = new Date();
  const y = d.getMonth() >= 8 ? d.getFullYear() : d.getFullYear() - 1;
  return `${y}/${y + 1}`;
}

export function anneesDisponibles(): string[] {
  const y = Number(anneeCourante().slice(0, 4));
  return [y - 1, y, y + 1].map((a) => `${a}/${a + 1}`).reverse();
}

export const SEMESTRES = ["S1", "S2", "S3", "S4", "S5", "S6"];
