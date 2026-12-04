(() => {
  const normalizeRole = (role) => {
    const normalized = String(role || "").toUpperCase();
    return normalized === "EMPLOYER" || normalized === "EMPLOYEE" ? normalized : null;
  };

  const keysFor = (role) => {
    const normalized = normalizeRole(role);
    if (!normalized) throw new Error("A valid EquiWork role is required.");
    const prefix = `equiwork_${normalized.toLowerCase()}`;
    return { token: `${prefix}_jwt`, user: `${prefix}_user` };
  };

  const parseUser = (value) => {
    try {
      const user = JSON.parse(value || "null");
      return user && typeof user === "object" && !Array.isArray(user) ? user : null;
    } catch {
      return null;
    }
  };

  const roleFromToken = (token) => {
    try {
      const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
      const paddedPayload = payload.padEnd(Math.ceil(payload.length / 4) * 4, "=");
      return normalizeRole(JSON.parse(atob(paddedPayload)).role);
    } catch {
      return null;
    }
  };

  const legacyRole = () => {
    const tokenRole = roleFromToken(localStorage.getItem("equiwork_jwt"));
    if (tokenRole) return tokenRole;
    return normalizeRole(parseUser(localStorage.getItem("equiwork_user"))?.role);
  };

  const dataKeyFor = (role, name) => {
    const normalizedRole = normalizeRole(role);
    if (!normalizedRole || !/^[a-z0-9_]+$/i.test(name)) {
      throw new Error("A valid EquiWork role and storage name are required.");
    }
    return `equiwork_${normalizedRole.toLowerCase()}_${name}`;
  };

  function writeUser(role, user) {
    const normalizedRole = normalizeRole(role);
    const keys = keysFor(normalizedRole);
    const normalizedUser = {
      ...(user && typeof user === "object" && !Array.isArray(user) ? user : {}),
      role: normalizedRole
    };
    localStorage.setItem(keys.user, JSON.stringify(normalizedUser));
    return normalizedUser;
  }

  function getToken(role) {
    const normalizedRole = normalizeRole(role);
    const keys = keysFor(normalizedRole);
    const scopedToken = localStorage.getItem(keys.token);
    if (scopedToken) return scopedToken;

    const legacyToken = localStorage.getItem("equiwork_jwt");
    if (!legacyToken || roleFromToken(legacyToken) !== normalizedRole) return null;

    localStorage.setItem(keys.token, legacyToken);
    const legacyUser = parseUser(localStorage.getItem("equiwork_user"));
    if (!legacyUser?.role || normalizeRole(legacyUser.role) === normalizedRole) {
      if (legacyUser) writeUser(normalizedRole, legacyUser);
    }
    return legacyToken;
  }

  function getUser(role) {
    const normalizedRole = normalizeRole(role);
    const keys = keysFor(normalizedRole);
    const scopedUser = parseUser(localStorage.getItem(keys.user));
    if (scopedUser) {
      if (scopedUser.role && normalizeRole(scopedUser.role) !== normalizedRole) return null;
      return { ...scopedUser, role: normalizedRole };
    }

    const legacyToken = localStorage.getItem("equiwork_jwt");
    const legacyUser = parseUser(localStorage.getItem("equiwork_user"));
    if (!legacyToken || roleFromToken(legacyToken) !== normalizedRole
      || (legacyUser?.role && normalizeRole(legacyUser.role) !== normalizedRole)) {
      return null;
    }
    if (legacyToken && !localStorage.getItem(keys.token)) {
      localStorage.setItem(keys.token, legacyToken);
    }
    return legacyUser ? writeUser(normalizedRole, legacyUser) : null;
  }

  function writeSession(role, token, user) {
    const normalizedRole = normalizeRole(role);
    const keys = keysFor(normalizedRole);
    if (typeof token === "string" && token.trim()) {
      localStorage.setItem(keys.token, token);
    }
    if (user && typeof user === "object" && !Array.isArray(user)) {
      writeUser(normalizedRole, user);
    }
  }

  function clearSession(role, expectedToken) {
    const normalizedRole = normalizeRole(role);
    const keys = keysFor(normalizedRole);
    if (expectedToken !== undefined && localStorage.getItem(keys.token) !== expectedToken) {
      return false;
    }

    localStorage.removeItem(keys.token);
    localStorage.removeItem(keys.user);

    const legacyToken = localStorage.getItem("equiwork_jwt");
    const legacyUser = parseUser(localStorage.getItem("equiwork_user"));
    if (roleFromToken(legacyToken) === normalizedRole) {
      localStorage.removeItem("equiwork_jwt");
      if (!legacyUser?.role || normalizeRole(legacyUser.role) === normalizedRole) {
        localStorage.removeItem("equiwork_user");
      }
    }
    return true;
  }

  function getRoleData(role, name) {
    const scopedKey = dataKeyFor(role, name);
    const scopedValue = localStorage.getItem(scopedKey);
    if (scopedValue !== null) return scopedValue;

    if (legacyRole() !== normalizeRole(role)) return null;
    const legacyValue = localStorage.getItem(`equiwork_${name}`);
    if (legacyValue !== null) localStorage.setItem(scopedKey, legacyValue);
    return legacyValue;
  }

  function setRoleData(role, name, value) {
    localStorage.setItem(dataKeyFor(role, name), value);
  }

  function removeRoleData(role, name) {
    localStorage.removeItem(dataKeyFor(role, name));
    if (legacyRole() === normalizeRole(role)) {
      localStorage.removeItem(`equiwork_${name}`);
    }
  }

  window.EquiWorkAuth = {
    clearSession,
    getRoleData,
    getToken,
    getUser,
    removeRoleData,
    setRoleData,
    writeSession,
    writeUser
  };
})();
