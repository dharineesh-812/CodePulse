export default function BrandLogo({ compact = false, showTagline = false, className = '' }) {
  return (
    <span className={`inline-flex items-center gap-2.5 ${className}`}>
      <svg
        width="28"
        height="28"
        viewBox="0 0 32 32"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
        className="shrink-0"
      >
        <rect width="32" height="32" rx="8" fill="#6366F1" />
        <path
          d="M10.5 11L6 16L10.5 21M21.5 11L26 16L21.5 21"
          stroke="#FFFFFF"
          strokeWidth="2.2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M11 16H13.6L15.2 12L17.1 20L18.7 16H21"
          stroke="#FFFFFF"
          strokeWidth="2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
      {!compact && (
        <span className="flex flex-col leading-tight">
          <span className="text-[15px] font-semibold tracking-tight text-[var(--text-main)]">
            CodePulse
          </span>
          {showTagline && (
            <span className="text-[11px] text-[var(--text-secondary)]">
              Practice consistently. Progress confidently.
            </span>
          )}
        </span>
      )}
    </span>
  );
}
