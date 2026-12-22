const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const User = require('../models/User');
const { verifyAuthToken, requireOwnerAuth } = require('../middleware/authMiddleware');

const router = express.Router();

function normalizePhoneIdentifier(raw) {
  return String(raw || '').replace(/[\s\-()]/g, '').trim();
}

function signUserToken(user) {
  return jwt.sign(
    { userId: user._id.toString(), loginId: user.loginId, role: user.role },
    process.env.JWT_SECRET,
    { expiresIn: '7d' }
  );
}

/**
 * Shared login handler for both Owner and Customer accounts in MongoDB `user` collection.
 */
async function handleUnifiedLogin(req, res, restrictRole = null) {
  try {
    const rawId = typeof req.body.loginId === 'string' ? req.body.loginId.trim() : '';
    const password = typeof req.body.password === 'string' ? req.body.password : '';

    if (!rawId || !password) {
      return res.status(400).json({
        success: false,
        message: 'Login ID / Mobile Number and Password are required.'
      });
    }

    const normalized = normalizePhoneIdentifier(rawId);
    const query = {
      $or: [
        { loginId: rawId },
        { loginId: normalized },
        { phone: rawId },
        { phone: normalized }
      ]
    };
    if (restrictRole) {
      query.role = restrictRole;
    }

    const user = await User.findOne(query);
    if (!user) {
      return res.status(401).json({
        success: false,
        message: 'Invalid Login ID or Password.'
      });
    }

    const passwordMatches = await bcrypt.compare(password, user.passwordHash);
    if (!passwordMatches) {
      return res.status(401).json({
        success: false,
        message: 'Invalid Login ID or Password.'
      });
    }

    if (user.role === 'owner' && user.status !== 'active') {
      return res.status(403).json({
        success: false,
        message: 'Owner account is not active.'
      });
    }

    const token = signUserToken(user);

    return res.json({
      success: true,
      message: user.role === 'owner' ? 'Owner login successful.' : 'Login successful.',
      token,
      user: user.toJSON()
    });
  } catch (error) {
    console.error('Login error:', error);
    return res.status(500).json({
      success: false,
      message: 'Internal server error during login.'
    });
  }
}

/**
 * POST /api/auth/login
 * Unified login for both Owner (admin) and Customer.
 */
router.post('/login', (req, res) => handleUnifiedLogin(req, res, null));

/**
 * POST /api/auth/owner-login
 * Kept for backwards compatibility.
 */
router.post('/owner-login', (req, res) => handleUnifiedLogin(req, res, 'owner'));

/**
 * POST /api/auth/customer-register
 * Registers a new Customer in MongoDB `user` collection with status='pending'.
 */
router.post('/customer-register', async (req, res) => {
  try {
    const name = typeof req.body.name === 'string' ? req.body.name.trim() : '';
    const rawPhone = typeof req.body.phone === 'string' ? req.body.phone.trim() : '';
    const password = typeof req.body.password === 'string' ? req.body.password : '';

    const normalizedPhone = normalizePhoneIdentifier(rawPhone);
    const digitsOnly = normalizedPhone.replace(/\D/g, '');

    if (name.length < 2) {
      return res.status(400).json({ success: false, message: 'Please enter your full name.' });
    }
    if (digitsOnly.length < 10) {
      return res.status(400).json({ success: false, message: 'Please enter a valid 10-digit mobile number.' });
    }
    if (password.length < 4) {
      return res.status(400).json({ success: false, message: 'Password must be at least 4 characters.' });
    }

    const existing = await User.findOne({
      $or: [
        { loginId: normalizedPhone },
        { loginId: digitsOnly },
        { phone: rawPhone },
        { phone: normalizedPhone }
      ]
    });
    if (existing) {
      return res.status(409).json({
        success: false,
        message: 'This mobile number is already registered. Please login.'
      });
    }

    const passwordHash = await bcrypt.hash(password, 10);
    const customer = await User.create({
      loginId: normalizedPhone,
      passwordHash,
      name,
      phone: rawPhone,
      shopName: 'Raj Gold Connect',
      role: 'customer',
      status: 'pending'
    });

    const token = signUserToken(customer);

    return res.status(201).json({
      success: true,
      message: 'Registration submitted. Waiting for owner approval.',
      token,
      user: customer.toJSON()
    });
  } catch (error) {
    console.error('Customer register error:', error);
    return res.status(500).json({
      success: false,
      message: 'Internal server error during registration.'
    });
  }
});

/**
 * GET /api/auth/me
 * Returns latest authenticated user state (used by Pending Approval screen to check approval).
 */
router.get('/me', verifyAuthToken, async (req, res) => {
  try {
    const user = await User.findById(req.authUser.userId);
    if (!user) {
      return res.status(404).json({ success: false, message: 'User not found.' });
    }
    return res.json({ success: true, user: user.toJSON() });
  } catch (error) {
    console.error('Fetch current user error:', error);
    return res.status(500).json({ success: false, message: 'Internal server error.' });
  }
});

/**
 * GET /api/auth/owner-profile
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
 * POST /api/auth/change-password
 * Updates password for any authenticated user (Owner or Customer).
 */
router.post('/change-password', verifyAuthToken, async (req, res) => {
  try {
    const currentPassword = typeof req.body.currentPassword === 'string' ? req.body.currentPassword : '';
    const newPassword = typeof req.body.newPassword === 'string' ? req.body.newPassword : '';

    if (!currentPassword || newPassword.length < 4) {
      return res.status(400).json({
        success: false,
        message: 'Current password and new password (min 4 chars) are required.'
      });
    }

    const user = await User.findById(req.authUser.userId);
    if (!user) {
      return res.status(404).json({ success: false, message: 'User not found.' });
    }

    const matches = await bcrypt.compare(currentPassword, user.passwordHash);
    if (!matches) {
      return res.status(401).json({ success: false, message: 'Current password is incorrect.' });
    }

    user.passwordHash = await bcrypt.hash(newPassword, 10);
    await user.save();

    return res.json({ success: true, message: 'Password updated successfully.' });
  } catch (error) {
    console.error('Change password error:', error);
    return res.status(500).json({ success: false, message: 'Internal server error.' });
  }
});

/**
 * PATCH /api/auth/profile
 * Updates authenticated user's name and phone number.
 */
router.patch('/profile', verifyAuthToken, async (req, res) => {
  try {
    const name = typeof req.body.name === 'string' ? req.body.name.trim() : '';
    const phone = typeof req.body.phone === 'string' ? req.body.phone.trim() : '';

    if (name.length < 2) {
      return res.status(400).json({ success: false, message: 'Please enter a valid full name.' });
    }

    const user = await User.findById(req.authUser.userId);
    if (!user) {
      return res.status(404).json({ success: false, message: 'User not found.' });
    }

    user.name = name;
    if (phone.length > 0) {
      user.phone = phone;
    }
    await user.save();

    return res.json({
      success: true,
      message: 'Profile updated successfully.',
      user: user.toJSON()
    });
  } catch (error) {
    console.error('Update profile error:', error);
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
