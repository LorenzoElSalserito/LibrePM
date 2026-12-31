import i18n from "../i18n.js";
import { localDay } from "../utils/time-tracking.js";
import { trackWrite } from "../utils/window-closing.js";

/**
 * HTTP client for the Java backend, shared by Electron and browser builds.
 * Resolves the backend URL and adds the current identity and CSRF headers.
 */

// ========================================
// Configuration
// ========================================

let API_BASE_URL = null;
let CURRENT_USER_ID = null;
let CURRENT_PROJECT_ID = null;

// Default port if config file cannot be read
const DEFAULT_PORT = 8080;

// Keys for localStorage (client-side preferences)
const STORAGE_KEY_AUTOLOGIN = 'librepm_autologin_enabled';
const STORAGE_KEY_LAST_USER = 'librepm_last_user_id';
const STORAGE_KEY_LANGUAGE = 'librepm_language';

/**
 * Initializes the API client.
 * Reads the port from the config file or uses the default.
 * @returns {Promise<string>} The base API URL.
 */
async function initializeApi() {
    if (API_BASE_URL) return API_BASE_URL;

    const configuredUrl = import.meta.env.VITE_API_BASE_URL;
    if (configuredUrl) {
        const url = new URL(configuredUrl);
        if (url.protocol !== 'https:' && !(url.protocol === 'http:' && ['localhost', '127.0.0.1'].includes(url.hostname))) {
            throw new Error('Remote backend requires HTTPS');
        }
        API_BASE_URL = url.href.replace(/\/$/, '');
        return API_BASE_URL;
    }

    try {
        // In Electron, try reading port from config file via IPC
        if (window.librepm && window.librepm.getBackendPort) {
            const port = await window.librepm.getBackendPort();
            if (port) {
                API_BASE_URL = `http://localhost:${port}/api`;
                return API_BASE_URL;
            }
        }
    } catch (e) {
        console.warn('[LibrePM API] Could not read the backend port from the configuration:', e);
    }

    // Try common ports
    const portsToTry = [8080, 45499, 3000];
    for (const port of portsToTry) {
        try {
            const testUrl = `http://localhost:${port}/api/health`;
            const response = await fetch(testUrl, { method: 'GET', signal: AbortSignal.timeout(2000) });
            if (response.ok) {
                API_BASE_URL = `http://localhost:${port}/api`;
                return API_BASE_URL;
            }
        } catch (e) {
            // Ignore, try next port
        }
    }

    // Fallback
    API_BASE_URL = `http://localhost:${DEFAULT_PORT}/api`;
    return API_BASE_URL;
}

/**
 * Gets the base API URL (initializes if necessary).
 * @returns {Promise<string>} The base API URL.
 */
async function getApiUrl() {
    if (!API_BASE_URL) {
        await initializeApi();
    }
    return API_BASE_URL;
}

/**
 * Helper: constructs the base path for the current user.
 * @throws {Error} If CURRENT_USER_ID is not set.
 * @returns {string} The user base path (e.g., /users/123).
 */
function getUserBasePath() {
    if (!CURRENT_USER_ID) {
        throw new Error('[LibrePM API] No current user: call setCurrentUser() or bootstrapSelectProfile() first.');
    }
    return `/users/${CURRENT_USER_ID}`;
}

/**
 * Helper: checks if a user is set (without throwing).
 * @returns {boolean} True if a user is set.
 */
function hasCurrentUser() {
    return CURRENT_USER_ID !== null && CURRENT_USER_ID !== undefined;
}

// ========================================
// HTTP Helpers
// ========================================

/**
 * Performs an HTTP request to the backend.
 * @param {string} endpoint - The API endpoint (e.g., /users).
 * @param {Object} options - Fetch options (method, body, headers).
 * @returns {Promise<any>} The JSON response or null.
 * @throws {ApiError} If the request fails.
 */
function apiRequest(endpoint, options = {}) {
    const request = sendRequest(endpoint, options);
    return options.method && options.method !== 'GET' ? trackWrite(request) : request;
}

async function sendRequest(endpoint, options) {
    const baseUrl = await getApiUrl();
    const url = `${baseUrl}${endpoint}`;

    const defaultHeaders = {
        'Content-Type': 'application/json',
        'Accept': 'application/json',
    };

    // Add header to identify user (for controllers using @CurrentUser)
    if (CURRENT_USER_ID) {
        defaultHeaders['X-User-Id'] = CURRENT_USER_ID;
    }

    const csrf = document.cookie.split("; ").find(value => value.startsWith("XSRF-TOKEN="));
    if (csrf) defaultHeaders["X-XSRF-TOKEN"] = decodeURIComponent(csrf.slice("XSRF-TOKEN=".length));

    const config = {
        credentials: "include",
        ...options,
        headers: {
            ...defaultHeaders,
            ...options.headers,
        },
    };

    if (options.body && typeof options.body === 'object') {
        config.body = JSON.stringify(options.body);
    }

    try {
        const response = await fetch(url, config);

        // Handle HTTP errors
        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new ApiError(
                errorData.message || `HTTP ${response.status}: ${response.statusText}`,
                response.status,
                errorData
            );
        }

        // If response is empty (204 No Content)
        if (response.status === 204) {
            return null;
        }

        if (options.responseType === 'blob') return response.blob();

        // Handle empty responses with status 200
        const text = await response.text();
        if (!text) {
            return null;
        }

        try {
            return JSON.parse(text);
        } catch (e) {
            // If not valid JSON but not empty, might be an error or plain text
            console.warn('[LibrePM API] Response is not JSON:', text);
            return text;
        }
    } catch (error) {
        if (error instanceof ApiError) {
            throw error;
        }

        // Network error
        console.error('[LibrePM API] Network error:', error);
        throw new ApiError(
            i18n.t('api.unreachable'),
            0,
            { originalError: error.message }
        );
    }
}

/**
 * Headers for multipart/binary attachment requests (no JSON content type).
 * @returns {Object} Identity and CSRF headers.
 */
function attachmentHeaders() {
    const headers = {};
    if (CURRENT_USER_ID) headers['X-User-Id'] = CURRENT_USER_ID;
    const csrf = document.cookie.split("; ").find(value => value.startsWith("XSRF-TOKEN="));
    if (csrf) headers["X-XSRF-TOKEN"] = decodeURIComponent(csrf.slice("XSRF-TOKEN=".length));
    return headers;
}

/** Sends one file as the «file» field of a form and returns the JSON answer. */
async function uploadFile(path, file, headers = {}) {
    const baseUrl = await getApiUrl();
    const formData = new FormData();
    formData.append('file', file);
    const response = await fetch(`${baseUrl}${path}`, {
        method: 'POST', body: formData, credentials: 'include', headers: { ...attachmentHeaders(), ...headers },
    });
    if (!response.ok) {
        const errorData = await response.json().catch(() => ({}));
        throw new ApiError(errorData.message || 'Upload failed', response.status, errorData);
    }
    return response.json();
}

/** Fetches a file from the API and hands it to the browser as a download. */
async function saveDownload(path, fileName) {
    const baseUrl = await getApiUrl();
    const response = await fetch(`${baseUrl}${path}`, { credentials: 'include', headers: attachmentHeaders() });
    if (!response.ok) {
        const errorData = await response.json().catch(() => ({}));
        throw new ApiError(errorData.message || 'Download failed', response.status, errorData);
    }
    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName || 'download';
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 60000);
    return blob;
}

/**
 * Custom Error class for API errors.
 */
class ApiError extends Error {
    constructor(message, status, data) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
        this.data = data;
    }
}

// ========================================
// Local Preferences Helper
// ========================================

/**
 * Saves a preference to localStorage (fallback for web).
 * In Electron, uses electron-store if available.
 * @param {string} key - The preference key.
 * @param {any} value - The value to save.
 */
function saveLocalPreference(key, value) {
    try {
        if (window.librepm?.setPreference) {
            window.librepm.setPreference(key, value);
        } else {
            localStorage.setItem(key, JSON.stringify(value));
        }
    } catch (e) {
        console.warn('[LibrePM API] Could not save a local preference:', e);
    }
}

/**
 * Reads a preference from localStorage (fallback for web).
 * @param {string} key - The preference key.
 * @param {any} defaultValue - Default value if not found.
 * @returns {any} The preference value.
 */
function loadLocalPreference(key, defaultValue = null) {
    try {
        if (window.librepm?.getPreference) {
            return window.librepm.getPreference(key) ?? defaultValue;
        }
        const stored = localStorage.getItem(key);
        // Fix: Handle non-JSON strings (like "it") gracefully
        if (stored) {
            try {
                return JSON.parse(stored);
            } catch (e) {
                // If parsing fails, return the raw string (e.g. "it")
                return stored;
            }
        }
        return defaultValue;
    } catch (e) {
        console.warn('[LibrePM API] Could not read a local preference:', e);
        return defaultValue;
    }
}

// ========================================
// Data transfer helpers (export/import)
// ========================================

/** Desktop bridge exposed by electron/preload.cjs (null in the browser). */
function transferBridge() {
    return typeof window !== 'undefined' ? window.librepm?.dataTransfer || null : null;
}

/** Normalises a desktop transfer result: canceled -> { canceled: true }, errors -> ApiError. */
function unwrapTransfer(result) {
    if (!result) throw new ApiError(i18n.t('transfer.failed'), 0);
    if (result.canceled) return { canceled: true };
    if (!result.ok) throw new ApiError(result.error || i18n.t('transfer.failed'), 0, { code: result.code });
    return result;
}

function requireCurrentUser() {
    if (!CURRENT_USER_ID) throw new ApiError(i18n.t('transfer.noProfile'), 0);
    return CURRENT_USER_ID;
}

function transferStamp() {
    return new Date().toISOString().slice(0, 16).replace('T', '_').replace(':', '');
}

/** Browser fallback: saves a Blob through a temporary download link. */
function downloadBlob(blob, fileName) {
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
}

/** Browser fallback: asks for one file; resolves to null when the picker is dismissed. */
function pickFile(accept) {
    return new Promise((resolve) => {
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = accept;
        input.addEventListener('change', () => resolve(input.files?.[0] || null), { once: true });
        input.addEventListener('cancel', () => resolve(null), { once: true });
        input.click();
    });
}

async function rawRequest(endpoint, { method = 'GET', body, contentType } = {}) {
    const baseUrl = await getApiUrl();
    const headers = {};
    if (CURRENT_USER_ID) headers['X-User-Id'] = CURRENT_USER_ID;
    if (contentType) headers['Content-Type'] = contentType;
    const response = await fetch(`${baseUrl}${endpoint}`, { method, body, headers, credentials: 'include' });
    if (!response.ok) {
        const data = await response.json().catch(() => ({}));
        throw new ApiError(data.message || data.error || `HTTP ${response.status}`, response.status, data);
    }
    return response;
}

// ========================================
// API Export - Main Object
// ========================================

