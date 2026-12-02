import { Navigate, Route, Routes } from 'react-router-dom'
import { useIsAuthenticated, useMsal } from '@azure/msal-react'

import ProtectedRoute from './components/ProtectedRoute'
import Layout from './components/Layout'

import Login from './pages/Login'
import Dashboard from './pages/Dashboard'
import Workorders from './pages/Workorders'
import Catalog from './pages/Catalog'
import Reports from './pages/Reports'
import Audit from './pages/Audit'

// PROTEGER RUTAS SEGUN LOS ROLES
const withLayout = (element, roles) => (
  <ProtectedRoute allowedRoles={roles}>
    <Layout>
      {element}
    </Layout>
  </ProtectedRoute>
)

export default function App() {

  const isAuthenticated = useIsAuthenticated()

  const { instance, accounts } = useMsal()

  const account =
    instance.getActiveAccount() || accounts[0]

  const roles =
    (account?.idTokenClaims?.roles || [])
      .map(role => role.toUpperCase())

  const canAccessDashboard = roles.some(role =>
    ['ADMIN', 'SUPERVISOR', 'CLIENTE'].includes(role)
  )

  const isAuditorOnly =
    roles.includes('AUDITOR') &&
    !canAccessDashboard

  const homePath = isAuditorOnly
    ? '/audit'
    : '/dashboard'

  return (
    <Routes>

      {/* INICIO DE SESION */}
      <Route
        path="/login"
        element={
          isAuthenticated
            ? <Navigate to={homePath} replace />
            : <Login />
        }
      />

      {/* DASHBOARD */}
      <Route
        path="/dashboard"
        element={
          !isAuthenticated
            ? <Navigate to="/login" replace />
            : isAuditorOnly
              ? <Navigate to="/audit" replace />
              : canAccessDashboard
                ? <Layout><Dashboard /></Layout>
                : (
                  <Layout>
                    <article className="card"
                      style={{ padding: '24px' }}>
                      <h2>Acceso restringido</h2>
                      <p>
                        Tu cuenta no tiene un rol autorizado.
                        Contacta al administrador de DigitalFix.
                      </p>
                    </article>
                  </Layout>
                )
        }
      />

      {/* ORDENES DE TRABAJO */}
      <Route
        path="/workorders"
        element={withLayout(
          <Workorders />,
          ['ADMIN', 'SUPERVISOR', 'CLIENTE']
        )}
      />

      {/* CATALOGO DE SERVICIOS */}
      <Route
        path="/catalog"
        element={withLayout(
          <Catalog />,
          ['ADMIN', 'SUPERVISOR']
        )}
      />

      {/* REPORTERIA - KAFKA */}
      <Route
        path="/reports"
        element={withLayout(
          <Reports />,
          ['ADMIN', 'SUPERVISOR']
        )}
      />

      {/* AUDITORIA - KAFKA */}
      <Route
        path="/audit"
        element={withLayout(
          <Audit />,
          ['ADMIN', 'AUDITOR']
        )}
      />

      {/* REDIRECCION DE RUTAS NO EXISTENTES */}
      <Route
        path="*"
        element={
          <Navigate
            to={isAuthenticated ? homePath : '/login'}
            replace
          />
        }
      />

    </Routes>
  )
}