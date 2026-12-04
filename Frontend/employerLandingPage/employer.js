(() => {
  let jobs = [];
  let digitalRecordJobs = [];
  let currentView = 'active';
  const API_BASE_URL = window.EQUIWORK_API_BASE_URL || 'http://localhost:8080';
  const dashboardMessage = document.getElementById('dashboardMessage');

  function showDashboardMessage(message, type = 'error') {
    if (!dashboardMessage) return;
    dashboardMessage.textContent = message;
    dashboardMessage.classList.toggle('is-success', type === 'success');
    dashboardMessage.classList.toggle('is-loading', type === 'loading');
    dashboardMessage.setAttribute('role', type === 'error' ? 'alert' : 'status');
    dashboardMessage.hidden = false;
  }

  function clearDashboardMessage() {
    if (!dashboardMessage) return;
    dashboardMessage.hidden = true;
    dashboardMessage.textContent = '';
    dashboardMessage.classList.remove('is-success', 'is-loading');
    dashboardMessage.setAttribute('role', 'status');
  }

  function getSavedUser() {
    return EquiWorkAuth.getUser('EMPLOYER');
  }

  const token = EquiWorkAuth.getToken('EMPLOYER');
  const user = getSavedUser();
  if (!token || !token.trim()) {
    window.location.replace('../signIn.html?reason=session');
    return;
  }

  const accountName = document.getElementById('accountName');
  const accountEmail = document.getElementById('accountEmail');
  const sidebarProfileName = document.getElementById('sidebarProfileName');
  const sidebarProfileEmail = document.getElementById('sidebarProfileEmail');
  const sidebarProfileAvatar = document.getElementById('sidebarProfileAvatar');
  function renderAccountProfile(profile) {
    const email = typeof profile?.email === 'string' ? profile.email.trim() : '';
    const savedName = typeof profile.name === 'string' ? profile.name.trim() : '';
    const fullName = savedName || [profile.firstName, profile.lastName]
      .filter(part => typeof part === 'string' && part.trim())
      .join(' ');
    const companyName = typeof profile.companyName === 'string' ? profile.companyName.trim() : '';
    if (accountName) accountName.textContent = fullName || companyName || email || 'Employer';
    if (accountEmail) accountEmail.textContent = email || 'Email unavailable';
    if (sidebarProfileName) sidebarProfileName.textContent = fullName || email || 'Employer';
    if (sidebarProfileEmail) sidebarProfileEmail.textContent = email || 'Email unavailable';
    if (sidebarProfileAvatar) {
      const initials = fullName
        ? fullName.split(/\s+/).slice(0, 2).map(part => part.charAt(0)).join('')
        : email.slice(0, 2) || 'EW';
      sidebarProfileAvatar.textContent = initials.toUpperCase();
    }
  }
  renderAccountProfile(user || {});
  window.addEventListener('pageshow', () => {
    const latestUser = getSavedUser();
    renderAccountProfile(latestUser || {});
  });

  document.getElementById('signOutLink')?.addEventListener('click', () => {
    EquiWorkAuth.clearSession('EMPLOYER');
  });

  async function apiRequest(path, options = {}) {
    const currentToken = EquiWorkAuth.getToken('EMPLOYER');
    if (!currentToken || !currentToken.trim()) {
      const error = new Error('Your session has ended. Please sign in again.');
      error.status = 401;
      error.authRole = 'EMPLOYER';
      error.authToken = null;
      throw error;
    }
    const headers = { Authorization: `Bearer ${currentToken}` };
    if (options.body !== undefined) headers['Content-Type'] = 'application/json';
    let response;
    try {
      response = await fetch(`${API_BASE_URL}${path}`, {
        ...options,
        headers: { ...options.headers, ...headers },
        body: options.body === undefined ? undefined : JSON.stringify(options.body)
      });
    } catch {
      throw new Error(`Could not connect to ${API_BASE_URL}. Check that the backend is running and that its CORS settings allow this page.`);
    }
    const contentType = response.headers.get('content-type') || '';
    const responseText = await response.text();
    let payload = responseText;
    if (contentType.includes('application/json') && responseText) {
      try {
        payload = JSON.parse(responseText);
      } catch {
        throw new Error(`The backend returned an unreadable response (${response.status}).`);
      }
    }

    if (!response.ok) {
      const details = Array.isArray(payload?.errors)
        ? payload.errors.map(error => typeof error === 'string'
          ? error
          : `${error.field || 'Request'}: ${error.defaultMessage || error.message || 'Invalid value'}`).join(', ')
        : '';
      const detailsMessage = typeof payload === 'string'
        ? payload
        : payload?.message || payload?.detail || details || 'The request could not be completed.';
      const error = new Error(`${detailsMessage} (HTTP ${response.status})`);
      error.status = response.status;
      error.authRole = 'EMPLOYER';
      error.authToken = currentToken;
      error.requestMethod = String(options.method || 'GET').toUpperCase();
      error.requestPath = path;
      throw error;
    }
    return payload;
  }

  function reportApiError(error) {
    if (error?.status === 401) {
      const currentToken = EquiWorkAuth.getToken('EMPLOYER');
      if (error.authToken && currentToken === error.authToken
        && EquiWorkAuth.clearSession('EMPLOYER', error.authToken)) {
        window.location.replace('../signIn.html?reason=expired');
        return;
      }
      if (!error.authToken && !currentToken
        && EquiWorkAuth.clearSession('EMPLOYER', null)) {
        window.location.replace('../signIn.html?reason=session');
        return;
      }
      showDashboardMessage('An earlier employer request was unauthorized, but the current session has changed. Please retry.');
      return;
    }
    showDashboardMessage(error instanceof Error ? error.message : 'The request could not be completed.');
  }

  function normalizeApplicant(applicant) {
    const status = String(applicant.status || '').toUpperCase();
    return {
      ...applicant,
      id: String(applicant.id),
      status,
      location: applicant.location || 'Location not provided',
      experience: applicant.experience || 'Experience not provided',
      note: applicant.note || 'No note provided.',
      applied: applicant.appliedAt ? new Date(applicant.appliedAt).toLocaleString() : 'Application time unavailable',
      queuePosition: Number(applicant.queuePosition) || 0,
      agreedPay: applicant.agreedPayAmount == null
        ? ''
        : formatPeso(applicant.agreedPayAmount),
      cancellationCompensationDisplay: applicant.cancellationCompensationAmount == null
        ? ''
        : formatPeso(applicant.cancellationCompensationAmount),
      acceptedDisplay: formatTimestamp(applicant.acceptedAt),
      arrivedDisplay: formatTimestamp(applicant.arrivedAt),
      noShowDisplay: formatTimestamp(applicant.noShowAt),
      cancelledDisplay: formatTimestamp(applicant.cancelledAfterArrivalAt),
      withdrawnDisplay: applicant.cancelledAfterArrivalAt ? '' : formatTimestamp(applicant.cancelledAt),
      completedDisplay: formatTimestamp(applicant.completedAt),
      employeeReviewedDisplay: formatTimestamp(applicant.employeeReviewedAt),
      employerReviewedDisplay: formatTimestamp(applicant.employerReviewedAt)
    };
  }

  function normalizeApplicants(applicants) {
    const normalized = Array.isArray(applicants) ? applicants.map(normalizeApplicant) : [];
    const firstPending = normalized.find(applicant => ['PENDING', 'APPLIED'].includes(applicant.status));
    return normalized.map(applicant => ({
      ...applicant,
      canAccept: ['PENDING', 'APPLIED'].includes(applicant.status) && applicant.id === firstPending?.id
    }));
  }

  function formatPeso(value) {
    return `₱${Number(value).toLocaleString('en-PH', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  }

  function cancellationCompensationFor(agreedPayAmount) {
    const agreedPayCents = Math.round(Number(agreedPayAmount) * 100);
    return Math.floor((agreedPayCents * 30 + 50) / 100) / 100;
  }

  function formatTimestamp(value) {
    return value ? new Date(value).toLocaleString() : '';
  }

  function normalizeJob(job) {
    return {
      ...job,
      id: String(job.id),
      type: job.workType,
      status: job.status === 'ARCHIVED' ? 'archived' : 'active',
      posted: job.postedAt ? new Date(job.postedAt).toLocaleDateString() : 'Date unavailable',
      pay: `${job.currency} ${Number(job.payAmount).toLocaleString()} / ${
        { HOURLY: 'hour', DAILY: 'day', PER_JOB: 'job' }[job.payPeriod] || job.payPeriod
      }`,
      applicants: []
    };
  }

  function guidelineReferenceHtml(job) {
    const hasReference = job.validationStatus === 'MEETS_GUIDELINE'
      && job.guidelineMinimum != null
      && job.sourceLabel
      && Number(job.wageGuidelineVersion) > 0;
    const reference = hasReference
      ? `${job.sourceLabel} · Reference minimum ${Number(job.guidelineMinimum).toLocaleString()} ${job.currency} / ${
          { HOURLY: 'hour', DAILY: 'day', PER_JOB: 'job' }[job.payPeriod] || job.payPeriod
        } · Version ${job.wageGuidelineVersion}`
      : job.validationStatus === 'BELOW_GUIDELINE'
        ? 'Pay is below the configured sample guideline minimum.'
        : job.validationStatus === 'NO_GUIDELINE'
          ? 'No matching guideline is configured for this posting.'
          : 'No guideline validation is recorded for this posting.';
    const statusLabel = hasReference
      ? 'Meets sample guideline'
      : job.validationStatus === 'BELOW_GUIDELINE'
        ? 'Below sample guideline'
        : job.validationStatus === 'NO_GUIDELINE'
          ? 'No matching guideline configured'
          : 'No guideline check recorded';
    return `
      <div class="wage-reference" style="margin:12px 0;color:var(--ink-soft);font-size:0.82rem;line-height:1.55;">
        <strong>${escapeHTML(statusLabel)}</strong>
        <div>${escapeHTML(reference)}</div>
        <small>${escapeHTML(job.guidelineDisclaimer || 'Sample system references only; not official wage determinations.')}</small>
      </div>
    `;
  }

  function formatWageCheckResult(wageCheck) {
    const hasReference = wageCheck.minimumAmount != null && wageCheck.sourceLabel;
    const period = { HOURLY: 'hour', DAILY: 'day', PER_JOB: 'job' }[wageCheck.payPeriod] || wageCheck.payPeriod;
    const reference = hasReference
      ? `Reference: ${wageCheck.sourceLabel}; minimum ${Number(wageCheck.minimumAmount).toLocaleString()} ${wageCheck.currency} per ${period}; version ${wageCheck.guidelineVersion}.`
      : 'No matching guideline reference is configured for this classification and pay period.';
    return `${wageCheck.message} ${reference} ${wageCheck.disclaimer}`;
  }

  // DOM Elements
  const emptyStateBanner = document.getElementById('emptyStateBanner');
  const cardsContainer = document.getElementById('cardsContainer');
  const allApplicantsList = document.getElementById('allApplicantsList');
  const allApplicantTotal = document.getElementById('allApplicantTotal');
  const applicantRecordSearch = document.getElementById('applicantRecordSearch');
  const applicantRecordStatus = document.getElementById('applicantRecordStatus');
  const jobCountEl = document.getElementById('jobCount');
  const jobCountLabel = document.getElementById('jobCountLabel');
  const activeJobsTab = document.getElementById('activeJobsTab');
  const jobHistoryTab = document.getElementById('jobHistoryTab');
  const activeJobTotal = document.getElementById('activeJobTotal');
  const historyJobTotal = document.getElementById('historyJobTotal');

  // Add Job Modal Elements
  const addJobModal = document.getElementById('addJobModal');
  const openAddJobBtn = document.getElementById('openAddJobBtn');
  const emptyAddJobBtn = document.getElementById('emptyAddJobBtn');
  const closeAddJobModal = document.getElementById('closeAddJobModal');
  const cancelAddJob = document.getElementById('cancelAddJob');
  const addJobForm = document.getElementById('addJobForm');
  const jobFormFeedback = document.getElementById('jobFormFeedback');
  const publishJobButton = addJobForm?.querySelector('button[type="submit"]');

  // Drawer Elements
  const overlay = document.getElementById('overlay');
  const backdrop = document.getElementById('drawerBackdrop');
  const closeBtn = document.getElementById('drawerClose');
  const dJobIcon = document.getElementById('dJobIcon');
  const dJobTitle = document.getElementById('dJobTitle');
  const dJobMeta = document.getElementById('dJobMeta');
  const dJobDesc = document.getElementById('dJobDesc');
  const dApplicantCount = document.getElementById('dApplicantCount');
  const dApplicantList = document.getElementById('dApplicantList');

  // Search & Filter Elements
  const searchForm = document.getElementById('searchForm');
  const qInput = document.getElementById('qInput');
  const locInput = document.getElementById('locInput');
  const fType = document.getElementById('fType');
  const fClass = document.getElementById('fClass');
  const filterBadge = document.getElementById('filterBadge');
  const locBox = document.getElementById('locBox');
  const locDropdown = document.getElementById('locDropdown');

  function isArchived(job) {
    return job.status === 'archived';
  }

  function findRecordJob(jobId) {
    const id = String(jobId);
    return [...jobs, ...digitalRecordJobs].find(job => job.id === id);
  }

  async function loadAllJobs() {
    const firstPage = await apiRequest('/api/employer/jobs?page=0&size=100');
    if (!Array.isArray(firstPage?.content)) {
      throw new Error('The backend returned an invalid job-postings response.');
    }
    const pageCount = Math.max(1, Number(firstPage.totalPages) || 1);
    const remainingPages = await Promise.all(
      Array.from({ length: pageCount - 1 }, (_, index) =>
        apiRequest(`/api/employer/jobs?page=${index + 1}&size=100`)
      )
    );
    return [firstPage, ...remainingPages].flatMap(page => Array.isArray(page?.content) ? page.content : []);
  }

  async function loadDashboard({ showLoading = false } = {}) {
    if (showLoading) {
      showDashboardMessage('Loading job postings and applicants…', 'loading');
      if (allApplicantsList) allApplicantsList.textContent = 'Loading applicants…';
    }
    try {
      const [allJobs, applicantGroups] = await Promise.all([
        loadAllJobs(),
        apiRequest('/api/employer/applicants')
      ]);
      if (!Array.isArray(applicantGroups)) {
        throw new Error('The backend returned an invalid applicants response.');
      }
      const liveApplicantGroups = applicantGroups.filter(group => !group.digitalRecord);
      digitalRecordJobs = applicantGroups
        .filter(group => group.digitalRecord)
        .map(group => {
          const period = {
            HOURLY: 'hour',
            DAILY: 'day',
            PER_JOB: 'job'
          }[group.payPeriod] || group.payPeriod || '';
          return {
            id: String(group.jobId),
            title: group.jobTitle,
            description: group.jobDescription || '',
            location: group.location,
            type: group.workType,
            classification: group.classification,
            status: 'archived',
            postedAt: group.postedAt,
            archivedAt: group.archivedAt,
            posted: group.postedAt ? new Date(group.postedAt).toLocaleDateString() : 'Date unavailable',
            pay: group.payAmount == null
              ? 'Pay unavailable'
              : `${group.currency || 'PHP'} ${Number(group.payAmount).toLocaleString()} / ${period}`,
            currency: group.currency,
            payPeriod: group.payPeriod,
            guidelineMinimum: group.guidelineMinimum,
            wageGuidelineVersion: group.wageGuidelineVersion,
            sourceLabel: group.sourceLabel,
            validationStatus: group.validationStatus,
            applicants: normalizeApplicants(group.applicants)
          };
        });
      const applicantsByJob = new Map(
        liveApplicantGroups.map(group => [String(group.jobId), normalizeApplicants(group.applicants)])
      );
      jobs = allJobs.map(job => {
        const normalizedJob = normalizeJob(job);
        normalizedJob.applicants = applicantsByJob.get(normalizedJob.id) || [];
        return normalizedJob;
      });
      clearDashboardMessage();
      renderJobs();
    } catch (error) {
      if (showLoading && allApplicantsList) {
        allApplicantsList.textContent = error instanceof Error ? error.message : 'Applicants could not be loaded.';
      }
      throw error;
    }
  }

  function updateFilterBadge() {
    if (!filterBadge) return;
    const count = [fType?.value, fClass?.value].filter(Boolean).length;
    filterBadge.textContent = String(count);
    filterBadge.hidden = count === 0;
  }

  function renderLocationSuggestions() {
    if (!locDropdown) return;
    const query = locInput?.value.trim().toLowerCase() || '';
    const locations = [...new Set(jobs.map(job => job.location).filter(Boolean))]
      .filter(location => location.toLowerCase().includes(query))
      .sort((a, b) => a.localeCompare(b));

    locDropdown.innerHTML = locations.length
      ? locations.map(location =>
          `<li role="option" data-location="${escapeHTML(location)}">${escapeHTML(location)}</li>`
        ).join('')
      : '<li role="option" aria-disabled="true">No matching locations</li>';
  }

  function renderApplicantCard(applicant, jobId) {
    const statusLabels = {
      PENDING: 'Pending',
      APPLIED: 'Pending',
      ACCEPTED: 'Accepted',
      IN_PROGRESS: 'In progress',
      COMPLETED: 'Completed',
      NO_SHOW: 'No-show',
      CANCELLED: 'Cancelled',
      CANCELLED_AFTER_ARRIVAL: 'Cancelled after arrival'
    };
    const statusLabel = statusLabels[applicant.status] || applicant.status || 'Unknown';
    const queueLabel = ['PENDING', 'APPLIED'].includes(applicant.status)
      ? `${statusLabel} · FCFS #${applicant.queuePosition || '—'}${applicant.canAccept ? ' · Next to review' : ' · Waiting for earlier applicants'}`
      : `${statusLabel} · FCFS #${applicant.queuePosition || '—'}${applicant.agreedPay ? ` · Agreed pay: ${escapeHTML(applicant.agreedPay)}` : ''}`;
    const compensationAmount = applicant.cancellationCompensationAmount == null
      ? applicant.agreedPayAmount == null
        ? ''
        : formatPeso(cancellationCompensationFor(applicant.agreedPayAmount))
      : applicant.cancellationCompensationDisplay;
    const lifecycleDetails = [
      applicant.acceptedDisplay ? `<div><strong>Accepted:</strong> ${escapeHTML(applicant.acceptedDisplay)}</div>` : '',
      applicant.arrivedDisplay ? `<div><strong>Arrival confirmed:</strong> ${escapeHTML(applicant.arrivedDisplay)}</div>` : '',
      applicant.noShowDisplay ? `<div><strong>No-show recorded:</strong> ${escapeHTML(applicant.noShowDisplay)}</div>` : '',
      applicant.cancelledDisplay ? `<div><strong>Cancelled after arrival:</strong> ${escapeHTML(applicant.cancelledDisplay)}</div>` : '',
      applicant.withdrawnDisplay ? `<div><strong>Application cancelled:</strong> ${escapeHTML(applicant.withdrawnDisplay)}</div>` : '',
      applicant.completedDisplay ? `<div><strong>Work completed:</strong> ${escapeHTML(applicant.completedDisplay)}</div>` : '',
      applicant.cancellationCompensationDisplay
        ? `<div><strong>30% compensation recorded:</strong> ${escapeHTML(applicant.cancellationCompensationDisplay)}</div>`
        : '',
      applicant.employeeReviewRating != null
        ? `<div><strong>Employee review:</strong> ${escapeHTML(`${applicant.employeeReviewRating}★`)}${applicant.employeeReviewComment ? ` · ${escapeHTML(applicant.employeeReviewComment)}` : ''}${applicant.employeeReviewedDisplay ? ` · ${escapeHTML(applicant.employeeReviewedDisplay)}` : ''}</div>`
        : '',
      applicant.employerReviewRating != null
        ? `<div><strong>Your employee review:</strong> ${escapeHTML(`${applicant.employerReviewRating}★`)}${applicant.employerReviewComment ? ` · ${escapeHTML(applicant.employerReviewComment)}` : ''}${applicant.employerReviewedDisplay ? ` · ${escapeHTML(applicant.employerReviewedDisplay)}` : ''}</div>`
        : ''
    ].filter(Boolean).join('');
    const actionButtons = [];
    if (applicant.status === 'ACCEPTED') {
      actionButtons.push(`<button type="button" class="btn-apply btn-sm lifecycle-action-btn"
        data-action="arrival" data-job-id="${escapeHTML(jobId)}" data-app-id="${escapeHTML(applicant.id)}">Confirm employee arrival</button>`);
      actionButtons.push(`<button type="button" class="btn-apply btn-sm lifecycle-action-btn"
        data-action="no-show" data-job-id="${escapeHTML(jobId)}" data-app-id="${escapeHTML(applicant.id)}">Mark employee as no-show</button>`);
    } else if (applicant.status === 'IN_PROGRESS') {
      actionButtons.push(`<button type="button" class="btn-apply btn-sm lifecycle-action-btn"
        data-action="complete" data-job-id="${escapeHTML(jobId)}" data-app-id="${escapeHTML(applicant.id)}">Mark work completed</button>`);
      actionButtons.push(`<button type="button" class="btn-apply btn-sm lifecycle-action-btn"
        style="background:#fff1f2;color:#991b1b;border:1px solid #fecdd3;"
        data-action="cancel-after-arrival" data-job-id="${escapeHTML(jobId)}" data-app-id="${escapeHTML(applicant.id)}">
        Cancel after arrival · 30% compensation (${escapeHTML(compensationAmount)})
      </button>`);
    }
    const canReviewEmployee = ['NO_SHOW', 'COMPLETED'].includes(applicant.status);
    const reviewControls = canReviewEmployee
      ? applicant.employerReviewedAt
        ? ''
        : `<form class="employee-review-form" data-job-id="${escapeHTML(jobId)}" data-app-id="${escapeHTML(applicant.id)}"
              style="display:grid;gap:8px;margin-top:12px;padding:12px;border:1px solid #e8dfcc;border-radius:10px;">
              <label style="font-size:.82rem;font-weight:600;">Rate employee
                <select name="rating" required style="display:block;width:100%;margin-top:4px;padding:8px;border:1px solid #d6cebd;border-radius:7px;">
                  <option value="">Choose a rating</option>
                  <option value="5">5 stars</option><option value="4">4 stars</option>
                  <option value="3">3 stars</option><option value="2">2 stars</option><option value="1">1 star</option>
                </select>
              </label>
              <label style="font-size:.82rem;font-weight:600;">Review comment
                <textarea name="comment" maxlength="2000" rows="2" placeholder="Share feedback about the employee"
                  style="display:block;width:100%;margin-top:4px;padding:8px;border:1px solid #d6cebd;border-radius:7px;resize:vertical;"></textarea>
              </label>
              <button type="submit" class="btn-apply btn-sm">Submit employee review</button>
            </form>`
      : '';
    return `
      <article class="applicant-item">
        <div class="applicant-top">
          <div class="applicant-info">
            <strong>${escapeHTML(applicant.name)}</strong>
            <span>📍 ${escapeHTML(applicant.location)} · ${escapeHTML(applicant.experience)} · Applied ${escapeHTML(applicant.applied)}</span>
          </div>
          ${applicant.status === 'ACCEPTED' || applicant.status === 'IN_PROGRESS'
            ? `<span class="status-accepted">✓ ${escapeHTML(queueLabel)}</span>`
            : `<span class="applicant-queue">${escapeHTML(queueLabel)}</span>`}
        </div>
        <p class="applicant-note">${escapeHTML(applicant.note)}</p>
        ${lifecycleDetails ? `<div class="applicant-lifecycle-details" style="display:grid;gap:4px;margin:10px 0;color:var(--ink-soft);font-size:.82rem;">${lifecycleDetails}</div>` : ''}
        ${['PENDING', 'APPLIED'].includes(applicant.status)
          ? `<div class="applicant-actions">
              <button type="button" class="btn-apply btn-sm accept-app-btn"
                data-job-id="${escapeHTML(jobId)}" data-app-id="${escapeHTML(applicant.id)}"
                ${applicant.canAccept ? '' : 'disabled'}>
                ${applicant.canAccept ? 'Accept next applicant' : 'Waiting in queue'}
              </button>
            </div>`
          : ''}
        ${actionButtons.length ? `<div class="applicant-actions" style="display:flex;flex-wrap:wrap;gap:8px;margin-top:10px;">${actionButtons.join('')}</div>` : ''}
        ${reviewControls}
      </article>
    `;
  }

  function renderAllApplicants() {
    if (!allApplicantsList) return;

    const query = applicantRecordSearch?.value.trim().toLowerCase() || '';
    const selectedStatus = applicantRecordStatus?.value || '';
    const recordJobs = [...jobs, ...digitalRecordJobs];
    const applicantJobs = recordJobs
      .map(job => {
        const jobMatches = !query || [
          job.title,
          job.location,
          job.classification,
          job.description,
          job.type
        ].some(value => String(value || '').toLowerCase().includes(query));
        const applicants = (Array.isArray(job.applicants) ? job.applicants : [])
          .filter(applicant => !selectedStatus || applicant.status === selectedStatus)
          .filter(applicant => !query || jobMatches || [
            applicant.name,
            applicant.location,
            applicant.experience,
            applicant.note,
            applicant.employeeReviewComment,
            applicant.employerReviewComment,
            applicant.status,
            applicant.id,
            applicant.agreedPayAmount
          ].some(value => String(value || '').toLowerCase().includes(query)));
        return { job, applicants };
      })
      .filter(({ applicants }) => applicants.length > 0);
    const total = applicantJobs.reduce((count, item) => count + item.applicants.length, 0);
    if (allApplicantTotal) {
      allApplicantTotal.textContent = `${total} ${total === 1 ? 'applicant' : 'applicants'}`;
    }

    if (total === 0) {
      const allRecordsCount = recordJobs.reduce(
        (count, job) => count + (Array.isArray(job.applicants) ? job.applicants.length : 0),
        0
      );
      allApplicantsList.innerHTML = `
        <p class="applicants-empty">
          ${allRecordsCount === 0
            ? recordJobs.length ? 'No application records have been created for your job postings yet.' : 'Post a job to start receiving applications.'
            : 'No application records match these filters.'}
        </p>
      `;
      return;
    }

    allApplicantsList.innerHTML = applicantJobs.map(({ job, applicants }) => `
      <section class="applicant-job-group" aria-label="Applicants for ${escapeHTML(job.title)}">
        <header class="applicant-job-group__head">
          <h3>${escapeHTML(job.title)}</h3>
          <span>${applicants.length} ${applicants.length === 1 ? 'record' : 'records'} · ${escapeHTML(job.location)} · ${escapeHTML(job.pay)} · ${job.status === 'archived' ? 'Archived' : 'Active'} · Posted ${escapeHTML(job.posted)}</span>
        </header>
        ${guidelineReferenceHtml(job)}
        <div class="applicant-list">
          ${applicants.map(applicant => renderApplicantCard(applicant, job.id)).join('')}
        </div>
      </section>
    `).join('');
  }

  function renderJobs() {
    renderAllApplicants();
    updateFilterBadge();

    const archivedJobs = jobs.filter(isArchived);
    const activeJobs = jobs.filter(job => !isArchived(job));
    if (activeJobTotal) activeJobTotal.textContent = String(activeJobs.length);
    if (historyJobTotal) historyJobTotal.textContent = String(archivedJobs.length);
    activeJobsTab?.classList.toggle('is-active', currentView === 'active');
    activeJobsTab?.setAttribute('aria-pressed', String(currentView === 'active'));
    jobHistoryTab?.classList.toggle('is-active', currentView === 'history');
    jobHistoryTab?.setAttribute('aria-pressed', String(currentView === 'history'));

    const query = qInput ? qInput.value.trim().toLowerCase() : '';
    const loc = locInput ? locInput.value.trim().toLowerCase() : '';
    const type = fType ? fType.value : '';
    const classification = fClass ? fClass.value : '';
    const jobsInView = currentView === 'history' ? archivedJobs : activeJobs;

    const filtered = jobsInView.filter(job => {
      const matchesQ =
        !query ||
        job.title.toLowerCase().includes(query) ||
        job.description.toLowerCase().includes(query);
      const matchesLoc = !loc || job.location.toLowerCase().includes(loc);
      const matchesType = !type || job.type === type;
      const matchesClass = !classification || job.classification === classification;
      return matchesQ && matchesLoc && matchesType && matchesClass;
    });

    if (jobCountEl) jobCountEl.textContent = String(filtered.length);
    if (jobCountLabel) {
      jobCountLabel.textContent = currentView === 'history'
        ? 'historical job postings'
        : 'active job postings';
    }

    if (currentView === 'active' && activeJobs.length === 0) {
      if (emptyStateBanner) emptyStateBanner.hidden = false;
      const emptyTitle = emptyStateBanner?.querySelector('h2');
      const emptyDescription = emptyStateBanner?.querySelector('p');
      if (emptyTitle) {
        emptyTitle.textContent = jobs.length === 0
          ? 'Post your first job opening'
          : 'No active job postings';
      }
      if (emptyDescription) {
        emptyDescription.textContent = jobs.length === 0
          ? 'Create a job listing with pay details and requirements. Once posted, workers can apply and you can review all applicants here.'
          : 'Your past postings are saved in Job History. Add a new job or restore a posting from history.';
      }
      if (cardsContainer) cardsContainer.hidden = true;
      return;
    }

    if (emptyStateBanner) emptyStateBanner.hidden = true;
    if (!cardsContainer) return;
    cardsContainer.hidden = false;

    if (filtered.length === 0) {
      const emptyMessage = jobsInView.length === 0
        ? 'No job history yet. Move a posting to history to see it here.'
        : 'No posted jobs match your search filters.';
      cardsContainer.innerHTML = `<p style="color: var(--ink-soft); grid-column: 1 / -1; background: var(--glass-card); backdrop-filter: blur(16px); padding: 20px; border-radius: 16px; border: 1px solid var(--glass-border);">${emptyMessage}</p>`;
      return;
    }

    cardsContainer.innerHTML = filtered.map(job => {
      return `
        <article class="card" data-job-id="${escapeHTML(job.id)}" tabindex="0">
          <div class="card-top">
            <div>
              <h2 class="card-name">${escapeHTML(job.title)}</h2>
              <p class="card-role">${escapeHTML(job.classification)}</p>
            </div>
          </div>

          <div class="card-meta">
            <span>📍 ${escapeHTML(job.location)}</span>
            <span>💼 ${escapeHTML(job.type)}</span>
            <span>💰 ${escapeHTML(job.pay)}</span>
          </div>

          <p class="card-bio">${escapeHTML(job.description)}</p>
          ${guidelineReferenceHtml(job)}

          <div class="card-foot">
            <span>${currentView === 'history'
              ? `Posted ${escapeHTML(job.posted)} · Archived ${escapeHTML(new Date(job.archivedAt).toLocaleDateString())}`
              : `Posted ${escapeHTML(job.posted)}`}</span>
            <div class="card-actions">
              ${currentView === 'history'
                ? `<button type="button" class="card-action card-restore" data-restore-job="${escapeHTML(job.id)}" aria-label="Restore ${escapeHTML(job.title)} to active postings">Restore</button>
                   <button type="button" class="card-delete" data-delete-job="${escapeHTML(job.id)}" aria-label="Permanently delete ${escapeHTML(job.title)} from history">Delete</button>`
                : `<button type="button" class="card-action" data-archive-job="${escapeHTML(job.id)}" aria-label="Archive ${escapeHTML(job.title)}">Archive</button>`}
            </div>
          </div>
        </article>
      `;
    }).join('');
  }

  function openModal() {
    if (!addJobModal) return;
    addJobModal.hidden = false;
    addJobModal.classList.add('is-open');
    document.body.style.overflow = 'hidden';
    document.getElementById('jobTitleInput')?.focus();
  }

  function closeModal() {
    if (!addJobModal) return;
    addJobModal.hidden = true;
    addJobModal.classList.remove('is-open');
    document.body.style.overflow = '';
    addJobForm?.reset();
    if (jobFormFeedback) {
      jobFormFeedback.hidden = true;
      jobFormFeedback.textContent = '';
      jobFormFeedback.classList.remove('is-success', 'is-loading');
    }
  }

  function showJobFormFeedback(message, type = 'error') {
    if (!jobFormFeedback) return;
    jobFormFeedback.textContent = message;
    jobFormFeedback.classList.toggle('is-success', type === 'success');
    jobFormFeedback.classList.toggle('is-loading', type === 'loading');
    jobFormFeedback.hidden = false;
  }

  openAddJobBtn?.addEventListener('click', openModal);
  emptyAddJobBtn?.addEventListener('click', openModal);
  closeAddJobModal?.addEventListener('click', closeModal);
  cancelAddJob?.addEventListener('click', closeModal);
  addJobModal?.addEventListener('click', (e) => {
    if (e.target === addJobModal) closeModal();
  });

  addJobForm?.addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!addJobForm.reportValidity()) return;
    const titleInput = document.getElementById('jobTitleInput');
    const locationInput = document.getElementById('jobLocationInput');
    const payInput = document.getElementById('jobPayInput');
    const payPeriodInput = document.getElementById('jobPayPeriodInput');
    const typeInput = document.getElementById('jobTypeInput');
    const classInput = document.getElementById('jobClassInput');
    const descriptionInput = document.getElementById('jobDescInput');
    if (!titleInput || !locationInput || !payInput || !payPeriodInput
      || !typeInput || !classInput || !descriptionInput) {
      reportApiError(new Error('The job form is incomplete. Reload the page and try again.'));
      return;
    }

    const request = {
      title: titleInput.value.trim(),
      location: locationInput.value.trim(),
      payAmount: Number(payInput.value),
      currency: 'PHP',
      payPeriod: payPeriodInput.value,
      workType: typeInput.value,
      classification: classInput.value,
      description: descriptionInput.value.trim()
    };

    if (publishJobButton) {
      publishJobButton.disabled = true;
      publishJobButton.textContent = 'Checking guideline…';
    }
    showJobFormFeedback('Checking the configured wage guideline…', 'loading');

    try {
      const wageCheck = await apiRequest('/api/employer/wage-check', {
        method: 'POST',
        body: {
          location: request.location,
          classification: request.classification,
          payAmount: request.payAmount,
          currency: request.currency,
          payPeriod: request.payPeriod
        }
      });
      if (!wageCheck.eligible) {
        showJobFormFeedback(formatWageCheckResult(wageCheck));
        return;
      }

      showJobFormFeedback(formatWageCheckResult(wageCheck), 'success');
      if (publishJobButton) publishJobButton.textContent = 'Publishing…';
      await apiRequest('/api/employer/jobs', { method: 'POST', body: request });
      closeModal();
      await loadDashboard();
      showDashboardMessage('Job posting published successfully.', 'success');
    } catch (error) {
      if (addJobModal?.hidden) {
        reportApiError(error);
      } else if (error?.status === 401) {
        reportApiError(error);
      } else {
        showJobFormFeedback(error instanceof Error ? error.message : 'The job could not be published.');
      }
    } finally {
      if (publishJobButton) {
        publishJobButton.disabled = false;
        publishJobButton.textContent = 'Publish Job';
      }
    }
  });

  function openJobApplicantsDrawer(jobId) {
    const job = jobs.find(j => j.id === jobId);
    if (!job || !overlay) return;

    if (dJobIcon) dJobIcon.textContent = job.title.charAt(0).toUpperCase();
    if (dJobTitle) dJobTitle.textContent = job.title;
    if (dJobMeta) dJobMeta.textContent = `${job.location} • ${job.type} • ${job.pay}`;
    if (dJobDesc) dJobDesc.textContent = job.description;
    const dJobGuidelineReference = document.getElementById('dJobGuidelineReference');
    if (dJobGuidelineReference) dJobGuidelineReference.innerHTML = guidelineReferenceHtml(job);
    if (dApplicantCount) dApplicantCount.textContent = '…';
    if (dApplicantList) dApplicantList.textContent = 'Loading applicants…';
    overlay.classList.add('is-open');
    backdrop?.classList.add('is-open');
    overlay.setAttribute('aria-hidden', 'false');
    document.body.style.overflow = 'hidden';
    closeBtn?.focus();

    apiRequest(`/api/employer/jobs/${encodeURIComponent(job.id)}/applicants`)
      .then((response) => {
        job.applicants = normalizeApplicants(response.applicants);
        if (dApplicantCount) dApplicantCount.textContent = String(job.applicants.length);
        renderDrawerApplicants(job);
      })
      .catch((error) => {
        if (dApplicantList) {
          dApplicantList.textContent = error instanceof Error ? error.message : 'Could not load applicants.';
        }
        reportApiError(error);
      });
  }

  function renderDrawerApplicants(job) {
    if (!dApplicantList) return;
    if (!job.applicants || job.applicants.length === 0) {
      dApplicantList.innerHTML = `<p style="color: var(--muted); font-size: 0.88rem;">No applicants yet for this job posting.</p>`;
      return;
    }

    dApplicantList.innerHTML = job.applicants
      .map(applicant => renderApplicantCard(applicant, job.id))
      .join('');
  }

  async function acceptApplicant(jobId, appId) {
    const job = jobs.find(item => item.id === jobId);
    const applicant = Array.isArray(job?.applicants)
      ? job.applicants.find(item => item.id === appId)
      : null;
    if (!job || !applicant) return;
    if (!applicant.canAccept) {
      showDashboardMessage('FCFS is enabled. Accept the earliest pending applicant first.');
      return;
    }

    try {
      showDashboardMessage(`Accepting ${applicant.name}…`, 'loading');
      await apiRequest(`/api/employer/jobs/${encodeURIComponent(jobId)}/applicants/${encodeURIComponent(appId)}`, {
        method: 'PATCH',
        body: { status: 'ACCEPTED' }
      });
      await loadDashboard();
      const refreshedJob = jobs.find(item => item.id === jobId);
      if (refreshedJob && overlay?.classList.contains('is-open')) {
        if (dApplicantCount) dApplicantCount.textContent = String(refreshedJob.applicants.length);
        renderDrawerApplicants(refreshedJob);
      }
      showDashboardMessage(`${applicant.name} was accepted.`, 'success');
    } catch (error) {
      reportApiError(error);
    }
  }

  async function reportJobMutationError(error, mutationSucceeded = false) {
    if (error?.status === 409) {
      showDashboardMessage(
        "This archived posting has application, lifecycle, or review history. It is preserved in Digital Records and cannot be permanently deleted."
      );
      return;
    }

    if (error?.status !== 401) {
      reportApiError(error);
      return;
    }

    try {
      await apiRequest('/api/employer/jobs?page=0&size=1');
    } catch (sessionError) {
      if (sessionError?.status === 401) {
        reportApiError(sessionError);
        return;
      }
      showDashboardMessage(
        `${mutationSucceeded ? 'The job was deleted, but the dashboard refresh failed.' : error.message} ` +
        `Could not verify the employer session: ${
          sessionError instanceof Error ? sessionError.message : 'unknown session-check error'
        }`
      );
      return;
    }

    const request = error.requestMethod && error.requestPath
      ? `${error.requestMethod} ${error.requestPath}`
      : 'the job update request';
    const outcome = mutationSucceeded
      ? `The job was deleted, but the dashboard refresh failed: ${error.message}`
      : error.message;
    showDashboardMessage(
      `${outcome} The employer session is valid; the server rejected ${request}. ` +
      'The session was left unchanged.'
    );
  }

  async function mutateJob(button, path, options, successMessage, jobId) {
    if (button) button.disabled = true;
    showDashboardMessage('Updating job posting…', 'loading');
    try {
      try {
        await apiRequest(path, options);
      } catch (error) {
        const latestToken = EquiWorkAuth.getToken('EMPLOYER');
        const requestToken = error?.authToken;
        if (options.method === 'DELETE' && error?.status === 401) {
          if (!requestToken || requestToken === latestToken) {
            try {
              await apiRequest('/api/employer/jobs?page=0&size=1');
            } catch (sessionError) {
              if (sessionError?.status === 401) reportApiError(sessionError);
              else showDashboardMessage(
                `${error.message} Could not verify the employer session: ${
                  sessionError instanceof Error ? sessionError.message : 'unknown session-check error'
                }`
              );
              return;
            }
          }

          try {
            await apiRequest(path, options);
          } catch (retryError) {
            await reportJobMutationError(retryError);
            return;
          }
        } else {
          if (options.method === 'DELETE') await reportJobMutationError(error);
          else reportApiError(error);
          return;
        }
      }

      if (options.method === 'DELETE' && jobId) {
        jobs = jobs.filter(job => job.id !== String(jobId));
        renderJobs();
      }

      await loadDashboard();
      showDashboardMessage(successMessage, 'success');
    } catch (error) {
      if (options.method === 'DELETE' && error?.status === 401) {
        await reportJobMutationError(error, true);
        return;
      }
      if (options.method === 'DELETE') {
        showDashboardMessage(
          `The job was deleted, but the dashboard could not refresh: ${
            error instanceof Error ? error.message : 'unknown refresh error'
          } The job was removed from this view. Refresh the page to reload history.`
        );
        return;
      }
      reportApiError(error);
    } finally {
      if (button) button.disabled = false;
    }
  }

  cardsContainer?.addEventListener('click', (e) => {
    const archiveBtn = e.target.closest('[data-archive-job]');
    if (archiveBtn) {
      e.stopPropagation();
      mutateJob(
        archiveBtn,
        `/api/employer/jobs/${encodeURIComponent(archiveBtn.dataset.archiveJob)}`,
        { method: 'PATCH', body: { status: 'ARCHIVED' } },
        'Job posting moved to history.',
        archiveBtn.dataset.archiveJob
      );
      return;
    }

    const restoreBtn = e.target.closest('[data-restore-job]');
    if (restoreBtn) {
      e.stopPropagation();
      mutateJob(
        restoreBtn,
        `/api/employer/jobs/${encodeURIComponent(restoreBtn.dataset.restoreJob)}`,
        { method: 'PATCH', body: { status: 'ACTIVE' } },
        'Job posting restored to active listings.',
        restoreBtn.dataset.restoreJob
      );
      return;
    }

    const deleteBtn = e.target.closest('[data-delete-job]');
    if (deleteBtn) {
      e.stopPropagation();
      const job = jobs.find(j => j.id === deleteBtn.dataset.deleteJob);
      if (!job || !window.confirm(
        `Remove archived posting "${job.title}"? Postings with application, lifecycle, or review history are preserved as Digital Records and cannot be permanently deleted.`
      )) return;

      mutateJob(
        deleteBtn,
        `/api/employer/jobs/${encodeURIComponent(job.id)}`,
        { method: 'DELETE' },
        'Archived posting removed; its application history remains in Digital Records.',
        job.id
      );
      return;
    }

    const card = e.target.closest('.card');
    if (card) {
      openJobApplicantsDrawer(card.dataset.jobId);
    }
  });

  cardsContainer?.addEventListener('keydown', (e) => {
    if (e.key !== 'Enter' && e.key !== ' ') return;
    const card = e.target.closest('.card');
    if (!card || e.target.closest('button')) return;
    e.preventDefault();
    openJobApplicantsDrawer(card.dataset.jobId);
  });

  activeJobsTab?.addEventListener('click', () => {
    currentView = 'active';
    renderJobs();
  });
  jobHistoryTab?.addEventListener('click', () => {
    currentView = 'history';
    renderJobs();
  });

  async function refreshApplicants(jobId) {
    await loadDashboard();
    const refreshedJob = findRecordJob(jobId);
    if (refreshedJob && overlay?.classList.contains('is-open')) {
      if (dApplicantCount) dApplicantCount.textContent = String(refreshedJob.applicants.length);
      renderDrawerApplicants(refreshedJob);
    }
  }

  async function runApplicantLifecycleAction(button) {
    const { action, jobId, appId } = button.dataset;
    const job = jobs.find(item => item.id === jobId);
    const applicant = job?.applicants.find(item => item.id === appId);
    if (!job || !applicant) return;

    const actionPaths = {
      arrival: 'arrival',
      'cancel-after-arrival': 'cancel-after-arrival',
      'no-show': 'no-show',
      complete: 'complete'
    };
    const actionMessages = {
      arrival: 'Employee arrival confirmed.',
      'cancel-after-arrival': 'Application cancelled after arrival and compensation recorded.',
      'no-show': 'Employee marked as a no-show.',
      complete: 'Work marked as completed.'
    };
    if (!actionPaths[action]) return;

    if (action === 'cancel-after-arrival') {
      const amount = applicant.cancellationCompensationDisplay
        || (applicant.agreedPayAmount == null ? 'the 30% of agreed pay' : formatPeso(cancellationCompensationFor(applicant.agreedPayAmount)));
      if (!window.confirm(`Cancel ${applicant.name} after arrival? The 30% compensation amount is ${amount}.`)) return;
    } else if (action === 'no-show'
      && !window.confirm(`Mark ${applicant.name} as a no-show?`)) {
      return;
    }

    button.disabled = true;
    showDashboardMessage('Updating applicant status…', 'loading');
    try {
      await apiRequest(
        `/api/employer/jobs/${encodeURIComponent(jobId)}/applicants/${encodeURIComponent(appId)}/${actionPaths[action]}`,
        { method: 'POST' }
      );
      await refreshApplicants(jobId);
      showDashboardMessage(actionMessages[action], 'success');
    } catch (error) {
      reportApiError(error);
    } finally {
      button.disabled = false;
    }
  }

  async function submitEmployeeReview(form) {
    const { jobId, appId } = form.dataset;
    const job = findRecordJob(jobId);
    const applicant = job?.applicants.find(item => item.id === appId);
    const formData = new FormData(form);
    const rating = Number(formData.get('rating'));
    const comment = String(formData.get('comment') || '').trim();
    if (!applicant || !Number.isInteger(rating) || rating < 1 || rating > 5) return;

    const submitButton = form.querySelector('button[type="submit"]');
    if (submitButton) submitButton.disabled = true;
    showDashboardMessage('Submitting employee review…', 'loading');
    try {
      await apiRequest(`/api/employer/applications/${encodeURIComponent(appId)}/review`, {
        method: 'POST',
        body: { rating, comment }
      });
      await refreshApplicants(jobId);
      showDashboardMessage('Employee rating and review submitted.', 'success');
    } catch (error) {
      reportApiError(error);
    } finally {
      if (submitButton) submitButton.disabled = false;
    }
  }

  function handleApplicantAction(event) {
    const acceptBtn = event.target.closest('.accept-app-btn');
    if (acceptBtn) {
      acceptApplicant(acceptBtn.dataset.jobId, acceptBtn.dataset.appId);
      return;
    }
    const lifecycleBtn = event.target.closest('.lifecycle-action-btn');
    if (lifecycleBtn) runApplicantLifecycleAction(lifecycleBtn);
  }

  function handleApplicantReviewSubmit(event) {
    const reviewForm = event.target.closest('.employee-review-form');
    if (!reviewForm) return;
    event.preventDefault();
    submitEmployeeReview(reviewForm);
  }

  dApplicantList?.addEventListener('click', handleApplicantAction);
  allApplicantsList?.addEventListener('click', handleApplicantAction);
  dApplicantList?.addEventListener('submit', handleApplicantReviewSubmit);
  allApplicantsList?.addEventListener('submit', handleApplicantReviewSubmit);
  applicantRecordSearch?.addEventListener('input', renderAllApplicants);
  applicantRecordStatus?.addEventListener('change', renderAllApplicants);

  function closeDrawer() {
    overlay?.classList.remove('is-open');
    backdrop?.classList.remove('is-open');
    overlay?.setAttribute('aria-hidden', 'true');
    document.body.style.overflow = '';
  }

  closeBtn?.addEventListener('click', closeDrawer);
  backdrop?.addEventListener('click', closeDrawer);
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      closeDrawer();
      closeModal();
      setSidebarOpen(false);
      accountBox?.classList.remove('is-open');
      accountBtn?.setAttribute('aria-expanded', 'false');
      filterPopover?.classList.remove('is-open');
      filterToggle?.setAttribute('aria-expanded', 'false');
    }
  });

  // Search & Filter Listeners
  searchForm?.addEventListener('submit', (e) => {
    e.preventDefault();
    renderJobs();
  });
  qInput?.addEventListener('input', renderJobs);
  locInput?.addEventListener('input', renderJobs);
  locInput?.addEventListener('input', () => {
    renderLocationSuggestions();
    locDropdown?.classList.add('is-open');
  });
  locInput?.addEventListener('focus', () => {
    renderLocationSuggestions();
    locDropdown?.classList.add('is-open');
  });
  locDropdown?.addEventListener('click', (e) => {
    const option = e.target.closest('[data-location]');
    if (!option || !locInput) return;
    locInput.value = option.dataset.location;
    locDropdown.classList.remove('is-open');
    renderJobs();
  });
  locBox?.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') locDropdown?.classList.remove('is-open');
  });

  document.getElementById('applyFilters')?.addEventListener('click', () => {
    renderJobs();
    filterPopover?.classList.remove('is-open');
    filterToggle?.setAttribute('aria-expanded', 'false');
  });

  document.getElementById('clearFilters')?.addEventListener('click', () => {
    if (fType) fType.value = '';
    if (fClass) fClass.value = '';
    renderJobs();
  });

  // Account & Filter Popover Toggles
  const accountBox = document.getElementById('accountBox');
  const accountBtn = document.getElementById('accountBtn');
  accountBtn?.addEventListener('click', (e) => {
    e.stopPropagation();
    accountBox?.classList.toggle('is-open');
    accountBtn.setAttribute(
      'aria-expanded',
      String(accountBox?.classList.contains('is-open'))
    );
  });

  const filterToggle = document.getElementById('filterToggle');
  const filterPopover = document.getElementById('filterPopover');
  filterToggle?.addEventListener('click', (e) => {
    e.stopPropagation();
    filterPopover?.classList.toggle('is-open');
    filterToggle.setAttribute(
      'aria-expanded',
      String(filterPopover?.classList.contains('is-open'))
    );
  });

  document.addEventListener('click', () => {
    accountBox?.classList.remove('is-open');
    filterPopover?.classList.remove('is-open');
    locDropdown?.classList.remove('is-open');
    accountBtn?.setAttribute('aria-expanded', 'false');
    filterToggle?.setAttribute('aria-expanded', 'false');
  });
  filterPopover?.addEventListener('click', (e) => e.stopPropagation());

  // Sidebar Collapse & Mobile Drawer
  const sidebar = document.getElementById('leftSidebar');
  const sidebarCollapse = document.getElementById('sidebarCollapse');
  const mobileNavBtn = document.getElementById('mobileNavBtn');
  const sidebarClose = document.getElementById('sidebarClose');
  const sidebarBackdrop = document.getElementById('sidebarBackdrop');
  const mobileNavQuery = window.matchMedia('(max-width: 850px)');

  sidebarCollapse?.addEventListener('click', () => {
    sidebar?.classList.toggle('is-collapsed');
    sidebarCollapse.setAttribute(
      'aria-expanded',
      String(!sidebar?.classList.contains('is-collapsed'))
    );
  });

  function setSidebarOpen(open) {
    sidebar?.classList.toggle('is-open', open);
    sidebarBackdrop?.classList.toggle('is-open', open);
    sidebarBackdrop?.setAttribute('aria-hidden', String(!open));
    mobileNavBtn?.setAttribute('aria-expanded', String(open));
    mobileNavBtn?.setAttribute(
      'aria-label',
      open ? 'Close navigation' : 'Open navigation'
    );
    document.body.classList.toggle('nav-open', open);
  }

  mobileNavBtn?.addEventListener('click', (e) => {
    e.stopPropagation();
    setSidebarOpen(!sidebar?.classList.contains('is-open'));
  });
  sidebarClose?.addEventListener('click', () => setSidebarOpen(false));
  sidebarBackdrop?.addEventListener('click', () => setSidebarOpen(false));

  const sidebarLinks = [...document.querySelectorAll('.side-nav__link')];
  const sidebarBubble = document.getElementById('sidebarBubble');
  const jobPostingsView = document.getElementById('job-postings');
  const applicantsView = document.getElementById('applicants');
  const pageTitle = document.getElementById('pageTitle');

  function selectSidebarSection(section) {
    const selectedLink = sidebarLinks.find(link => link.dataset.section === section);
    if (!selectedLink) return;

    sidebarLinks.forEach(link => {
      const active = link === selectedLink;
      link.classList.toggle('is-active', active);
      if (active) link.setAttribute('aria-current', 'page');
      else link.removeAttribute('aria-current');
    });

    const showApplicants = section === 'applicants';
    if (jobPostingsView) jobPostingsView.hidden = showApplicants;
    if (applicantsView) applicantsView.hidden = !showApplicants;
    if (pageTitle) pageTitle.textContent = showApplicants ? 'Digital Records' : 'My Job Postings';

    if (sidebar && sidebarBubble) {
      const sidebarRect = sidebar.getBoundingClientRect();
      const linkRect = selectedLink.getBoundingClientRect();
      sidebarBubble.style.transform = `translateY(${linkRect.top - sidebarRect.top}px)`;
      sidebar.classList.add('is-shaped');
    }
  }

  sidebarLinks.forEach((link) => {
    link.addEventListener('click', (event) => {
      event.preventDefault();
      const section = link.dataset.section;
      selectSidebarSection(section);
      window.history.replaceState(null, '', link.getAttribute('href'));
      document.getElementById(section)?.scrollIntoView({
        behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth',
        block: 'start'
      });
      if (mobileNavQuery.matches) setSidebarOpen(false);
    });
  });

  const initialSection = window.location.hash === '#applicants'
    ? 'applicants'
    : window.location.hash === '#job-postings'
      ? 'job-postings'
      : 'dashboard';
  selectSidebarSection(initialSection);

  mobileNavQuery.addEventListener('change', (event) => {
    if (!event.matches) setSidebarOpen(false);
  });

  // Grid / List View Switcher
  document.querySelectorAll('.views__btn').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.views__btn').forEach(b => b.classList.remove('is-on'));
      btn.classList.add('is-on');
      cardsContainer?.classList.toggle('list-view', btn.dataset.view === 'list');
      cardsContainer?.classList.toggle('grid-view', btn.dataset.view === 'grid');
    });
  });

  function escapeHTML(str) {
    const div = document.createElement('div');
    div.textContent = String(str);
    return div.innerHTML;
  }

  loadDashboard({ showLoading: true }).catch(reportApiError);
})();