export const librepm = {
    // ========================================
    // Initialization and Auth
    // ========================================

    /**
     * Initializes the API client.
     */
    init: async () => {
        await initializeApi();
        return { baseUrl: API_BASE_URL };
    },

    getApiUrl: () => API_BASE_URL, // Expose helper directly for getting URL synchronously (if initialized)
    reconnectBackend: async () => {
        API_BASE_URL = null;
        return initializeApi();
    },

    /**
     * Sets the current user ID.
     * @param {string} userId - The user ID.
     */
    setCurrentUser: (userId) => {
        CURRENT_USER_ID = userId;
    },

    /**
     * Sets the current project ID.
     * @param {string} projectId - The project ID.
     */
    setCurrentProject: (projectId) => {
        CURRENT_PROJECT_ID = projectId;
    },

    /**
     * Gets the current user ID.
     * @returns {string|null} The user ID.
     */
    getCurrentUser: () => CURRENT_USER_ID,

    /**
     * Gets the current project ID.
     * @returns {string|null} The project ID.
     */
    getCurrentProject: () => CURRENT_PROJECT_ID,

    /**
     * Checks if a user is set.
     * @returns {boolean} True if set.
     */
    hasCurrentUser: () => hasCurrentUser(),

    // ========================================
    // Bootstrap API (v0.3.0)
    // Endpoint: /api/bootstrap
    // ========================================

    /**
     * Gets bootstrap data (users, preferences, system info).
     * ALWAYS call this at application startup.
     */
    bootstrapGet: () => apiRequest('/bootstrap'),

    /**
     * Creates a new local profile (no password).
     * @param {Object} data - { username, displayName, email?, avatarPath?, password? }
     */
    bootstrapCreateProfile: (data) => apiRequest('/bootstrap/profiles', {
        method: 'POST',
        body: data,
    }),

    /**
     * Selects a profile as active (updates lastLoginAt).
     * Automatically sets CURRENT_USER_ID.
     * @param {string} userId - ID of the profile to select.
     */
    bootstrapSelectProfile: async (userId) => {
        let user;
        for (let attempt = 0; attempt < 3; attempt++) {
            try {
                user = await apiRequest(`/bootstrap/select/${userId}`, { method: 'POST' });
                break;
            } catch (error) {
                if (error.status !== 409 || error.data?.error !== 'DATABASE_BUSY' || attempt === 2) throw error;
                await new Promise(resolve => setTimeout(resolve, 100 * 2 ** attempt));
            }
        }
        CURRENT_USER_ID = user.id;
        // Save locally for autologin
        saveLocalPreference(STORAGE_KEY_LAST_USER, userId);
        return user;
    },

    /**
     * Authenticates a user with password and selects the profile.
     * @param {string} userId - The user ID.
     * @param {string} password - The password.
     */
    bootstrapLogin: async (userId, password) => {
        const user = await apiRequest('/bootstrap/login', {
            method: 'POST',
            body: { userId, password },
        });
        CURRENT_USER_ID = user.id;
        // Save locally for autologin
        saveLocalPreference(STORAGE_KEY_LAST_USER, userId);
        return user;
    },

    /**
     * Deletes (deactivates) a local profile.
     * @param {string} userId - ID of the profile to delete.
     */
    bootstrapDeleteProfile: (userId) => apiRequest(`/bootstrap/profiles/${userId}`, {
        method: 'DELETE',
    }),

    /**
     * Gets global preferences from backend.
     */
    bootstrapGetPreferences: () => apiRequest('/bootstrap/preferences'),

    /**
     * Updates global preferences.
     * @param {Object} data - { lastUserId?, autologinEnabled? }
     */
    bootstrapUpdatePreferences: (data) => apiRequest('/bootstrap/preferences', {
        method: 'PUT',
        body: data,
    }),

    /**
     * Validates if a userId is valid for autologin.
     * @param {string} userId - ID to validate.
     */
    bootstrapValidateUser: (userId) => apiRequest(`/bootstrap/validate/${userId}`),

    /**
     * Gets local preferences (localStorage/electron-store).
     * Useful for quick bootstrap before backend is ready.
     */
    getLocalPreferences: () => ({
        autologinEnabled: loadLocalPreference(STORAGE_KEY_AUTOLOGIN, false),
        lastUserId: loadLocalPreference(STORAGE_KEY_LAST_USER, null),
        language: loadLocalPreference(STORAGE_KEY_LANGUAGE, 'it'),
    }),

    hasLocalLanguage: () => loadLocalPreference(STORAGE_KEY_LANGUAGE) !== null,

    /**
     * Saves local preferences.
     * @param {Object} prefs - { autologinEnabled?, lastUserId?, language? }
     */
    setLocalPreferences: (prefs) => {
        if (prefs.autologinEnabled !== undefined) {
            saveLocalPreference(STORAGE_KEY_AUTOLOGIN, prefs.autologinEnabled);
        }
        if (prefs.lastUserId !== undefined) {
            saveLocalPreference(STORAGE_KEY_LAST_USER, prefs.lastUserId);
        }
        if (prefs.language !== undefined) {
            saveLocalPreference(STORAGE_KEY_LANGUAGE, prefs.language);
        }
    },

    // ========================================
    // Health Check
    // ========================================

    /**
     * Checks if the backend is active.
     */
    healthCheck: async (options = {}) => {
        try {
            const result = await apiRequest('/health', options);
            return { ok: true, ...result };
        } catch (e) {
            return { ok: false, error: e.message };
        }
    },

    // ========================================
    // Users API
    // Endpoint: /api/users (does not require userId in path)
    // ========================================

    /**
     * Gets all users.
     */
    usersList: (onlyActive = true) => apiRequest(`/users?onlyActive=${onlyActive}`),

    /**
     * Searches users by name, username, or email.
     */
    usersSearch: (query) => apiRequest(`/users/search?q=${encodeURIComponent(query)}`),

    /**
     * Gets a specific user.
     */
    usersGet: (userId) => apiRequest(`/users/${userId}`),

    /**
     * Creates a new user.
     */
    usersCreate: (data) => apiRequest('/users', {
        method: 'POST',
        body: data,
    }),

    /**
     * Updates a user.
     */
    usersUpdate: (userId, data) => apiRequest(`/users/${userId}`, {
        method: 'PUT',
        body: data,
    }),

    /**
     * Changes user password.
     */
    usersChangePassword: (userId, oldPassword, newPassword) => apiRequest(`/users/${userId}/change-password`, {
        method: 'PUT',
        body: { oldPassword, newPassword },
    }),

    /**
     * Resets user password after local username confirmation.
     */
    usersResetPassword: (userId, usernameConfirmation, newPassword) => apiRequest(`/users/${userId}/reset-password`, {
        method: 'PUT',
        body: { usernameConfirmation, newPassword },
    }),

    /**
     * Removes user password (no-password mode).
     */
    usersRemovePassword: (userId, currentPassword) => apiRequest(`/users/${userId}/remove-password`, {
        method: 'PUT',
        body: { currentPassword },
    }),

    messagesList: (projectId, page = 0) => apiRequest(`${getUserBasePath()}/projects/${projectId}/messages?page=${page}`),
    messagesSend: (projectId, content) => apiRequest(`${getUserBasePath()}/projects/${projectId}/messages`, { method: 'POST', body: { content } }),

    /**
     * Sets user active/inactive.
     */
    usersSetActive: (userId, active) => apiRequest(`/users/${userId}/active?active=${active}`, {
        method: 'PATCH',
    }),

    // ========================================
    // Connections API (v0.6.0)
    // Endpoint: /api/connections (userId from header)
    // ========================================

    /**
     * Gets the list of friends (Contacts).
     */
    connectionsList: () => {
        return apiRequest(`/connections`);
    },

    /**
     * Searches among friends.
     */
    connectionsSearch: (query) => {
        return apiRequest(`/connections/search?q=${encodeURIComponent(query)}`);
    },

    /**
     * Sends a connection request.
     */
    connectionsRequest: (targetId) => {
        return apiRequest(`/connections/request/${targetId}`, { method: 'POST' });
    },

    /**
     * Accepts a connection request.
     */
    connectionsAccept: (connectionId) => {
        return apiRequest(`/connections/${connectionId}/accept`, { method: 'POST' });
    },

    /**
     * Rejects a connection request.
     */
    connectionsReject: (connectionId) => {
        return apiRequest(`/connections/${connectionId}/reject`, { method: 'DELETE' });
    },

    /**
     * Removes a connection.
     */
    connectionsRemove: (targetId) => {
        return apiRequest(`/connections/remove/${targetId}`, { method: 'DELETE' });
    },

    /**
     * Lists all ghost (virtual) users created by the current user.
     */
    ghostsList: () => {
        return apiRequest(`/connections/ghosts`);
    },

    /**
     * Creates a global ghost user (not tied to any project).
     */
    ghostsCreate: (username, displayName) => {
        return apiRequest(`/connections/ghosts`, {
            method: 'POST',
            body: { username, displayName },
        });
    },

    /**
     * Updates a ghost user's name/username.
     */
    ghostsUpdate: (ghostId, { username, displayName }) => {
        return apiRequest(`/connections/ghosts/${ghostId}`, {
            method: 'PUT',
            body: { username, displayName },
        });
    },

    /**
     * Deletes (soft-delete) a ghost user.
     */
    ghostsDelete: (ghostId) => {
        return apiRequest(`/connections/ghosts/${ghostId}`, {
            method: 'DELETE',
        });
    },

    /**
     * Gets incoming pending requests.
     */
    connectionsPendingIncoming: () => {
        return apiRequest(`/connections/pending/incoming`);
    },

    /**
     * Gets outgoing pending requests.
     */
    connectionsPendingOutgoing: () => {
        return apiRequest(`/connections/pending/outgoing`);
    },

    // ========================================
    // Projects API
    // Endpoint: /api/users/{userId}/projects
    // ========================================

    /**
     * The current user's projects that their role lets them open; `unreadable: true` adds the others they belong to.
     */
    projectsList: (options = {}) => {
        const basePath = getUserBasePath();
        const params = new URLSearchParams();
        if (options.archived !== undefined) params.append('archived', options.archived.toString());
        if (options.favorite !== undefined) params.append('favorite', options.favorite.toString());
        if (options.search) params.append('search', options.search);

        const queryString = params.toString();
        return apiRequest(`${basePath}/projects${queryString ? '?' + queryString : ''}`)
            .then((projects) => (options.unreadable ? projects : projects.filter((project) => project.readable !== false)));
    },

    /**
     * Gets a specific project.
     */
    projectsGet: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}`);
    },

    /**
     * Creates a new project. `options` may carry parentProjectId, status and lifecycleStage.
     */
    projectsCreate: (name, description = '', options = {}) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects`, {
            method: 'POST',
            body: { name, description, ...options },
        });
    },

    /**
     * Updates a project.
     */
    projectsUpdate: (projectId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}`, {
            method: 'PUT',
            body: data,
        });
    },

    /**
     * Archives/Unarchives a project.
     */
    projectsSetArchived: (projectId, archived) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/archived?archived=${archived}`, {
            method: 'PATCH',
        });
    },

    /**
     * Deletes a project (owner only). Its subprojects move to the top level.
     */
    projectsDelete: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}`, { method: 'DELETE' });
    },

    // ========================================
    // Project Templates API (v0.1.0)
    // Endpoint: /api/templates
    // ========================================

    /**
     * Gets all available templates.
     */
    templatesList: () => {
        return apiRequest('/templates');
    },

    /**
     * Gets a specific template.
     */
    templatesGet: (templateId) => {
        return apiRequest(`/templates/${templateId}`);
    },

    /**
     * Instantiates a new project from a template.
     * @param {string} templateId - The ID of the template.
     * @param {Object} data - { name, description, ... }
     */
    templatesInstantiate: (templateId, data) => {
        const basePath = getUserBasePath(); 
        return apiRequest(`${basePath}/projects/from-template/${templateId}`, {
            method: 'POST',
            body: data,
        });
    },

    // ========================================
    // Project Charter & Executive Dashboard API (v0.8.0)
    // Endpoint: /api/users/{userId}/projects/{projectId}/...
    // ========================================

    /**
     * Gets the Project Charter data.
     */
    projectCharterGet: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/charter`);
    },

    /**
     * Updates (upsert) the Project Charter data.
     */
    projectCharterUpdate: (projectId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/charter`, {
            method: 'PUT',
            body: data,
        });
    },

    /**
     * Gets Key Deliverables for a project.
     */
    projectDeliverablesList: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/deliverables`);
    },

    /**
     * Creates a new Key Deliverable.
     */
    projectDeliverablesCreate: (projectId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/deliverables`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Updates a Key Deliverable.
     */
    projectDeliverablesUpdate: (projectId, deliverableId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/deliverables/${deliverableId}`, {
            method: 'PUT',
            body: data,
        });
    },

    /**
     * Deletes a Key Deliverable.
     */
    projectDeliverablesDelete: (projectId, deliverableId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/deliverables/${deliverableId}`, {
            method: 'DELETE',
        });
    },

    /**
     * Gets Project Risks.
     */
    projectRisksList: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/risks`);
    },

    /**
     * Creates a new Project Risk.
     */
    projectRisksCreate: (projectId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/risks`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Updates a Project Risk.
     */
    projectRisksUpdate: (projectId, riskId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/risks/${riskId}`, {
            method: 'PUT',
            body: data,
        });
    },

    /**
     * Deletes a Project Risk.
     */
    projectRisksDelete: (projectId, riskId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/risks/${riskId}`, {
            method: 'DELETE',
        });
    },

    // ========================================
    // OKR API (v0.8.0)
    // Endpoint: /api/users/{userId}/projects/{projectId}/okrs
    // ========================================

    /**
     * Lists all OKRs for a project.
     */
    okrsList: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/okrs`);
    },

    /**
     * Creates a new OKR.
     */
    okrsCreate: (projectId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/okrs`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Deletes an OKR.
     */
    okrsDelete: (projectId, okrId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/okrs/${okrId}`, {
            method: 'DELETE',
        });
    },

    /**
     * Adds a key result to an OKR.
     */
    okrsAddKeyResult: (projectId, okrId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/okrs/${okrId}/key-results`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Updates a key result.
     */
    okrsUpdateKeyResult: (projectId, okrId, metricId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/okrs/${okrId}/key-results/${metricId}`, {
            method: 'PUT',
            body: data,
        });
    },

    /**
     * Deletes a key result.
     */
    okrsDeleteKeyResult: (projectId, okrId, metricId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/okrs/${okrId}/key-results/${metricId}`, {
            method: 'DELETE',
        });
    },

    /**
     * Records an achievement for a key result.
     */
    okrsRecordAchievement: (projectId, okrId, metricId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/okrs/${okrId}/key-results/${metricId}/achievements`, {
            method: 'POST',
            body: data,
        });
    },

    // ========================================
    // Baseline API (v0.8.0)
    // Endpoint: /api/users/{userId}/projects/{projectId}/baselines
    // ========================================

    /**
     * Lists all baselines for a project.
     */
    baselinesList: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/baselines`);
    },

    /** One baseline with the approved dates of every task. */
    baselinesGet: (projectId, baselineId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/baselines/${baselineId}`);
    },

    /**
     * Creates a new baseline (snapshot of current task state).
     */
    baselinesCreate: (projectId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/baselines`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Deletes a baseline.
     */
    baselinesDelete: (projectId, baselineId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/baselines/${baselineId}`, {
            method: 'DELETE',
        });
    },

    /**
     * Gets variance analysis for a specific baseline.
     */
    baselinesVariance: (projectId, baselineId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/baselines/${baselineId}/variance`);
    },

    /**
     * Gets variance analysis from the latest baseline.
     */
    baselinesLatestVariance: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/baselines/latest/variance`);
    },

    // ========================================
    // Executive Dashboard API (v0.8.0)
    // Endpoint: /api/users/{userId}/projects/{projectId}/dashboard
    // ========================================

    /**
     * Gets the aggregated executive dashboard data.
     */
    executiveDashboard: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/dashboard`);
    },

    // ========================================
    // Tasks API
    // Endpoint: /api/users/{userId}/projects/{projectId}/tasks
    // ========================================

    /**
     * Gets all tasks for a project.
     */
    tasksList: (projectId, options = {}) => {
        const basePath = getUserBasePath();
        const params = new URLSearchParams();
        if (options.status) params.append('status', options.status);
        if (options.priority) params.append('priority', options.priority);
        if (options.search) params.append('search', options.search);
        if (options.includeArchived) params.append('includeArchived', 'true');

        const queryString = params.toString();
        return apiRequest(`${basePath}/projects/${projectId}/tasks${queryString ? '?' + queryString : ''}`);
    },

    /**
     * Gets a specific task.
     */
    tasksGet: (projectId, taskId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}`);
    },

    /** The project of a task known only by its id (deep links): 404 when it is missing or not readable. */
    taskProject: (taskId) => apiRequest(`${getUserBasePath()}/tasks/${encodeURIComponent(taskId)}/project`),

    /**
     * Creates a new task.
     */
    tasksCreate: (projectId, data, options = {}) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks`, {
            method: 'POST',
            body: data,
            headers: options.idempotencyKey ? { 'Idempotency-Key': options.idempotencyKey } : {},
        });
    },

    /**
     * Updates a task.
     */
    tasksUpdate: (projectId, taskId, data, options = {}) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}`, {
            method: 'PUT',
            body: data,
            headers: options.clearFields?.length ? { 'X-LibrePM-Clear-Fields': options.clearFields.join(',') } : {},
        });
    },

    /**
     * Updates only the status of a task.
     */
    tasksUpdateStatus: (projectId, taskId, statusId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/status`, {
            method: 'PATCH',
            body: { statusId },
        });
    },

    // Sprints and board settings of a project (backlog = tasks with no sprint).
    sprintsList: (projectId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/sprints`),
    sprintsCreate: (projectId, data) => apiRequest(`${getUserBasePath()}/projects/${projectId}/sprints`, { method: 'POST', body: data }),
    sprintsUpdate: (projectId, sprintId, data) => apiRequest(`${getUserBasePath()}/projects/${projectId}/sprints/${sprintId}`, { method: 'PUT', body: data }),
    sprintsDelete: (projectId, sprintId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/sprints/${sprintId}`, { method: 'DELETE' }),
    sprintsStart: (projectId, sprintId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/sprints/${sprintId}/start`, { method: 'POST' }),
    sprintsClose: (projectId, sprintId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/sprints/${sprintId}/close`, { method: 'POST' }),
    wipLimitsGet: (projectId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/board/wip-limits`),
    wipLimitsReplace: (projectId, limits) => apiRequest(`${getUserBasePath()}/projects/${projectId}/board/wip-limits`, { method: 'PUT', body: limits }),

    // Status changes allowed per task type (workspace-wide, like the statuses).
    workflowTransitionsList: () => apiRequest('/workflow/transitions'),
    workflowTransitionsReplace: (taskType, transitions) => apiRequest(`/workflow/transitions/${taskType}`, { method: 'PUT', body: transitions }),

    // Versions of a project, the roadmap (one project or every readable one) and the reminders that came due.
    versionsList: (projectId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/versions`),
    versionsCreate: (projectId, data) => apiRequest(`${getUserBasePath()}/projects/${projectId}/versions`, { method: 'POST', body: data }),
    versionsUpdate: (projectId, versionId, data) => apiRequest(`${getUserBasePath()}/projects/${projectId}/versions/${versionId}`, { method: 'PUT', body: data }),
    versionsDelete: (projectId, versionId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/versions/${versionId}`, { method: 'DELETE' }),
    versionsRelease: (projectId, versionId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/versions/${versionId}/release`, { method: 'POST' }),
    versionsArchive: (projectId, versionId) => apiRequest(`${getUserBasePath()}/projects/${projectId}/versions/${versionId}/archive`, { method: 'POST' }),
    roadmap: (projectId) => apiRequest(`${getUserBasePath()}/roadmap${projectId ? `?projectId=${encodeURIComponent(projectId)}` : ""}`),
    remindersDue: () => apiRequest(`${getUserBasePath()}/reminders/due`, { method: 'POST' }),

    /**
     * Requests a review for a task.
     */
    tasksRequestReview: (projectId, taskId, reviewerId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/request-review`, {
            method: 'POST',
            body: { reviewerId },
        });
    },

    /**
     * Archives/Unarchives a task.
     */
    tasksSetArchived: (projectId, taskId, archived) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/archived?archived=${archived}`, {
            method: 'PATCH',
        });
    },

    /**
     * Deletes a task (soft delete via archived).
     */
    tasksDelete: (projectId, taskId) => {
        return librepm.tasksSetArchived(projectId, taskId, true);
    },

    /**
     * Reorders tasks.
     */
    tasksReorder: (projectId, orderedTaskIds) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/reorder`, {
            method: 'PUT',
            body: orderedTaskIds,
        });
    },

    /**
     * Gets Gantt/Timeline data for a project.
     * Returns tasks with dependencies, critical path, WBS codes.
     */
    tasksGantt: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/gantt`);
    },

    /** Days off of the working calendar between two dates (YYYY-MM-DD, both included). */
    tasksGanttNonWorkingDays: (projectId, from, to) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/gantt/non-working-days?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`);
    },

    /** Activity log of a task, newest first (PRD-03). */
    tasksActivity: (projectId, taskId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/activity`);
    },

    /** "Relates to" / "duplicates" links of a task (PRD-03). */
    taskRelationsList: (projectId, taskId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/relations`);
    },

    taskRelationsCreate: (projectId, taskId, targetTaskId, type) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/relations`, {
            method: 'POST',
            body: { targetTaskId, type },
        });
    },

    taskRelationsDelete: (projectId, taskId, relationId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/relations/${relationId}`, {
            method: 'DELETE',
        });
    },

    // ========================================
    // Inbox API (PRD-01-FR-004)
    // Endpoint: /api/users/{userId}/inbox
    // ========================================

    /**
     * Lists inbox tasks for the current user.
     */
    inboxList: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/inbox`);
    },

    /**
     * Creates a new inbox task.
     */
    inboxCreate: (data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/inbox`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Gets inbox task count.
     */
    inboxCount: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/inbox/count`);
    },

    /**
     * Moves an inbox task to a project.
     */
    inboxMoveToProject: (taskId, projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/inbox/${taskId}/move-to-project`, {
            method: 'PUT',
            body: { projectId },
        });
    },

    // ========================================
    // ========================================
    // Search API (PRD-02-FR-004)
    // Endpoint: /api/search
    // ========================================

    /**
     * Search across notes, tasks, wiki pages, documents, meetings, grant calls and stakeholders the user reads.
     */
    globalSearch: (query, types, projectId, limit = 20) => {
        const params = new URLSearchParams({ q: query, limit: String(limit) });
        if (types) params.append('types', types.join(','));
        if (projectId) params.append('projectId', projectId);
        return apiRequest(`/search?${params.toString()}`);
    },

    // ========================================
    // Time Entries API (PRD-03)
    // Endpoint: /api/time-entries
    // ========================================

    timeEntriesCreate: (data) => {
        return apiRequest('/time-entries', { method: 'POST', body: JSON.stringify(data) });
    },

    timeEntriesUpdate: (id, data) => {
        return apiRequest(`/time-entries/${id}`, { method: 'PUT', body: JSON.stringify(data) });
    },

    timeEntriesDelete: (id) => {
        return apiRequest(`/time-entries/${id}`, { method: 'DELETE' });
    },

    timeEntriesByProject: (projectId) => {
        return apiRequest(`/time-entries/project/${projectId}`);
    },

    timeEntriesProjectVariance: (projectId) => {
        return apiRequest(`/time-entries/project/${projectId}/variance`);
    },

    effortEstimatesByProject: (projectId) => {
        return apiRequest(`/effort-estimates/project/${projectId}`);
    },

    effortEstimatesCreate: (data) => {
        return apiRequest('/effort-estimates', { method: 'POST', body: JSON.stringify(data) });
    },

    // Saved Views API (PRD-01-FR-007, PRD-10-FR-003)
    // Endpoint: /api/users/{userId}/views
    // ========================================

    savedViewsList: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/views`);
    },

    savedViewsListByProject: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/views/project/${projectId}`);
    },

    savedViewsCreate: (data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/views`, { method: 'POST', body: data });
    },

    savedViewsUpdate: (viewId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/views/${viewId}`, { method: 'PUT', body: data });
    },

    savedViewsDelete: (viewId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/views/${viewId}`, { method: 'DELETE' });
    },

    // ========================================
    // Task Statuses & Priorities API
    // Endpoint: /api/task-statuses, /api/task-priorities
    // ========================================

    /**
     * Lists all task statuses.
     */
    taskStatusesList: () => apiRequest('/task-statuses'),

    /**
     * Lists all task priorities.
     */
    taskPrioritiesList: () => apiRequest('/task-priorities'),

    // ========================================
    // Dependencies API (PRD-08)
    // Endpoint: /api/users/{userId}/projects/{projectId}/dependencies
    // ========================================

    /**
     * Lists all dependencies for a project.
     */
    dependenciesList: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/dependencies`);
    },

    /**
     * Creates a new dependency between tasks.
     */
    dependenciesCreate: (projectId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/dependencies`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Deletes a dependency.
     */
    dependenciesDelete: (projectId, dependencyId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/dependencies/${dependencyId}`, {
            method: 'DELETE',
        });
    },

    // ========================================
    // Checklist API (v0.4.3)
    // Endpoint: /api/users/{userId}/projects/{projectId}/tasks/{taskId}/checklist
    // ========================================

    /**
     * Creates a new item in the checklist.
     */
    checklistCreate: (projectId, taskId, text, options = {}) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/checklist`, {
            method: 'POST',
            body: { text, ...(options.sortOrder != null ? { sortOrder: options.sortOrder } : {}) },
            headers: options.idempotencyKey ? { 'Idempotency-Key': options.idempotencyKey } : {},
        });
    },

    /**
     * Updates a checklist item.
     */
    checklistUpdate: (projectId, taskId, itemId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/checklist/${itemId}`, {
            method: 'PUT',
            body: data,
        });
    },

    /**
     * Deletes a checklist item.
     */
    checklistDelete: (projectId, taskId, itemId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/tasks/${taskId}/checklist/${itemId}`, {
            method: 'DELETE',
        });
    },

    // ========================================
    // Notes API (v0.7.1)
    // Endpoint: /api/notes
    // ========================================

    /**
     * Gets the list of notes for a Task.
     */
    notesListTask: (taskId) => {
        return apiRequest(`/tasks/${taskId}/notes`);
    },

    /**
     * Creates a note for a Task.
     */
    notesCreateTask: (taskId, data) => {
        return apiRequest(`/tasks/${taskId}/notes`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Gets the list of notes for a Project.
     */
    notesListProject: (projectId) => {
        return apiRequest(`/projects/${projectId}/notes`);
    },

    /**
     * Creates a note for a Project.
     */
    notesCreateProject: (projectId, data) => {
        return apiRequest(`/projects/${projectId}/notes`, {
            method: 'POST',
            body: data,
        });
    },

    /**
     * Gets the list of notes (Legacy/Search).
     */
    notesList: (parentType = null, parentId = null, search = null) => {
        const params = new URLSearchParams();
        if (parentType) params.append('parentType', parentType);
        if (parentId) params.append('parentId', parentId);
        if (search) params.append('search', search);

        const queryString = params.toString();
        return apiRequest(`/notes${queryString ? '?' + queryString : ''}`);
    },

    /**
     * Gets the notes feed (Inbox, Sent, All).
     */
    notesFeed: (scope = 'ALL') => {
        return apiRequest(`/notes/feed?scope=${scope}`);
    },

    /**
     * Creates a new note (Legacy).
     * @param {Object} data - { title, content, parentType, parentId, tagIds }
     */
    notesCreate: (data) => {
        const params = new URLSearchParams();
        params.append('parentType', data.parentType);
        params.append('parentId', data.parentId);

        // Remove parentType/parentId from body as they are now query params
        const body = { ...data };
        delete body.parentType;
        delete body.parentId;

        return apiRequest(`/notes?${params.toString()}`, {
            method: 'POST',
            body: body,
        });
    },

    /**
     * Updates a note.
     */
    notesUpdate: (noteId, data) => {
        return apiRequest(`/notes/${noteId}`, {
            method: 'PUT',
            body: data,
        });
    },

    /**
     * Deletes a note.
     */
    notesDelete: (noteId) => {
        return apiRequest(`/notes/${noteId}`, {
            method: 'DELETE',
        });
    },

    /**
     * Gets a specific note.
     */
    notesGet: (noteId) => {
        return apiRequest(`/notes/${noteId}`);
    },

    /**
     * Gets revision history for a note (PRD-02-FR-006).
     */
    notesRevisions: (noteId) => {
        return apiRequest(`/notes/${noteId}/revisions`);
    },

    /**
     * Gets backlinks - notes linked to a given entity (PRD-02-FR-005).
     */
    notesBacklinks: (entityType, entityId) => {
        return apiRequest(`/notes/backlinks?entityType=${entityType}&entityId=${entityId}`);
    },

    // ========================================
    // Team API (v0.5.0)
    // Endpoint: /api/users/{userId}/projects/{projectId}/members
    // ========================================

    /**
     * Gets the list of project members.
     */
    projectMembersList: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/members`);
    },

    /**
     * Adds a member to the project.
     */
    projectMembersAdd: (projectId, userId, role) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/members`, {
            method: 'POST',
            body: { userId, role },
        });
    },

    /**
     * Removes a member from the project.
     */
    projectMembersRemove: (projectId, memberId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/members/${memberId}`, {
            method: 'DELETE',
        });
    },

    /**
     * Creates a Ghost user for the project.
     */
    projectMembersCreateGhost: (projectId, username, displayName, role = 'EDITOR') => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/members/ghosts`, {
            method: 'POST',
            body: { username, displayName, role },
        });
    },

    /**
     * Updates a member's role in a project.
     */
    projectMembersUpdateRole: (projectId, memberId, role, systemRoleId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/members/${memberId}/role`, {
            method: 'PATCH',
            body: { role, systemRoleId: systemRoleId || null },
        });
    },

    // ========================================
    // Roles API (v0.9.1)
    // Endpoint: /api/roles
    // ========================================

    /**
     * Lists all system roles.
     */
    rolesList: () => {
        return apiRequest('/roles');
    },

    /** Every permission LibrePM checks: key, module, action and the project roles that grant it. */
    rolesCatalog: () => apiRequest('/roles/catalog'),

    /** What each member of the project can actually do: [{ userId, permissions: [key] }]. */
    myProjectPermissions: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/members/permissions/mine`);
    },

    projectMembersPermissions: (projectId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/projects/${projectId}/members/permissions`);
    },

    // ========================================
    // Approvals API (v0.9.1)
    // ========================================

    approvalsCreate: (data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/approvals`, {
            method: 'POST',
            body: data,
        });
    },

    approvalsPending: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/approvals/pending`);
    },

    approvalsPendingCount: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/approvals/pending/count`);
    },

    approvalsResolve: (approvalId, status, comment) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/approvals/${approvalId}`, {
            method: 'PATCH',
            body: { status, comment: comment || null },
        });
    },

    // ========================================
    // Notification Preferences API (v0.9.1)
    // ========================================

    notificationPreferencesList: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/notification-preferences`);
    },

    notificationPreferencesUpsert: (data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/notification-preferences`, {
            method: 'PUT',
            body: data,
        });
    },

    // ========================================
    // External Contributors API (v0.9.1)
    // ========================================

    externalContributorsList: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/external-contributors`);
    },

    externalContributorsCreate: (data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/external-contributors`, {
            method: 'POST',
            body: data,
        });
    },

    externalContributorsRevoke: (contributorId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/external-contributors/${contributorId}`, {
            method: 'DELETE',
        });
    },

    // ========================================
    // Resource API (v0.6.0)
    // Endpoint: /api/projects/{projectId}/resources
    // ========================================

    /**
     * Gets resource allocation for a project.
     */
    resourceAllocation: (projectId, startDate, endDate) => {
        return apiRequest(`/projects/${projectId}/resources?startDate=${startDate}&endDate=${endDate}`);
    },

    // ========================================
    // Analytics API (v0.5.0)
    // Endpoint: /api/users/{userId}/analytics
    // ========================================

    /**
     * Gets analytics on estimates.
     */
    analyticsEstimates: (projectId = null) => {
        const basePath = getUserBasePath();
        const params = projectId ? `?projectId=${projectId}` : '';
        return apiRequest(`${basePath}/analytics/estimates${params}`);
    },

    /**
     * Gets focus heatmap.
     */
    analyticsFocusHeatmap: (projectId = null, range = 365) => {
        const basePath = getUserBasePath();
        const params = new URLSearchParams();
        if (projectId) params.append('projectId', projectId);
        params.append('range', range.toString());

        const queryString = params.toString();
        return apiRequest(`${basePath}/analytics/focus-heatmap${queryString ? '?' + queryString : ''}`);
    },

    tagsStats: () => apiRequest('/tags/stats'),

    // ========================================
    // Notifications API (v0.7.0)
    // Endpoint: /api/notifications
    // ========================================

    /**
     * Gets unread notifications.
     */
    notificationsUnread: () => {
        return apiRequest(`/notifications/unread`);
    },

    /**
     * Counts unread notifications.
     */
    notificationsCount: () => {
        return apiRequest(`/notifications/count`);
    },

    /**
     * Marks a notification as read.
     */
    notificationsMarkRead: (notificationId) => {
        return apiRequest(`/notifications/${notificationId}/read`, { method: 'POST' });
    },

    /**
     * Marks all notifications as read.
     */
    notificationsMarkAllRead: () => {
        return apiRequest(`/notifications/read-all`, { method: 'POST' });
    },

    /**
     * The notification center: { unread, types: [...], projectId, page, size } narrow it; answers { items, total }.
     * { after, afterId } (createdAt and id of the last one shown) ask for those after it instead of a page.
     */
    notificationsList: ({ unread = false, types = [], projectId = null, page = 0, size = 50, after = null, afterId = null } = {}) => {
        const params = new URLSearchParams({ unread: String(unread), page: String(page), size: String(size) });
        types.forEach((type) => params.append('types', type));
        if (projectId) params.set('projectId', projectId);
        if (after && afterId) {
            params.set('after', after);
            params.set('afterId', afterId);
        }
        return apiRequest(`/notifications?${params}`);
    },

    notificationsMarkUnread: (notificationId) => {
        return apiRequest(`/notifications/${notificationId}/unread`, { method: 'POST' });
    },

    notificationsDelete: (notificationId) => {
        return apiRequest(`/notifications/${notificationId}`, { method: 'DELETE' });
    },

    /** Whether the current user follows an item ({ watching, watchers }); kind is TASK, WIKI_PAGE, DOCUMENT, BUDGET or GRANT_CALL. */
    watchState: (projectId, kind, entityId) => {
        return apiRequest(`/projects/${projectId}/watchers/${kind}/${entityId}`);
    },

    watchSet: (projectId, kind, entityId, watching) => {
        return apiRequest(`/projects/${projectId}/watchers/${kind}/${entityId}`, { method: watching ? 'PUT' : 'DELETE' });
    },

    /** The active people who read a project, who can be named with @. */
    mentionable: (projectId) => {
        return apiRequest(`/projects/${projectId}/mentionable`);
    },

    // ========================================
    // Users from a members sheet (ODS, XLSX, CSV)
    // ========================================

    /** Downloads the template to fill in: «ods» (proposed first) or «xlsx». */
    userImportTemplate: (format) => saveDownload(`/user-import/template/${format}`, `LibrePM-utenti.${format}`),

    /** Reads a members sheet and reports every row; nothing is written. */
    userImportPreview: (file) => uploadFile('/user-import/preview', file),

    /** The dry run of an OpenProject or Jira export (CSV or XLSX): what each row becomes; nothing is written. */
    externalImportPreview: (projectId, file) => uploadFile(`/projects/${projectId}/external-import/preview`, file),

    /** Creates the tasks of an OpenProject or Jira export; the same key returns the first result. */
    externalImport: (projectId, file, idempotencyKey) =>
        uploadFile(`/projects/${projectId}/external-import`, file, { 'Idempotency-Key': idempotencyKey }),

    /** The dry run of Markdown pages (one .md file or a ZIP of folders) for the wiki; nothing is written. */
    wikiImportPreview: (projectId, file) => uploadFile(`/projects/${projectId}/wiki-import/preview`, file),

    /** Creates the wiki pages of a Markdown file or ZIP; the same key returns the first result. */
    wikiImport: (projectId, file, idempotencyKey) =>
        uploadFile(`/projects/${projectId}/wiki-import`, file, { 'Idempotency-Key': idempotencyKey }),

    /** Checks the rows as corrected; nothing is written. */
    userImportCheck: (rows) => apiRequest('/user-import/check', { method: 'POST', body: { rows } }),

    /** Creates the rows, all or none; the same key returns the first result instead of importing twice. */
    userImportRows: (rows, idempotencyKey) => apiRequest('/user-import', {
        method: 'POST', body: { rows }, headers: { 'Idempotency-Key': idempotencyKey },
    }),

    /** The workspace as a ZIP with a manifest of counts and checksums. */
    workspacePackageExport: () =>
        saveDownload(`/users/${requireCurrentUser()}/workspace/package`, `LibrePM-workspace-${transferStamp()}.zip`),

    /** Checks a workspace package whole, then imports it; the same key returns the first result. */
    workspacePackageImport: (file, idempotencyKey) =>
        uploadFile(`/users/${requireCurrentUser()}/workspace/package`, file, { 'Idempotency-Key': idempotencyKey }),

    /** The differences found after a workspace import, still to correct. */
    importRecoveryCases: () => apiRequest('/import-recovery'),

    /** Applies a correction if the saved value is still `seen`, then checks it again. */
    importRecoveryResolve: (caseId, value, seen) =>
        apiRequest(`/import-recovery/${caseId}/resolve`, { method: 'POST', body: { value, seen } }),

    // ========================================
    // Code repositories: local Git (read only), GitHub, GitLab
    // ========================================

    codeRepositories: (projectId) => apiRequest(`/projects/${projectId}/repositories`),

    /** Creates a repository; when its webhook is on, the answer carries `webhookSecret`, shown only this once. */
    codeRepositoryCreate: (projectId, data) =>
        apiRequest(`/projects/${projectId}/repositories`, { method: 'POST', body: data }),

    codeRepositoryUpdate: (projectId, repositoryId, data) =>
        apiRequest(`/projects/${projectId}/repositories/${repositoryId}`, { method: 'PATCH', body: data }),

    codeRepositoryDelete: (projectId, repositoryId) =>
        apiRequest(`/projects/${projectId}/repositories/${repositoryId}`, { method: 'DELETE' }),

    /** Local repository: links the newest commits and branches that name a task ({ commits, links }). */
    codeRepositoryScan: (projectId, repositoryId) =>
        apiRequest(`/projects/${projectId}/repositories/${repositoryId}/scan`, { method: 'POST' }),

    /** GitHub or GitLab: asks the provider for the newest pull or merge requests ({ links }). */
    codeRepositoryRefresh: (projectId, repositoryId) =>
        apiRequest(`/projects/${projectId}/repositories/${repositoryId}/refresh`, { method: 'POST' }),

    codeBranches: (projectId, repositoryId) => apiRequest(`/projects/${projectId}/repositories/${repositoryId}/branches`),

    codeCommits: (projectId, repositoryId, ref, limit = 50) => {
        const params = new URLSearchParams({ limit: String(limit) });
        if (ref) params.set('ref', ref);
        return apiRequest(`/projects/${projectId}/repositories/${repositoryId}/commits?${params}`);
    },

    codeTree: (projectId, repositoryId, ref, path = '') => {
        const params = new URLSearchParams({ path });
        if (ref) params.set('ref', ref);
        return apiRequest(`/projects/${projectId}/repositories/${repositoryId}/tree?${params}`);
    },

    codeFile: (projectId, repositoryId, ref, path) => {
        const params = new URLSearchParams({ path });
        if (ref) params.set('ref', ref);
        return apiRequest(`/projects/${projectId}/repositories/${repositoryId}/file?${params}`);
    },

    /** A task's «Development» section: { branchName, links }. */
    taskCode: (projectId, taskId) => apiRequest(`/projects/${projectId}/tasks/${taskId}/code`),

    // ========================================
    // Tags API (v0.2.0)
    // Endpoint: /api/tags (uses @CurrentUser from X-User-Id header)
    // ========================================

    /**
     * Gets all user tags.
     */
    tagsList: () => apiRequest('/tags'),

    /**
     * Gets a specific tag.
     */
    tagsGet: (tagId) => apiRequest(`/tags/${tagId}`),

    /**
     * Creates a new tag.
     */
    tagsCreate: (name, color = '#3498db') => apiRequest('/tags', {
        method: 'POST',
        body: { name, color },
    }),

    /**
     * Updates a tag.
     */
    tagsUpdate: (tagId, data) => apiRequest(`/tags/${tagId}`, {
        method: 'PUT',
        body: data,
    }),

    /**
     * Deletes a tag.
     */
    tagsDelete: (tagId) => apiRequest(`/tags/${tagId}`, {
        method: 'DELETE',
    }),

    /**
     * Searches tags by name.
     */
    tagsSearch: (query) => apiRequest(`/tags/search?q=${encodeURIComponent(query)}`),

    // ========================================
    // Focus Sessions API
    // Endpoint: /api/users/{userId}/focus-sessions
    // ========================================

    /** Starts the person's timer on a task: one at a time (409 while another runs). */
    focusStart: (taskId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/focus-sessions/tasks/${taskId}/start`, { method: 'POST' });
    },

    /**
     * Stops the timer. With { save: true, durationMinutes, activity, description, entryDate } it records a time
     * entry and returns it; with { save: false } the time is discarded (no content).
     */
    focusStop: (sessionId, decision) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/focus-sessions/${sessionId}/stop`, { method: 'POST', body: decision });
    },

    /** The running timer, as a list of at most one. */
    focusRunningAll: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/focus-sessions/running`);
    },

    // ========================================
    // User Settings API (v0.2.0)
    // Endpoint: /api/settings (uses @CurrentUser from X-User-Id header)
    // ========================================

    /**
     * Gets user settings.
     */
    settingsGet: () => apiRequest('/settings'),

    /**
     * Updates user settings.
     */
    settingsUpdate: (data) => apiRequest('/settings', {
        method: 'PUT',
        body: data,
    }),

    /**
     * Resets settings to default values.
     */
    settingsReset: () => apiRequest('/settings/reset', {
        method: 'POST',
    }),

    // ========================================
    // Assets API (v0.2.0)
    // Endpoint: /api/users/{userId}/assets
    // ========================================

    /**
     * Gets all user assets.
     */
    assetsList: (includeDeleted = false) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/assets?includeDeleted=${includeDeleted}`);
    },

    /**
     * Gets a specific asset.
     */
    assetsGet: (assetId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/assets/${assetId}`);
    },

    /**
     * Updates asset metadata.
     */
    assetsUpdate: (assetId, data) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/assets/${assetId}`, {
            method: 'PUT',
            body: data,
        });
    },

    /**
     * Deletes an asset (soft delete).
     */
    assetsDelete: (assetId) => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/assets/${assetId}/deleted?deleted=true`, {
            method: 'PATCH',
        });
    },

    /**
     * Downloads an asset.
     */
    assetsDownload: async (assetId, fileName = null) => {
        return librepm.attachmentsDownload({ id: assetId, fileName });
    },

    // ========================================
    // Shared attachments (projects and tasks)
    // Bytes travel through the database: files uploaded on another PC can be opened here.
    // ========================================

    attachmentsListForProject: (projectId) => apiRequest(`/projects/${projectId}/assets`),

    attachmentsListForTask: (taskId) => apiRequest(`/tasks/${taskId}/assets`),

    /** Uploads a file to a task (when taskId is set) or to a project. */
    attachmentsUpload: async ({ projectId = null, taskId = null, file, description = null, idempotencyKey = null }) => {
        const baseUrl = await getApiUrl();
        const formData = new FormData();
        formData.append('file', file);
        if (description) formData.append('description', description);
        const endpoint = taskId ? `/tasks/${taskId}/assets` : `/projects/${projectId}/assets`;
        const response = await fetch(`${baseUrl}${endpoint}`, {
            method: 'POST',
            body: formData,
            credentials: 'include',
            headers: { ...attachmentHeaders(), ...(idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : {}) },
        });
        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new ApiError(errorData.message || 'Upload failed', response.status, errorData);
        }
        return response.json();
    },

    /** Downloads an attachment (also one uploaded on another PC) and hands it to the browser as a file. */
    attachmentsDownload: (asset) => saveDownload(`/assets/${asset.id}/download`, asset.fileName),

    attachmentsDelete: (assetId) => apiRequest(`/assets/${assetId}`, { method: 'DELETE' }),

    // File vault: versions of an attachment and the check of its bytes against the recorded SHA-256.
    assetIntegrity: (projectId, assetId) => apiRequest(`/projects/${projectId}/assets/${assetId}/integrity`),
    /** An earlier version, kept on the computer that received it. */
    assetVersionDownload: (projectId, assetId, number, fileName) =>
        saveDownload(`/projects/${projectId}/assets/${assetId}/versions/${number}/download`, fileName),
    /** A new version of a file: it becomes the content everyone downloads; the previous one keeps its number. */
    assetVersionUpload: async (projectId, assetId, file, comment = null) => {
        const baseUrl = await getApiUrl();
        const formData = new FormData();
        formData.append('file', file);
        if (comment) formData.append('comment', comment);
        const response = await fetch(`${baseUrl}/projects/${projectId}/assets/${assetId}/versions`, {
            method: 'POST', body: formData, credentials: 'include', headers: attachmentHeaders(),
        });
        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new ApiError(errorData.message || 'Upload failed', response.status, errorData);
        }
        return response.json();
    },

    // ========================================
    // Calendar Integrations (v0.10.0)
    // ========================================

    /**
     * Gets the current ICS token for the user.
     */
    getCalendarToken: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/calendar/token`);
    },

    /**
     * Regenerates the ICS token for the user.
     */
    regenerateCalendarToken: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/calendar/token/regenerate`, { method: 'POST' });
    },

    /**
     * Turns the ICS feed off: the address stops working until a new token is generated.
     */
    revokeCalendarToken: () => {
        const basePath = getUserBasePath();
        return apiRequest(`${basePath}/calendar/token`, { method: 'DELETE' });
    },

    // ========================================
    // Database
    // Endpoint: /api/db
    // ========================================

    /**
     * Database status.
     */
    databaseStatus: (options = {}) => apiRequest('/db/status', options),

    /**
     * Get backup manifest info (entity counts, migration version, checksum).
     */
    dbBackupInfo: () => apiRequest('/db/backup-info'),

    // Asset Versions
    assetVersionsList: (projectId, assetId) => apiRequest(`/projects/${projectId}/assets/${assetId}/versions`),

    // Evidence Packs
    evidencePacksList: (projectId) => apiRequest(`/projects/${projectId}/evidence-packs`),
    evidencePacksCreate: (projectId, data) => apiRequest(`/projects/${projectId}/evidence-packs`, { method: 'POST', body: data }),
    evidencePacksFinalize: (projectId, packId) => apiRequest(`/projects/${projectId}/evidence-packs/${packId}/finalize`, { method: 'PATCH' }),
    evidencePacksItems: (projectId, packId) => apiRequest(`/projects/${projectId}/evidence-packs/${packId}/items`),
    evidencePacksAddItem: (projectId, packId, data) => apiRequest(`/projects/${projectId}/evidence-packs/${packId}/items`, { method: 'POST', body: data }),
    evidencePacksRemoveItem: (projectId, packId, itemId) => apiRequest(`/projects/${projectId}/evidence-packs/${packId}/items/${itemId}`, { method: 'DELETE' }),
    evidencePacksDelete: (projectId, packId) => apiRequest(`/projects/${projectId}/evidence-packs/${packId}`, { method: 'DELETE' }),

    // Phases
    phasesList: (projectId) => apiRequest(`/projects/${projectId}/phases`),
    phasesCreate: (projectId, data) => apiRequest(`/projects/${projectId}/phases`, { method: 'POST', body: data }),
    phasesUpdate: (projectId, phaseId, data) => apiRequest(`/projects/${projectId}/phases/${phaseId}`, { method: 'PUT', body: data }),
    phasesDelete: (projectId, phaseId) => apiRequest(`/projects/${projectId}/phases/${phaseId}`, { method: 'DELETE' }),

    /**
     * Generate diagnostics bundle (ZIP download).
     */
    diagnosticsGenerate: () => apiRequest('/diagnostics/generate', { method: 'POST', responseType: 'blob' }),

    /**
     * Export database encrypted with passphrase.
     */
    dbExportEncrypted: (passphrase) => apiRequest('/db/export-encrypted', {
        method: 'POST',
        body: { passphrase },
    }),

    /**
     * Import encrypted database with passphrase.
     */
    dbImportEncrypted: (ciphertext, salt, iv, passphrase) => apiRequest('/db/import-encrypted', {
        method: 'POST',
        body: { ciphertext, salt, iv, passphrase },
    }),

    // Capacity Profiles & Leave
    capacityProfilesList: (userId) => apiRequest(`/users/${userId}/capacity/profiles`),
    capacityProfilesCreate: (userId, data) => apiRequest(`/users/${userId}/capacity/profiles`, { method: 'POST', body: data }),
    capacityProfilesDelete: (userId, profileId) => apiRequest(`/users/${userId}/capacity/profiles/${profileId}`, { method: 'DELETE' }),
    leaveList: (userId, from, to) => {
        let url = `/users/${userId}/capacity/leave`;
        if (from && to) url += `?from=${from}&to=${to}`;
        return apiRequest(url);
    },
    leaveCreate: (userId, data) => apiRequest(`/users/${userId}/capacity/leave`, { method: 'POST', body: data }),
    leaveDelete: (userId, leaveId) => apiRequest(`/users/${userId}/capacity/leave/${leaveId}`, { method: 'DELETE' }),
    capacityAvailable: (userId, from, to) => apiRequest(`/users/${userId}/capacity/available?from=${from}&to=${to}`),

    // Status Reviews
    statusReviewsList: (projectId) => apiRequest(`/projects/${projectId}/status-reviews`),
    statusReviewsLatest: (projectId) => apiRequest(`/projects/${projectId}/status-reviews/latest`),
    statusReviewsCreate: (projectId, data) => apiRequest(`/projects/${projectId}/status-reviews`, { method: 'POST', body: data }),
    statusReviewsUpdate: (projectId, reviewId, data) => apiRequest(`/projects/${projectId}/status-reviews/${reviewId}`, { method: 'PUT', body: data }),
    statusReviewsDelete: (projectId, reviewId) => apiRequest(`/projects/${projectId}/status-reviews/${reviewId}`, { method: 'DELETE' }),

    // Import Mapping Profiles
    importMappingProfilesList: (entityType) => {
        let url = '/import-mapping-profiles';
        if (entityType) url += `?entityType=${entityType}`;
        return apiRequest(url);
    },
    importMappingProfilesCreate: (data) => apiRequest('/import-mapping-profiles', { method: 'POST', body: data }),
    importMappingProfilesUpdate: (id, data) => apiRequest(`/import-mapping-profiles/${id}`, { method: 'PUT', body: data }),
    importMappingProfilesDelete: (id) => apiRequest(`/import-mapping-profiles/${id}`, { method: 'DELETE' }),

    // Forecast & Earned Value
    forecastEarnedValue: (projectId, asOfDate) => {
        let url = `/projects/${projectId}/forecast/earned-value`;
        if (asOfDate) url += `?asOfDate=${asOfDate}`;
        return apiRequest(url);
    },
    forecastResourceIssues: (projectId, from, to) =>
        apiRequest(`/projects/${projectId}/forecast/resource-issues?from=${from}&to=${to}`),

    // Schedule Recalculation
    scheduleRecalculate: (projectId) => apiRequest(`/projects/${projectId}/phases/recalculate`, { method: 'POST' }),

    // Sync Conflicts
    dataReviewList: (status) => apiRequest(`/v1/data-review?status=${encodeURIComponent(status || 'OPEN')}`),
    dataReviewCount: () => apiRequest('/v1/data-review/count'),
    dataReviewResolve: (id, body) => apiRequest(`/v1/data-review/${encodeURIComponent(id)}/resolve`, { method: 'POST', body }),
    syncConflictsList: () => apiRequest('/sync/conflicts'),
    syncConflictsCount: () => apiRequest('/sync/conflicts/count'),
    syncConflictResolve: (conflictId, resolution) => apiRequest(`/sync/conflicts/${conflictId}/resolve`, { method: 'POST', body: resolution }),

    // Workspace Profiles
    workspaceProfilesList: () => apiRequest('/workspace-profiles'),
    workspaceProfileGet: (id) => apiRequest(`/workspace-profiles/${id}`),
    workspaceProfileAssign: (userId, profileId) => apiRequest(`/workspace-profiles/users/${userId}/profile`, { method: 'PUT', body: { profileId } }),
    /** The user's modules: { planning, finance, grants, portfolio } → on/off. */
    userModulesGet: (userId) => apiRequest(`/users/${userId}/modules`),
    userModulesSet: (userId, changes) => apiRequest(`/users/${userId}/modules`, { method: 'PUT', body: changes }),

    // ========================================
    // Finance API (Phase 18)
    // ========================================

    financeBudgetsList: (projectId) => apiRequest(`/projects/${projectId}/finance/budgets`),
    financeBudgetCreate: (projectId, data) => apiRequest(`/projects/${projectId}/finance/budgets`, { method: 'POST', body: data }),
    financeBudgetUpdate: (projectId, budgetId, data) => apiRequest(`/projects/${projectId}/finance/budgets/${budgetId}`, { method: 'PUT', body: data }),
    financeBudgetApprove: (projectId, budgetId) => apiRequest(`/projects/${projectId}/finance/budgets/${budgetId}/approve`, { method: 'POST' }),
    /** The spending share, a whole percent 1–100, at which the person responsible for the project is warned. */
    financeBudgetThreshold: (projectId, budgetId, threshold) => apiRequest(`/projects/${projectId}/finance/budgets/${budgetId}/threshold`, { method: 'PUT', body: { threshold } }),
    financeBudgetNewVersion: (projectId, budgetId) => apiRequest(`/projects/${projectId}/finance/budgets/${budgetId}/new-version`, { method: 'POST' }),
    financeBudgetDelete: (projectId, budgetId) => apiRequest(`/projects/${projectId}/finance/budgets/${budgetId}`, { method: 'DELETE' }),

    financeLinesList: (projectId, budgetId) => apiRequest(`/projects/${projectId}/finance/budgets/${budgetId}/lines`),
    financeLineCreate: (projectId, budgetId, data) => apiRequest(`/projects/${projectId}/finance/budgets/${budgetId}/lines`, { method: 'POST', body: data }),
    financeLineUpdate: (projectId, lineId, data) => apiRequest(`/projects/${projectId}/finance/lines/${lineId}`, { method: 'PUT', body: data }),
    financeLineDelete: (projectId, lineId) => apiRequest(`/projects/${projectId}/finance/lines/${lineId}`, { method: 'DELETE' }),

    financeFundingList: (projectId) => apiRequest(`/projects/${projectId}/finance/funding`),
    financeFundingCreate: (projectId, data) => apiRequest(`/projects/${projectId}/finance/funding`, { method: 'POST', body: data }),
    financeFundingUpdate: (projectId, fundId, data) => apiRequest(`/projects/${projectId}/finance/funding/${fundId}`, { method: 'PUT', body: data }),
    financeFundingDelete: (projectId, fundId) => apiRequest(`/projects/${projectId}/finance/funding/${fundId}`, { method: 'DELETE' }),

    financeCostsList: (projectId, budgetLineId) => apiRequest(`/projects/${projectId}/finance/costs${budgetLineId ? `?budgetLineId=${budgetLineId}` : ''}`),
    financeCostUpdate: (projectId, costId, data) => apiRequest(`/projects/${projectId}/finance/costs/${costId}`, { method: 'PUT', body: data }),
    financeCostRecord: (projectId, data) => apiRequest(`/projects/${projectId}/finance/costs`, { method: 'POST', body: data }),
    financeCostDelete: (projectId, costId) => apiRequest(`/projects/${projectId}/finance/costs/${costId}`, { method: 'DELETE' }),

    financeAnalytics: (projectId) => apiRequest(`/projects/${projectId}/finance/analytics`),

    // Metric registry: a project's metrics and those of every project the person reads (aggregates only).
    metricsProject: (projectId) => apiRequest(`/projects/${projectId}/metrics`),
    metricsPortfolio: () => apiRequest(`${getUserBasePath()}/portfolio/metrics`),
    portfolioLate: () => apiRequest(`${getUserBasePath()}/portfolio/late`),
    /**
     * Downloads a report: budget, time-cost or grants of a project, or the person's portfolio. Values are checked by
     * the server; the file name carries the report and the day.
     */
    reportDownload: (kind, { projectId, from, to, format = "ods", lang } = {}) => {
        const path = kind === "portfolio" ? `/users/${requireCurrentUser()}/reports/portfolio` : `/projects/${projectId}/reports/${kind}`;
        const query = new URLSearchParams({ format, ...(lang ? { lang } : {}), ...(from ? { from } : {}), ...(to ? { to } : {}) });
        const extension = format === "markdown" ? "md" : format;
        return saveDownload(`${path}?${query}`, `LibrePM-${kind}-${localDay()}.${extension}`);
    },
    // The person's dashboard: the widgets they keep, in order (null = the default layout).
    dashboardLayoutGet: () => apiRequest(`${getUserBasePath()}/dashboard-layout`),
    dashboardLayoutSave: (widgets) => apiRequest(`${getUserBasePath()}/dashboard-layout`, { method: "PUT", body: { widgets } }),
    dashboardLayoutReset: () => apiRequest(`${getUserBasePath()}/dashboard-layout`, { method: "DELETE" }),
    financeBudgetHistory: (projectId, budgetId) => apiRequest(`/projects/${projectId}/finance/budgets/${budgetId}/history`),
    financeReport: (projectId, from, to) => apiRequest(`/projects/${projectId}/finance/report?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`),

    financeRatesList: (projectId) => apiRequest(`/projects/${projectId}/finance/rates`),
    financeRateCreate: (projectId, data) => apiRequest(`/projects/${projectId}/finance/rates`, { method: 'POST', body: data }),
    financeRateUpdate: (projectId, rateId, data) => apiRequest(`/projects/${projectId}/finance/rates/${rateId}`, { method: 'PUT', body: data }),
    financeRateDelete: (projectId, rateId) => apiRequest(`/projects/${projectId}/finance/rates/${rateId}`, { method: 'DELETE' }),

    // ========================================
    // Grants API (Phase 19)
    // ========================================

    grantCallsList: (projectId) => apiRequest(`/projects/${projectId}/grants/calls`),
    grantCallCreate: (projectId, data) => apiRequest(`/projects/${projectId}/grants/calls`, { method: 'POST', body: JSON.stringify(data) }),
    grantCallUpdate: (projectId, callId, data) => apiRequest(`/projects/${projectId}/grants/calls/${callId}`, { method: 'PUT', body: JSON.stringify(data) }),
    grantCallDelete: (projectId, callId) => apiRequest(`/projects/${projectId}/grants/calls/${callId}`, { method: 'DELETE' }),

    grantRequirementsList: (projectId, callId) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/requirements`),
    grantRequirementCreate: (projectId, callId, data) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/requirements`, { method: 'POST', body: JSON.stringify(data) }),
    grantRequirementUpdate: (projectId, callId, reqId, data) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/requirements/${reqId}`, { method: 'PUT', body: JSON.stringify(data) }),
    grantRequirementDelete: (projectId, callId, reqId) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/requirements/${reqId}`, { method: 'DELETE' }),
    /** Eligible when every mandatory requirement is met: { eligible, mandatory, mandatoryMet, optional, optionalMet, missing }. */
    grantEligibility: (projectId, callId) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/eligibility`),
    /** A new project from an awarded call: { projectId, callId, created }. */
    grantStartProject: (projectId, callId, data) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/start-project`, { method: 'POST', body: JSON.stringify(data) }),

    grantSubmissionsList: (projectId, callId) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/submissions`),
    grantSubmissionCreate: (projectId, callId, data) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/submissions`, { method: 'POST', body: JSON.stringify(data) }),
    grantSubmissionUpdate: (projectId, callId, subId, data) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/submissions/${subId}`, { method: 'PUT', body: JSON.stringify(data) }),
    grantSubmissionDelete: (projectId, callId, subId) => apiRequest(`/projects/${projectId}/grants/calls/${callId}/submissions/${subId}`, { method: 'DELETE' }),

    grantObligationsList: (projectId) => apiRequest(`/projects/${projectId}/grants/obligations`),
    grantObligationCreate: (projectId, data) => apiRequest(`/projects/${projectId}/grants/obligations`, { method: 'POST', body: JSON.stringify(data) }),
    grantObligationUpdate: (projectId, oblId, data) => apiRequest(`/projects/${projectId}/grants/obligations/${oblId}`, { method: 'PUT', body: JSON.stringify(data) }),
    grantObligationDelete: (projectId, oblId) => apiRequest(`/projects/${projectId}/grants/obligations/${oblId}`, { method: 'DELETE' }),

    grantReportingPeriodsList: (projectId) => apiRequest(`/projects/${projectId}/grants/reporting-periods`),
    grantReportingPeriodCreate: (projectId, data) => apiRequest(`/projects/${projectId}/grants/reporting-periods`, { method: 'POST', body: JSON.stringify(data) }),
    grantReportingPeriodUpdate: (projectId, rpId, data) => apiRequest(`/projects/${projectId}/grants/reporting-periods/${rpId}`, { method: 'PUT', body: JSON.stringify(data) }),
    grantReportingPeriodDelete: (projectId, rpId) => apiRequest(`/projects/${projectId}/grants/reporting-periods/${rpId}`, { method: 'DELETE' }),

    // ========================================
    // Stakeholder API (Phase 19)
    // ========================================

    stakeholdersList: (projectId) => apiRequest(`/projects/${projectId}/stakeholders`),
    stakeholderCreate: (projectId, data) => apiRequest(`/projects/${projectId}/stakeholders`, { method: 'POST', body: JSON.stringify(data) }),
    stakeholderUpdate: (projectId, id, data) => apiRequest(`/projects/${projectId}/stakeholders/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
    stakeholderDelete: (projectId, id) => apiRequest(`/projects/${projectId}/stakeholders/${id}`, { method: 'DELETE' }),

    sponsorsList: (projectId) => apiRequest(`/projects/${projectId}/stakeholders/sponsors`),
    sponsorCreate: (projectId, data) => apiRequest(`/projects/${projectId}/stakeholders/sponsors`, { method: 'POST', body: JSON.stringify(data) }),
    sponsorUpdate: (projectId, sponsorId, data) => apiRequest(`/projects/${projectId}/stakeholders/sponsors/${sponsorId}`, { method: 'PUT', body: JSON.stringify(data) }),
    sponsorDelete: (projectId, sponsorId) => apiRequest(`/projects/${projectId}/stakeholders/sponsors/${sponsorId}`, { method: 'DELETE' }),

    sponsorCommitmentsList: (projectId) => apiRequest(`/projects/${projectId}/stakeholders/commitments`),
    sponsorCommitmentCreate: (projectId, data) => apiRequest(`/projects/${projectId}/stakeholders/commitments`, { method: 'POST', body: JSON.stringify(data) }),
    sponsorCommitmentUpdate: (projectId, commitId, data) => apiRequest(`/projects/${projectId}/stakeholders/commitments/${commitId}`, { method: 'PUT', body: JSON.stringify(data) }),
    sponsorCommitmentDelete: (projectId, commitId) => apiRequest(`/projects/${projectId}/stakeholders/commitments/${commitId}`, { method: 'DELETE' }),

    donorsList: (projectId) => apiRequest(`/projects/${projectId}/stakeholders/donors`),
    donorCreate: (projectId, data) => apiRequest(`/projects/${projectId}/stakeholders/donors`, { method: 'POST', body: JSON.stringify(data) }),
    donorUpdate: (projectId, donorId, data) => apiRequest(`/projects/${projectId}/stakeholders/donors/${donorId}`, { method: 'PUT', body: JSON.stringify(data) }),
    donorDelete: (projectId, donorId) => apiRequest(`/projects/${projectId}/stakeholders/donors/${donorId}`, { method: 'DELETE' }),

    donationsList: (projectId) => apiRequest(`/projects/${projectId}/stakeholders/donations`),
    donationCreate: (projectId, data) => apiRequest(`/projects/${projectId}/stakeholders/donations`, { method: 'POST', body: JSON.stringify(data) }),
    donationUpdate: (projectId, donationId, data) => apiRequest(`/projects/${projectId}/stakeholders/donations/${donationId}`, { method: 'PUT', body: JSON.stringify(data) }),
    donationDelete: (projectId, donationId) => apiRequest(`/projects/${projectId}/stakeholders/donations/${donationId}`, { method: 'DELETE' }),

    partnersList: (projectId) => apiRequest(`/projects/${projectId}/stakeholders/partners`),
    partnerCreate: (projectId, data) => apiRequest(`/projects/${projectId}/stakeholders/partners`, { method: 'POST', body: JSON.stringify(data) }),
    partnerUpdate: (projectId, partnerId, data) => apiRequest(`/projects/${projectId}/stakeholders/partners/${partnerId}`, { method: 'PUT', body: JSON.stringify(data) }),
    partnerDelete: (projectId, partnerId) => apiRequest(`/projects/${projectId}/stakeholders/partners/${partnerId}`, { method: 'DELETE' }),

    // ========================================
    // Suite channel with AssociaGo (Settings › Suite)
    // ========================================

    /** The pairing with AssociaGo, this installation's suite address and the queue of events for AssociaGo. */
    suiteStatus: () => apiRequest('/suite'),
    /** A code for AssociaGo to type: eight characters, valid five minutes, used once. */
    suitePairingCode: () => apiRequest('/suite/pairing-code', { method: 'POST' }),
    /** Pairs with the code AssociaGo shows, at its address on this computer. */
    suitePairWith: (code, suiteBaseUrl, certFingerprint) => apiRequest('/suite/pair', { method: 'POST', body: JSON.stringify({ code, suiteBaseUrl, certFingerprint }) }),
    /** The suite on the local network: switch, address, port and this installation's certificate. */
    suiteLan: () => apiRequest('/suite/lan'),
    suiteLanSet: (settings) => apiRequest('/suite/lan', { method: 'PUT', body: JSON.stringify(settings) }),
    suiteLanRegenerate: () => apiRequest('/suite/lan/regenerate', { method: 'POST' }),
    suiteLanFingerprint: (suiteBaseUrl) => apiRequest('/suite/lan/fingerprint', { method: 'POST', body: JSON.stringify({ suiteBaseUrl }) }),
    suiteAdoption: () => apiRequest('/suite/adoption'),
    suiteAdoptionFetch: () => apiRequest('/suite/adoption/fetch', { method: 'POST' }),
    suiteAdoptionPropose: (choices) => apiRequest('/suite/adoption/proposals', { method: 'POST', body: JSON.stringify({ choices }) }),
    projectSuiteLinks: (projectId) => apiRequest(`/projects/${encodeURIComponent(projectId)}/suite-links`),
    suiteUnpair: (peerId) => apiRequest(`/suite/peers/${encodeURIComponent(peerId)}`, { method: 'DELETE' }),
    suiteRetryEvent: (eventId) => apiRequest(`/suite/outbox/${encodeURIComponent(eventId)}/retry`, { method: 'POST' }),

    /** The switch of the local API (off by default) and this profile's personal tokens. */
    localApiStatus: () => apiRequest('/local-api'),
    /** Turning the API on needs the warning accepted. */
    localApiSetEnabled: (enabled, acknowledged) => apiRequest('/local-api', { method: 'PUT', body: JSON.stringify({ enabled, acknowledged }) }),
    /** The answer carries the token in `secret`, the only time it is shown. */
    localApiCreateToken: (name, scopes, expiresInDays) => apiRequest('/local-api/tokens', { method: 'POST', body: JSON.stringify({ name, scopes, expiresInDays }) }),
    localApiRevokeToken: (tokenId) => apiRequest(`/local-api/tokens/${encodeURIComponent(tokenId)}`, { method: 'DELETE' }),

    /** The outbound webhooks of this profile and their last deliveries. */
    webhooksStatus: () => apiRequest('/outbound-webhooks'),
    /** The answer carries the signing secret in `secret`, the only time it is shown. */
    webhooksCreate: ({ name, url, events, allowPrivateNetwork }) => apiRequest('/outbound-webhooks', { method: 'POST', body: JSON.stringify({ name, url, events, allowPrivateNetwork }) }),
    webhooksDelete: (endpointId) => apiRequest(`/outbound-webhooks/${encodeURIComponent(endpointId)}`, { method: 'DELETE' }),
    webhooksTest: (endpointId) => apiRequest(`/outbound-webhooks/${encodeURIComponent(endpointId)}/test`, { method: 'POST' }),
    webhooksRetry: (deliveryId) => apiRequest(`/outbound-webhooks/deliveries/${encodeURIComponent(deliveryId)}/retry`, { method: 'POST' }),

    /** Installed plugins, with who installed them and where they are used. */
    pluginsList: () => apiRequest('/plugins'),
    /** Checks a manifest's text: `{valid, problems, plugin, installedVersion?, newer?, removedFields?}`. */
    pluginsPreview: (manifest) => apiRequest('/plugins/preview', { method: 'POST', body: JSON.stringify({ manifest }) }),
    /** Installing means the person has seen what the plugin adds. */
    pluginsInstall: (manifest) => apiRequest('/plugins', { method: 'POST', body: JSON.stringify({ manifest, acknowledged: true }) }),
    pluginsRemove: (pluginId) => apiRequest(`/plugins/${encodeURIComponent(pluginId)}`, { method: 'DELETE' }),
    /** `{canManage, plugins: [{plugin, enabled}]}` for the project. */
    projectPlugins: (projectId) => apiRequest(`/projects/${encodeURIComponent(projectId)}/plugins`),
    projectPluginSet: (projectId, pluginId, enabled) => apiRequest(`/projects/${encodeURIComponent(projectId)}/plugins/${encodeURIComponent(pluginId)}`, { method: 'PUT', body: JSON.stringify({ enabled }) }),
    pluginView: (projectId, pluginId, viewKey) => apiRequest(`/projects/${encodeURIComponent(projectId)}/plugins/${encodeURIComponent(pluginId)}/views/${encodeURIComponent(viewKey)}`),
    taskPluginValues: (projectId, taskId) => apiRequest(`/projects/${encodeURIComponent(projectId)}/tasks/${encodeURIComponent(taskId)}/plugin-values`),
    taskPluginValuesSet: (projectId, taskId, pluginId, values) => apiRequest(`/projects/${encodeURIComponent(projectId)}/tasks/${encodeURIComponent(taskId)}/plugin-values/${encodeURIComponent(pluginId)}`, { method: 'PUT', body: JSON.stringify({ values }) }),

    // ========================================
    // Change Control API (Phase 20)
    // ========================================

    changeRequestsList: (projectId) => apiRequest(`/projects/${projectId}/changes/requests`),
    changeRequestCreate: (projectId, data) => apiRequest(`/projects/${projectId}/changes/requests`, { method: 'POST', body: JSON.stringify(data) }),
    changeRequestUpdate: (projectId, crId, data) => apiRequest(`/projects/${projectId}/changes/requests/${crId}`, { method: 'PUT', body: JSON.stringify(data) }),
    changeRequestDelete: (projectId, crId) => apiRequest(`/projects/${projectId}/changes/requests/${crId}`, { method: 'DELETE' }),

    branchesList: (projectId) => apiRequest(`/projects/${projectId}/changes/branches`),
    branchMerge: (projectId, branchId) => apiRequest(`/projects/${projectId}/changes/branches/${branchId}/merge`, { method: 'POST' }),
    branchCreate: (projectId, data) => apiRequest(`/projects/${projectId}/changes/branches`, { method: 'POST', body: JSON.stringify(data) }),
    branchUpdate: (projectId, branchId, data) => apiRequest(`/projects/${projectId}/changes/branches/${branchId}`, { method: 'PUT', body: JSON.stringify(data) }),
    branchDelete: (projectId, branchId) => apiRequest(`/projects/${projectId}/changes/branches/${branchId}`, { method: 'DELETE' }),
    /** What a branch would change, its impact, an optional baseline and what still blocks the merge; nothing is written. */
    branchCompare: (projectId, branchId, baselineId) => apiRequest(`/projects/${projectId}/changes/branches/${branchId}/compare${baselineId ? `?baselineId=${encodeURIComponent(baselineId)}` : ''}`),
    /** Submits the branch's change request (created and linked when missing) with the impact read in the comparison. */
    branchPropose: (projectId, branchId, data) => apiRequest(`/projects/${projectId}/changes/branches/${branchId}/propose`, { method: 'POST', body: JSON.stringify(data) }),

    branchModificationsList: (projectId, branchId) => apiRequest(`/projects/${projectId}/changes/branches/${branchId}/modifications`),
    branchModificationCreate: (projectId, branchId, data) => apiRequest(`/projects/${projectId}/changes/branches/${branchId}/modifications`, { method: 'POST', body: JSON.stringify(data) }),
    branchModificationDelete: (projectId, branchId, modId) => apiRequest(`/projects/${projectId}/changes/branches/${branchId}/modifications/${modId}`, { method: 'DELETE' }),

    decisionLogList: (projectId) => apiRequest(`/projects/${projectId}/changes/decisions`),
    decisionLogCreate: (projectId, data) => apiRequest(`/projects/${projectId}/changes/decisions`, { method: 'POST', body: JSON.stringify(data) }),
    decisionLogUpdate: (projectId, decisionId, data) => apiRequest(`/projects/${projectId}/changes/decisions/${decisionId}`, { method: 'PUT', body: JSON.stringify(data) }),
    decisionLogDelete: (projectId, decisionId) => apiRequest(`/projects/${projectId}/changes/decisions/${decisionId}`, { method: 'DELETE' }),

    // ========================================
    // Compliance API (Phase 21)
    // ========================================

    complianceCategoriesList: () => apiRequest('/compliance/data-categories'),
    complianceCategoryUpdate: (catId, data) => apiRequest(`/compliance/data-categories/${catId}`, { method: 'PUT', body: JSON.stringify(data) }),

    complianceRetentionList: () => apiRequest('/compliance/retention-policies'),
    complianceRetentionCreate: (data) => apiRequest('/compliance/retention-policies', { method: 'POST', body: JSON.stringify(data) }),
    complianceRetentionUpdate: (rpId, data) => apiRequest(`/compliance/retention-policies/${rpId}`, { method: 'PUT', body: JSON.stringify(data) }),
    complianceRetentionDelete: (rpId) => apiRequest(`/compliance/retention-policies/${rpId}`, { method: 'DELETE' }),

    complianceDsrList: (userId) => apiRequest(`/compliance/dsr-requests${userId ? '?userId=' + userId : ''}`),
    complianceDsrCreate: (data) => apiRequest('/compliance/dsr-requests', { method: 'POST', body: JSON.stringify(data) }),
    complianceDsrUpdate: (dsrId, data) => apiRequest(`/compliance/dsr-requests/${dsrId}`, { method: 'PUT', body: JSON.stringify(data) }),

    complianceProfilesList: () => apiRequest('/compliance/profiles'),
    complianceProfileCreate: (data) => apiRequest('/compliance/profiles', { method: 'POST', body: JSON.stringify(data) }),
    complianceProfileUpdate: (profileId, data) => apiRequest(`/compliance/profiles/${profileId}`, { method: 'PUT', body: JSON.stringify(data) }),

    // ========================================
    // Portfolio API (Phase 22)
    // ========================================

    programmesList: () => apiRequest('/programmes'),
    programmeCreate: (data) => apiRequest('/programmes', { method: 'POST', body: JSON.stringify(data) }),
    programmeUpdate: (progId, data) => apiRequest(`/programmes/${progId}`, { method: 'PUT', body: JSON.stringify(data) }),
    programmeDelete: (progId) => apiRequest(`/programmes/${progId}`, { method: 'DELETE' }),

    programmeProjectsList: (progId) => apiRequest(`/programmes/${progId}/projects`),
    programmeProjectAdd: (progId, data) => apiRequest(`/programmes/${progId}/projects`, { method: 'POST', body: JSON.stringify(data) }),
    programmeProjectRemove: (progId, membershipId) => apiRequest(`/programmes/${progId}/projects/${membershipId}`, { method: 'DELETE' }),

    programmeMilestonesList: (progId) => apiRequest(`/programmes/${progId}/milestones`),
    programmeMilestoneCreate: (progId, data) => apiRequest(`/programmes/${progId}/milestones`, { method: 'POST', body: JSON.stringify(data) }),
    programmeMilestoneUpdate: (progId, msId, data) => apiRequest(`/programmes/${progId}/milestones/${msId}`, { method: 'PUT', body: JSON.stringify(data) }),
    programmeMilestoneDelete: (progId, msId) => apiRequest(`/programmes/${progId}/milestones/${msId}`, { method: 'DELETE' }),

    programmeOverview: (progId) => apiRequest(`/programmes/${progId}/overview`),

    // ========================================
    // Meetings: agenda, participants, minutes, decisions and actions of a project
    // ========================================

    meetingsList: (projectId) => apiRequest(`/projects/${projectId}/meetings`),
    /** Who a meeting can name: the people who read the project. */
    meetingPeople: (projectId) => apiRequest(`/projects/${projectId}/meetings/people`),
    meetingGet: (projectId, id) => apiRequest(`/projects/${projectId}/meetings/${id}`),
    meetingCreate: (projectId, data) => apiRequest(`/projects/${projectId}/meetings`, { method: 'POST', body: data }),
    /** scope: THIS, or FOLLOWING for this meeting and the later ones of its series. */
    meetingUpdate: (projectId, id, data, scope = 'THIS') => apiRequest(`/projects/${projectId}/meetings/${id}?scope=${scope}`, { method: 'PUT', body: data }),
    meetingDelete: (projectId, id, scope = 'THIS') => apiRequest(`/projects/${projectId}/meetings/${id}?scope=${scope}`, { method: 'DELETE' }),
    /** Every part of a meeting (section, item, participant, decision, action) answers with the whole meeting. */
    meetingPartAdd: (projectId, id, part, data) => apiRequest(`/projects/${projectId}/meetings/${id}/${part}`, { method: 'POST', body: data }),
    meetingPartUpdate: (projectId, id, part, partId, data) => apiRequest(`/projects/${projectId}/meetings/${id}/${part}/${partId}`, { method: 'PUT', body: data }),
    meetingPartDelete: (projectId, id, part, partId) => apiRequest(`/projects/${projectId}/meetings/${id}/${part}/${partId}`, { method: 'DELETE' }),
    meetingChangeRequest: (projectId, id, decisionId) => apiRequest(`/projects/${projectId}/meetings/${id}/decisions/${decisionId}/change-request`, { method: 'POST' }),
    meetingPdf: (projectId, id, lang) => apiRequest(`/projects/${projectId}/meetings/${id}/pdf?lang=${encodeURIComponent(lang)}`, { responseType: 'blob' }),
    /** The meetings of every project the user reads, between two days (YYYY-MM-DD). */
    meetingsCalendar: (from, to) => apiRequest(`/users/${requireCurrentUser()}/meetings?from=${from}&to=${to}`),

    // ========================================
    // Wiki and document register of a project
    // ========================================

    wikiPages: (projectId) => apiRequest(`/projects/${projectId}/wiki`),
    wikiPage: (projectId, id) => apiRequest(`/projects/${projectId}/wiki/${id}`),
    wikiCreate: (projectId, data) => apiRequest(`/projects/${projectId}/wiki`, { method: 'POST', body: data }),
    /** Title and content need baseRevision, the version on screen: a page changed meanwhile answers 409. */
    wikiUpdate: (projectId, id, data) => apiRequest(`/projects/${projectId}/wiki/${id}`, { method: 'PUT', body: data }),
    wikiDelete: (projectId, id) => apiRequest(`/projects/${projectId}/wiki/${id}`, { method: 'DELETE' }),
    wikiRevisions: (projectId, id) => apiRequest(`/projects/${projectId}/wiki/${id}/revisions`),
    wikiCompare: (projectId, id, from, to) => apiRequest(`/projects/${projectId}/wiki/${id}/compare?from=${from}&to=${to}`),
    wikiRestore: (projectId, id, number, baseRevision) => apiRequest(`/projects/${projectId}/wiki/${id}/revisions/${number}/restore`, { method: 'POST', body: { baseRevision } }),
    documentsList: (projectId) => apiRequest(`/projects/${projectId}/documents`),
    documentCreate: (projectId, data) => apiRequest(`/projects/${projectId}/documents`, { method: 'POST', body: data }),
    documentUpdate: (projectId, id, data) => apiRequest(`/projects/${projectId}/documents/${id}`, { method: 'PUT', body: data }),
    documentDelete: (projectId, id) => apiRequest(`/projects/${projectId}/documents/${id}`, { method: 'DELETE' }),
    /** The bytes of an attachment, to hand them to the remote copy. */
    attachmentBytes: async (assetId) => {
        const baseUrl = await getApiUrl();
        const response = await fetch(`${baseUrl}/assets/${assetId}/download`, { credentials: 'include', headers: attachmentHeaders() });
        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new ApiError(errorData.message || 'Download failed', response.status, errorData);
        }
        return new Uint8Array(await response.arrayBuffer());
    },

    // PDF Report Generation
    reportGenerate: (projectId, type = 'EXECUTIVE_SUMMARY') => apiRequest(`/projects/${projectId}/report?type=${encodeURIComponent(type)}`, { responseType: 'blob' }),

    // ========================================
    // Data transfer (export/import)
    // Desktop: native dialogs in the main process (window.librepm.dataTransfer).
    // Browser: download links and file pickers. Every call resolves to
    // { canceled: true } or { filePath?, summary?, restarted? } and throws ApiError on failure.
    // ========================================

    /** { engine, fileTransferSupported }: raw .db/encrypted transfer exists only on local SQLite. */
    transferCapabilities: async () => {
        const bridge = transferBridge();
        if (bridge) {
            const caps = await bridge.capabilities();
            if (caps?.ok) return { engine: caps.engine, fileTransferSupported: caps.fileTransferSupported };
        }
        const status = await apiRequest('/db/status');
        return { engine: status?.engine || 'unknown', fileTransferSupported: status?.fileTransferSupported === true };
    },

    /** Workspace JSON export (all projects of the current profile). */
    transferExportJson: async () => {
        const userId = requireCurrentUser();
        const bridge = transferBridge();
        if (bridge) return unwrapTransfer(await bridge.exportJson(userId));
        const doc = await apiRequest(`/users/${userId}/workspace/export`);
        downloadBlob(new Blob([JSON.stringify(doc, null, 2)], { type: 'application/json' }), `LibrePM-export-${transferStamp()}.json`);
        return { summary: doc?.summary || null };
    },

    /** Additive workspace JSON import into the current profile. */
    transferImportJson: async () => {
        const userId = requireCurrentUser();
        const bridge = transferBridge();
        if (bridge) return unwrapTransfer(await bridge.importJson(userId));
        const file = await pickFile('.json,application/json');
        if (!file) return { canceled: true };
        let doc;
        try {
            doc = JSON.parse(await file.text());
        } catch {
            throw new ApiError(i18n.t('transfer.notJson'), 0);
        }
        const summary = await apiRequest(`/users/${userId}/workspace/import`, { method: 'POST', body: doc });
        return { summary };
    },

    /** Tasks of one project as CSV. */
    transferExportCsv: async (projectId) => {
        const userId = requireCurrentUser();
        const bridge = transferBridge();
        if (bridge) return unwrapTransfer(await bridge.exportCsv(userId, projectId));
        const job = await apiRequest(`/users/${userId}/projects/${projectId}/export/csv`, { method: 'POST' });
        if (job?.status !== 'COMPLETED') throw new ApiError(job?.errorMessage || 'CSV export failed', 0);
        downloadBlob(new Blob(['﻿' + (job.resultPayload || '')], { type: 'text/csv' }), `LibrePM-tasks-${transferStamp()}.csv`);
        return { summary: { tasks: job.recordCount ?? 0 } };
    },

    /** Tasks from a CSV file into one project. */
    transferImportCsv: async (projectId) => {
        const userId = requireCurrentUser();
        const bridge = transferBridge();
        if (bridge) return unwrapTransfer(await bridge.importCsv(userId, projectId));
        const file = await pickFile('.csv,text/csv');
        if (!file) return { canceled: true };
        const response = await rawRequest(`/users/${userId}/projects/${projectId}/import/csv`, {
            method: 'POST', body: await file.text(), contentType: 'text/plain; charset=utf-8',
        });
        const job = await response.json();
        if (job?.status !== 'COMPLETED') throw new ApiError(job?.errorMessage || 'CSV import failed', 0);
        return { summary: { tasks: job.recordCount ?? 0, warnings: job.errorMessage || null } };
    },

    /** Raw SQLite snapshot (.db). */
    transferExportDb: async () => {
        const bridge = transferBridge();
        if (bridge) return unwrapTransfer(await bridge.exportDb());
        const response = await rawRequest('/db/export?format=db');
        downloadBlob(await response.blob(), `LibrePM-db-${transferStamp()}.db`);
        return {};
    },

    /**
     * Restores a .db file. Desktop: the backend is restarted to apply it (current DB backed up).
     * Browser: the import is staged and applied when the server restarts (restarted: false).
     */
    transferImportDb: async () => {
        const bridge = transferBridge();
        if (bridge) return unwrapTransfer(await bridge.importDb());
        const file = await pickFile('.db,.sqlite,.sqlite3');
        if (!file) return { canceled: true };
        await rawRequest('/db/import', { method: 'POST', body: file, contentType: 'application/octet-stream' });
        return { restarted: false };
    },

    /** Full backup: database and attachments in one .zip with the SHA-256 of every file. */
    transferExportBackup: async () => {
        const bridge = window.librepm?.fullBackup;
        if (bridge) return unwrapTransfer(await bridge.save());
        const response = await rawRequest('/db/export?format=zip&includeAssets=true');
        downloadBlob(await response.blob(), `LibrePM-backup-${transferStamp()}.zip`);
        return {};
    },

    /** Restores a full backup after checking every file (same restart semantics as transferImportDb). */
    transferRestoreBackup: async () => {
        const bridge = window.librepm?.fullBackup;
        if (bridge) return unwrapTransfer(await bridge.restore());
        const file = await pickFile('.zip,application/zip');
        if (!file) return { canceled: true };
        const response = await rawRequest('/db/restore', { method: 'POST', body: file, contentType: 'application/octet-stream' });
        const result = await response.json();
        return { restarted: false, summary: { files: result?.files ?? 0, includesAssets: result?.includesAssets === true } };
    },

    /** AES-256-GCM encrypted database backup. */
    transferExportEncrypted: async (passphrase) => {
        const bridge = transferBridge();
        if (bridge) return unwrapTransfer(await bridge.exportEncrypted(passphrase));
        const payload = await apiRequest('/db/export-encrypted', { method: 'POST', body: { passphrase } });
        const doc = { format: 'librepm-encrypted-db', formatVersion: 1, exportedAt: new Date().toISOString(),
            algorithm: payload.algorithm, salt: payload.salt, iv: payload.iv, ciphertext: payload.ciphertext };
        downloadBlob(new Blob([JSON.stringify(doc)], { type: 'application/json' }), `LibrePM-encrypted-${transferStamp()}.enc.json`);
        return {};
    },

    /** Restores an encrypted backup with its passphrase (same restart semantics as transferImportDb). */
    transferImportEncrypted: async (passphrase) => {
        const bridge = transferBridge();
        if (bridge) return unwrapTransfer(await bridge.importEncrypted(passphrase));
        const file = await pickFile('.json,application/json');
        if (!file) return { canceled: true };
        let doc;
        try {
            doc = JSON.parse(await file.text());
        } catch {
            throw new ApiError(i18n.t('transfer.notEncryptedBackup'), 0);
        }
        await apiRequest('/db/import-encrypted', { method: 'POST',
            body: { ciphertext: doc?.ciphertext, salt: doc?.salt, iv: doc?.iv, passphrase } });
        return { restarted: false };
    },

    // Legacy names kept for older callers.
    exportJsonDialog: () => librepm.transferExportJson(),
    exportCsvDialog: (projectId) => librepm.transferExportCsv(projectId),
    importJsonDialog: () => librepm.transferImportJson(),

    /**
     * Gets local data path.
     */
    getLocalDataPath: () => {
        if (window.librepm?.getLocalDataPath) {
            return window.librepm.getLocalDataPath();
        }
        return null;
    },

    // ========================================
    // Utilities
    // ========================================

    /**
     * Checks if running in Electron.
     */
    isElectron: () => {
        return typeof window !== 'undefined' && window.librepm !== undefined;
    },

    /**
     * API Error Class.
     */
    ApiError,
};

// ========================================
// Auto-init when module is loaded
// ========================================

// Initialize automatically
initializeApi().catch(console.error);

export default librepm;
