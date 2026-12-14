import type { AnchorHTMLAttributes, ButtonHTMLAttributes, InputHTMLAttributes, ReactNode } from 'react';
import { Link, type LinkProps } from 'react-router-dom';

export function cn(...parts: (string | false | null | undefined)[]): string {
  return parts.filter(Boolean).join(' ');
}

export function Card({ tint, selected, className, children, ...rest }: { tint?: boolean; selected?: boolean; className?: string; children: ReactNode } & React.HTMLAttributes<HTMLElement>) {
  return (
    <section className={cn('card', tint && 'card-tint', selected && 'border-[3px] border-primary', className)} {...rest}>
      {children}
    </section>
  );
}

const BADGE_TONES = {
  ok: 'border-ok bg-ok-soft text-ok',
  warn: 'border-warn bg-warn-soft text-warn',
  err: 'border-err bg-err-soft text-err',
  info: 'border-info bg-info-soft text-info',
  neutral: 'border-neutral-edge bg-neutral-soft text-neutral-ink',
} as const;
export type Tone = keyof typeof BADGE_TONES;

export function Badge({ tone = 'neutral', children }: { tone?: Tone; children: ReactNode }) {
  return <span className={cn('badge', BADGE_TONES[tone])}>{children}</span>;
}

const ALERT_TONES = {
  info: 'border-info bg-info-soft',
  warn: 'border-warn bg-warn-soft',
  err: 'border-err bg-err-soft',
  ok: 'border-ok bg-ok-soft',
} as const;

export function Alert({ tone = 'info', role = 'status', children }: { tone?: keyof typeof ALERT_TONES; role?: 'status' | 'alert'; children: ReactNode }) {
  return (
    <div className={cn('alert', ALERT_TONES[tone])} role={role}>
      <svg className="h-6 w-6 flex-none" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
        <circle cx="12" cy="12" r="10" />
        <path d="M12 16v-4M12 8h.01" />
      </svg>
      <div>{children}</div>
    </div>
  );
}

const BTN_VARIANTS = {
  primary: 'bg-primary text-white',
  secondary: 'bg-surface text-primary',
  accent: 'border-accent bg-accent text-white',
} as const;
type Variant = keyof typeof BTN_VARIANTS;

export function Button({ variant = 'primary', className, ...rest }: { variant?: Variant } & ButtonHTMLAttributes<HTMLButtonElement>) {
  return <button className={cn('btn', BTN_VARIANTS[variant], 'disabled:cursor-not-allowed disabled:border-[#8A8472] disabled:bg-[#E4DFD3] disabled:text-[#4A4636]', className)} {...rest} />;
}

export function ButtonLink({ variant = 'primary', className, ...rest }: { variant?: Variant } & LinkProps) {
  return <Link className={cn('btn', BTN_VARIANTS[variant], className)} {...rest} />;
}

export function TextLink({ className, ...rest }: AnchorHTMLAttributes<HTMLAnchorElement>) {
  return <a className={cn('link', className)} {...rest} />;
}

export function Field({ id, label, hint, error, ...input }: { id: string; label: string; hint?: string; error?: string } & InputHTMLAttributes<HTMLInputElement>) {
  const describedBy = [hint ? `${id}-hint` : '', error ? `${id}-error` : ''].filter(Boolean).join(' ') || undefined;
  return (
    <div className="mb-[22px]">
      <label htmlFor={id}>{label}</label>
      {hint && (
        <p className="hint" id={`${id}-hint`}>
          {hint}
        </p>
      )}
      <input id={id} className={cn('input', error && 'border-err border-l-8')} aria-invalid={error ? true : undefined} aria-describedby={describedBy} {...input} />
      {error && (
        <p className="error-text" id={`${id}-error`}>
          Error: {error}
        </p>
      )}
    </div>
  );
}

export function PageHeading({ eyebrow, title, lead }: { eyebrow?: string; title: string; lead?: string }) {
  return (
    <>
      {eyebrow && <p className="mb-2 text-sm font-bold uppercase tracking-[.08em] text-accent">{eyebrow}</p>}
      <h1>{title}</h1>
      {lead && <p className="mb-7 text-xl text-muted">{lead}</p>}
    </>
  );
}
