(() => {
  let jobs = [];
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
    try {
      const saved = JSON.parse(localStorage.getItem('equiwork_user') || 'null');
      return saved && typeof saved === 'object' && !Array.isArray(saved) ? saved : null;
    } catch {
      return null;
    }
  }

  const token = localStorage.getItem('equiwork_jwt');
  const user = getSavedUser();
  if (!token || typeof user?.email !== 'string' || !user.email.trim()
    || String(user.role || '').toUpperCase() !== 'EMPLOYER') {
    localStorage.removeItem('equiwork_jwt');
    localStorage.removeItem('equiwork_user');
    window.location.replace('../signIn.html?reason=session');
    return;
  }

  const accountName = document.getElementById('accountName');
  const accountEmail = document.getElementById('accountEmail');
  const sidebarProfileName = document.getElementById('sidebarProfileName');
  const sidebarProfileEmail = document.getElementById('sidebarProfileEmail');
  const sidebarProfileAvatar = document.getElementById('sidebarProfileAvatar');
  function renderAccountProfile(profile) {
    const savedName = typeof profile.name === 'string' ? profile.name.trim() : '';
    const fullName = savedName || [profile.firstName, profile.lastName]
      .filter(part => typeof part === 'string' && part.trim())
      .join(' ');
    const companyName = typeof profile.companyName === 'string' ? profile.companyName.trim() : '';
    if (accountName) accountName.textContent = fullName || companyName || profile.email;
    if (accountEmail) accountEmail.textContent = profile.email;
    if (sidebarProfileName) sidebarProfileName.textContent = fullName || profile.email;
    if (sidebarProfileEmail) sidebarProfileEmail.textContent = profile.email;
    if (sidebarProfileAvatar) {
      const initials = fullName
        ? fullName.split(/\s+/).slice(0, 2).map(part => part.charAt(0)).join('')
        : profile.email.slice(0, 2);
      sidebarProfileAvatar.textContent = initials.toUpperCase();
    }
  }
  renderAccountProfile(user);
  window.addEventListener('pageshow', () => {
    const latestUser = getSavedUser();
    if (typeof latestUser?.email === 'string' && latestUser.email.trim()
      && String(latestUser.role || '').toUpperCase() === 'EMPLOYER') {
      renderAccountProfile(latestUser);
    }
  });

  document.getElementById('signOutLink')?.addEventListener('click', () => {
    localStorage.removeItem('equiwork_jwt');
    localStorage.removeItem('equiwork_user');
  });

  async function apiRequest(path, options = {}) {
    const headers = { Authorization: `Bearer ${token}` };
    if (options.body !== undefined) headers['Content-Type'] = 'application/json';
    let response;
    try {
      response = await fetch(`${API_BASE_URL}${path}`, {
        ...options,
        headers: { ...headers, ...options.headers },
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
      throw error;
    }
    return payload;
  }

  function reportApiError(error) {
    if (error?.status === 401) {
      localStorage.removeItem('equiwork_jwt');
      localStorage.removeItem('equiwork_user');
      window.location.replace('../signIn.html?reason=expired');
      return;
    }
    showDashboardMessage(error instanceof Error ? error.message : 'The request could not be completed.');
  }

  function normalizeApplicant(applicant) {
    return {
      ...applicant,
      id: String(applicant.id),
      status: applicant.status === 'ACCEPTED' ? 'accepted' : 'pending',
      location: applicant.location || 'Location not provided',
      experience: applicant.experience || 'Experience not provided',
      note: applicant.note || 'No note provided.',
      applied: applicant.appliedAt ? new Date(applicant.appliedAt).toLocaleString() : 'Application time unavailable',
      queuePosition: Number(applicant.queuePosition) || 0,
      agreedPay: applicant.agreedPayAmount == null
        ? ''
        : `${Number(applicant.agreedPayAmount).toLocaleString()} PHP`
    };
  }

  function normalizeApplicants(applicants) {
    const normalized = Array.isArray(applicants) ? applicants.map(normalizeApplicant) : [];
    const firstPending = normalized.find(applicant => applicant.status === 'pending');
    return normalized.map(applicant => ({
      ...applicant,
      canAccept: applicant.status === 'pending' && applicant.id === firstPending?.id
    }));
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

  // DOM Elements
  const emptyStateBanner = document.getElementById('emptyStateBanner');
  const cardsContainer = document.getElementById('cardsContainer');
  const allApplicantsList = document.getElementById('allApplicantsList');
  const allApplicantTotal = document.getElementById('allApplicantTotal');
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
      const applicantsByJob = new Map(
        applicantGroups.map(group => [String(group.jobId), normalizeApplicants(group.applicants)])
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
    const queueLabel = applicant.status === 'accepted'
      ? `Accepted · FCFS #${applicant.queuePosition || '—'}${applicant.agreedPay ? ` · Agreed pay: ${escapeHTML(applicant.agreedPay)}` : ''}`
      : `Queue #${applicant.queuePosition || '—'}${applicant.canAccept ? ' · Next to review' : ' · Waiting for earlier applicants'}`;
    return `
      <article class="applicant-item">
        <div class="applicant-top">
          <div class="applicant-info">
            <strong>${escapeHTML(applicant.name)}</strong>
            <span>📍 ${escapeHTML(applicant.location)} · ${escapeHTML(applicant.experience)} · Applied ${escapeHTML(applicant.applied)}</span>
          </div>
          ${applicant.status === 'accepted'
            ? `<span class="status-accepted">✓ ${escapeHTML(queueLabel)}</span>`
            : `<span class="applicant-queue">${escapeHTML(queueLabel)}</span>`}
        </div>
        <p class="applicant-note">${escapeHTML(applicant.note)}</p>
        ${applicant.status === 'pending'
          ? `<div class="applicant-actions">
              <button type="button" class="btn-apply btn-sm accept-app-btn"
                data-job-id="${escapeHTML(jobId)}" data-app-id="${escapeHTML(applicant.id)}"
                ${applicant.canAccept ? '' : 'disabled'}>
                ${applicant.canAccept ? 'Accept next applicant' : 'Waiting in queue'}
              </button>
            </div>`
          : ''}
      </article>
    `;
  }

  function renderAllApplicants() {
    if (!allApplicantsList) return;

    const applicantJobs = jobs
      .map(job => ({ job, applicants: Array.isArray(job.applicants) ? job.applicants : [] }))
      .filter(({ applicants }) => applicants.length > 0);
    const total = applicantJobs.reduce((count, item) => count + item.applicants.length, 0);
    if (allApplicantTotal) {
      allApplicantTotal.textContent = `${total} ${total === 1 ? 'applicant' : 'applicants'}`;
    }

    if (total === 0) {
      allApplicantsList.innerHTML = `
        <p class="applicants-empty">
          ${jobs.length ? 'No applicants have applied to your job postings yet.' : 'Post a job to start receiving applicants.'}
        </p>
      `;
      return;
    }

    allApplicantsList.innerHTML = applicantJobs.map(({ job, applicants }) => `
      <section class="applicant-job-group" aria-label="Applicants for ${escapeHTML(job.title)}">
        <header class="applicant-job-group__head">
          <h3>${escapeHTML(job.title)}</h3>
          <span>${applicants.length} ${applicants.length === 1 ? 'applicant' : 'applicants'} · ${escapeHTML(job.location)}</span>
        </header>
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
        showJobFormFeedback(`${wageCheck.message} ${wageCheck.disclaimer}`);
        return;
      }

      showJobFormFeedback(`${wageCheck.message} ${wageCheck.disclaimer}`, 'success');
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

  async function mutateJob(button, path, options, successMessage) {
    if (button) button.disabled = true;
    showDashboardMessage('Updating job posting…', 'loading');
    try {
      await apiRequest(path, options);
      await loadDashboard();
      showDashboardMessage(successMessage, 'success');
    } catch (error) {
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
        'Job posting moved to history.'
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
        'Job posting restored to active listings.'
      );
      return;
    }

    const deleteBtn = e.target.closest('[data-delete-job]');
    if (deleteBtn) {
      e.stopPropagation();
      const job = jobs.find(j => j.id === deleteBtn.dataset.deleteJob);
      if (!job || !window.confirm(`Permanently delete "${job.title}" from job history?`)) return;

      mutateJob(
        deleteBtn,
        `/api/employer/jobs/${encodeURIComponent(job.id)}`,
        { method: 'DELETE' },
        'Archived job posting deleted.'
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

  dApplicantList?.addEventListener('click', (e) => {
    const acceptBtn = e.target.closest('.accept-app-btn');
    if (!acceptBtn) return;

    acceptApplicant(acceptBtn.dataset.jobId, acceptBtn.dataset.appId);
  });

  allApplicantsList?.addEventListener('click', (e) => {
    const acceptBtn = e.target.closest('.accept-app-btn');
    if (acceptBtn) {
      acceptApplicant(acceptBtn.dataset.jobId, acceptBtn.dataset.appId);
    }
  });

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
    if (pageTitle) pageTitle.textContent = showApplicants ? 'Applicants' : 'My Job Postings';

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