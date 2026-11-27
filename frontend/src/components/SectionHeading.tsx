export function SectionHeading({
  eyebrow,
  title,
  description,
  action,
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="flex flex-col gap-6 md:flex-row md:items-end md:justify-between">
      <div className="max-w-2xl">
        {eyebrow && <span className="eyebrow">{eyebrow}</span>}
        <h2 className="mt-4 text-3xl font-extrabold text-steel-50 sm:text-4xl">{title}</h2>
        {description && <p className="mt-3 text-sm leading-relaxed text-steel-400 sm:text-base">{description}</p>}
      </div>
      {action}
    </div>
  );
}
