import { Navigate } from 'react-router-dom'
import { useIsAuthenticated, useMsal } from '@azure/msal-react'

export default function ProtectedRoute({
  children,
  allowedRoles
}) {

  const isAuthenticated = useIsAuthenticated()

  const { instance, accounts } = useMsal()

  const account =
    instance.getActiveAccount() ||
    accounts[0]

  // VERIFICAR SESION DE MICROSOFT
  if (!isAuthenticated || !account) {
    return <Navigate to="/login" replace />
  }

  // OBTENER ROLES DE MICROSOFT ENTRA ID
  const roles =
    (account?.idTokenClaims?.roles || [])
      .map(role => role.toUpperCase())

  // RUTAS QUE SOLO REQUIEREN AUTENTICACION
  if (!allowedRoles || allowedRoles.length === 0) {
    return children
  }

  // BLOQUEAR USUARIOS SIN ROLES ASIGNADOS
  if (roles.length === 0) {
    return <Navigate to="/dashboard" replace />
  }

  // VERIFICAR PERMISOS
  const hasAccess = allowedRoles.some(role =>
    roles.includes(role.toUpperCase())
  )

  // BLOQUEAR ACCESO NO AUTORIZADO
  if (!hasAccess) {
    return <Navigate to="/dashboard" replace />
  }

  // PERMITIR ACCESO AUTORIZADO
  return children
}