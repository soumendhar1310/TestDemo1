import { Alert } from '../ui';

export interface SummaryItem {
  /** DOM id of the field the link moves focus to. */
  id: string;
  text: string;
}

/** "There are N things to fix" with a link to each field. Rendered as plain text, never as HTML. */
export function ErrorSummary({ items }: { items: SummaryItem[] }) {
  if (items.length === 0) return null;
  const count = items.length;
  return (
    <Alert tone="err" role="alert">
      <p id="error-summary-heading">
        <strong>
          There {count === 1 ? 'is 1 thing' : `are ${count} things`} to fix before you can continue
        </strong>
      </p>
      <ul className="m-0 mt-1.5 list-disc pl-5">
        {items.map((item) => (
          <li key={item.id}>
            <a
              className="link"
              href={`#${item.id}`}
              onClick={(e) => {
                const target = document.getElementById(item.id);
                if (target) {
                  e.preventDefault();
                  target.focus();
                }
              }}
            >
              {item.text}
            </a>
          </li>
        ))}
      </ul>
    </Alert>
  );
}
