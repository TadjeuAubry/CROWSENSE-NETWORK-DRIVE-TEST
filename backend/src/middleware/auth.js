const { validate: validateUuid } = require('uuid'); // Since we can write a plain regex check or require a UUID validation, regex is extremely efficient and self-contained!

// A simple regex validating standard UUIDv4 strings
const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

/**
 * Access Authentication Gatekeeper Middleware.
 * Validates that requests hold a valid anonymous bearer token (UUIDv4).
 */
module.exports = (req, res, next) => {
  try {
    const authHeader = req.headers.authorization;
    
    // Allow bypassing auth in development if specified, always active in test/prod
    if (process.env.NODE_ENV === 'development' && !authHeader) {
      console.warn('Security warning: Skipping token verification in Development mode since no Authorization header was passed.');
      return next();
    }

    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      return res.status(401).json({
        success: false,
        error: 'Access Denied: Missing anonymous Authorization token in the header. (e.g., "Authorization: Bearer <UUID>")'
      });
    }

    const token = authHeader.split(' ')[1];

    // Verify token follows a valid UUID format (Privacy-by-Design token validator)
    if (!UUID_REGEX.test(token)) {
      return res.status(401).json({
        success: false,
        error: 'Access Denied: The provided authorization token is invalid. Must be a valid UUID v4 format to assert anonymous device privacy.'
      });
    }

    // Optional Check: verify token list matches whitelist env variables if present
    const allowedTokensEnv = process.env.ANONYMOUS_UUID_TOKENS;
    if (allowedTokensEnv) {
      const allowedTokens = allowedTokensEnv.split(',').map(t => t.trim());
      if (!allowedTokens.includes(token)) {
        return res.status(403).json({
          success: false,
          error: 'Access Denied: The provided private token is not registered in this central server whitelist.'
        });
      }
    }

    // Capture token metadata in the request for subsequent controller usage
    req.deviceId = token;
    next();
  } catch (error) {
    return res.status(500).json({
      success: false,
      error: 'Security Error: Something went wrong while checking access credentials.'
    });
  }
};
