import { AdminShell } from "@/components/admin/AdminShell";

export const metadata = { title: "Back-office" };

export default function AdminLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <AdminShell>{children}</AdminShell>;
}
