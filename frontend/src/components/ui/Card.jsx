export default function Card({ children, className = '', ...props }) {
  return (
    <div
      className={`rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] p-5 transition-colors ${className}`}
      {...props}
    >
      {children}
    </div>
  );
}
