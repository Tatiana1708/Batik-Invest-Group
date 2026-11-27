"use client";

import Image from "next/image";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { LayoutDashboard, Inbox, Car, CalendarCheck, Sparkles, Users, ScrollText } from "lucide-react";
import { api, label } from "@/lib/api";
import { clearSession, getStoredUser, getToken, saveUser } from "@/lib/auth";
import type { UserDto } from "@/lib/types";

const nav = [
  { href: "/admin", title: "Tableau de bord", icon: LayoutDashboard },
  { href: "/admin/demandes", title: "Demandes", icon: Inbox },
  { href: "/admin/vehicules", title: "Véhicules", icon: Car },
  { href: "/admin/locations", title: "Locations", icon: CalendarCheck },
  { href: "/admin/services", title: "Services", icon: Sparkles },
  { href: "/admin/utilisateurs", title: "Utilisateurs", icon: Users, adminOnly: true },
  { href: "/admin/journal", title: "Journal & alertes", icon: ScrollText, adminOnly: true },
];

export function AdminShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const [user, setUser] = useState<UserDto | null>(null);
  const [ready, setReady] = useState(false);
  const [open, setOpen] = useState(false);

  const isLogin = pathname === "/admin/login";

  useEffect(() => {
    if (isLogin) {
      setReady(true);
      return;
    }
    const token = getToken();
    if (!token) {
      router.replace("/admin/login");
      return;
    }
    setUser(getStoredUser());
    api<UserDto>("/api/auth/me", { token })
      .then((current) => {
        setUser(current);
        saveUser(current);
      })
      .catch(() => {
        clearSession();
        router.replace("/admin/login");
      })
      .finally(() => setReady(true));
  }, [isLogin, router]);

  if (isLogin) {
    return <>{children}</>;
  }

  if (!ready) {
    return (
      <div className="grid min-h-screen place-items-center">
        <span className="h-6 w-6 animate-spin rounded-full border-2 border-white/20 border-t-gold-400" />
      </div>
    );
  }

  const logout = () => {
    clearSession();
    router.replace("/admin/login");
  };

  const visibleNav = nav.filter((item) => !item.adminOnly || user?.role === "ADMIN");

  return (
    <div className="min-h-screen bg-navy-950 lg:flex">
      <aside className="hidden w-64 shrink-0 border-r border-white/8 bg-navy-900/60 p-5 lg:flex lg:flex-col">
        <Link href="/admin" className="flex items-center gap-3">
          <Image
            src="/brand/logo-mark.webp"
            alt="Batik Invest Group"
            width={320}
            height={320}
            className="h-10 w-10 rounded-lg object-cover ring-1 ring-white/15"
          />
          <span>
            <span className="block text-xs font-extrabold tracking-[0.14em] text-steel-50">BATIK INVEST</span>
            <span className="block text-[0.55rem] font-semibold tracking-[0.28em] text-gold-400">BACK-OFFICE</span>
          </span>
        </Link>

        <nav className="mt-8 space-y-1">
          {visibleNav.map((item) => {
            const active = item.href === "/admin" ? pathname === "/admin" : pathname.startsWith(item.href);
            const Icon = item.icon;
            return (
              <Link
                key={item.href}
                href={item.href}
                className={`flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${
                  active ? "bg-gold-500/12 text-gold-300" : "text-steel-300 hover:bg-white/5 hover:text-steel-50"
                }`}
              >
                <Icon className="h-4 w-4 shrink-0 opacity-70" aria-hidden="true" />
                {item.title}
              </Link>
            );
          })}
        </nav>

        <div className="mt-auto space-y-3 border-t border-white/8 pt-4">
          <div>
            <p className="text-sm font-semibold text-steel-100">{user?.fullName ?? "Session"}</p>
            <p className="text-xs text-steel-400">{user ? label(user.role) : ""}</p>
          </div>
          <Link href="/" className="block text-xs text-steel-400 hover:text-gold-300">
            ← Retour au site public
          </Link>
          <button type="button" onClick={logout} className="btn btn-outline w-full text-xs">
            Se déconnecter
          </button>
        </div>
      </aside>

      <div className="min-w-0 flex-1">
        <header className="sticky top-0 z-30 flex items-center justify-between gap-3 border-b border-white/8 bg-navy-950/90 px-4 py-3 backdrop-blur lg:hidden">
          <Link href="/admin" className="text-xs font-extrabold tracking-[0.14em] text-steel-50">
            BATIK <span className="text-gold-400">BACK-OFFICE</span>
          </Link>
          <button
            type="button"
            onClick={() => setOpen((value) => !value)}
            className="rounded-lg border border-white/15 px-3 py-1.5 text-xs text-steel-200"
          >
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                        {open ? (
                          <path d="m6 6 12 12M18 6 6 18" stroke="currentColor" strokeWidth="1.8" />
                        ) : (
                          <path d="M4 7h16M4 12h16M4 17h16" stroke="currentColor" strokeWidth="1.8" />
                        )}
                      </svg>
          </button>
        </header>

        {open && (
          <div className="border-b border-white/8 bg-navy-900/90 px-4 py-3 lg:hidden">
            <div className="grid grid-cols-2 gap-2">
              {visibleNav.map((item) => (
                <Link
                  key={item.href}
                  href={item.href}
                  onClick={() => setOpen(false)}
                  className="rounded-lg bg-white/5 px-3 py-2 text-sm text-steel-200"
                >
                  {item.title}
                </Link>
              ))}
            </div>
            <button type="button" onClick={logout} className="btn btn-outline mt-3 w-full text-xs">
              Se déconnecter
            </button>
          </div>
        )}

        <main className="p-4 sm:p-6 lg:p-8">{children}</main>
      </div>
    </div>
  );
}
