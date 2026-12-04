document.addEventListener("DOMContentLoaded", () => {
  const API_BASE_URL = window.EQUIWORK_API_BASE_URL || "http://localhost:8080";
  const SETTINGS_KEY = "settings";
  const PROFILE_EXTRA_KEY = "profile_extra";
  const DEFAULT_SETTINGS = {
    displayName: "",
    firstName: "",
    lastName: "",
    roleTitle: "",
    accountEmail: "",
    accountPhone: "",
    areaCode: "",
    phoneNumber: "",
    accountBio: "",
    companyName: "",
    companyIndustry: "",
    companyLocation: "",
    country: "",
    teamSize: "",
    website: "",
    timezone: "Asia/Manila",
    publicVisibility: true,
  };
  const DEFAULT_EXTRA = {
    specialties: [],
    avatarDataUrl: "",
  };

  const profileMessage = document.getElementById("profileMessage");
  const toastEl = document.getElementById("toast");
  const editModal = document.getElementById("editModal");
  const editProfileForm = document.getElementById("editProfileForm");
  const localUser = EquiWorkAuth.getUser("EMPLOYER");
  const token = EquiWorkAuth.getToken("EMPLOYER");
  if (!token || !token.trim()) {
    window.location.replace("../signIn.html?reason=session");
    return;
  }

  let user = localUser || {};
  let settingsData = { ...DEFAULT_SETTINGS, ...loadJSON(SETTINGS_KEY, {}) };
  let extraData = { ...DEFAULT_EXTRA, ...loadJSON(PROFILE_EXTRA_KEY, {}) };
  let toastTimer = 0;
  if (!Array.isArray(extraData.specialties)) extraData.specialties = [];

  const profileElements = {
    profileName: document.getElementById("profileName"),
    profileRole: document.getElementById("profileRole"),
    profileLocationText: document.getElementById("profileLocationText"),
    profileBio: document.getElementById("profileBio"),
    avatarInitials: document.getElementById("avatarInitials"),
    avatarImage: document.getElementById("avatarImage"),
    companyNameVal: document.getElementById("companyNameVal"),
    companyIndustryVal: document.getElementById("companyIndustryVal"),
    teamSizeVal: document.getElementById("teamSizeVal"),
    websiteVal: document.getElementById("websiteVal"),
    contactEmail: document.getElementById("contactEmail"),
    contactPhone: document.getElementById("contactPhone"),
    contactTimezone: document.getElementById("contactTimezone"),
    contactVisibility: document.getElementById("contactVisibility"),
    completionPct: document.getElementById("completionPct"),
    completionBar: document.getElementById("completionBar"),
    completionNote: document.getElementById("completionNote"),
    specialtyInput: document.getElementById("specialtyInput"),
    specialtyList: document.getElementById("specialtyList"),
    activePostingsCount: document.getElementById("activePostingsCount"),
    applicantsCount: document.getElementById("applicantsCount"),
    responseRateCount: document.getElementById("responseRateCount"),
    profileAverageRating: document.getElementById("profileAverageRating"),
    profileAverageStars: document.getElementById("profileAverageStars"),
    profileReviewCount: document.getElementById("profileReviewCount"),
    profileReviewsList: document.getElementById("profileReviewsList"),
  };

  function readSavedUser() {
    return EquiWorkAuth.getUser("EMPLOYER");
  }

  function loadJSON(key, fallback) {
    try {
      const parsed = JSON.parse(EquiWorkAuth.getRoleData("EMPLOYER", key) || "{}");
      return parsed && typeof parsed === "object" && !Array.isArray(parsed)
        ? { ...fallback, ...parsed }
        : { ...fallback };
    } catch {
      return { ...fallback };
    }
  }

  function showProfileMessage(message, type = "error") {
    if (!profileMessage) return;
    profileMessage.textContent = message;
    profileMessage.classList.toggle("is-success", type === "success");
    profileMessage.classList.toggle("is-loading", type === "loading");
    profileMessage.setAttribute("role", type === "error" ? "alert" : "status");
    profileMessage.hidden = false;
  }

  function clearProfileMessage() {
    if (!profileMessage) return;
    profileMessage.hidden = true;
    profileMessage.textContent = "";
    profileMessage.classList.remove("is-success", "is-loading");
    profileMessage.setAttribute("role", "status");
  }

  function showToast(message) {
    if (!toastEl) return;
    toastEl.textContent = message;
    toastEl.classList.add("is-visible");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastEl.classList.remove("is-visible"), 3000);
  }

  async function apiRequest(path, options = {}) {
    const requestToken = EquiWorkAuth.getToken("EMPLOYER");
    if (!requestToken) {
      const error = new Error("Please sign in as an employer to continue.");
      error.status = 401;
      error.authRole = "EMPLOYER";
      error.authToken = null;
      throw error;
    }
    let response;
    try {
      response = await fetch(`${API_BASE_URL}${path}`, {
        ...options,
        headers: {
          Authorization: `Bearer ${requestToken}`,
          Accept: "application/json",
          ...(options.body === undefined ? {} : { "Content-Type": "application/json" }),
          ...options.headers,
        },
        body: options.body === undefined ? undefined : JSON.stringify(options.body),
      });
    } catch {
      throw new Error(`Could not connect to ${API_BASE_URL}. Check that the backend is running and that its CORS settings allow this page.`);
    }

    const text = await response.text();
    let payload = text;
    if (text && (response.headers.get("content-type") || "").includes("application/json")) {
      try {
        payload = JSON.parse(text);
      } catch {
        throw new Error(`The backend returned an unreadable response (HTTP ${response.status}).`);
      }
    }
    if (!response.ok) {
      const details = Array.isArray(payload?.errors)
        ? payload.errors.map(error => typeof error === "string"
          ? error
          : `${error.field || "Request"}: ${error.defaultMessage || error.message || "Invalid value"}`).join(", ")
        : "";
      const message = typeof payload === "string"
        ? payload
        : payload?.message || payload?.detail || details || "The request could not be completed.";
      const error = new Error(`${message} (HTTP ${response.status})`);
      error.status = response.status;
      error.authRole = "EMPLOYER";
      error.authToken = requestToken;
      throw error;
    }
    if (payload?.token && EquiWorkAuth.getToken("EMPLOYER") === requestToken) {
      EquiWorkAuth.writeSession("EMPLOYER", payload.token, EquiWorkAuth.getUser("EMPLOYER"));
    }
    return payload;
  }

  function reportProfileError(error) {
    if (error?.status === 401) {
      const currentToken = EquiWorkAuth.getToken("EMPLOYER");
      if (error.authToken && currentToken === error.authToken
        && EquiWorkAuth.clearSession("EMPLOYER", error.authToken)) {
        window.location.replace("../signIn.html?reason=expired");
        return;
      }
      if (!error.authToken && !currentToken
        && EquiWorkAuth.clearSession("EMPLOYER", null)) {
        window.location.replace("../signIn.html?reason=session");
        return;
      }
      showProfileMessage("An earlier employer request was unauthorized, but the current session has changed. Please retry.");
      return;
    }
    showProfileMessage(error instanceof Error ? error.message : "The profile request could not be completed.");
  }

  function getInitials(name) {
    const parts = (name || "EW").trim().split(/\s+/).filter(Boolean);
    return parts.length > 1
      ? `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase()
      : (parts[0] || "EW").slice(0, 2).toUpperCase();
  }

  function renderSpecialties() {
    const list = profileElements.specialtyList;
    if (!list) return;
    list.textContent = "";
    extraData.specialties.forEach((tag, index) => {
      const chip = document.createElement("span");
      chip.className = "tag-chip";
      const text = document.createElement("span");
      text.textContent = tag;
      const removeButton = document.createElement("button");
      removeButton.type = "button";
      removeButton.dataset.index = String(index);
      removeButton.setAttribute("aria-label", `Remove ${tag}`);
      removeButton.textContent = "×";
      chip.append(text, removeButton);
      list.appendChild(chip);
    });
  }

  function updateCompletion() {
    const checks = [
      Boolean(settingsData.displayName),
      Boolean(settingsData.accountEmail),
      Boolean(settingsData.accountBio),
      Boolean(settingsData.companyName),
      Boolean(settingsData.companyLocation),
      extraData.specialties.length > 0,
    ];
    const percentage = Math.round(checks.filter(Boolean).length / checks.length * 100);
    if (profileElements.completionPct) profileElements.completionPct.textContent = `${percentage}%`;
    if (profileElements.completionBar) profileElements.completionBar.style.width = `${percentage}%`;
    if (profileElements.completionNote) {
      profileElements.completionNote.textContent = percentage === 100
        ? "Your profile is complete and ready to build trust with candidates."
        : "Add a bio, location, and hiring specialties to reach 100%.";
    }
  }

  function renderProfile() {
    const name = settingsData.displayName || settingsData.accountEmail || "Employer";
    const company = settingsData.companyName || "Company details not set";
    const textValues = {
      profileName: name,
      profileRole: `${settingsData.roleTitle || "Employer"} · ${company}`,
      profileLocationText: settingsData.companyLocation || settingsData.country || "Location not provided",
      profileBio: settingsData.accountBio || "No company profile description added yet.",
      companyNameVal: settingsData.companyName || "—",
      companyIndustryVal: settingsData.companyIndustry || "—",
      teamSizeVal: settingsData.teamSize || "—",
      websiteVal: settingsData.website || "—",
      contactEmail: settingsData.accountEmail || "—",
      contactPhone: settingsData.accountPhone || "—",
      contactTimezone: settingsData.timezone || "—",
      contactVisibility: settingsData.publicVisibility ? "Public" : "Private",
    };
    Object.entries(textValues).forEach(([key, value]) => {
      const element = profileElements[key];
      if (element) element.textContent = value;
    });

    if (extraData.avatarDataUrl && profileElements.avatarImage && profileElements.avatarInitials) {
      profileElements.avatarImage.src = extraData.avatarDataUrl;
      profileElements.avatarImage.hidden = false;
      profileElements.avatarInitials.hidden = true;
    } else if (profileElements.avatarImage && profileElements.avatarInitials) {
      profileElements.avatarImage.hidden = true;
      profileElements.avatarInitials.hidden = false;
      profileElements.avatarInitials.textContent = getInitials(name);
    }
    renderSpecialties();
    updateCompletion();
  }

  function applyServerProfile(profile) {
    const fullName = profile.name || [profile.firstName, profile.lastName].filter(Boolean).join(" ");
    settingsData = {
      ...settingsData,
      displayName: fullName,
      firstName: profile.firstName || "",
      lastName: profile.lastName || "",
      roleTitle: profile.roleTitle || "",
      accountEmail: profile.email || "",
      accountPhone: profile.fullPhoneNumber || profile.phoneNumber || "",
      areaCode: profile.areaCode || "",
      phoneNumber: profile.phoneNumber || "",
      companyName: profile.companyName || "",
      country: profile.country || "",
      companyIndustry: profile.industry || "",
      companyLocation: profile.companyLocation || "",
      teamSize: profile.teamSize || "",
      website: profile.website || "",
      accountBio: profile.bio || "",
      timezone: profile.timezone || "Asia/Manila",
      publicVisibility: Boolean(profile.publicVisibility),
    };
    user = {
      ...user,
      userId: profile.userId ?? user.userId ?? null,
      email: profile.email || user.email,
      role: profile.role || "EMPLOYER",
      firstName: profile.firstName || "",
      lastName: profile.lastName || "",
      name: fullName,
      companyId: profile.companyId ?? user.companyId ?? null,
      companyName: profile.companyName || "",
    };
    EquiWorkAuth.writeUser("EMPLOYER", user);
    renderProfile();
    renderReviewSummary(profile.reviewSummary);
  }

  function renderReviewSummary(summary) {
    const reviews = Array.isArray(summary?.reviews) ? summary.reviews : [];
    const parsedCount = Number(summary?.reviewCount);
    const reviewCount = Number.isSafeInteger(parsedCount) && parsedCount >= 0 ? parsedCount : reviews.length;
    const parsedAverage = Number(summary?.averageRating);
    const reviewRatings = reviews
      .map(review => Number(review.rating))
      .filter(rating => Number.isFinite(rating) && rating >= 1 && rating <= 5);
    const averageRating = Number.isFinite(parsedAverage) && parsedAverage >= 0 && parsedAverage <= 5
      ? parsedAverage
      : reviewRatings.length
        ? reviewRatings.reduce((sum, rating) => sum + rating, 0) / reviewRatings.length
        : 0;
    if (profileElements.profileAverageRating) {
      profileElements.profileAverageRating.textContent = `${averageRating.toFixed(2)}★`;
    }
    if (profileElements.profileAverageStars) {
      const fullStars = Math.min(5, Math.max(0, Math.floor(averageRating)));
      profileElements.profileAverageStars.textContent = `${"★".repeat(fullStars)}${"☆".repeat(5 - fullStars)}`;
    }
    if (profileElements.profileReviewCount) {
      profileElements.profileReviewCount.textContent = String(reviewCount);
    }

    const list = profileElements.profileReviewsList;
    if (!list) return;
    list.replaceChildren();
    if (reviews.length === 0) {
      const emptyState = document.createElement("p");
      emptyState.className = "review-empty";
      emptyState.textContent = reviewCount === 0
        ? "No employee reviews yet."
        : "Review details are not available.";
      list.appendChild(emptyState);
      return;
    }

    reviews.forEach(review => {
      const rawRating = Number(review.rating);
      const rating = Number.isFinite(rawRating)
        ? Math.min(5, Math.max(0, Math.floor(rawRating)))
        : 0;
      const entry = document.createElement("article");
      entry.className = "review-entry";
      const heading = document.createElement("div");
      heading.className = "review-entry__head";

      const name = document.createElement("span");
      name.className = "review-entry__name";
      name.textContent = review.reviewerName || "Employee";
      const stars = document.createElement("span");
      stars.className = "review-entry__stars";
      stars.textContent = `${"★".repeat(rating)}${"☆".repeat(5 - rating)} (${rating}/5)`;
      heading.append(name, stars);

      const meta = document.createElement("p");
      meta.className = "review-entry__meta";
      const reviewedAt = review.reviewedAt ? new Date(review.reviewedAt).toLocaleDateString() : "";
      meta.textContent = [review.jobTitle || "Job", reviewedAt].filter(Boolean).join(" · ");

      const comment = document.createElement("p");
      comment.className = "review-entry__comment";
      comment.textContent = review.comment || "No written comment provided.";
      entry.append(heading, meta, comment);
      list.appendChild(entry);
    });
  }

  function updateActivityStats(jobsPage, applicantGroups) {
    const applicants = (Array.isArray(applicantGroups) ? applicantGroups : [])
      .flatMap(group => Array.isArray(group.applicants) ? group.applicants : []);
    const acceptedCount = applicants.filter(applicant => applicant.status === "ACCEPTED").length;
    const total = applicants.length;
    if (profileElements.activePostingsCount) {
      profileElements.activePostingsCount.textContent = String(jobsPage.totalElements ?? jobsPage.content?.length ?? 0);
    }
    if (profileElements.applicantsCount) profileElements.applicantsCount.textContent = String(acceptedCount);
    if (profileElements.responseRateCount) {
      profileElements.responseRateCount.textContent = total ? `${Math.round(acceptedCount / total * 100)}%` : "0%";
    }
  }

  async function loadActivityStats() {
    try {
      const [jobsPage, applicantGroups] = await Promise.all([
        apiRequest("/api/employer/jobs?status=ACTIVE&size=1"),
        apiRequest("/api/employer/applicants"),
      ]);
      updateActivityStats(jobsPage, applicantGroups);
    } catch (error) {
      if (error?.status === 401) reportProfileError(error);
      else showProfileMessage(`Profile loaded, but activity could not be refreshed: ${error.message}`, "error");
    }
  }

  function persistLocalProfile() {
    try {
      EquiWorkAuth.setRoleData("EMPLOYER", SETTINGS_KEY, JSON.stringify(settingsData));
      EquiWorkAuth.setRoleData("EMPLOYER", PROFILE_EXTRA_KEY, JSON.stringify(extraData));
      EquiWorkAuth.writeUser("EMPLOYER", user);
      return true;
    } catch (error) {
      console.error("Could not update the local profile cache:", error);
      return false;
    }
  }

  function fillEditForm() {
    const values = {
      editDisplayName: settingsData.displayName,
      editRoleTitle: settingsData.roleTitle,
      editEmail: settingsData.accountEmail,
      editAreaCode: settingsData.areaCode,
      editPhone: settingsData.phoneNumber,
      editCompanyName: settingsData.companyName,
      editIndustry: settingsData.companyIndustry,
      editCountry: settingsData.country,
      editLocation: settingsData.companyLocation,
      editTeamSize: settingsData.teamSize,
      editWebsite: settingsData.website,
      editBio: settingsData.accountBio,
      editTimezone: settingsData.timezone,
      editVisibility: String(settingsData.publicVisibility),
    };
    Object.entries(values).forEach(([id, value]) => {
      const field = document.getElementById(id);
      if (field) field.value = value || "";
    });
    if (editModal) editModal.hidden = false;
    document.getElementById("editDisplayName")?.focus();
  }

  function closeEditForm() {
    if (editModal) editModal.hidden = true;
  }

  async function saveProfile(event) {
    event.preventDefault();
    const displayName = document.getElementById("editDisplayName");
    const email = document.getElementById("editEmail");
    if (!displayName || !email || !email.checkValidity()) {
      showProfileMessage("Enter a valid full name and email address.");
      return;
    }

    const [firstName = "", ...lastNameParts] = displayName.value.trim().split(/\s+/);
    const lastName = lastNameParts.join(" ");
    if (!firstName || !lastName) {
      showProfileMessage("Enter both a first name and a last name.");
      return;
    }

    const fieldValue = id => document.getElementById(id)?.value.trim() || "";
    const request = {
      email: email.value.trim(),
      firstName,
      lastName,
      roleTitle: fieldValue("editRoleTitle"),
      companyName: fieldValue("editCompanyName"),
      country: fieldValue("editCountry"),
      areaCode: fieldValue("editAreaCode"),
      phoneNumber: fieldValue("editPhone"),
      industry: fieldValue("editIndustry"),
      companyLocation: fieldValue("editLocation"),
      teamSize: fieldValue("editTeamSize"),
      website: fieldValue("editWebsite"),
      bio: fieldValue("editBio"),
      timezone: fieldValue("editTimezone"),
      publicVisibility: fieldValue("editVisibility") === "true",
    };
    const submitButton = editProfileForm?.querySelector('button[type="submit"]');
    if (submitButton) {
      submitButton.disabled = true;
      submitButton.textContent = "Saving…";
    }
    showProfileMessage("Saving your company profile…", "loading");
    try {
      const profile = await apiRequest("/api/employer/profile", {
        method: "PUT",
        body: request,
      });
      applyServerProfile(profile);
      closeEditForm();
      if (persistLocalProfile()) {
        showProfileMessage("Company profile saved.", "success");
        showToast("Profile updated.");
      } else {
        showProfileMessage("Profile saved on the server, but this browser could not update its local session cache.");
      }
    } catch (error) {
      reportProfileError(error);
    } finally {
      if (submitButton) {
        submitButton.disabled = false;
        submitButton.textContent = "Save Profile";
      }
    }
  }

  function addSpecialty() {
    const input = profileElements.specialtyInput;
    const value = input?.value.trim() || "";
    if (!value) return;
    if (extraData.specialties.some(specialty => specialty.toLowerCase() === value.toLowerCase())) {
      showToast("That specialty is already listed.");
      return;
    }
    extraData.specialties.push(value);
    if (!persistLocalProfile()) {
      extraData.specialties.pop();
      showProfileMessage("Could not save this specialty in browser storage.");
      return;
    }
    input.value = "";
    renderProfile();
    showToast("Specialty added.");
  }

  document.getElementById("addSpecialtyBtn")?.addEventListener("click", addSpecialty);
  profileElements.specialtyInput?.addEventListener("keydown", event => {
    if (event.key === "Enter") {
      event.preventDefault();
      addSpecialty();
    }
  });
  profileElements.specialtyList?.addEventListener("click", event => {
    const button = event.target.closest("button[data-index]");
    if (!button) return;
    const index = Number(button.dataset.index);
    if (!Number.isInteger(index) || index < 0 || index >= extraData.specialties.length) return;
    extraData.specialties.splice(index, 1);
    persistLocalProfile();
    renderProfile();
  });

  document.getElementById("avatarUploadBtn")?.addEventListener("click", () => {
    document.getElementById("avatarInput")?.click();
  });
  document.getElementById("avatarInput")?.addEventListener("change", event => {
    const file = event.target.files?.[0];
    if (!file) return;
    if (!file.type.startsWith("image/") || file.size > 2 * 1024 * 1024) {
      showToast("Choose an image smaller than 2 MB.");
      event.target.value = "";
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      extraData.avatarDataUrl = String(reader.result || "");
      if (!persistLocalProfile()) {
        extraData.avatarDataUrl = "";
        showProfileMessage("Could not save this image in browser storage.");
        return;
      }
      renderProfile();
      showToast("Profile photo updated.");
    };
    reader.onerror = () => showToast("The selected image could not be read.");
    reader.readAsDataURL(file);
  });

  document.getElementById("copyProfileBtn")?.addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(window.location.href);
      showToast("Profile link copied to clipboard.");
    } catch {
      showToast("Copy the profile URL from your browser address bar to share it.");
    }
  });

  document.getElementById("editProfileBtn")?.addEventListener("click", fillEditForm);
  document.getElementById("closeModalBtn")?.addEventListener("click", closeEditForm);
  document.getElementById("cancelModalBtn")?.addEventListener("click", closeEditForm);
  editModal?.addEventListener("click", event => {
    if (event.target === editModal) closeEditForm();
  });
  document.addEventListener("keydown", event => {
    if (event.key === "Escape" && editModal && !editModal.hidden) closeEditForm();
  });
  editProfileForm?.addEventListener("submit", saveProfile);

  settingsData = {
    ...settingsData,
    displayName: user.name || [user.firstName, user.lastName].filter(Boolean).join(" ") || user.email,
    firstName: user.firstName || "",
    lastName: user.lastName || "",
    accountEmail: user.email,
    companyName: user.companyName || settingsData.companyName,
  };
  renderProfile();

  (async () => {
    showProfileMessage("Loading your company profile…", "loading");
    try {
      const profile = await apiRequest("/api/employer/profile");
      applyServerProfile(profile);
      if (persistLocalProfile()) {
        clearProfileMessage();
      } else {
        showProfileMessage("Company profile loaded, but this browser could not update its local session cache.");
      }
    } catch (error) {
      reportProfileError(error);
    }
    await loadActivityStats();
  })();
});
