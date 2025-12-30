/**
 * Authentication handling
 * Manages user registration, login, token storage, and session
 */

const API_BASE_URL = '/api';
let authToken = null;
let currentUser = null;

/**
 * Initialize auth module
 */
function initAuth() {
    // Check if user is already logged in
    const token = localStorage.getItem('accessToken');
    if (token) {
        authToken = token;
        currentUser = JSON.parse(localStorage.getItem('currentUser'));
        showUploadSection();
        loadUploadHistory();
    }

    // Setup logout button
    const logoutBtn = document.getElementById('logoutBtn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', handleLogout);
    }
}

/**
 * Handle user registration
 */
async function handleRegister(event) {
    event.preventDefault();

    const firstName = document.getElementById('registerFirstName').value.trim();
    const lastName = document.getElementById('registerLastName').value.trim();
    const email = document.getElementById('registerEmail').value.trim();
    const password = document.getElementById('registerPassword').value;

    if (!firstName || !lastName || !email || !password) {
        showAuthMessage('All fields are required', 'error');
        return;
    }

    if (password.length < 8) {
        showAuthMessage('Password must be at least 8 characters', 'error');
        return;
    }

    try {
        const response = await fetch(`${API_BASE_URL}/auth/register`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                firstName,
                lastName,
                email,
                password
            })
        });

        if (!response.ok) {
            const error = await response.json();
            throw new Error(error.message || 'Registration failed');
        }

        const data = await response.json();
        authToken = data.accessToken;
        currentUser = {
            userId: data.userId,
            email: data.email
        };

        // Store tokens and user info
        localStorage.setItem('accessToken', authToken);
        localStorage.setItem('refreshToken', data.refreshToken);
        localStorage.setItem('currentUser', JSON.stringify(currentUser));

        showAuthMessage('Registration successful! Redirecting...', 'success');
        setTimeout(() => {
            showUploadSection();
            loadUploadHistory();
        }, 1500);
    } catch (error) {
        console.error('Registration error:', error);
        showAuthMessage(error.message || 'Registration failed. Please try again.', 'error');
    }
}

/**
 * Handle user login
 */
async function handleLogin(event) {
    event.preventDefault();

    const email = document.getElementById('loginEmail').value.trim();
    const password = document.getElementById('loginPassword').value;

    if (!email || !password) {
        showAuthMessage('Email and password are required', 'error');
        return;
    }

    try {
        const response = await fetch(`${API_BASE_URL}/auth/login`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ email, password })
        });

        if (!response.ok) {
            throw new Error('Invalid email or password');
        }

        const data = await response.json();
        authToken = data.accessToken;
        currentUser = {
            userId: data.userId,
            email: data.email
        };

        // Store tokens and user info
        localStorage.setItem('accessToken', authToken);
        localStorage.setItem('refreshToken', data.refreshToken);
        localStorage.setItem('currentUser', JSON.stringify(currentUser));

        showAuthMessage('Login successful! Redirecting...', 'success');
        setTimeout(() => {
            showUploadSection();
            loadUploadHistory();
        }, 1500);
    } catch (error) {
        console.error('Login error:', error);
        showAuthMessage(error.message || 'Login failed. Please try again.', 'error');
    }
}

/**
 * Handle user logout
 */
function handleLogout() {
    authToken = null;
    currentUser = null;
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('currentUser');

    // Reset UI
    document.getElementById('authSection').classList.remove('hidden');
    document.getElementById('uploadSection').classList.add('hidden');
    document.getElementById('historySection').classList.add('hidden');
    document.getElementById('logoutBtn').style.display = 'none';

    // Reset forms
    document.getElementById('loginForm').classList.remove('hidden');
    document.getElementById('registerForm').classList.add('hidden');
    document.getElementById('loginFormElement').reset();
    document.getElementById('registerFormElement').reset();

    showAuthMessage('Logged out successfully', 'success');
}

/**
 * Toggle between login and register forms
 */
function toggleForms() {
    document.getElementById('loginForm').classList.toggle('hidden');
    document.getElementById('registerForm').classList.toggle('hidden');
    document.getElementById('authMessage').classList.add('hidden');
}

/**
 * Show upload section (hide auth)
 */
function showUploadSection() {
    document.getElementById('authSection').classList.add('hidden');
    document.getElementById('uploadSection').classList.remove('hidden');
    document.getElementById('historySection').classList.remove('hidden');
    document.getElementById('logoutBtn').style.display = 'block';
}

/**
 * Display auth message
 */
function showAuthMessage(message, type) {
    const messageEl = document.getElementById('authMessage');
    messageEl.textContent = message;
    messageEl.className = `message ${type}`;
    messageEl.classList.remove('hidden');

    if (type === 'success') {
        setTimeout(() => {
            messageEl.classList.add('hidden');
        }, 3000);
    }
}

/**
 * Get authorization header
 */
function getAuthHeader() {
    return {
        'Authorization': `Bearer ${authToken}`,
        'Content-Type': 'application/json'
    };
}

/**
 * Load upload history for current user
 */
async function loadUploadHistory() {
    if (!authToken) return;

    try {
        const response = await fetch(`${API_BASE_URL}/uploads/history`, {
            method: 'GET',
            headers: getAuthHeader()
        });

        if (!response.ok) {
            if (response.status === 401) {
                handleLogout();
                return;
            }
            throw new Error('Failed to load history');
        }

        const files = await response.json();
        displayUploadHistory(files);
    } catch (error) {
        console.error('Error loading upload history:', error);
    }
}

/**
 * Display upload history
 */
function displayUploadHistory(files) {
    const historyList = document.getElementById('uploadHistoryList');

    if (!files || files.length === 0) {
        historyList.innerHTML = '<p class="text-center">No files uploaded yet</p>';
        return;
    }

    historyList.innerHTML = files.map(file => `
        <div class="history-item">
            <h4>📄 ${escapeHtml(file.originalFileName)}</h4>
            <p><strong>Size:</strong> ${formatFileSize(file.fileSizeBytes)}</p>
            <p><strong>Type:</strong> ${escapeHtml(file.contentType)}</p>
            <p><strong>Status:</strong> <span class="status-badge ${file.uploadStatus.toLowerCase()}">${file.uploadStatus}</span></p>
            <p><strong>Hash:</strong> <code style="font-size: 0.8rem; color: #667eea;">${file.sha256Hash.substring(0, 32)}...</code></p>
            <p><strong>Uploaded:</strong> ${new Date(file.completedAt).toLocaleString()}</p>
        </div>
    `).join('');
}

/**
 * Format file size for display
 */
function formatFileSize(bytes) {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i];
}

/**
 * Escape HTML to prevent XSS
 */
function escapeHtml(text) {
    const map = {
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#039;'
    };
    return text.replace(/[&<>"']/g, m => map[m]);
}

// Initialize on page load
document.addEventListener('DOMContentLoaded', initAuth);

