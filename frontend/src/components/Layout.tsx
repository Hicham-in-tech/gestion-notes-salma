import { useEffect, useRef, useState } from "react";
import { NavLink, Outlet, useLocation } from "react-router-dom";
import {
  BarChart3, Bell, BookOpen, ChevronDown, ClipboardEdit, GraduationCap, Home, Layers, LogOut, Menu, Search, Trophy, UserRound, Users,
} from "lucide-react";
import { useAuth } from "../auth";
import type { Role } from "../api";

type Item = { to: string; label: string; icon: typeof Home };
type Section = { title?: string; items: Item[] };

const NAV: Record<Role, Section[]> = {
  ADMIN: [
    { items: [{ to: "/", label: "Accueil", icon: Home }] },
    { title: "Gestion académique", items: [
      { to: "/filieres", label: "Filières", icon: Layers },
      { to: "/matieres", label: "Matières", icon: BookOpen },
      { to: "/etudiants", label: "Étudiants", icon: GraduationCap },
    ] },
    { title: "Notes & résultats", items: [
      { to: "/notes", label: "Saisie des notes", icon: ClipboardEdit },
      { to: "/resultats", label: "Résultats", icon: BarChart3 },
    ] },
    { title: "Administration", items: [{ to: "/utilisateurs", label: "Utilisateurs", icon: Users }] },
  ],
  ENSEIGNANT: [
    { items: [{ to: "/", label: "Accueil", icon: Home }] },
    { title: "Enseignement", items: [
      { to: "/matieres", label: "Mes matières", icon: BookOpen },
      { to: "/notes", label: "Saisie des notes", icon: ClipboardEdit },
      { to: "/resultats", label: "Résultats", icon: BarChart3 },
    ] },
  ],
  ETUDIANT: [
    { items: [{ to: "/", label: "Accueil", icon: Home }] },
    { title: "Mon espace", items: [{ to: "/profil", label: "Mon profil", icon: UserRound }] },
    { title: "Études", items: [{ to: "/mes-resultats", label: "Résultats", icon: Trophy }] },
  ],
};

const SPACE: Record<Role, string> = { ADMIN: "Espace administration", ENSEIGNANT: "Espace enseignant", ETUDIANT: "Espace étudiant" };
const ROLE_LABEL: Record<Role, string> = { ADMIN: "Administrateur", ENSEIGNANT: "Enseignant", ETUDIANT: "Étudiant" };

export function initials(name: string) {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0]).join("").toUpperCase();
}

export default function Layout() {
  const { user, logout } = useAuth();
  const [open, setOpen] = useState(false);
  const [menu, setMenu] = useState(false);
  const location = useLocation();
  const menuRef = useRef<HTMLDivElement>(null);

  useEffect(() => { setOpen(false); setMenu(false); }, [location.pathname]);
  useEffect(() => {
    const close = (e: MouseEvent) => { if (menuRef.current && !menuRef.current.contains(e.target as Node)) setMenu(false); };
    document.addEventListener("mousedown", close);
    return () => document.removeEventListener("mousedown", close);
  }, []);
  if (!user) return null;

  const sections = NAV[user.role];
  const current = sections.flatMap((s) => s.items).find((i) => i.to === location.pathname);

  return (
    <div className="app">
      <aside className={"sidebar" + (open ? " open" : "")}>
        <div className="brand">
          <div className="brand-mark">FEG</div>
          <div className="brand-text"><strong>FACULTÉ D'ÉCONOMIE ET DE GESTION</strong>Notes &amp; résultats · Taroudant</div>
        </div>
        {sections.map((s, i) => (
          <div key={i}>
            {s.title && <div className="nav-section">{s.title}</div>}
            {s.items.map((it) => (
              <NavLink key={it.to} to={it.to} end className={({ isActive }) => "nav-link" + (isActive ? " active" : "")}>
                <it.icon size={21} strokeWidth={1.8} /> {it.label}
              </NavLink>
            ))}
          </div>
        ))}
        <div className="sidebar-foot">
          <button className="nav-link" style={{ width: "100%", border: 0, background: "transparent", cursor: "pointer" }} onClick={logout}>
            <LogOut size={21} strokeWidth={1.8} /> Déconnexion
          </button>
        </div>
      </aside>

      <div className="main">
        <header className="topbar">
          <button className="icon-btn menu-toggle" aria-label="Menu" onClick={() => setOpen((o) => !o)}><Menu /></button>
          <div className="crumbs"><span className="hide-sm">{SPACE[user.role]}</span><span className="hide-sm">/</span><strong>{current?.label ?? "Accueil"}</strong></div>
          <div className="spacer" />
          <label className="search"><Search size={20} /><input placeholder="Rechercher..." aria-label="Rechercher" /></label>
          <button className="icon-btn" aria-label="Notifications"><Bell size={22} strokeWidth={1.8} /></button>
          <div className="user-chip" ref={menuRef}>
            <div className="avatar">{initials(user.nomComplet)}</div>
            <div className="who"><div className="name">{user.nomComplet}</div><div className="role">{ROLE_LABEL[user.role]}</div></div>
            <button className="icon-btn" aria-label="Menu utilisateur" onClick={() => setMenu((m) => !m)}><ChevronDown size={18} /></button>
            {menu && (
              <div className="menu">
                <div style={{ padding: "8px 12px", fontSize: 13 }} className="muted">{user.username}</div>
                <button onClick={logout}><LogOut size={16} /> Se déconnecter</button>
              </div>
            )}
          </div>
        </header>
        <main className="content"><Outlet /></main>
      </div>
      {open && <div className="overlay" style={{ zIndex: 30, background: "rgb(0 0 0 / 0.3)" }} onClick={() => setOpen(false)} />}
    </div>
  );
}
