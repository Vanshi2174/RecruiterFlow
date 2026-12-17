import React from 'react';

const STYLES: Record<string, string> = {
  RELEVANT: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  VALID: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  APPROVED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  SENT: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  REPLIED: 'bg-[#EEF4FF] text-[#3E6AE1] border-blue-200',
  PROCESSED: 'bg-[#EEF4FF] text-[#3E6AE1] border-blue-200',
  PENDING_REVIEW: 'bg-amber-50 text-amber-700 border-amber-200',
  PENDING_APPROVAL: 'bg-amber-50 text-amber-700 border-amber-200',
  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  DRAFT: 'bg-amber-50 text-amber-700 border-amber-200',
  UNVERIFIED: 'bg-slate-100 text-slate-600 border-slate-200',
  ORIGINAL: 'bg-slate-100 text-slate-700 border-slate-200',
  REJECTED: 'bg-rose-50 text-rose-700 border-rose-200',
  FAILED: 'bg-rose-50 text-rose-700 border-rose-200',
  INVALID: 'bg-rose-50 text-rose-700 border-rose-200',
  TEST: 'bg-[#EEF4FF] text-[#475569] border-blue-200/70',
  LIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  DEMO: 'bg-amber-50/90 text-amber-800 border-amber-200',
};

export const StatusBadge: React.FC<{ value: string; label?: string }> = ({ value, label }) => {
  const cls = STYLES[value] || 'bg-slate-100 text-slate-700 border-slate-200';
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${cls}`}>
      {label || value.replace(/_/g, ' ')}
    </span>
  );
};
