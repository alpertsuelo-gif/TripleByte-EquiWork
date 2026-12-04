document.addEventListener("DOMContentLoaded", () => {
  const API_BASE_URL = window.EQUIWORK_API_BASE_URL || "http://localhost:8080";
  const STORAGE_KEY = "settings";

  const DEFAULT_SETTINGS = {
    displayName: "",
    roleTitle: "",
    accountEmail: "",
    accountPhone: "",
    accountBio: "",
    companyName: "",
    companyIndustry: "Technology",
    companyLocation: "Metro Manila, Philippines",
    defaultCurrency: "PHP",
    timezone: "Asia/Manila",
    notifApplicants: true,
    notifMessages: true,
    notifDigest: false,
    notifMarketing: false,
    twoFactorEnabled: false,
    publicVisibility: true,
  };

  const form = document.getElementById("settingsForm");
  const tabButtons = document.querySelectorAll(".tab-btn");
  const panels = document.querySelectorAll(".settings-panel");
  const saveBadge = document.getElementById("saveBadge");
  const settingsMessage = document.getElementById("settingsMessage");
  const saveBtn = document.getElementById("saveBtn");
  const discardBtn = document.getElementById("discardBtn");
  const avatarInitials = document.getElementById("avatarInitials");
  const summaryName = document.getElementById("summaryName");
  const summaryEmail = document.getElementById("summaryEmail");

  const emailInput = document.getElementById("accountEmail");
  const emailError = document.getElementById("emailError");
  const newPassword = document.getElementById("newPassword");
  const confirmPassword = document.getElementById("confirmPassword");
  const passwordError = document.getElementById("passwordError");
  const strengthFill = document.getElementById("strengthFill");

  const exportDataBtn = document.getElementById("exportDataBtn");
  const resetDefaultsBtn = document.getElementById("resetDefaultsBtn");
  const deleteAccountBtn = document.getElementById("deleteAccountBtn");

  const confirmModal = document.getElementById("confirmModal");
  const modalTitle = document.getElementById("modalTitle");
  const modalDesc = document.getElementById("modalDesc");
  const modalCancelBtn = document.getElementById("modalCancelBtn");
  const modalConfirmBtn = document.getElementById("modalConfirmBtn");
  const toastEl = document.getElementById("toast");

  let toastTimer = 0;
  let pendingModalAction = null;
  let user = EquiWorkAuth.getUser("EMPLOYER") || {};
  let currentProfile = null;
  let settingsLoaded = false;
  form.inert = true;
  form.setAttribute("aria-busy", "true");

  const token = EquiWorkAuth.getToken("EMPLOYER");
  if (!token || !token.trim()) {
    window.location.replace("../signIn.html?reason=session");
    return;
  }

  function showToast(message) {
    toastEl.textContent = message;
    toastEl.classList.add("is-visible");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      toastEl.classList.remove("is-visible");
    }, 3000);
  }

  function showSettingsMessage(message, type = "error") {
    settingsMessage.textContent = message;
    settingsMessage.classList.toggle("is-success", type === "success");
    settingsMessage.classList.toggle("is-loading", type === "loading");
    settingsMessage.setAttribute("role", type === "error" ? "alert" : "status");
    settingsMessage.hidden = false;
  }

  function clearSettingsMessage() {
    settingsMessage.hidden = true;
    settingsMessage.textContent = "";
    settingsMessage.classList.remove("is-success", "is-loading");
    settingsMessage.setAttribute("role", "status");
  }

  function readSavedUser() {
    return EquiWorkAuth.getUser("EMPLOYER");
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

  function reportApiError(error) {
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
      showSettingsMessage("An earlier employer request was unauthorized, but the current session has changed. Please retry.");
      return;
    }
    showSettingsMessage(error instanceof Error ? error.message : "The profile request could not be completed.");
  }

  function profileToSettings(profile) {
    const fullName = profile.name || [profile.firstName, profile.lastName].filter(Boolean).join(" ");
    return {
      displayName: fullName,
      firstName: profile.firstName || "",
      lastName: profile.lastName || "",
      roleTitle: profile.roleTitle || "",
      accountEmail: profile.email || "",
      accountPhone: profile.fullPhoneNumber || profile.phoneNumber || "",
      areaCode: profile.areaCode || "",
      phoneNumber: profile.phoneNumber || "",
      accountBio: profile.bio || "",
      companyName: profile.companyName || "",
      country: profile.country || "",
      companyIndustry: profile.industry || "",
      companyLocation: profile.companyLocation || "",
      teamSize: profile.teamSize || "",
      website: profile.website || "",
      timezone: profile.timezone || "Asia/Manila",
      publicVisibility: Boolean(profile.publicVisibility),
    };
  }

  function syncSession(profile) {
    const fullName = profile.name || [profile.firstName, profile.lastName].filter(Boolean).join(" ");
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
  }

  function persistSettings(data, profile) {
    try {
      syncSession(profile);
      EquiWorkAuth.setRoleData("EMPLOYER", STORAGE_KEY, JSON.stringify(data));
      return true;
    } catch (error) {
      console.error("Could not update the local profile cache:", error);
      return false;
    }
  }

  function loadSettings() {
    try {
      const saved = JSON.parse(EquiWorkAuth.getRoleData("EMPLOYER", STORAGE_KEY) || "{}");
      return { ...DEFAULT_SETTINGS, ...saved };
    } catch {
      return { ...DEFAULT_SETTINGS };
    }
  }

  function getInitials(name) {
    const parts = (name || "EW").trim().split(/\s+/);
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }

  function updateSummary(name, email) {
    const cleanName = name.trim() || "Employer";
    const cleanEmail = email.trim();
    summaryName.textContent = cleanName;
    summaryEmail.textContent = cleanEmail;
    avatarInitials.textContent = getInitials(cleanName);
  }

  function populateForm(data) {
    Object.entries(data).forEach(([key, value]) => {
      const el = form.elements.namedItem(key);
      if (!el) return;
      if (el.type === "checkbox") {
        el.checked = Boolean(value);
      } else {
        el.value = value;
      }
    });
    updateSummary(data.displayName, data.accountEmail);
    saveBadge.hidden = true;
  }

  function collectFormData() {
    const data = {};
    Object.keys(DEFAULT_SETTINGS).forEach((key) => {
      const el = form.elements.namedItem(key);
      if (!el) return;
      data[key] = el.type === "checkbox" ? el.checked : el.value.trim();
    });
    return data;
  }

  function splitPhoneNumber(value, currentAreaCode) {
    const phone = value.trim().replace(/\s+/g, " ");
    const areaCode = (currentAreaCode || "").trim();
    if (!phone) return { areaCode: "", phoneNumber: "" };

    if (areaCode && phone.startsWith(areaCode)
      && (phone.length === areaCode.length || /\s/.test(phone.charAt(areaCode.length)))) {
      return { areaCode, phoneNumber: phone.slice(areaCode.length).trim() };
    }

    const [leadingPart, ...remainingParts] = phone.split(" ");
    if (leadingPart.startsWith("+") && remainingParts.length > 0) {
      return { areaCode: leadingPart, phoneNumber: remainingParts.join(" ") };
    }
    return { areaCode, phoneNumber: phone };
  }

  function applyProfile(profile) {
    currentProfile = profile;
    settingsData = { ...settingsData, ...profileToSettings(profile) };
    populateForm(settingsData);
  }

  async function loadProfile() {
    showSettingsMessage("Loading your employer profile…", "loading");
    try {
      const profile = await apiRequest("/api/employer/profile");
      applyProfile(profile);
      const cacheUpdated = persistSettings(settingsData, profile);
      settingsLoaded = true;
      form.inert = false;
      form.removeAttribute("aria-busy");
      saveBtn.disabled = false;
      if (cacheUpdated) clearSettingsMessage();
      else showSettingsMessage("Profile loaded, but this browser could not update its local session cache.");
    } catch (error) {
      form.removeAttribute("aria-busy");
      reportApiError(error);
    }
  }

  /* TABS */
  function activateTab(tabName) {
    tabButtons.forEach((btn) => {
      const isMatch = btn.dataset.tab === tabName;
      btn.classList.toggle("is-active", isMatch);
      btn.setAttribute("aria-selected", String(isMatch));
    });

    panels.forEach((panel) => {
      const isMatch = panel.id === `panel-${tabName}`;
      panel.classList.toggle("is-active", isMatch);
      panel.hidden = !isMatch;
    });

    if (history.replaceState) {
      history.replaceState(null, "", `#${tabName}`);
    }
  }

  tabButtons.forEach((btn) => {
    btn.addEventListener("click", () => activateTab(btn.dataset.tab));
  });

  const initialHash = window.location.hash.replace("#", "");
  if (["account", "company", "notifications", "security", "danger"].includes(initialHash)) {
    activateTab(initialHash);
  }

  /* DIRTY STATE & LIVE SUMMARY */
  form.addEventListener("input", () => {
    saveBadge.hidden = false;
    clearSettingsMessage();
    updateSummary(
      form.elements.namedItem("displayName").value,
      form.elements.namedItem("accountEmail").value,
    );
  });

  form.addEventListener("change", () => {
    saveBadge.hidden = false;
    clearSettingsMessage();
  });

  /* PASSWORD SHOW/HIDE & STRENGTH */
  document.querySelectorAll(".eye-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = document.getElementById(btn.dataset.target);
      if (!target) return;
      const show = target.type === "password";
      target.type = show ? "text" : "password";
      btn.textContent = show ? "Hide" : "Show";
      btn.setAttribute("aria-label", show ? "Hide password" : "Show password");
    });
  });

  newPassword.addEventListener("input", () => {
    const val = newPassword.value;
    let score = 0;
    if (val.length >= 8) score += 1;
    if (/[A-Z]/.test(val) && /[a-z]/.test(val)) score += 1;
    if (/[0-9]/.test(val)) score += 1;
    if (/[^A-Za-z0-9]/.test(val)) score += 1;

    const widths = ["0%", "25%", "50%", "75%", "100%"];
    const colors = ["#e2e8f0", "#ef4444", "#f59e0b", "#10b981", "#15803d"];
    strengthFill.style.width = val ? widths[score] : "0%";
    strengthFill.style.background = colors[score];
    passwordError.textContent = "";
  });

  confirmPassword.addEventListener("input", () => {
    passwordError.textContent = "";
  });

  emailInput.addEventListener("input", () => {
    emailInput.classList.remove("is-invalid");
    emailError.textContent = "";
  });

  /* SAVE & DISCARD */
  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!settingsLoaded || !currentProfile) {
      showSettingsMessage("Your employer profile has not loaded. Reload the page or try again before saving.");
      return;
    }

    const emailVal = emailInput.value.trim();
    if (!emailVal || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailVal)) {
      activateTab("account");
      emailInput.classList.add("is-invalid");
      emailError.textContent = "Please enter a valid email address.";
      emailInput.focus();
      return;
    }

    const nameParts = form.elements.namedItem("displayName").value.trim().split(/\s+/);
    if (nameParts.length < 2) {
      activateTab("account");
      showSettingsMessage("Enter both a first name and a last name.");
      form.elements.namedItem("displayName").focus();
      return;
    }

    if (newPassword.value || confirmPassword.value) {
      if (newPassword.value.length < 8) {
        activateTab("security");
        passwordError.textContent = "Password must be at least 8 characters.";
        newPassword.focus();
        return;
      }
      if (newPassword.value !== confirmPassword.value) {
        activateTab("security");
        passwordError.textContent = "Passwords do not match.";
        confirmPassword.focus();
        return;
      }
      activateTab("security");
      showSettingsMessage("Password changes are not supported by this profile endpoint. Clear these fields to save profile changes.");
      newPassword.focus();
      return;
    }

    const updated = collectFormData();
    const phone = splitPhoneNumber(updated.accountPhone, currentProfile.areaCode);
    const request = {
      email: updated.accountEmail,
      firstName: nameParts[0],
      lastName: nameParts.slice(1).join(" "),
      roleTitle: updated.roleTitle,
      companyName: updated.companyName,
      country: currentProfile.country || "",
      areaCode: phone.areaCode,
      phoneNumber: phone.phoneNumber,
      industry: updated.companyIndustry || currentProfile.industry || "",
      companyLocation: updated.companyLocation,
      teamSize: currentProfile.teamSize || "",
      website: currentProfile.website || "",
      bio: updated.accountBio,
      timezone: updated.timezone || currentProfile.timezone || "",
      publicVisibility: updated.publicVisibility,
    };
    saveBtn.disabled = true;
    saveBtn.textContent = "Saving…";
    clearSettingsMessage();
    try {
      const profile = await apiRequest("/api/employer/profile", {
        method: "PUT",
        body: request,
      });
      applyProfile(profile);
      const persistedSettings = { ...updated, ...profileToSettings(profile) };
      settingsData = persistedSettings;
      if (persistSettings(persistedSettings, profile)) {
        saveBadge.hidden = true;
        newPassword.value = "";
        confirmPassword.value = "";
        strengthFill.style.width = "0%";
        showSettingsMessage("Profile and settings saved successfully.", "success");
        showToast("Profile updated.");
      } else {
        showSettingsMessage("Profile saved on the server, but this browser could not update its local session cache.");
      }
    } catch (error) {
      reportApiError(error);
    } finally {
      saveBtn.disabled = false;
      saveBtn.textContent = "Save Changes";
    }
  });

  discardBtn.addEventListener("click", () => {
    populateForm(loadSettings());
    newPassword.value = "";
    confirmPassword.value = "";
    strengthFill.style.width = "0%";
    emailError.textContent = "";
    passwordError.textContent = "";
    showToast("Unsaved changes discarded.");
  });

  /* MODAL HELPERS */
  function openModal(title, desc, onConfirm) {
    modalTitle.textContent = title;
    modalDesc.textContent = desc;
    pendingModalAction = onConfirm;
    confirmModal.hidden = false;
    modalConfirmBtn.focus();
  }

  function closeModal() {
    confirmModal.hidden = true;
    pendingModalAction = null;
  }

  modalCancelBtn.addEventListener("click", closeModal);
  confirmModal.addEventListener("click", (e) => {
    if (e.target === confirmModal) closeModal();
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && !confirmModal.hidden) closeModal();
  });

  modalConfirmBtn.addEventListener("click", () => {
    if (typeof pendingModalAction === "function") {
      pendingModalAction();
    }
    closeModal();
  });

  /* DANGER ZONE ACTIONS */
  exportDataBtn.addEventListener("click", () => {
    const data = collectFormData();
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "equiwork-settings.json";
    link.click();
    URL.revokeObjectURL(url);
    showToast("Settings exported as JSON.");
  });

  resetDefaultsBtn.addEventListener("click", () => {
    openModal(
      "Reset all preferences?",
      "This will restore every setting back to its default value.",
      () => {
        EquiWorkAuth.setRoleData("EMPLOYER", STORAGE_KEY, JSON.stringify(DEFAULT_SETTINGS));
        settingsData = { ...DEFAULT_SETTINGS };
        populateForm(DEFAULT_SETTINGS);
        showToast("Settings restored to defaults.");
      },
    );
  });

  deleteAccountBtn.addEventListener("click", () => {
    openModal(
      "Delete account?",
      "This will clear your saved local profile and return you to the sign-in page.",
      () => {
        EquiWorkAuth.removeRoleData("EMPLOYER", STORAGE_KEY);
        EquiWorkAuth.removeRoleData("EMPLOYER", "profile_extra");
        EquiWorkAuth.clearSession("EMPLOYER");
        window.location.href = "../signIn.html";
      },
    );
  });

  /* INIT */
  settingsData = { ...DEFAULT_SETTINGS, ...loadSettings() };
  populateForm(settingsData);
  loadProfile();
});
