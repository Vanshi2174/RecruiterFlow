import React from 'react';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { Layout } from './components/Layout';
import { OverviewPage } from './pages/OverviewPage';
import { DashboardPage } from './pages/DashboardPage';
import { LinkedInIntegrationPage } from './pages/LinkedInIntegrationPage';
import { GmailIntegrationPage } from './pages/GmailIntegrationPage';
import { JobDiscoveryPage } from './pages/JobDiscoveryPage';
import { RecruiterManagementPage } from './pages/RecruiterManagementPage';
import { CandidateManagementPage } from './pages/CandidateManagementPage';
import { ResumeCustomizationPage } from './pages/ResumeCustomizationPage';
import { EmailOutreachPage } from './pages/EmailOutreachPage';
import { FollowUpManagementPage } from './pages/FollowUpManagementPage';
import { ReplyTrackingPage } from './pages/ReplyTrackingPage';
import { AnalyticsReportsPage } from './pages/AnalyticsReportsPage';
import { SettingsPage } from './pages/SettingsPage';

export const App: React.FC = () => {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          {/* Opens directly on Main Dashboard per Section 2 */}
          <Route path="/" element={<DashboardPage />} />
          <Route path="/overview" element={<OverviewPage />} />
          <Route path="/linkedin" element={<LinkedInIntegrationPage />} />
          <Route path="/gmail" element={<GmailIntegrationPage />} />
          <Route path="/jobs" element={<JobDiscoveryPage />} />
          <Route path="/recruiters" element={<RecruiterManagementPage />} />
          <Route path="/candidates" element={<CandidateManagementPage />} />
          <Route path="/resumes" element={<ResumeCustomizationPage />} />
          <Route path="/outreach" element={<EmailOutreachPage />} />
          <Route path="/followups" element={<FollowUpManagementPage />} />
          <Route path="/replies" element={<ReplyTrackingPage />} />
          <Route path="/analytics" element={<AnalyticsReportsPage />} />
          <Route path="/settings" element={<SettingsPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
};

export default App;
