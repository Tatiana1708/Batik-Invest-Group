"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { ApiError, api, formatDate, label } from "@/lib/api";
import { getToken } from "@/lib/auth";
import type { PageResponse, RequestSummary } from "@/lib/types";
import { ErrorBanner, PageHeader, Spinner } from "@/components/admin/ui";
import { StatusBadge } from "@/components/StatusBadge";

const statuses = [
  "NOUVELLE",
  "A_QUALIFIER",
  "EN_COURS",
  "EN_ATTENTE_CLIENT",
  "DEVIS_TRANSMIS",
  "ACCEPTEE",
  "REFUSEE_PERDUE",
  "TERMINEE_CLOTUREE",
];

const types = ["SERVICE", "VEHICULE_VENTE", "VEHICULE_LOCATION", "PARTENARIAT", "AUTRE"];

export default function AdminRequestsPage() {
  const [status, setStatus] = useState("");
  const [type, setType] = useState("");
  const [query, setQuery] = useState("");
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<RequestSummary> | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const params = new URLSearchParams({ page: String(page), size: "20" });
      if (status) params.set("status", status);
      if (type) params.set("type", type);
      if (search) params.set("q", search);
      setData(await api<PageResponse<RequestSummary>>(`/api/admin/requests?${params.toString()}`, { token: getToken() }));
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Chargement impossible.");
    } finally {
      setLoading(false);
    }
  }, [status, type, search, page]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Demandes & prospects"
        subtitle="Toutes les demandes reçues, avec priorité, affectation et statut. Les notes internes ne sont jamais visibles par le client."
      >
        <a href={`${process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080"}/api/admin/requests/export.csv`} className="btn btn-outline" onClick={(event) => {
          event.preventDefault();
          const token = getToken();
          const base = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";
          fetch(`${base}/api/admin/requests/export.csv`, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
            .then((response) => response.blob())
            .then((blob) => {
              const url = URL.createObjectURL(blob);
              const link = document.createElement("a");
              link.href = url;
              link.download = "demandes.csv";
              link.click();
              URL.revokeObjectURL(url);
            })
            .catch(() => setError("Export impossible."));
        }}>
          Exporter en CSV
        </a>
      </PageHeader>

      <form
        className="card grid gap-3 p-4 md:grid-cols-[1fr_180px_180px_auto]"
        onSubmit={(event) => {
          event.preventDefault();
          setPage(0);
          setSearch(query);
        }}
      >
        <input
          className="input"
          placeholder="Référence, nom, téléphone ou email"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
        <select
          className="input"
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
        >
          <option value="">Tous les statuts</option>
          {statuses.map((value) => (
            <option key={value} value={value}>{label(value)}</option>
          ))}
        </select>
        <select
          className="input"
          value={type}
          onChange={(event) => {
            setType(event.target.value);
            setPage(0);
          }}
        >
          <option value="">Tous les types</option>
          {types.map((value) => (
            <option key={value} value={value}>{label(value)}</option>
          ))}
        </select>
        <button type="submit" className="btn btn-gold">Rechercher</button>
      </form>

      {error && <ErrorBanner message={error} />}
      {loading && <Spinner />}

      {data && !loading && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="table-base">
              <thead>
                <tr>
                  <th>Référence</th>
                  <th>Client</th>
                  <th>Sujet</th>
                  <th>Priorité</th>
                  <th>Statut</th>
                  <th>Affectée à</th>
                  <th>Reçue</th>
                </tr>
              </thead>
              <tbody>
                {data.content.map((request) => (
                  <tr key={request.id}>
                    <td>
                      <Link href={`/admin/demandes/${request.id}`} className="font-mono text-xs text-gold-300 hover:underline">
                        {request.reference}
                      </Link>
                      <p className="mt-0.5 text-[0.68rem] text-steel-400">{label(request.type)}</p>
                    </td>
                    <td>
                      <p className="font-medium text-steel-100">{request.fullName}</p>
                      <p className="text-xs text-steel-400">{request.phone}</p>
                    </td>
                    <td className="max-w-[240px]">
                      <p className="truncate text-steel-200">{request.subject}</p>
                      <p className="text-xs text-steel-400">{request.city ?? "—"}</p>
                    </td>
                    <td><StatusBadge value={request.priority} /></td>
                    <td><StatusBadge value={request.status} /></td>
                    <td className="text-xs text-steel-300">{request.assignedToName ?? "Non affectée"}</td>
                    <td className="whitespace-nowrap text-xs text-steel-400">{formatDate(request.createdAt)}</td>
                  </tr>
                ))}
                {data.content.length === 0 && (
                  <tr>
                    <td colSpan={7} className="py-10 text-center text-sm text-steel-400">
                      Aucune demande ne correspond à ces critères.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
          <div className="flex items-center justify-between border-t border-white/8 px-4 py-3 text-xs text-steel-400">
            <span>{data.totalElements} demande(s)</span>
            <div className="flex items-center gap-2">
              <button
                type="button"
                disabled={page === 0}
                onClick={() => setPage((value) => Math.max(0, value - 1))}
                className="btn btn-outline !py-1.5 !text-xs"
              >
                Précédent
              </button>
              <span>Page {data.page + 1} / {Math.max(1, data.totalPages)}</span>
              <button
                type="button"
                disabled={data.page + 1 >= data.totalPages}
                onClick={() => setPage((value) => value + 1)}
                className="btn btn-outline !py-1.5 !text-xs"
              >
                Suivant
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
