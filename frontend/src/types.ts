export type JobStatus = "QUEUED" | "RUNNING" | "SUCCEEDED" | "FAILED";
export type DatasetKind = "ARCHIVE" | "TEXT" | "FASTA";
export type ParamType = "dna" | "number" | "integer" | "select" | "multiselect" | "stringList" | "idList" | "dataset";
export type Params = Record<string, unknown>;

export interface User {
  id: string;
  email: string;
  fullName: string;
  organization: string | null;
  createdAt: string;
}

export interface TokenResponse {
  accessToken: string;
  expiresIn: number;
  user: User;
}

export interface TaskSummary {
  id: string;
  order: number;
  title: string;
  summary: string;
}

export interface ParamDef {
  name: string;
  label: string;
  type: ParamType;
  required?: boolean;
  default?: unknown;
  options?: string[];
  optionLabels?: Record<string, string>;
  min?: number;
  max?: number;
  hint?: string;
  datasetKind?: DatasetKind;
  suggestFrom?: string;
}

export interface Preset {
  variant: number;
  values: Params;
  datasets?: Record<string, string>;
}

export interface TaskManifest extends TaskSummary {
  timeoutSec: number;
  params: ParamDef[];
  sweepable: string[];
  presets: Preset[];
}

export interface JobSummary {
  id: string;
  taskId: string;
  taskTitle: string;
  status: JobStatus;
  experimentId: string | null;
  params: Params;
  error: string | null;
  createdAt: string;
  finishedAt: string | null;
  durationMs: number | null;
}

export interface JobDetails extends JobSummary {
  result: unknown;
  startedAt: string | null;
}

export interface ExperimentSummary {
  id: string;
  taskId: string;
  taskTitle: string;
  title: string;
  sweep: Record<string, unknown[]>;
  createdAt: string;
}

export interface ExperimentDetails {
  experiment: ExperimentSummary;
  jobs: JobDetails[];
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface TaskStats {
  taskId: string;
  taskTitle: string;
  byStatus: Partial<Record<JobStatus, number>>;
  total: number;
}

export interface Dataset {
  id: string;
  name: string;
  kind: DatasetKind;
  sizeBytes: number;
  sequenceCount: number | null;
  system: boolean;
  createdAt: string;
}

export interface SequenceInfo {
  id: string;
  description: string;
  length: number;
}
