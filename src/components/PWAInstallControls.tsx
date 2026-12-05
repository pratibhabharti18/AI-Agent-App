import React, { useState } from 'react';
import { Download, Smartphone, WifiOff, X } from 'lucide-react';
import { useOnlineStatus, usePWAInstall } from '../hooks/usePWAInstall';

interface PWAInstallButtonProps {
  variant?: 'compact' | 'full';
}

export const PWAInstallButton: React.FC<PWAInstallButtonProps> = ({ variant = 'compact' }) => {
  const { isInstallable, isInstalled, isIOS, isAndroid, install } = usePWAInstall();
  const [showGuide, setShowGuide] = useState(false);

  // Hide when already launched as an installed standalone Android/iOS app
  if (isInstalled) {
    return null;
  }

  const handleClick = async () => {
    if (isInstallable) {
      await install();
      return;
    }
    setShowGuide(true);
  };

  const buttonLabel = isInstallable
    ? variant === 'full'
      ? 'Install Android App'
      : 'Install App'
    : isIOS
      ? 'Install on iOS'
      : variant === 'full'
        ? 'Install Android App'
        : 'Get App';

  return (
    <>
      <button
        type="button"
        onClick={handleClick}
        className={
          variant === 'full'
            ? 'w-full flex items-center justify-center gap-2 px-4 h-11 rounded-xl bg-[#D98BB7] hover:bg-[#c978a6] text-white text-xs font-medium transition-colors whitespace-nowrap'
            : 'inline-flex items-center gap-1.5 px-3 h-8 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] border border-[#D98BB7]/40 text-[#80566C] dark:text-[#F8E8EF] text-xs font-medium hover:bg-[#F5DCE7] transition-colors whitespace-nowrap shrink-0'
        }
      >
        {isInstallable ? <Download className="w-3.5 h-3.5" /> : <Smartphone className="w-3.5 h-3.5" />}
        <span>{buttonLabel}</span>
      </button>

      {showGuide && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4">
          <div className="w-full max-w-sm rounded-3xl bg-[#FFF9F5] dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] p-6 shadow-xl text-[#42353C] dark:text-[#F8E8EF] space-y-4">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7]">
                  Standalone Mobile Experience
                </p>
                <h3 className="font-display text-2xl font-semibold mt-0.5">
                  {isIOS ? 'Install on iPhone / iPad' : 'Install HER ERA AI on Android'}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setShowGuide(false)}
                aria-label="Close install guide"
                className="p-1.5 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C] dark:text-[#F8E8EF]"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {isIOS ? (
              <ol className="text-xs leading-relaxed space-y-2 text-[#42353C]/85 dark:text-[#F8E8EF]/80 list-decimal pl-4">
                <li>
                  Open this page in <strong>Safari</strong>.
                </li>
                <li>
                  Tap the <strong>Share</strong> button in the bottom toolbar.
                </li>
                <li>
                  Scroll down and tap <strong>Add to Home Screen</strong>.
                </li>
              </ol>
            ) : (
              <ol className="text-xs leading-relaxed space-y-2 text-[#42353C]/85 dark:text-[#F8E8EF]/80 list-decimal pl-4">
                <li>
                  {isAndroid
                    ? 'Tap the Chrome menu icon (⋮) in the top-right corner.'
                    : 'Open the Shared App URL on your Android phone in Chrome.'}
                </li>
                <li>
                  Tap <strong>Add to Home screen</strong> or <strong>Install app</strong>.
                </li>
                <li>
                  Confirm <strong>Install</strong> to add HER ERA AI to your Android app drawer with full-screen standalone mode and offline support.
                </li>
              </ol>
            )}

            <button
              type="button"
              onClick={() => setShowGuide(false)}
              className="w-full h-10 rounded-xl bg-[#D98BB7] hover:bg-[#c978a6] text-white text-xs font-medium transition-colors"
            >
              Got It
            </button>
          </div>
        </div>
      )}
    </>
  );
};

export const OfflineIndicator: React.FC = () => {
  const isOnline = useOnlineStatus();

  if (isOnline) return null;

  return (
    <div className="fixed bottom-20 lg:bottom-4 left-4 z-50 flex items-center gap-2 rounded-xl bg-[#42353C] text-[#FFF9F5] border border-[#D98BB7]/50 px-3.5 py-2 text-xs font-medium shadow-lg">
      <WifiOff className="w-3.5 h-3.5 text-[#D98BB7]" />
      <span>Offline Mode — Cached workspace ready</span>
    </div>
  );
};
