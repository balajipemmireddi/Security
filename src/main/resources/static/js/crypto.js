/**
 * Cryptographic utilities using Web Crypto API
 * Implements SHA-256 hashing without external dependencies
 */

const CryptoUtil = {
    /**
     * Generate SHA-256 hash of a file or ArrayBuffer
     * Returns hex-encoded string
     */
    async computeSHA256(data) {
        try {
            // Convert to ArrayBuffer if needed
            let buffer;
            if (data instanceof File) {
                buffer = await data.arrayBuffer();
            } else if (data instanceof Blob) {
                buffer = await data.arrayBuffer();
            } else if (data instanceof ArrayBuffer) {
                buffer = data;
            } else {
                throw new Error("Invalid data type for hashing");
            }

            // Compute SHA-256 hash using Web Crypto API
            const hashBuffer = await crypto.subtle.digest('SHA-256', buffer);

            // Convert hash to hex string
            const hashArray = Array.from(new Uint8Array(hashBuffer));
            const hashHex = hashArray.map(b => b.toString(16).padStart(2, '0')).join('');

            console.log('SHA-256 hash computed successfully');
            return hashHex;
        } catch (error) {
            console.error('Error computing SHA-256 hash:', error);
            throw new Error('Failed to compute file hash: ' + error.message);
        }
    },

    /**
     * Verify SHA-256 hash format (64 hex characters)
     */
    isValidSHA256Format(hash) {
        const sha256Regex = /^[a-f0-9]{64}$/i;
        return sha256Regex.test(hash);
    },

    /**
     * Format hash for display with spacing
     */
    formatHashForDisplay(hash) {
        if (hash.length !== 64) return hash;
        // Split into 16 char segments for readability
        return hash.match(/.{1,16}/g).join(' ');
    }
};

// Export for use in other modules
if (typeof module !== 'undefined' && module.exports) {
    module.exports = CryptoUtil;
}

