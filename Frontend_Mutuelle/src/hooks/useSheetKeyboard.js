import { useEffect } from 'react'

/**
 * Clavier pour toutes les fenêtres (.sheet-overlay) :
 * - Échap ferme la fenêtre ouverte (même effet qu'un clic à côté) ;
 * - à l'ouverture, le curseur va dans la fenêtre (premier champ ou bouton).
 */
export function useSheetKeyboard() {
  useEffect(() => {
    const onKeyDown = (e) => {
      if (e.key !== 'Escape') return
      const overlays = document.querySelectorAll('.sheet-overlay')
      const last = overlays[overlays.length - 1]
      if (!last) return
      e.preventDefault()
      last.click()
    }

    const focusNewSheet = (mutations) => {
      for (const m of mutations) {
        for (const node of m.addedNodes) {
          if (!(node instanceof HTMLElement)) continue
          const panel = node.matches?.('.sheet-overlay')
            ? node.querySelector('.sheet-panel, [role="dialog"]')
            : null
          if (!panel) continue
          const target =
            panel.querySelector('input:not([disabled]), select, textarea') ||
            panel.querySelector('button:not(.sheet-close):not([disabled])') ||
            panel
          if (target === panel && !panel.hasAttribute('tabindex')) {
            panel.setAttribute('tabindex', '-1')
          }
          target.focus()
        }
      }
    }

    document.addEventListener('keydown', onKeyDown)
    const observer = new MutationObserver(focusNewSheet)
    observer.observe(document.body, { childList: true, subtree: true })
    return () => {
      document.removeEventListener('keydown', onKeyDown)
      observer.disconnect()
    }
  }, [])
}
