export default function Input({ label, id, error, helper, className = '', ...props }) {
  return (
    <div className={className}>
      {label && (
        <label htmlFor={id} className="block text-xs font-medium text-[var(--text-main)]">
          {label}
        </label>
      )}
      <input
        id={id}
        className={`mt-1 w-full rounded-lg border bg-[var(--bg-surface)] px-3 py-2 text-sm text-[var(--text-main)] placeholder:text-[var(--text-secondary)]/70 transition-colors focus:outline-none focus:ring-2 focus:ring-indigo-500/30 disabled:opacity-60 ${
          error
            ? 'border-red-400 focus:border-red-500'
            : 'border-[var(--border-subtle)] focus:border-indigo-500'
        }`}
        {...props}
      />
      {error && <p className="mt-1 text-xs text-red-600 dark:text-red-400">{error}</p>}
      {!error && helper && <p className="mt-1 text-[11px] text-[var(--text-secondary)]">{helper}</p>}
    </div>
  );
}
