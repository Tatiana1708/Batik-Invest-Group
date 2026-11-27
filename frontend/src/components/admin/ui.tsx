export function PageHeader({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle?: string;
  children?: React.ReactNode;
}) {
  return (
    <div className="flex flex-col gap-4 border-b border-white/8 pb-6 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <h1 className="text-2xl font-extrabold text-steel-50 sm:text-3xl">{title}</h1>
        {subtitle && <p className="mt-2 max-w-2xl text-sm text-steel-400">{subtitle}</p>}
      </div>
      {children && <div className="flex flex-wrap gap-2">{children}</div>}
    </div>
  );
}

export function Metric({
  label,
  value,
  note,
  accent,
}: {
  label: string;
  value: number | string;
  note?: string;
  accent?: "gold" | "red" | "green" | "blue";
}) {
  const color =
    accent === "red"
      ? "text-red-300"
      : accent === "green"
        ? "text-green-300"
        : accent === "blue"
          ? "text-blue-300"
          : "text-gold-400";
  return (
    <div className="card p-5">
      <p className="text-[0.62rem] font-bold uppercase tracking-[0.14em] text-steel-400">{label}</p>
      <p className={`mt-2 text-3xl font-extrabold ${color}`}>{value}</p>
      {note && <p className="mt-1 text-xs text-steel-400">{note}</p>}
    </div>
  );
}

export function ErrorBanner({ message, details }: { message: string; details?: string[] }) {
  return (
    <div className="rounded-lg border border-red-400/30 bg-red-500/10 p-4">
      <p className="text-sm font-semibold text-red-100">{message}</p>
      {details && details.length > 0 && (
        <ul className="mt-2 list-inside list-disc space-y-1 text-xs text-red-100/80">
          {details.map((detail) => (
            <li key={detail}>{detail}</li>
          ))}
        </ul>
      )}
    </div>
  );
}

export function SuccessBanner({ message }: { message: string }) {
  return (
    <div className="rounded-lg border border-green-400/30 bg-green-500/10 p-3 text-sm font-medium text-green-100">
      {message}
    </div>
  );
}

export function Spinner({ label = "Chargement..." }: { label?: string }) {
  return (
    <div className="flex items-center gap-3 py-10 text-sm text-steel-400">
      <span className="h-4 w-4 animate-spin rounded-full border-2 border-white/20 border-t-gold-400" />
      {label}
    </div>
  );
}
