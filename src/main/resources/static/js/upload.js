/**
 * File upload handling
 * Manages file selection, validation, presigned URL requests, and direct S3 uploads
 */

const API_BASE_URL = '/api';
let selectedFile = null;
let currentSessionToken = null;
let uploadedFileHash = null;

// Allowed file types and maximum size
const MAX_FILE_SIZE = 100 * 1024 * 1024; // 100 MB
const ALLOWED_MIME_TYPES = [
    'image/jpeg',
    'image/png',
    'image/gif',
    'image/webp',
    'application/pdf',
    'text/plain',
    'application/msword',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    'application/vnd.ms-excel',
    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
];

/**
 * Initialize upload module
 */
function initUpload() {
    const uploadArea = document.getElementById('uploadArea');
    const fileInput = document.getElementById('fileInput');
    const uploadBtn = document.getElementById('uploadBtn');
    const clearBtn = document.getElementById('clearBtn');

    // File selection
    uploadArea.addEventListener('click', () => fileInput.click());
    fileInput.addEventListener('change', (e) => handleFileSelect(e.target.files[0]));

    // Drag and drop
    uploadArea.addEventListener('dragover', (e) => {
        e.preventDefault();
        uploadArea.classList.add('dragover');
    });

    uploadArea.addEventListener('dragleave', () => {
        uploadArea.classList.remove('dragover');
    });

    uploadArea.addEventListener('drop', (e) => {
        e.preventDefault();
        uploadArea.classList.remove('dragover');
        if (e.dataTransfer.files.length) {
            handleFileSelect(e.dataTransfer.files[0]);
        }
    });

    // Upload button
    uploadBtn.addEventListener('click', startUpload);
    clearBtn.addEventListener('click', clearUpload);
}

/**
 * Handle file selection
 */
async function handleFileSelect(file) {
    if (!file) return;

    // Validate file
    if (!validateFile(file)) {
        return;
    }

    selectedFile = file;
    displayFileInfo(file);

    // Compute hash immediately
    try {
        console.log('Computing SHA-256 hash...');
        showUploadMessage('Computing file hash...', 'info');
        uploadedFileHash = await CryptoUtil.computeSHA256(file);
        displayHash(uploadedFileHash);
        showUploadMessage('File ready for upload. Click "Start Upload" to proceed.', 'success');
    } catch (error) {
        showUploadMessage('Error computing file hash: ' + error.message, 'error');
        selectedFile = null;
        uploadedFileHash = null;
    }
}

/**
 * Validate file before upload
 */
function validateFile(file) {
    // Check file size
    if (file.size > MAX_FILE_SIZE) {
        showUploadMessage(`File too large. Maximum size: ${formatFileSize(MAX_FILE_SIZE)}`, 'error');
        return false;
    }

    // Check MIME type
    if (!ALLOWED_MIME_TYPES.includes(file.type)) {
        showUploadMessage(`File type not allowed: ${file.type}`, 'error');
        return false;
    }

    return true;
}

/**
 * Display file information
 */
function displayFileInfo(file) {
    document.getElementById('fileName').textContent = escapeHtml(file.name);
    document.getElementById('fileSize').textContent = formatFileSize(file.size);
    document.getElementById('fileType').textContent = file.type || 'Unknown';

    const fileInfoEl = document.getElementById('fileInfo');
    fileInfoEl.classList.remove('hidden');

    // Show upload controls
    document.getElementById('uploadBtn').style.display = 'inline-block';
    document.getElementById('clearBtn').style.display = 'inline-block';
}

/**
 * Display file hash
 */
function displayHash(hash) {
    const hashDisplay = document.getElementById('hashDisplay');
    document.getElementById('hashValue').textContent = CryptoUtil.formatHashForDisplay(hash);
    hashDisplay.classList.remove('hidden');
}

/**
 * Start file upload process
 */
async function startUpload() {
    if (!selectedFile || !uploadedFileHash) {
        showUploadMessage('No file selected or hash not computed', 'error');
        return;
    }

    try {
        // Step 1: Request presigned URL
        showUploadMessage('Requesting upload credentials from server...', 'info');
        const presignedResponse = await requestPresignedUrl(selectedFile, uploadedFileHash);

        if (!presignedResponse) {
            return;
        }

        currentSessionToken = presignedResponse.sessionToken;
        const presignedUrl = presignedResponse.presignedUrl;

        // Step 2: Upload file directly to S3
        showUploadMessage('Uploading file to cloud storage...', 'info');
        showProgressContainer();

        const uploadSuccess = await uploadToS3(selectedFile, presignedUrl);

        if (!uploadSuccess) {
            return;
        }

        // Step 3: Notify server of upload completion
        showUploadMessage('Verifying upload and computing server-side hash...', 'info');
        const completeResponse = await completeUpload(currentSessionToken, uploadedFileHash);

        if (completeResponse) {
            showUploadMessage('File uploaded successfully and verified!', 'success');
            setTimeout(() => {
                clearUpload();
                loadUploadHistory();
            }, 2000);
        }
    } catch (error) {
        console.error('Upload error:', error);
        showUploadMessage('Upload failed: ' + error.message, 'error');
    }
}

