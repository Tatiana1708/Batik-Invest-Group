"use client";

import { useApiData } from "@/lib/hooks";
import { date, label, money } from "@/lib/format";
import { Card, Empty, ErrorBanner, PageHeader, StatusBadge, TableWrap, tdClass, thClass } from "@/components/ui";

type MonthlyPoint = { month: string; sales: number; expenses: number };
type Account = { id: number; name: string; type: string; balance: number };
type LowStock = { id: number; code: string; name: string; stock: number; minStock: number };
type Project = {
  id: number;
  code: string;
  name: string;
  status: string;
  progressPercent: number;
  budgetTotal: number;
  realCost: number;
  revenue: number;
  margin: number;
};
type ProductionOrder = { id: number; reference: string; description: string; machine: string; status: string };

type Dashboard = {
  generatedAt: string;
  salesPeriod: number;
  salesMonth: number;
  salesPreviousMonth: number;
  receivables: number;
  unpaidInvoices: number;
  overdueInvoices: number;
  treasuryBalance: number;
  lowStockCount: number;
  projectsBudget: number;
  projectsCost: number;
  activeProjects: number;
  productionInProgress: number;
  upcomingSessions: number;
  activeEmployees: number;
  clients: number;
  monthlySales: MonthlyPoint[];
  accounts: Account[];
  lowStock: LowStock[];
  projects: Project[];
  productionQueue: ProductionOrder[];
};

function Kpi({ title, value, hint }: { title: string; value: string; hint?: string }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-xs">
      <p className="text-xs font-medium uppercase tracking-wide text-slate-500">{title}</p>
      <p className="mt-2 text-xl font-semibold text-slate-900">{value}</p>
      {hint ? <p className="mt-1 text-xs text-slate-400">{hint}</p> : null}
    </div>
  );
}

export default function DashboardPage() {
  const { data, error, loading } = useApiData<Dashboard>("/api/dashboard");
  const maxMonthly = Math.max(1, ...(data?.monthlySales ?? []).map((point) => Math.max(point.sales, point.expenses)));

  return (
    <div>
      <PageHeader
        title="Tableau de bord"
        subtitle={data ? `Situation au ${date(data.generatedAt)} · montants en XAF` : "Chargement des indicateurs…"}
      />
      <ErrorBanner message={error} />

      {loading && !data ? <p className="text-sm text-slate-500">Chargement…</p> : null}

      {data ? (
        <>
          <div className="grid grid-cols-1 gap-8">
            <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
              <Kpi
                title="Ventes du mois"
                value={money(data.salesMonth)}
                hint={`Mois précédent : ${money(data.salesPreviousMonth)}`}
              />
              <Kpi
                title="Créances clients"
                value={money(data.receivables)}
                hint={`${data.unpaidInvoices} facture(s) ouvertes · ${data.overdueInvoices} en retard`}
              />
              <Kpi title="Solde trésorerie" value={money(data.treasuryBalance)} hint="Initial + recettes − dépenses" />
              <Kpi title="Alertes stock" value={String(data.lowStockCount)} hint="Articles sous le seuil minimum" />
            </div>

            <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
              <Kpi title="Chantiers actifs" value={String(data.activeProjects)} hint={`Budget : ${money(data.projectsBudget)}`} />
              <Kpi title="Coûts chantiers engagés" value={money(data.projectsCost)} />
              <Kpi title="Production en cours" value={String(data.productionInProgress)} hint="Ordres CNC / laser" />
              <Kpi
                title="Effectif actif"
                value={String(data.activeEmployees)}
                hint={`${data.clients} clients · ${data.upcomingSessions} session(s) de formation`}
              />
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <Card title="Ventes et dépenses (6 derniers mois)">
                {data.monthlySales.length === 0 ? (
                  <Empty>Aucun mouvement sur la période.</Empty>
                ) : (
                  <div className="space-y-3">
                    {data.monthlySales.map((point) => (
                      <div key={point.month}>
                        <div className="mb-1 flex justify-between text-xs text-slate-500">
                          <span>{point.month}</span>
                          <span>
                            {money(point.sales)} · dépenses {money(point.expenses)}
                          </span>
                        </div>
                        <div className="flex gap-1">
                          <div
                            className="h-2 rounded bg-emerald-500"
                            style={{ width: `${(point.sales / maxMonthly) * 100}%` }}
                          />
                          <div
                            className="h-2 rounded bg-rose-400"
                            style={{ width: `${(point.expenses / maxMonthly) * 100}%` }}
                          />
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </Card>

              <Card title="Comptes de trésorerie">
                {data.accounts.length === 0 ? (
                  <Empty>Aucun compte configuré.</Empty>
                ) : (
                  <TableWrap>
                    <table>
                      <thead>
                        <tr>
                          <th className={thClass}>Compte</th>
                          <th className={thClass}>Type</th>
                          <th className={thClass}>Solde</th>
                        </tr>
                      </thead>
                      <tbody>
                        {data.accounts.map((account) => (
                          <tr key={account.id}>
                            <td className={tdClass}>{account.name}</td>
                            <td className={tdClass}>{label(account.type)}</td>
                            <td className={tdClass}>{money(account.balance)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </TableWrap>
                )}
              </Card>
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <Card title="Chantiers en cours">
                {data.projects.length === 0 ? (
                  <Empty>Aucun chantier actif.</Empty>
                ) : (
                  <TableWrap>
                    <table>
                      <thead>
                        <tr>
                          <th className={thClass}>Chantier</th>
                          <th className={thClass}>Avancement</th>
                          <th className={thClass}>Marge</th>
                          <th className={thClass}>Statut</th>
                        </tr>
                      </thead>
                      <tbody>
                        {data.projects.map((project) => (
                          <tr key={project.id}>
                            <td className={tdClass}>
                              <span className="font-medium">{project.code}</span>
                              <span className="block text-xs text-slate-500">{project.name}</span>
                            </td>
                            <td className={tdClass}>{Number(project.progressPercent ?? 0)} %</td>
                            <td className={tdClass}>{money(project.margin)}</td>
                            <td className={tdClass}>
                              <StatusBadge status={project.status} />
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </TableWrap>
                )}
              </Card>

              <Card title="File de production">
                {data.productionQueue.length === 0 ? (
                  <Empty>Aucun ordre en file.</Empty>
                ) : (
                  <ul className="space-y-3">
                    {data.productionQueue.map((order) => (
                      <li key={order.id} className="flex items-center justify-between gap-3">
                        <div>
                          <p className="text-sm font-medium text-slate-900">{order.reference}</p>
                          <p className="text-xs text-slate-500">
                            {order.description} · {order.machine}
                          </p>
                        </div>
                        <StatusBadge status={order.status} />
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            </div>

            <Card title="Stock à réapprovisionner">
              {data.lowStock.length === 0 ? (
                <Empty>Aucune alerte de stock.</Empty>
              ) : (
                <TableWrap>
                  <table>
                    <thead>
                      <tr>
                        <th className={thClass}>Article</th>
                        <th className={thClass}>Stock</th>
                        <th className={thClass}>Seuil</th>
                      </tr>
                    </thead>
                    <tbody>
                      {data.lowStock.map((article) => (
                        <tr key={article.id}>
                          <td className={tdClass}>
                            {article.code} — {article.name}
                          </td>
                          <td className={tdClass}>{article.stock}</td>
                          <td className={tdClass}>{article.minStock}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </TableWrap>
              )}
            </Card>
          </div>
        </>
      ) : null}
    </div>
  );
}
