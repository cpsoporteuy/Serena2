import { useState } from 'react';
import { Download, Share, X, Smartphone, MoreVertical, Check } from 'lucide-react';
import { usePWAInstall } from '../hooks/usePWAInstall';

interface PWAInstallButtonProps {
  variant?: 'card' | 'compact';
}

export function PWAInstallButton({ variant = 'card' }: PWAInstallButtonProps) {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showGuide, setShowGuide] = useState(false);
  const [dismissed, setDismissed] = useState(false);
  const [justInstalled, setJustInstalled] = useState(false);

  if (isInstalled && !justInstalled) {
    return null;
  }

  if (variant === 'card' && dismissed && !justInstalled) {
    return null;
  }

  const handleInstallClick = async () => {
    if (isInstallable) {
      const ok = await install();
      if (ok) {
        setJustInstalled(true);
      }
      return;
    }
    setShowGuide(true);
  };

  if (justInstalled) {
    return (
      <div className="rounded-2xl border border-[var(--accent)]/30 bg-[var(--accent-soft)] px-5 py-4 flex items-center gap-3 text-sm text-[var(--accent)]">
        <Check className="w-4 h-4 shrink-0" />
        <span>Serena se instaló correctamente en tu dispositivo.</span>
      </div>
    );
  }

  if (variant === 'compact') {
    return (
      <>
        <button
          type="button"
          onClick={handleInstallClick}
          className="min-h-[44px] px-5 py-2.5 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-ink)] text-sm font-medium inline-flex items-center gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
        >
          <Download className="w-4 h-4" strokeWidth={1.75} />
          <span>{isInstallable ? 'Instalar app' : 'Cómo instalar'}</span>
        </button>

        {showGuide && (
          <InstallGuideModal isIOS={isIOS} onClose={() => setShowGuide(false)} />
        )}
      </>
    );
  }

  return (
    <>
      <div className="rounded-2xl border border-[var(--hairline)] bg-[var(--surface)] px-5 py-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3.5 min-w-0">
          <img
            src="/pwa-192x192.png"
            alt="Ícono de Serena"
            className="w-11 h-11 rounded-xl shrink-0 border border-[var(--hairline)]"
          />
          <div className="min-w-0">
            <p className="text-sm font-medium text-[var(--ink)]">Instalar Serena en tu dispositivo</p>
            <p className="text-xs text-[var(--ink-muted)] mt-0.5">
              Acceso directo desde la pantalla de inicio y mejor estabilidad de audio al dormir.
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 shrink-0 self-start sm:self-center">
          <button
            type="button"
            onClick={handleInstallClick}
            className="min-h-[42px] px-4 py-2 rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-ink)] text-xs sm:text-sm font-medium inline-flex items-center gap-2 transition-colors whitespace-nowrap cursor-pointer"
          >
            <Download className="w-4 h-4" strokeWidth={1.75} />
            <span>{isInstallable ? 'Instalar ahora' : 'Instalar'}</span>
          </button>
          <button
            type="button"
            onClick={() => setDismissed(true)}
            aria-label="Ocultar aviso de instalación"
            className="min-h-[42px] min-w-[42px] rounded-xl flex items-center justify-center text-[var(--ink-muted)] hover:bg-[var(--surface-subtle)] transition-colors cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      </div>

      {showGuide && (
        <InstallGuideModal isIOS={isIOS} onClose={() => setShowGuide(false)} />
      )}
    </>
  );
}

function InstallGuideModal({ isIOS, onClose }: { isIOS: boolean; onClose: () => void }) {
  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Cómo instalar Serena"
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-[#060c12]/65 backdrop-blur-sm p-0 sm:p-6"
      onClick={onClose}
    >
      <div
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-3xl bg-[var(--surface)] border border-[var(--hairline)] p-6 sm:p-7 space-y-5 pb-8 sm:pb-7"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="sm:hidden w-10 h-1.5 rounded-full bg-[var(--hairline)] mx-auto -mt-2" />

        <div className="flex items-start justify-between gap-4">
          <div className="flex items-center gap-3">
            <Smartphone className="w-5 h-5 text-[var(--accent)]" strokeWidth={1.75} />
            <h2 className="font-display text-2xl text-[var(--ink)] leading-none">
              Instalar Serena
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Cerrar instrucciones"
            className="min-h-[40px] min-w-[40px] rounded-xl flex items-center justify-center text-[var(--ink-muted)] hover:bg-[var(--surface-subtle)] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {isIOS ? (
          <ol className="space-y-3 text-sm text-[var(--ink-muted)] leading-relaxed">
            <li className="flex items-start gap-3">
              <span className="font-mono text-xs text-[var(--accent)] mt-0.5 shrink-0">01.</span>
              <span>
                Abre Serena en <strong className="text-[var(--ink)]">Safari</strong> y pulsa el botón{' '}
                <Share className="w-4 h-4 inline-block mx-0.5 text-[var(--ink)]" />{' '}
                <strong className="text-[var(--ink)]">Compartir</strong>.
              </span>
            </li>
            <li className="flex items-start gap-3">
              <span className="font-mono text-xs text-[var(--accent)] mt-0.5 shrink-0">02.</span>
              <span>
                Desliza hacia abajo y elige <strong className="text-[var(--ink)]">Agregar a pantalla de inicio</strong>.
              </span>
            </li>
            <li className="flex items-start gap-3">
              <span className="font-mono text-xs text-[var(--accent)] mt-0.5 shrink-0">03.</span>
              <span>
                Confirma con <strong className="text-[var(--ink)]">Agregar</strong> para usarla como app independiente.
              </span>
            </li>
          </ol>
        ) : (
          <ol className="space-y-3 text-sm text-[var(--ink-muted)] leading-relaxed">
            <li className="flex items-start gap-3">
              <span className="font-mono text-xs text-[var(--accent)] mt-0.5 shrink-0">01.</span>
              <span>
                Pulsa el menú del navegador{' '}
                <MoreVertical className="w-4 h-4 inline-block mx-0.5 text-[var(--ink)]" /> en la esquina superior derecha.
              </span>
            </li>
            <li className="flex items-start gap-3">
              <span className="font-mono text-xs text-[var(--accent)] mt-0.5 shrink-0">02.</span>
              <span>
                Selecciona <strong className="text-[var(--ink)]">Instalar aplicación</strong> o{' '}
                <strong className="text-[var(--ink)]">Agregar a la pantalla principal</strong>.
              </span>
            </li>
            <li className="flex items-start gap-3">
              <span className="font-mono text-xs text-[var(--accent)] mt-0.5 shrink-0">03.</span>
              <span>
                Una vez instalada, se abrirá sin barra del navegador y con icono propio.
              </span>
            </li>
          </ol>
        )}

        <button
          type="button"
          onClick={onClose}
          className="min-h-[46px] w-full rounded-xl bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-ink)] text-sm font-medium transition-colors cursor-pointer"
        >
          Entendido
        </button>
      </div>
    </div>
  );
}