/**
 * Request presigned URL from backend
 */
async function requestPresignedUrl(file, hash) {
    try {
        const response = await fetch(`${API_BASE_URL}/uploads/request`, {
            method: 'POST',
            headers: getAuthHeader(),
            body: JSON.stringify({
                fileName: file.name,
                contentType: file.type,
                fileSizeBytes: file.size
            })
        });

        if (!response.ok) {
            const error = await response.json();
            throw new Error(error.message || 'Failed to request presigned URL');
        }

        const data = await response.json();
        console.log('Presigned URL received:', data.s3Key);
        return data;
    } catch (error) {
        console.error('Error requesting presigned URL:', error);
        showUploadMessage(error.message, 'error');
        return null;
    }
}

/**
 * Upload file directly to S3 using presigned URL
 */
async function uploadToS3(file, presignedUrl) {
    try {
        const xhr = new XMLHttpRequest();

        // Track upload progress
        xhr.upload.addEventListener('progress', (e) => {
            if (e.lengthComputable) {
                const percentComplete = (e.loaded / e.total) * 100;
                updateProgress(percentComplete);
            }
        });

        // Handle completion
        return new Promise((resolve, reject) => {
            xhr.addEventListener('load', () => {
                if (xhr.status >= 200 && xhr.status < 300) {
                    updateProgress(100);
                    console.log('File uploaded to S3 successfully');
                    resolve(true);
                } else {
                    reject(new Error(`S3 upload failed with status ${xhr.status}`));
                }
            });

            xhr.addEventListener('error', () => {
                reject(new Error('Network error during upload'));
            });

            xhr.addEventListener('abort', () => {
                reject(new Error('Upload cancelled'));
            });

            xhr.open('PUT', presignedUrl, true);
            xhr.setRequestHeader('Content-Type', file.type);

            // Add encryption header required by S3 bucket policy
            // CloudOps S3 bucket requires AES256 server-side encryption
            xhr.setRequestHeader('x-amz-server-side-encryption', 'AES256');

            // Important: Don't set Authorization header for S3 presigned requests
            // The signature is already embedded in the URL

            xhr.send(file);
        });
    } catch (error) {
        console.error('Error uploading to S3:', error);
        showUploadMessage('Failed to upload to cloud storage: ' + error.message, 'error');
        return false;
    }
}

/**
 * Complete upload on backend (verify and store metadata)
 */
async function completeUpload(sessionToken, sha256Hash) {
    try {
        const response = await fetch(`${API_BASE_URL}/uploads/complete`, {
            method: 'POST',
            headers: getAuthHeader(),
            body: JSON.stringify({
                sessionToken,
                sha256Hash
            })
        });

        if (!response.ok) {
            const error = await response.json();
            throw new Error(error.message || 'Failed to complete upload');
        }

        const data = await response.json();
        console.log('Upload completed:', data);
        return data;
    } catch (error) {
        console.error('Error completing upload:', error);
        showUploadMessage('Error completing upload: ' + error.message, 'error');
        return null;
    }
}

/**
 * Update progress bar
 */
function updateProgress(percent) {
    const progressFill = document.getElementById('progressFill');
    const progressText = document.getElementById('progressText');

    progressFill.style.width = percent + '%';
    progressText.textContent = Math.round(percent) + '%';
}

/**
 * Show progress container
 */
function showProgressContainer() {
    document.getElementById('uploadProgress').classList.remove('hidden');
    updateProgress(0);
}

/**
 * Clear upload
 */
function clearUpload() {
    selectedFile = null;
    currentSessionToken = null;
    uploadedFileHash = null;

    document.getElementById('fileInfo').classList.add('hidden');
    document.getElementById('uploadProgress').classList.add('hidden');
    document.getElementById('hashDisplay').classList.add('hidden');
    document.getElementById('uploadMessage').classList.add('hidden');
    document.getElementById('fileInput').value = '';

    document.getElementById('uploadBtn').style.display = 'none';
    document.getElementById('clearBtn').style.display = 'none';
}

/**
 * Show upload message
 */
function showUploadMessage(message, type) {
    const messageEl = document.getElementById('uploadMessage');
    messageEl.textContent = message;
    messageEl.className = `message ${type}`;
    messageEl.classList.remove('hidden');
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
document.addEventListener('DOMContentLoaded', initUpload);

