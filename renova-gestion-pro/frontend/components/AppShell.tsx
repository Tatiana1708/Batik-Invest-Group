"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import {
  api,
  clearSession,
  getToken,
  loadPermissions,
  loadUser,
  saveSession,
  type Permissions,
  type SessionUser,
} from "@/lib/api";

const NAV = [
  { href: "/dashboard", label: "Tableau de bord", module: "dashboard" },
  { href: "/tiers", label: "Clients & fournisseurs", module: "parties" },
  { href: "/stock", label: "Stock & showroom", module: "stock" },
  { href: "/documents", label: "Documents", module: "documents" },
  { href: "/tresorerie", label: "Trésorerie", module: "treasury" },
  { href: "/chantiers", label: "Chantiers", module: "projects" },
  { href: "/atelier", label: "Atelier & production", module: "workshop" },
  { href: "/formation", label: "Formation", module: "training" },
  { href: "/rh", label: "Personnel & paie", module: "hr" },
  { href: "/parametres", label: "Paramètres", module: "admin" },
];

const ROLE_LABELS: Record<string, string> = {
  ADMIN: "Administrateur",
  DIRECTION: "Direction",
  COMMERCIAL: "Commercial",
  COMPTABLE: "Comptable",
  CHEF_CHANTIER: "Chef de chantier",
  ATELIER: "Atelier",
  RH: "Ressources humaines",
  EMPLOYE: "Employé",
};

export default function AppShell({ children }: { children: ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const [status, setStatus] = useState<"loading" | "ready" | "anonymous">("loading");
  const [user, setUser] = useState<SessionUser | null>(null);
  const [permissions, setPermissions] = useState<Permissions>({});

  useEffect(() => {
    const stored = loadUser();
    const token = getToken();
    if (!stored || !token) {
      router.replace("/login");
      setStatus("anonymous");
      return;
    }
    setUser(stored);
    setPermissions(loadPermissions());
    setStatus("ready");

    api<{ user: SessionUser; permissions: Permissions }>("/api/auth/me")
      .then((me) => {
        setUser(me.user);
        setPermissions(me.permissions);
        saveSession(token, me.user, me.permissions);
      })
      .catch(() => {
        clearSession();
        router.replace("/login");
      });
  }, [router]);

  function logout() {
    clearSession();
    router.replace("/login");
  }

  if (status !== "ready" || !user) {
    return (
      <div className="flex min-h-screen items-center justify-center text-sm text-slate-500">
        Chargement de la session…
      </div>
    );
  }

  const items = NAV.filter((item) => permissions[item.module]?.read);

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="mx-auto flex max-w-[1500px] flex-col md:flex-row">
        <aside className="w-full shrink-0 border-b border-slate-200 bg-white md:min-h-screen md:w-64 md:border-b-0 md:border-r">
          <div className="px-5 py-5">
            <p className="text-xs font-semibold uppercase tracking-widest text-emerald-700">Renova</p>
            <p className="text-lg font-semibold text-slate-900">Gestion Pro</p>
            <p className="mt-1 text-xs text-slate-500">Peinture · Étanchéité · Résine · CNC</p>
          </div>
          <nav className="flex gap-1 overflow-x-auto px-3 pb-3 md:flex-col md:overflow-visible">
            {items.map((item) => {
              const active = pathname === item.href;
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  className={`whitespace-nowrap rounded-md px-3 py-2 text-sm transition ${
                    active
                      ? "bg-emerald-50 font-medium text-emerald-800"
                      : "text-slate-600 hover:bg-slate-50 hover:text-slate-900"
                  }`}
                >
                  {item.label}
                </Link>
              );
            })}
          </nav>
          <div className="hidden px-5 py-4 md:block">
            <div className="rounded-lg bg-slate-50 p-3">
              <p className="text-sm font-medium text-slate-900">{user.fullName}</p>
              <p className="text-xs text-slate-500">{ROLE_LABELS[user.role] ?? user.role}</p>
              <button
                type="button"
                onClick={logout}
                className="mt-3 text-xs font-medium text-rose-600 hover:underline"
              >
                Se déconnecter
              </button>
            </div>
          </div>
        </aside>

        <div className="min-w-0 flex-1">
          <header className="flex items-center justify-between border-b border-slate-200 bg-white px-5 py-3 md:hidden">
            <span className="text-sm font-semibold text-slate-900">RENOVA GESTION PRO</span>
            <button type="button" onClick={logout} className="text-xs font-medium text-rose-600">
              Déconnexion
            </button>
          </header>
          <main className="p-4 md:p-8">{children}</main>
        </div>
      </div>
    </div>
  );
}
