import type { ReactNode } from 'react';
import { Card, TextLink } from '../ui';

/**
 * A help card with a text link. Without `onActivate` the link only navigates (wireframes 03 and 04);
 * with it, the link opens the customer help agent panel passed as `extra` (wireframe 05).
 */
export function HelpAssistantCard({
  id,
  title,
  children,
  linkText,
  href,
  onActivate,
  extra,
}: {
  id: string;
  title: string;
  children: ReactNode;
  linkText: string;
  href: string;
  onActivate?: () => void;
  extra?: ReactNode;
}) {
  return (
    <Card id={id} aria-labelledby={`${id}-h`}>
      <h2 id={`${id}-h`} className="text-[22px]">
        {title}
      </h2>
      <p>{children}</p>
      <TextLink
        href={href}
        onClick={
          onActivate
            ? (e) => {
                e.preventDefault();
                onActivate();
              }
            : undefined
        }
      >
        {linkText}
      </TextLink>
      {extra}
    </Card>
  );
}
