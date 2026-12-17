import React from 'react';

interface PageHeaderProps {
  eyebrow: string;
  title: string;
  description: string;
  actions?: React.ReactNode;
}

export const PageHeader: React.FC<PageHeaderProps> = ({ eyebrow, title, description, actions }) => (
  <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
    <div className="max-w-2xl">
      <p className="rf-eyebrow mb-2">{eyebrow}</p>
      <h1 className="font-serif text-3xl font-medium tracking-tight text-navy sm:text-4xl">{title}</h1>
      <p className="mt-2 text-sm leading-relaxed text-slateMuted">{description}</p>
    </div>
    {actions && <div className="flex flex-wrap items-center gap-3">{actions}</div>}
  </div>
);
