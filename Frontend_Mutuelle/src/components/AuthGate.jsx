import { useEffect, useRef, useState } from 'react'
import { Navigate, Outlet, useLocation, useNavigate, useNavigationType } from 'react-router-dom'
import {
  getHomePath,
  getSession,
  isAuthenticated,
  isCommissaire,
  isMembre,
  isPresident,
  isSecretaireGeneral,
  isTresorier,
} from '../services/auth'
import { api } from '../services/api'

function useAuthSession() {
  const [session, setSession] = useState(() => getSession())
  useEffect(() => {
    const sync = () => setSession(getSession())
    window.addEventListener('auth-change', sync)
    window.addEventListener('storage', sync)
    return () => {
      window.removeEventListener('auth-change', sync)
      window.removeEventListener('storage', sync)
    }
  }, [])
  return session
}

export function RequireAuth() {
  if (!isAuthenticated()) {
    return <Navigate to="/connexion" replace />
  }
  return <Outlet />
}

export function RequireSecretaireGeneral() {
  if (!isAuthenticated()) {
    return <Navigate to="/connexion" replace />
  }
  if (!isSecretaireGeneral()) {
    return <Navigate to={getHomePath()} replace />
  }
  return <Outlet />
}

export function RequireTresorier() {
  if (!isAuthenticated()) {
    return <Navigate to="/connexion" replace />
  }
  if (!isTresorier()) {
    return <Navigate to={getHomePath()} replace />
  }
  return <Outlet />
}

export function RequireMembre() {
  if (!isAuthenticated()) {
    return <Navigate to="/connexion" replace />
  }
  if (!isMembre()) {
    return <Navigate to={getHomePath()} replace />
  }
  return <Outlet />
}

export function RequirePresident() {
  if (!isAuthenticated()) {
    return <Navigate to="/connexion" replace />
  }
  if (!isPresident()) {
    return <Navigate to={getHomePath()} replace />
  }
  return <Outlet />
}

export function RequireCommissaire() {
  if (!isAuthenticated()) {
    return <Navigate to="/connexion" replace />
  }
  if (!isCommissaire()) {
    return <Navigate to={getHomePath()} replace />
  }
  return <Outlet />
}

/** Redirige le membre vers l’étape obligatoire (activer / inscription / accueil). */
export function MembreOnboardingGate({ step }) {
  const session = useAuthSession()
  if (!session || session.type !== 'membre') {
    return <Navigate to={getHomePath()} replace />
  }

  const membre = session.user
  const target = !membre?.compteVerifie
    ? 'activer'
    : !membre?.inscriptionPayee
      ? 'inscription'
      : 'home'

  if (step !== target) {
    if (target === 'activer') return <Navigate to="/membre/activer" replace />
    if (target === 'inscription') return <Navigate to="/membre/inscription" replace />
    return <Navigate to="/membre/epargne" replace />
  }

  return <Outlet />
}

export function RedirectIfAuth({ children }) {
  if (isAuthenticated()) {
    return <Navigate to={getHomePath()} replace />
  }
  return children
}

/** Dernier écran du compte, à réafficher derrière la fenêtre de déconnexion. */
let lastAccountPath = null

// Sortie du site avec la fenêtre ouverte : au retour, on déconnecte, sauf si c'est un simple rechargement.
const LEAVE_FLAG = 'leave-pending'
if (sessionStorage.getItem(LEAVE_FLAG)) {
  const nav = performance.getEntriesByType?.('navigation')[0]
  sessionStorage.removeItem(LEAVE_FLAG)
  if (nav?.type !== 'reload') api.logout()
}

/**
 * Route d’accueil : un utilisateur connecté qui y arrive (flèche « retour »,
 * adresse saisie) est ramené sur son écran, avec la fenêtre de déconnexion.
 */
export function ConfirmLeaveAccount({ children }) {
  const session = useAuthSession()
  const navigate = useNavigate()

  useEffect(() => {
    if (!session) return undefined
    // Différé pour ne créer qu’une entrée d’historique en mode strict.
    const timer = setTimeout(() => {
      navigate(lastAccountPath ?? getHomePath(), { state: { confirmLeave: true } })
    })
    return () => clearTimeout(timer)
  }, [session, navigate])

  return session ? null : children
}

/** Fenêtre affichée par-dessus l’écran du compte. */
export function LeaveAccountDialog() {
  const session = useAuthSession()
  const location = useLocation()
  const navType = useNavigationType()
  const navigate = useNavigate()

  useEffect(() => {
    if (!session) lastAccountPath = null
    else if (location.pathname !== '/') lastAccountPath = location.pathname
  }, [session, location.pathname])

  const dialogOpen = Boolean(session && location.state?.confirmLeave)

  // Flèche « retour » du navigateur pendant que la fenêtre est affichée : déconnexion directe.
  const wasOpen = useRef(false)
  useEffect(() => {
    if (wasOpen.current && !dialogOpen && navType === 'POP') {
      api.logout()
      window.location.replace('/')
    }
    wasOpen.current = dialogOpen
  }, [dialogOpen, navType, location.key])

  // Sortie du site avec la fenêtre ouverte (2e retour vers l’onglet vide, rechargement) : déconnexion.
  const dialogOpenRef = useRef(false)
  useEffect(() => {
    dialogOpenRef.current = dialogOpen
  }, [dialogOpen])
  useEffect(() => {
    // On note seulement la sortie : un rechargement (F5) ne doit pas déconnecter.
    const onPageHide = () => {
      if (dialogOpenRef.current) sessionStorage.setItem(LEAVE_FLAG, '1')
    }
    // Page restaurée par Chrome (bfcache) après une sortie : déconnexion et retour à la connexion.
    const onPageShow = (e) => {
      if (e.persisted && sessionStorage.getItem(LEAVE_FLAG)) {
        sessionStorage.removeItem(LEAVE_FLAG)
        api.logout()
        window.location.replace('/connexion')
      }
    }
    window.addEventListener('pagehide', onPageHide)
    window.addEventListener('pageshow', onPageShow)
    return () => {
      window.removeEventListener('pagehide', onPageHide)
      window.removeEventListener('pageshow', onPageShow)
    }
  }, [])

  if (!dialogOpen) return null

  const close = () => navigate(location.pathname, { replace: true, state: null })

  const logout = () => {
    api.logout()
    window.location.replace('/')
  }

  return (
    <div className="sheet-overlay leave-overlay" role="presentation" onClick={close}>
      <div
        className="sheet-panel"
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="leave-title"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="leave-actions">
          <button type="button" className="sheet-close btn-touch" aria-label="Fermer" onClick={close}>
            ✕
          </button>
        </div>
        <div className="sheet-form">
          <h2 id="leave-title">Quitter votre compte ?</h2>
          <p className="sheet-hint">
            Vous êtes encore connecté. Pour revenir à l’accueil, déconnectez-vous.
            Sinon, fermez cette fenêtre.
          </p>
          <button type="button" className="btn btn-accent btn-touch leave-logout" onClick={logout}>
            Se déconnecter <span aria-hidden="true">→</span>
          </button>
        </div>
      </div>
    </div>
  )
}
