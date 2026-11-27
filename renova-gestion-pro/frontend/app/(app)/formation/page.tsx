"use client";

import { useState } from "react";
import { api, loadPermissions } from "@/lib/api";
import { useApiData } from "@/lib/hooks";
import { date, label, money, number, today } from "@/lib/format";
import {
  Card,
  Empty,
  ErrorBanner,
  Field,
  Modal,
  PageHeader,
  StatusBadge,
  TableWrap,
  buttonClass,
  inputClass,
  secondaryButtonClass,
  tdClass,
  thClass,
} from "@/components/ui";

type Course = {
  id: number;
  code: string;
  title: string;
  objectives?: string;
  durationHours: number;
  prerequisites?: string;
  price: number;
  active: boolean;
};

type Session = {
  id: number;
  code: string;
  courseId: number;
  courseTitle: string;
  startDate: string;
  endDate?: string;
  location?: string;
  trainer?: string;
  capacity: number;
  enrolled: number;
  seatsLeft: number;
  status: string;
};

type Enrollment = {
  id: number;
  sessionId: number;
  sessionCode: string;
  courseTitle: string;
  learnerName: string;
  phone?: string;
  email?: string;
  status: string;
  attended: boolean;
  score?: number;
  certificateNumber?: string;
  certificateIssuedAt?: string;
  note?: string;
};

type SessionDetail = { session: Session; enrollments: Enrollment[] };

