import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, CheckCircle2, FileText, Mail, Search, ShieldCheck, Sparkles } from 'lucide-react';

export const OverviewPage: React.FC = () => {
  return (
    <div className="space-y-16 py-4">
      {/* Open Talk-inspired editorial hero */}
      <section className="rounded-3xl border border-slate-200/70 bg-gradient-to-b from-[#F5F8FD] to-white px-6 py-12 shadow-card sm:px-12 sm:py-16">
        <div className="grid items-center gap-12 lg:grid-cols-12">
          <div className="lg:col-span-6">
            <p className="rf-eyebrow mb-4">AI Recruitment &amp; Outreach Coach</p>
            <h1 className="font-serif text-4xl font-medium leading-[1.12] tracking-tight text-navy sm:text-5xl">
              Automate C2C outreach until every candidate lands clearly.
            </h1>
            <p className="mt-5 text-base leading-relaxed text-slateMuted">
              RecruitFlow AI discovers US contract roles from the last 24 hours, filters out bench-marketing noise,
              tailors DOCX &amp; PDF resumes with Gemini AI without fabricating experience, and dispatches threaded
              Gmail outreach with full operator approval.
            </p>
            <div className="mt-8 flex flex-wrap items-center gap-3.5">
              <Link to="/" className="rf-pill-primary">
                Open main dashboard
                <ArrowRight className="h-4 w-4" />
              </Link>
              <Link to="/resumes" className="rf-pill-secondary">
                Preview AI resume studio
              </Link>
            </div>
            <p className="mt-4 text-xs text-slate-400">
              Single-user workspace · Direct dashboard access · Permitted LinkedIn &amp; Gmail integrations
            </p>
          </div>

          {/* Right floating preview card matching Open Talk reference */}
          <div className="lg:col-span-6">
            <div className="rf-card mx-auto max-w-lg p-7">
              <p className="text-[11px] font-semibold uppercase tracking-[0.12em] text-slate-400">
                Preview · Outreach Synthesis
              </p>
              <h2 className="mt-2 font-serif text-2xl font-medium leading-snug text-navy">
                Senior Java Spring Boot Developer (C2C) — Dallas, TX
              </h2>
              <p className="mt-2 text-xs leading-relaxed text-slate-500">
                Verified US requirement · Top 3 candidate skills extracted directly from profile and job description.
              </p>

              <div className="mt-5 rounded-2xl bg-[#EEF4FF] p-4 text-sm leading-relaxed text-[#1E293B]">
                &ldquo;With 8+ years of production Java 17, Spring Boot, and Kafka experience, my background aligns
                directly with your Dallas microservices engagement—tailored resume attached.&rdquo;
              </div>

              <div className="mt-4 flex flex-wrap gap-2">
                {['Java 17', 'Spring Boot', 'Kafka', 'Factual Fit'].map((tag) => (
                  <span
                    key={tag}
                    className="rounded-full border border-slate-200 bg-[#F8FAFC] px-3 py-1 text-xs font-medium text-slate-600"
                  >
                    {tag}
                  </span>
                ))}
              </div>

              <div className="mt-6 flex items-center gap-3.5 border-t border-slate-100 pt-5">
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-accent text-white shadow-soft">
                  <Sparkles className="h-4 w-4" />
                </span>
                <div>
                  <p className="text-sm font-semibold text-navy">Ready for your approval</p>
                  <p className="text-xs text-slate-500">Review customized PDF, inspect CC/BCC, then dispatch.</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Editorial feature section */}
      <section className="px-2">
        <div className="max-w-2xl">
          <h2 className="font-serif text-3xl font-medium text-navy">What the pipeline automates</h2>
          <p className="mt-2 text-sm leading-relaxed text-slateMuted">
            Every stage preserves the original engineering blueprint while upgrading storage to MySQL and document
            processing to Java, Apache POI, and PDFBox.
          </p>
        </div>

        <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {[
            {
              icon: Search,
              title: '24h US Job Discovery',
              desc: 'Playwright Chromium searches US geoUrn=103644278 posts from the past 24 hours, extracts emails, and deduplicates posts.',
              to: '/jobs',
            },
            {
              icon: ShieldCheck,
              title: 'Strict Spam Filtering',
              desc: 'Automatically rejects non-US locations, bench-marketer hotlists, and domain mismatches against candidate target roles.',
              to: '/jobs',
            },
            {
              icon: FileText,
              title: 'Style-Preserving AI Resumes',
              desc: 'Gemini AI rewrites summaries, project bullets, and skills while Apache POI preserves fonts, tables, and exports crisp PDFs.',
              to: '/resumes',
            },
            {
              icon: Mail,
              title: 'Personalized Gmail Outreach',
              desc: 'Selects top 3 verified skills, generates contextual hooks, attaches timestamped PDFs, and enforces daily send limits.',
              to: '/outreach',
            },
            {
              icon: CheckCircle2,
              title: 'Threaded Follow-Ups & IMAP Sync',
              desc: 'Uses In-Reply-To and References headers after 7 days and scans Gmail IMAPS in read-only mode to detect replies.',
              to: '/followups',
            },
            {
              icon: Sparkles,
              title: 'Executive Analytics & HTML Export',
              desc: 'Track discovery, verification, outreach, and reply rates by candidate and date—and export styled HTML reports.',
              to: '/analytics',
            },
          ].map((card) => {
            const Icon = card.icon;
            return (
              <Link
                key={card.title}
                to={card.to}
                className="rf-card group p-6 transition-all hover:-translate-y-0.5 hover:border-blue-200"
              >
                <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl bg-[#EEF4FF] text-accent">
                  <Icon className="h-5 w-5" />
                </span>
                <h3 className="mt-4 font-serif text-xl font-medium text-navy group-hover:text-accent">
                  {card.title}
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-slateMuted">{card.desc}</p>
              </Link>
            );
          })}
        </div>
      </section>
    </div>
  );
};
