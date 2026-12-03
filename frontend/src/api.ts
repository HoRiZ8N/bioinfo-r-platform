import { session } from "./session";
import type {
  Dataset,
  DatasetKind,
  ExperimentDetails,
  ExperimentSummary,
  JobDetails,
  JobSummary,
  Page,
  Params,
  SequenceInfo,
  TaskManifest,
  TaskStats,
  TaskSummary,
  TokenResponse,
  User,
} from "./types";

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = {};
  if (session.token) headers.Authorization = `Bearer ${session.token}`;
  let payload: BodyInit | undefined;
  if (body instanceof FormData) {
    payload = body;
  } else if (body !== undefined) {
    headers["Content-Type"] = "application/json";
    payload = JSON.stringify(body);
  }
  const response = await fetch(path, { method, headers, body: payload });
  if (response.status === 401 && session.token) {
    session.clear();
    location.hash = "#/login";
  }
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  if (!response.ok) {
    throw new ApiError(response.status, data?.message ?? `Ошибка ${response.status}`);
  }
  return data as T;
}

export async function downloadFile(path: string, filename: string): Promise<void> {
  const response = await fetch(path, { headers: { Authorization: `Bearer ${session.token}` } });
  if (!response.ok) throw new ApiError(response.status, "Не удалось скачать файл");
  saveBlob(await response.blob(), filename);
}

export function saveBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}

export const api = {
  register: (body: { email: string; password: string; fullName: string; organization?: string }) =>
    request<TokenResponse>("POST", "/api/auth/register", body),
  login: (body: { email: string; password: string }) => request<TokenResponse>("POST", "/api/auth/login", body),
  me: () => request<User>("GET", "/api/users/me"),
  updateProfile: (body: { fullName: string; organization: string }) => request<User>("PUT", "/api/users/me", body),
  changePassword: (body: { currentPassword: string; newPassword: string }) =>
    request<void>("PUT", "/api/users/me/password", body),

  tasks: () => request<TaskSummary[]>("GET", "/api/tasks"),
  task: (id: string) => request<TaskManifest>("GET", `/api/tasks/${id}`),

  submitJob: (taskId: string, params: Params) => request<JobDetails>("POST", "/api/jobs", { taskId, params }),
  jobs: (page = 0, size = 20, taskId?: string) =>
    request<Page<JobSummary>>("GET", `/api/jobs?page=${page}&size=${size}${taskId ? `&taskId=${taskId}` : ""}`),
  job: (id: string) => request<JobDetails>("GET", `/api/jobs/${id}`),
  deleteJob: (id: string) => request<void>("DELETE", `/api/jobs/${id}`),
  stats: () => request<TaskStats[]>("GET", "/api/stats"),

  submitExperiment: (body: { taskId: string; title?: string; params: Params; sweep: Record<string, unknown[]> }) =>
    request<ExperimentDetails>("POST", "/api/experiments", body),
  experiments: (page = 0, size = 20) => request<Page<ExperimentSummary>>("GET", `/api/experiments?page=${page}&size=${size}`),
  experiment: (id: string) => request<ExperimentDetails>("GET", `/api/experiments/${id}`),
  deleteExperiment: (id: string) => request<void>("DELETE", `/api/experiments/${id}`),

  datasets: (kind?: DatasetKind) => request<Dataset[]>("GET", `/api/datasets${kind ? `?kind=${kind}` : ""}`),
  uploadDataset: (file: File, kind?: DatasetKind) => {
    const form = new FormData();
    form.append("file", file);
    return request<Dataset>("POST", `/api/datasets${kind ? `?kind=${kind}` : ""}`, form);
  },
  deleteDataset: (id: string) => request<void>("DELETE", `/api/datasets/${id}`),
  sequences: (id: string, q: string) =>
    request<SequenceInfo[]>("GET", `/api/datasets/${id}/sequences?q=${encodeURIComponent(q)}`),
};

type JobListener = (job: JobSummary) => void;

const listeners = new Set<JobListener>();
let source: EventSource | null = null;

export function connectEvents(): void {
  if (source || !session.token) return;
  source = new EventSource(`/api/jobs/stream?access_token=${encodeURIComponent(session.token)}`);
  source.addEventListener("job", (event) => {
    const job = JSON.parse((event as MessageEvent<string>).data) as JobSummary;
    listeners.forEach((listener) => listener(job));
  });
}

export function disconnectEvents(): void {
  source?.close();
  source = null;
}

export function onJobEvent(listener: JobListener): () => void {
  listeners.add(listener);
  return () => listeners.delete(listener);
}
