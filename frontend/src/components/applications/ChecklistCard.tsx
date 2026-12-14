import type { ReactNode } from 'react';
import { Card } from '../ui';

export function ChecklistCard({ id, title, items }: { id: string; title: string; items: ReactNode[] }) {
  return (
    <Card aria-labelledby={id}>
      <h2 id={id} className="text-[22px]">
        {title}
      </h2>
      <ul className="m-0 list-none p-0">
        {items.map((item, i) => (
          <li key={i} className="flex items-start gap-3 border-b border-line py-3 last:border-b-0">
            <span>{item}</span>
          </li>
        ))}
      </ul>
    </Card>
  );
}

export function WhatYouWillNeed() {
  return (
    <ChecklistCard
      id="need-h"
      title="What you will need"
      items={[
        'Your address for the last few years',
        'Details of your income and where your money comes from',
        'A passport or UK driving licence, in case we need it to confirm who you are',
        'The details of a UK bank account in your name to move your first deposit from',
      ]}
    />
  );
}
