const path = require('path');
const bcrypt = require('bcryptjs');
const mongoose = require('mongoose');
require('dotenv').config({ path: path.resolve(__dirname, '../../.env') });

const { connectDatabase } = require('../config/db');
const User = require('../models/User');

/**
 * Ensures at least one main Owner document exists in the MongoDB Atlas `user` collection.
 * If an owner already exists in the database, no env credentials are needed.
 */
async function ensureMainOwnerSeeded() {
  const existing = await User.findOne({ role: 'owner' });
  if (existing) {
    return existing;
  }

  const loginId = (process.env.OWNER_LOGIN_ID || 'rajowner').trim();
  const plainPassword = process.env.OWNER_PASSWORD || 'RajGold@2026';
  const name = process.env.OWNER_NAME || 'Raj Gold Owner';
  const phone = process.env.OWNER_PHONE || '+91 98765 43210';
  const shopName = process.env.OWNER_SHOP_NAME || 'Raj Gold Connect';

  const passwordHash = await bcrypt.hash(plainPassword, 10);
  const owner = await User.create({
    loginId,
    passwordHash,
    name,
    phone,
    shopName,
    role: 'owner',
    status: 'active'
  });

  console.log(`Main Owner created in 'user' collection with loginId: ${owner.loginId}`);
  return owner;
}

if (require.main === module) {
  (async () => {
    try {
      await connectDatabase();
      const owner = await ensureMainOwnerSeeded();
      console.log('Seed check complete for owner:', owner.loginId);
    } catch (error) {
      console.error('Failed to seed main Owner:', error);
      process.exitCode = 1;
    } finally {
      await mongoose.disconnect();
    }
  })();
}

module.exports = { ensureMainOwnerSeeded };
