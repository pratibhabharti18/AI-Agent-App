import React from 'react';

interface State {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends React.Component<{ children: React.ReactNode }, State> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, message: error.message || 'An unexpected error occurred.' };
  }

  render() {
    if (this.state.hasError) {
      let friendly = this.state.message;
      try {
        const parsed = JSON.parse(this.state.message);
        if (parsed?.error) {
          friendly = `${parsed.operationType?.toUpperCase() || 'DB'} error on ${parsed.path || 'record'}: ${parsed.error}`;
        }
      } catch {
        // plain string message
      }

      return (
        <div className="min-h-screen bg-[#FFF9F5] text-[#42353C] flex items-center justify-center p-6">
          <div className="max-w-md w-full bg-white border border-[#E9D8C5] rounded-3xl p-8 text-center shadow-sm">
            <h2 className="font-display text-2xl font-semibold text-[#80566C] mb-2">
              A Moment of Pause
            </h2>
            <p className="text-sm text-[#42353C]/80 mb-6 break-words">{friendly}</p>
            <button
              onClick={() => window.location.reload()}
              className="px-6 py-2.5 rounded-xl bg-[#D98BB7] text-white text-sm font-medium hover:bg-[#c978a6] transition-colors"
            >
              Refresh Sanctuary
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
