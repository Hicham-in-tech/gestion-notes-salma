import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from "react";
import { Loader2 } from "lucide-react";
import { errorMessage, type Decision } from "../api";

/* ---------- Toasts ---------- */
type Toast = { id: number; text: string; error?: boolean };
const ToastContext = createContext<(text: string, error?: boolean) => void>(() => {});

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const push = useCallback((text: string, error = false) => {
    const id = Date.now() + Math.random();
    setToasts((t) => [...t, { id, text, error }]);
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 4500);
  }, []);
  return (
    <ToastContext.Provider value={push}>
      {children}
      <div className="toasts" role="status">
        {toasts.map((t) => <div key={t.id} className={"toast" + (t.error ? " error" : "")}>{t.text}</div>)}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const push = useContext(ToastContext);
  return {
    ok: (text: string) => push(text),
    fail: (e: unknown) => push(errorMessage(e), true),
  };
}

/* ---------- Data loading ---------- */
export function useLoad<T>(loader: () => Promise<T>, deps: unknown[]) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [tick, setTick] = useState(0);
  useEffect(() => {
    let alive = true;
    setLoading(true);
    setError(null);
    loader()
      .then((d) => alive && setData(d))
      .catch((e) => alive && setError(errorMessage(e)))
      .finally(() => alive && setLoading(false));
    return () => { alive = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, tick]);
  return { data, error, loading, reload: () => setTick((t) => t + 1), setData };
}

/* ---------- Small components ---------- */
export function PageHead({ title, subtitle, children }: { title: string; subtitle?: string; children?: ReactNode }) {
  return (
    <div className="page-head">
      <div>
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {children && <div className="actions">{children}</div>}
    </div>
  );
}

export function Loading() {
  return <div className="loading"><Loader2 className="spin" /></div>;
}

export function ErrorBox({ message }: { message: string | null }) {
  return message ? <div className="alert error">{message}</div> : null;
}

export function Modal({ title, onClose, children, footer, wide }: { title: string; onClose: () => void; children: ReactNode; footer?: ReactNode; wide?: boolean }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);
  return (
    <div className="overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={"modal" + (wide ? " wide" : "")} role="dialog" aria-modal="true" aria-label={title}>
        <h2>{title}</h2>
        {children}
        {footer && <div className="modal-foot">{footer}</div>}
      </div>
    </div>
  );
}

export function Confirm({ text, onConfirm, onClose }: { text: string; onConfirm: () => Promise<void> | void; onClose: () => void }) {
  const [busy, setBusy] = useState(false);
  return (
    <Modal title="Confirmation" onClose={onClose} footer={<>
      <button className="btn btn-ghost" onClick={onClose}>Annuler</button>
      <button className="btn btn-dark" disabled={busy} onClick={async () => { setBusy(true); try { await onConfirm(); onClose(); } finally { setBusy(false); } }}>Confirmer</button>
    </>}>
      <p className="muted" style={{ margin: 0 }}>{text}</p>
    </Modal>
  );
}

export function Field({ label, children, full }: { label: string; children: ReactNode; full?: boolean }) {
  return <div className={"field" + (full ? " full" : "")}><label>{label}</label>{children}</div>;
}

const DECISION: Record<Decision, [string, string]> = {
  ADMIS: ["success", "Admis"],
  RATTRAPAGE: ["warning", "Rattrapage"],
  AJOURNE: ["danger", "Ajourné"],
  INCOMPLET: ["neutral", "Incomplet"],
};
export function DecisionBadge({ d }: { d: Decision }) {
  const [tone, label] = DECISION[d] ?? ["neutral", d];
  return <span className={"badge " + tone}>{label}</span>;
}

const LIGNE: Record<string, [string, string]> = {
  VALIDE: ["success", "Validée"], COMPENSE: ["primary", "Compensée"], NON_VALIDE: ["danger", "Non validée"], NON_SAISIE: ["neutral", "Non saisie"],
};
export function LigneBadge({ s }: { s: string }) {
  const [tone, label] = LIGNE[s] ?? ["neutral", s];
  return <span className={"badge " + tone}>{label}</span>;
}

/** Jauge semi-circulaire (carte sombre de l'accueil). */
export function Gauge({ value, max = 20, label }: { value: number | null; max?: number; label?: string }) {
  const ratio = value === null ? 0 : Math.max(0, Math.min(1, value / max));
  const r = 80, cx = 100, cy = 95;
  const arc = Math.PI * r;
  return (
    <div>
      <svg viewBox="0 0 200 120" width="100%" style={{ maxWidth: 230, display: "block", margin: "0 auto" }} aria-label={label}>
        <path d={`M ${cx - r} ${cy} A ${r} ${r} 0 0 1 ${cx + r} ${cy}`} fill="none" stroke="#3f3f46" strokeWidth="12" strokeLinecap="round" />
        <path d={`M ${cx - r} ${cy} A ${r} ${r} 0 0 1 ${cx + r} ${cy}`} fill="none" stroke="#5b1cf2" strokeWidth="12" strokeLinecap="round"
          strokeDasharray={`${arc * ratio} ${arc}`} />
        <circle cx={cx - r} cy={cy} r="7" fill="#5b1cf2" />
        <circle cx={cx + r} cy={cy} r="7" fill="#5b1cf2" />
        <text x={cx} y={cy - 8} textAnchor="middle" fill="#fff" fontFamily="Inter Tight, Inter, sans-serif" fontWeight="800" fontSize="34" letterSpacing="-1.5">
          {value === null ? "—" : value.toFixed(2)}
        </text>
      </svg>
      {label && <div className="caption">{label}</div>}
    </div>
  );
}

export function Rings() {
  return <div className="rings" aria-hidden><span /><span /><span /></div>;
}
