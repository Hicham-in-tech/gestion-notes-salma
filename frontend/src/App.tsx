import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./auth";
import Layout from "./components/Layout";
import { Loading } from "./components/ui";
import Login from "./pages/Login";
import Home from "./pages/Home";
import Filieres from "./pages/Filieres";
import Matieres from "./pages/Matieres";
import Etudiants from "./pages/Etudiants";
import SaisieNotes from "./pages/SaisieNotes";
import Resultats from "./pages/Resultats";
import Utilisateurs from "./pages/Utilisateurs";
import MesResultats from "./pages/MesResultats";
import Profil from "./pages/Profil";

export default function App() {
  const { user, loading } = useAuth();
  if (loading) return <Loading />;
  if (!user) return <Routes><Route path="*" element={<Login />} /></Routes>;

  const admin = user.role === "ADMIN";
  const staff = admin || user.role === "ENSEIGNANT";
  const student = user.role === "ETUDIANT";
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Home />} />
        {admin && <Route path="filieres" element={<Filieres />} />}
        {admin && <Route path="etudiants" element={<Etudiants />} />}
        {admin && <Route path="utilisateurs" element={<Utilisateurs />} />}
        {staff && <Route path="matieres" element={<Matieres />} />}
        {staff && <Route path="notes" element={<SaisieNotes />} />}
        {staff && <Route path="resultats" element={<Resultats />} />}
        {student && <Route path="mes-resultats" element={<MesResultats />} />}
        {student && <Route path="profil" element={<Profil />} />}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