export default function TrainingPage() {
  const [tab, setTab] = useState<"sessions" | "catalogue">("sessions");
  const [error, setError] = useState<string | null>(null);
  const [detail, setDetail] = useState<SessionDetail | null>(null);
  const [sessionOpen, setSessionOpen] = useState(false);
  const [courseOpen, setCourseOpen] = useState(false);
  const [enrollOpen, setEnrollOpen] = useState(false);
  const [saving, setSaving] = useState(false);

  const [courseForm, setCourseForm] = useState({
    code: "",
    title: "",
    objectives: "",
    durationHours: "8",
    prerequisites: "",
    price: "0",
  });
  const [sessionForm, setSessionForm] = useState({
    courseId: "",
    startDate: today(),
    endDate: "",
    location: "",
    trainer: "",
    capacity: "10",
  });
  const [enrollForm, setEnrollForm] = useState({ learnerName: "", phone: "", email: "", note: "" });

  const canWrite = loadPermissions().training?.write;
  const courses = useApiData<Course[]>("/api/training/courses");
  const sessions = useApiData<Session[]>("/api/training/sessions");

  async function openDetail(id: number) {
    setError(null);
    try {
      setDetail(await api<SessionDetail>(`/api/training/sessions/${id}`));
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function createCourse(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/training/courses", {
        method: "POST",
        body: {
          code: courseForm.code || null,
          title: courseForm.title,
          objectives: courseForm.objectives || null,
          durationHours: Number(courseForm.durationHours || 0),
          prerequisites: courseForm.prerequisites || null,
          price: Number(courseForm.price || 0),
        },
      });
      setCourseOpen(false);
      await courses.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function createSession(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api("/api/training/sessions", {
        method: "POST",
        body: {
          courseId: Number(sessionForm.courseId),
          startDate: sessionForm.startDate,
          endDate: sessionForm.endDate || null,
          location: sessionForm.location || null,
          trainer: sessionForm.trainer || null,
          capacity: Number(sessionForm.capacity || 10),
        },
      });
      setSessionOpen(false);
      await sessions.reload();
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function enroll(event: React.FormEvent) {
    event.preventDefault();
    if (!detail) return;
    setSaving(true);
    setError(null);
    try {
      await api(`/api/training/sessions/${detail.session.id}/enrollments`, {
        method: "POST",
        body: {
          learnerName: enrollForm.learnerName,
          phone: enrollForm.phone || null,
          email: enrollForm.email || null,
          note: enrollForm.note || null,
        },
      });
      setEnrollOpen(false);
      setEnrollForm({ learnerName: "", phone: "", email: "", note: "" });
      await sessions.reload();
      await openDetail(detail.session.id);
    } catch (exception) {
      setError((exception as Error).message);
    } finally {
      setSaving(false);
    }
  }

  async function changeStatus(status: string) {
    if (!detail) return;
    setError(null);
    try {
      await api(`/api/training/sessions/${detail.session.id}/status?status=${status}`, { method: "POST" });
      await sessions.reload();
      await openDetail(detail.session.id);
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function attendance(enrollment: Enrollment, attended: boolean) {
    if (!detail) return;
    setError(null);
    try {
      await api(`/api/training/enrollments/${enrollment.id}/attendance`, {
        method: "POST",
        body: { attended, status: attended ? "PRESENT" : "ABSENT", score: null, note: null },
      });
      await openDetail(detail.session.id);
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  async function certificate(enrollment: Enrollment) {
    if (!detail) return;
    setError(null);
    try {
      await api(`/api/training/enrollments/${enrollment.id}/certificate`, { method: "POST" });
      await openDetail(detail.session.id);
    } catch (exception) {
      setError((exception as Error).message);
    }
  }

  return (
    <div>
      <PageHeader
        title="Formation"
        subtitle="Catalogue, sessions, feuille de présence et certificats numérotés."
        actions={
          canWrite ? (
            tab === "sessions" ? (
              <button type="button" className={buttonClass} onClick={() => setSessionOpen(true)}>
                Nouvelle session
              </button>
            ) : (
              <button type="button" className={buttonClass} onClick={() => setCourseOpen(true)}>
                Nouvelle formation
              </button>
            )
          ) : null
        }
      />
      <ErrorBanner message={error ?? courses.error ?? sessions.error} />

      <div className="mb-4 flex gap-2">
        {(["sessions", "catalogue"] as const).map((value) => (
          <button
            key={value}
            type="button"
            onClick={() => setTab(value)}
            className={`rounded-md px-3 py-1.5 text-sm capitalize ${
              tab === value ? "bg-emerald-700 text-white" : "bg-white text-slate-600 ring-1 ring-slate-200"
            }`}
          >
            {value}
          </button>
        ))}
      </div>

      {tab === "sessions" ? (
        <Card>
          {sessions.data && sessions.data.length === 0 ? <Empty>Aucune session planifiée.</Empty> : null}
          {sessions.data && sessions.data.length > 0 ? (
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Code</th>
                    <th className={thClass}>Formation</th>
                    <th className={thClass}>Date</th>
                    <th className={thClass}>Lieu</th>
                    <th className={thClass}>Inscrits</th>
                    <th className={thClass}>Statut</th>
                    <th className={thClass} />
                  </tr>
                </thead>
                <tbody>
                  {sessions.data.map((session) => (
                    <tr key={session.id}>
                      <td className={tdClass}>{session.code}</td>
                      <td className={tdClass}>{session.courseTitle}</td>
                      <td className={tdClass}>{date(session.startDate)}</td>
                      <td className={tdClass}>{session.location ?? "—"}</td>
                      <td className={tdClass}>
                        {session.enrolled}/{session.capacity}
                      </td>
                      <td className={tdClass}>
                        <StatusBadge status={session.status} />
                      </td>
                      <td className={tdClass}>
                        <button type="button" className={secondaryButtonClass} onClick={() => void openDetail(session.id)}>
                          Ouvrir
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          ) : null}
        </Card>
      ) : null}

      {tab === "catalogue" ? (
        <Card>
          {courses.data && courses.data.length === 0 ? <Empty>Aucune formation au catalogue.</Empty> : null}
          {courses.data && courses.data.length > 0 ? (
            <TableWrap>
              <table>
                <thead>
                  <tr>
                    <th className={thClass}>Code</th>
                    <th className={thClass}>Intitulé</th>
                    <th className={thClass}>Durée</th>
                    <th className={thClass}>Prérequis</th>
                    <th className={thClass}>Prix</th>
                  </tr>
                </thead>
                <tbody>
                  {courses.data.map((course) => (
                    <tr key={course.id}>
                      <td className={tdClass}>{course.code}</td>
                      <td className={tdClass}>{course.title}</td>
                      <td className={tdClass}>{number(course.durationHours, 1)} h</td>
                      <td className={tdClass}>{course.prerequisites ?? "—"}</td>
                      <td className={tdClass}>{money(course.price)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          ) : null}
        </Card>
      ) : null}

      <Modal open={sessionOpen} onClose={() => setSessionOpen(false)} title="Nouvelle session">
        <form onSubmit={createSession} className="space-y-3">
          <Field label="Formation">
            <select className={inputClass} value={sessionForm.courseId} onChange={(event) => setSessionForm({ ...sessionForm, courseId: event.target.value })} required>
              <option value="">Sélectionner…</option>
              {(courses.data ?? []).filter((course) => course.active).map((course) => (
                <option key={course.id} value={course.id}>
                  {course.code} — {course.title}
                </option>
              ))}
            </select>
          </Field>
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Début">
              <input className={inputClass} type="date" value={sessionForm.startDate} onChange={(event) => setSessionForm({ ...sessionForm, startDate: event.target.value })} required />
            </Field>
            <Field label="Fin">
              <input className={inputClass} type="date" value={sessionForm.endDate} onChange={(event) => setSessionForm({ ...sessionForm, endDate: event.target.value })} />
            </Field>
            <Field label="Capacité">
              <input className={inputClass} type="number" min="1" value={sessionForm.capacity} onChange={(event) => setSessionForm({ ...sessionForm, capacity: event.target.value })} />
            </Field>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Lieu">
              <input className={inputClass} value={sessionForm.location} onChange={(event) => setSessionForm({ ...sessionForm, location: event.target.value })} />
            </Field>
            <Field label="Formateur">
              <input className={inputClass} value={sessionForm.trainer} onChange={(event) => setSessionForm({ ...sessionForm, trainer: event.target.value })} />
            </Field>
          </div>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Création…" : "Planifier la session"}
          </button>
        </form>
      </Modal>

      <Modal open={courseOpen} onClose={() => setCourseOpen(false)} title="Nouvelle formation">
        <form onSubmit={createCourse} className="space-y-3">
          <div className="grid gap-3 sm:grid-cols-3">
            <Field label="Code">
              <input className={inputClass} value={courseForm.code} onChange={(event) => setCourseForm({ ...courseForm, code: event.target.value })} placeholder="Automatique" />
            </Field>
            <Field label="Intitulé">
              <input className={inputClass} value={courseForm.title} onChange={(event) => setCourseForm({ ...courseForm, title: event.target.value })} required />
            </Field>
            <Field label="Durée (h)">
              <input className={inputClass} type="number" min="0" value={courseForm.durationHours} onChange={(event) => setCourseForm({ ...courseForm, durationHours: event.target.value })} />
            </Field>
          </div>
          <Field label="Objectifs">
            <textarea className={inputClass} rows={2} value={courseForm.objectives} onChange={(event) => setCourseForm({ ...courseForm, objectives: event.target.value })} />
          </Field>
          <Field label="Prérequis">
            <input className={inputClass} value={courseForm.prerequisites} onChange={(event) => setCourseForm({ ...courseForm, prerequisites: event.target.value })} />
          </Field>
          <Field label="Prix">
            <input className={inputClass} type="number" min="0" value={courseForm.price} onChange={(event) => setCourseForm({ ...courseForm, price: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Création…" : "Ajouter au catalogue"}
          </button>
        </form>
      </Modal>

      <Modal open={Boolean(detail)} onClose={() => setDetail(null)} title={detail ? `Session ${detail.session.code}` : ""} wide>
        {detail ? (
          <div className="space-y-4">
            <div className="grid gap-3 text-sm sm:grid-cols-3">
              <p>
                <span className="block text-xs text-slate-500">Formation</span>
                {detail.session.courseTitle}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Dates</span>
                {date(detail.session.startDate)} → {date(detail.session.endDate)}
              </p>
              <p>
                <span className="block text-xs text-slate-500">Statut</span>
                <StatusBadge status={detail.session.status} />
              </p>
            </div>

            {canWrite ? (
              <div className="flex flex-wrap items-center gap-2">
                <select className={`${inputClass} max-w-48`} value={detail.session.status} onChange={(event) => void changeStatus(event.target.value)}>
                  {["PLANIFIEE", "OUVERTE", "EN_COURS", "TERMINEE", "ANNULEE"].map((value) => (
                    <option key={value} value={value}>
                      {label(value)}
                    </option>
                  ))}
                </select>
                <button type="button" className={buttonClass} onClick={() => setEnrollOpen(true)}>
                  Inscrire un apprenant
                </button>
              </div>
            ) : null}

            {detail.enrollments.length === 0 ? (
              <Empty>Aucun inscrit.</Empty>
            ) : (
              <TableWrap>
                <table>
                  <thead>
                    <tr>
                      <th className={thClass}>Apprenant</th>
                      <th className={thClass}>Statut</th>
                      <th className={thClass}>Certificat</th>
                      <th className={thClass} />
                    </tr>
                  </thead>
                  <tbody>
                    {detail.enrollments.map((enrollment) => (
                      <tr key={enrollment.id}>
                        <td className={tdClass}>
                          {enrollment.learnerName}
                          <span className="block text-xs text-slate-500">{enrollment.phone ?? enrollment.email ?? ""}</span>
                        </td>
                        <td className={tdClass}>
                          <StatusBadge status={enrollment.status} />
                        </td>
                        <td className={tdClass}>{enrollment.certificateNumber ?? "—"}</td>
                        <td className={tdClass}>
                          {canWrite ? (
                            <div className="flex flex-wrap gap-2">
                              <button type="button" className={secondaryButtonClass} onClick={() => void attendance(enrollment, true)}>
                                Présent
                              </button>
                              <button type="button" className={secondaryButtonClass} onClick={() => void attendance(enrollment, false)}>
                                Absent
                              </button>
                              {!enrollment.certificateNumber ? (
                                <button type="button" className={secondaryButtonClass} onClick={() => void certificate(enrollment)}>
                                  Certificat
                                </button>
                              ) : null}
                            </div>
                          ) : null}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </TableWrap>
            )}
          </div>
        ) : null}
      </Modal>

      <Modal open={enrollOpen} onClose={() => setEnrollOpen(false)} title="Inscrire un apprenant">
        <form onSubmit={enroll} className="space-y-3">
          <Field label="Nom complet">
            <input className={inputClass} value={enrollForm.learnerName} onChange={(event) => setEnrollForm({ ...enrollForm, learnerName: event.target.value })} required />
          </Field>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Téléphone">
              <input className={inputClass} value={enrollForm.phone} onChange={(event) => setEnrollForm({ ...enrollForm, phone: event.target.value })} />
            </Field>
            <Field label="Email">
              <input className={inputClass} type="email" value={enrollForm.email} onChange={(event) => setEnrollForm({ ...enrollForm, email: event.target.value })} />
            </Field>
          </div>
          <Field label="Note">
            <input className={inputClass} value={enrollForm.note} onChange={(event) => setEnrollForm({ ...enrollForm, note: event.target.value })} />
          </Field>
          <button type="submit" className={`${buttonClass} w-full`} disabled={saving}>
            {saving ? "Inscription…" : "Inscrire"}
          </button>
        </form>
      </Modal>
    </div>
  );
}
