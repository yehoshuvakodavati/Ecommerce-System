import { Navigate } from 'react-router-dom'
import { ReactNode } from 'react'
import { useAuth } from '../hooks/useAuth'
import { ShieldAlert } from 'lucide-react'

interface ProtectedRouteProps {
  children: ReactNode
  /** Roles allowed to access this route. If omitted, any authenticated user may pass. */
  roles?: Array<'ADMIN' | 'SELLER' | 'CUSTOMER'>
}

/**
 * Route guard for authenticated, role-restricted pages (e.g. the admin
 * dashboard). Redirects to /login when unauthenticated, and shows a
 * "forbidden" state when the user's role is not permitted.
 *
 * The API Gateway + product-service enforce the same rules server-side; this
 * guard is for UX (avoid showing admin UI to customers) — not the security
 * boundary itself.
 */
export default function ProtectedRoute({ children, roles }: ProtectedRouteProps) {
  const { user, loading, isAuthenticated } = useAuth()

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-dark-900">
        <div className="h-10 w-10 animate-spin rounded-full border-2 border-white/20 border-t-brand-500" />
      </div>
    )
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />
  }

  if (roles && user && !roles.includes(user.role)) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center gap-4 bg-dark-900 px-4 text-center">
        <ShieldAlert className="h-16 w-16 text-accent-pink" />
        <h1 className="text-2xl font-bold text-white">Access restricted</h1>
        <p className="max-w-md text-white/60">
          You need {roles.join(' or ')} privileges to view this page. Your current role is{' '}
          <span className="font-semibold text-brand-400">{user.role}</span>.
        </p>
        <a href="/" className="btn-primary px-6 py-3">Back to store</a>
      </div>
    )
  }

  return <>{children}</>
}
