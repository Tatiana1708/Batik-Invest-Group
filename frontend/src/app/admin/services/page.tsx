"use client";

import { useCallback, useEffect, useState } from "react";
import { ApiError, api, label } from "@/lib/api";
import { getToken } from "@/lib/auth";
import { bool, lines, num, text } from "@/lib/forms";
import type { ServiceCategory, ServiceDto } from "@/lib/types";
import { ErrorBanner, PageHeader, Spinner, SuccessBanner } from "@/components/admin/ui";

const categories: ServiceCategory[] = ["ELECTRICITE", "SANITAIRE", "JARDINAGE", "PEINTURE"];

export default function AdminServicesPage() {
  const [services, setServices] = useState<ServiceDto[]>([]);
  const [editing, setEditing] = useState<ServiceDto | "new" | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setServices(await api<ServiceDto[]>("/api/admin/services", { token: getToken() }));
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Chargement impossible.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function toggle(service: ServiceDto) {
    setError(null);
    setNotice(null);
    try {
      await api(`/api/admin/services/${service.id}/publication`, {
        method: "PATCH",
        token: getToken(),
        body: JSON.stringify({ published: !service.published }),
      });
      setNotice(service.published ? "Prestation dépubliée." : "Prestation publiée.");
      await load();
    } catch (exception) {
      setError(exception instanceof ApiError ? exception.message : "Action impossible.");
    }
  }

  async function save(form: FormData) {
    setBusy(true);
    setError(null);
    setNotice(null);
    const payload = {
      slug: text(form, "slug"),
      category: text(form, "category"),
      title: text(form, "title"),
      shortDescription: text(form, "shortDescription"),
      description: text(form, "description"),
      benefits: lines(form, "benefits"),
      zones: lines(form, "zones"),
      warranty: text(form, "warranty"),
      conditions: text(form, "conditions"),
      imageUrl: text(form, "imageUrl"),
      displayOrder: num(form, "displayOrder"),
      published: bool(form, "published"),
    };
    try {
      if (editing === "new") {
        await api("/api/admin/services", { method: "POST", token: getToken(), body: JSON.stringify(payload) });
        setNotice("Prestation créée.");
      } else if (editing) {
        await api(`/api/admin/services/${editing.id}`, {
          method: "PUT",
          token: getToken(),
          body: JSON.stringify(payload),
        });
        setNotice("Prestation mise à jour.");
      }
      setEditing(null);
      await load();
    } catch (exception) {
      setError(exception instanceof ApiError ? `${exception.message} ${exception.details.join(" ")}` : "Enregistrement impossible.");
    } finally {
      setBusy(false);
    }
  }

  const current = editing === "new" ? null : editing;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Contenu des services"
        subtitle="Pilotez les fiches publiques : descriptions, bénéfices, zones et publication. Une prestation dépubliée disparaît du site immédiatement."
      >
        <button type="button" onClick={() => setEditing("new")} className="btn btn-gold">
          Nouvelle prestation
        </button>
      </PageHeader>

      {error && <ErrorBanner message={error} />}
      {notice && <SuccessBanner message={notice} />}
      {loading && <Spinner />}

      {!loading && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="table-base">
              <thead>
                <tr>
                  <th>Prestation</th>
                  <th>Catégorie</th>
                  <th>Ordre</th>
                  <th>Publication</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {services.map((service) => (
                  <tr key={service.id}>
                    <td>
                      <p className="font-medium text-steel-100">{service.title}</p>
                      <p className="font-mono text-[0.68rem] text-steel-400">/{service.slug}</p>
                    </td>
                    <td className="text-xs text-steel-300">{label(service.category)}</td>
                    <td className="text-xs text-steel-300">{service.displayOrder}</td>
                    <td>
                      <button
                        type="button"
                        onClick={() => toggle(service)}
                        className={`badge ${service.published ? "badge-green" : ""}`}
                      >
                        {service.published ? "Publiée" : "Brouillon"}
                      </button>
                    </td>
                    <td>
                      <button
                        type="button"
                        onClick={() => setEditing(service)}
                        className="btn btn-outline !py-1.5 !text-xs"
                      >
                        Modifier
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {editing && (
        <form
          key={current?.id ?? "new"}
          onSubmit={(event) => {
            event.preventDefault();
            void save(new FormData(event.currentTarget));
          }}
          className="card p-6"
        >
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-bold text-steel-50">
              {editing === "new" ? "Nouvelle prestation" : `Modifier : ${current?.title}`}
            </h2>
            <button type="button" onClick={() => setEditing(null)} className="btn btn-ghost text-xs">
              Fermer
            </button>
          </div>

          <div className="mt-5 grid gap-4 md:grid-cols-2">
            <div>
              <label className="label" htmlFor="slug">Slug *</label>
              <input id="slug" name="slug" className="input" required pattern="[a-z0-9-]{3,80}" defaultValue={current?.slug ?? ""} placeholder="electricite" />
            </div>
            <div>
              <label className="label" htmlFor="category">Catégorie *</label>
              <select id="category" name="category" className="input" defaultValue={current?.category ?? "ELECTRICITE"}>
                {categories.map((category) => <option key={category} value={category}>{label(category)}</option>)}
              </select>
            </div>
            <div className="md:col-span-2">
              <label className="label" htmlFor="title">Titre *</label>
              <input id="title" name="title" className="input" required defaultValue={current?.title ?? ""} />
            </div>
            <div className="md:col-span-2">
              <label className="label" htmlFor="shortDescription">Accroche *</label>
              <input id="shortDescription" name="shortDescription" className="input" required defaultValue={current?.shortDescription ?? ""} />
            </div>
            <div className="md:col-span-2">
              <label className="label" htmlFor="description">Description *</label>
              <textarea id="description" name="description" className="input min-h-32" required defaultValue={current?.description ?? ""} />
            </div>
            <div>
              <label className="label" htmlFor="benefits">Bénéfices (une ligne par élément)</label>
              <textarea id="benefits" name="benefits" className="input" defaultValue={current?.benefits.join("\n") ?? ""} />
            </div>
            <div>
              <label className="label" htmlFor="zones">Zones (une ligne par zone)</label>
              <textarea id="zones" name="zones" className="input" defaultValue={current?.zones.join("\n") ?? ""} />
            </div>
            <div>
              <label className="label" htmlFor="warranty">Garantie</label>
              <textarea id="warranty" name="warranty" className="input" defaultValue={current?.warranty ?? ""} />
            </div>
            <div>
              <label className="label" htmlFor="conditions">Conditions</label>
              <textarea id="conditions" name="conditions" className="input" defaultValue={current?.conditions ?? ""} />
            </div>
            <div>
              <label className="label" htmlFor="imageUrl">Image (URL)</label>
              <input id="imageUrl" name="imageUrl" className="input" defaultValue={current?.imageUrl ?? ""} />
            </div>
            <div>
              <label className="label" htmlFor="displayOrder">Ordre d&apos;affichage</label>
              <input id="displayOrder" name="displayOrder" type="number" min={0} className="input" defaultValue={current?.displayOrder ?? 0} />
            </div>
            <label className="flex items-center gap-2 text-sm text-steel-200">
              <input type="checkbox" name="published" defaultChecked={current?.published ?? false} className="h-4 w-4 accent-[#e3a13c]" />
              Publier sur le site
            </label>
          </div>

          <div className="mt-5 flex justify-end gap-3">
            <button type="button" onClick={() => setEditing(null)} className="btn btn-outline">Annuler</button>
            <button type="submit" disabled={busy} className="btn btn-gold">Enregistrer</button>
          </div>
        </form>
      )}
    </div>
  );
}
