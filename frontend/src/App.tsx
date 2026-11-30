import { Navigate, Route, Routes } from "react-router-dom";
import { Layout } from "./components/Layout";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { LandingPage } from "./pages/LandingPage";
import { LoginPage } from "./pages/LoginPage";
import { RegisterPage } from "./pages/RegisterPage";
import { FinancePage } from "./pages/FinancePage";
import { CategoriesPage } from "./pages/CategoriesPage";
import { SpendingPage } from "./pages/SpendingPage";
import { AccountPage } from "./pages/AccountPage";
import { RecurringPage } from "./pages/RecurringPage";
import { AdminPage } from "./pages/AdminPage";
import { PrivacyPage, TermsPage } from "./pages/LegalPage";

function App() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/registrar" element={<RegisterPage />} />
      <Route path="/privacidade" element={<PrivacyPage />} />
      <Route path="/termos" element={<TermsPage />} />

      <Route
        element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route path="/financas" element={<FinancePage />} />
        <Route path="/gastos" element={<SpendingPage />} />
        <Route path="/categorias" element={<CategoriesPage />} />
        <Route path="/recorrentes" element={<RecurringPage />} />
        <Route path="/conta" element={<AccountPage />} />
        <Route path="/admin" element={<AdminPage />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default App;
