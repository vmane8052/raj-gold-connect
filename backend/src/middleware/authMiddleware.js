const jwt = require('jsonwebtoken');

function verifyAuthToken(req, res, next) {
  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ success: false, message: 'Authorization token required.' });
  }

  const token = authHeader.slice(7).trim();
  try {
    req.authUser = jwt.verify(token, process.env.JWT_SECRET);
    return next();
  } catch {
    return res.status(401).json({ success: false, message: 'Invalid or expired token.' });
  }
}

function requireOwnerAuth(req, res, next) {
  verifyAuthToken(req, res, () => {
    if (req.authUser?.role !== 'owner') {
      return res.status(403).json({ success: false, message: 'Owner access required.' });
    }
    req.ownerAuth = req.authUser;
    return next();
  });
}

module.exports = { verifyAuthToken, requireOwnerAuth };
