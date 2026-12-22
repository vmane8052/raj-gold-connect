const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const User = require('../models/User');

const router = express.Router();

function requireOwnerAuth(req, res, next) {
  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ success: false, message: 'Authorization token required.' });
  }

  const token = authHeader.slice(7).trim();
  try {
    const payload = jwt.verify(token, process.env.JWT_SECRET);
    if (payload.role !== 'owner') {
      return res.status(403).json({ success: false, message: 'Owner access required.' });
    }
    req.ownerAuth = payload;
    return next();
  } catch {
    return res.status(401).json({ success: false, message: 'Invalid or expired token.' });
  }
}

/**
 * POST /api/auth/owner-login
 * Authenticates the main Owner against the MongoDB `user` collection.
 */
router.post('/owner-login', async (req, res) => {
  try {
    const loginId = typeof req.body.loginId === 'string' ? req.body.loginId.trim() : '';
    const password = typeof req.body.password === 'string' ? req.body.password : '';

    if (!loginId || !password) {
      return res.status(400).json({
        success: false,
        message: 'Login ID and Password are required.'
      });
    }

    const owner = await User.findOne({ loginId, role: 'owner' });
    if (!owner) {
      return res.status(401).json({
        success: false,
        message: 'Invalid Login ID or Password.'
      });
    }

    if (owner.status !== 'active') {
      return res.status(403).json({
        success: false,
        message: 'Owner account is not active.'
      });
    }

    const passwordMatches = await bcrypt.compare(password, owner.passwordHash);
    if (!passwordMatches) {
      return res.status(401).json({
        success: false,
        message: 'Invalid Login ID or Password.'
      });
    }

    const token = jwt.sign(
      { userId: owner._id.toString(), loginId: owner.loginId, role: owner.role },
      process.env.JWT_SECRET,
      { expiresIn: '7d' }
    );

    return res.json({
      success: true,
      message: 'Owner login successful.',
      token,
      user: owner.toJSON()
    });
  } catch (error) {
    console.error('Owner login error:', error);
    return res.status(500).json({
      success: false,
      message: 'Internal server error during login.'
    });
  }
});

/**
 * GET /api/auth/owner-profile
 * Returns the authenticated Owner document from the `user` collection.
 */
router.get('/owner-profile', requireOwnerAuth, async (req, res) => {
  try {
    const owner = await User.findById(req.ownerAuth.userId);
    if (!owner) {
      return res.status(404).json({ success: false, message: 'Owner not found.' });
    }
    return res.json({ success: true, user: owner.toJSON() });
  } catch (error) {
    console.error('Fetch owner profile error:', error);
    return res.status(500).json({ success: false, message: 'Internal server error.' });
  }
});

/**
 * POST /api/auth/owner-change-password
 */
router.post('/owner-change-password', requireOwnerAuth, async (req, res) => {
  try {
    const currentPassword = typeof req.body.currentPassword === 'string' ? req.body.currentPassword : '';
    const newPassword = typeof req.body.newPassword === 'string' ? req.body.newPassword : '';

    if (!currentPassword || newPassword.length < 6) {
      return res.status(400).json({
        success: false,
        message: 'Current password and new password (min 6 chars) are required.'
      });
    }

    const owner = await User.findById(req.ownerAuth.userId);
    if (!owner) {
      return res.status(404).json({ success: false, message: 'Owner not found.' });
    }

    const matches = await bcrypt.compare(currentPassword, owner.passwordHash);
    if (!matches) {
      return res.status(401).json({ success: false, message: 'Current password is incorrect.' });
    }

    owner.passwordHash = await bcrypt.hash(newPassword, 10);
    await owner.save();

    return res.json({ success: true, message: 'Password updated successfully.' });
  } catch (error) {
    console.error('Change password error:', error);
    return res.status(500).json({ success: false, message: 'Internal server error.' });
  }
});

module.exports = router;
