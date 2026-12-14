import type { ReactNode, SelectHTMLAttributes, TextareaHTMLAttributes } from 'react';
import { cn } from '../ui';

function describedBy(id: string, hint?: string, error?: string): string | undefined {
  return [hint ? `${id}-hint` : '', error ? `${id}-error` : ''].filter(Boolean).join(' ') || undefined;
}

export function SelectField({ id, label, error, children, ...rest }: { id: string; label: string; error?: string; children: ReactNode } & SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <div className="mb-[22px]">
      <label htmlFor={id}>{label}</label>
      <select id={id} className={cn('input', error && 'border-err border-l-8')} aria-invalid={error ? true : undefined} aria-describedby={describedBy(id, undefined, error)} {...rest}>
        {children}
      </select>
      {error && (
        <p className="error-text" id={`${id}-error`}>
          Error: {error}
        </p>
      )}
    </div>
  );
}

export function TextAreaField({ id, label, ...rest }: { id: string; label: string } & TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return (
    <div className="mb-[22px]">
      <label htmlFor={id}>{label}</label>
      <textarea id={id} className="input min-h-[110px]" {...rest} />
    </div>
  );
}

/** A bordered radio or checkbox row, as the wireframes' `.opt`. */
export function ChoiceRow({
  id,
  type,
  name,
  checked,
  onChange,
  error,
  children,
}: {
  id: string;
  type: 'radio' | 'checkbox';
  name?: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
  error?: string;
  children: ReactNode;
}) {
  return (
    <div className={cn('mb-3 flex items-start gap-3.5 rounded-lg border-2 p-4', checked ? 'border-primary bg-primary-soft' : error ? 'border-err bg-white' : 'border-line bg-white')}>
      <input
        id={id}
        type={type}
        name={name}
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        className="mt-[3px] h-6 w-6 flex-none accent-primary"
      />
      <div>
        <label htmlFor={id} className="m-0 font-normal">
          {children}
        </label>
        {error && (
          <p className="error-text" id={`${id}-error`}>
            Error: {error}
          </p>
        )}
      </div>
    </div>
  );
}
