export default function EmptyState({ icon: Icon, title, description, action }) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-[var(--border-subtle)] bg-[var(--bg-main)]/60 px-6 py-10 text-center">
      {Icon && <Icon className="h-8 w-8 text-[var(--text-secondary)]" />}
      <h3 className="mt-3 text-sm font-semibold text-[var(--text-main)]">{title}</h3>
      {description && (
        <p className="mt-1 max-w-sm text-xs leading-5 text-[var(--text-secondary)]">{description}</p>
      )}
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}
