const path = require('path');
const express = require('express');
const cors = require('cors');
const mongoose = require('mongoose');
require('dotenv').config({ path: path.resolve(__dirname, '../.env') });

const { connectDatabase } = require('./config/db');
const { ensureMainOwnerSeeded } = require('./seed/seedOwner');
const { ensureInitialRatesSeeded } = require('./seed/seedRates');
const authRoutes = require('./routes/authRoutes');
const rateRoutes = require('./routes/rateRoutes');
const customerRoutes = require('./routes/customerRoutes');
const { router: notificationRoutes, ensureInitialNotificationsSeeded } = require('./routes/notificationRoutes');

const app = express();
const PORT = Number(process.env.PORT) || 5000;

let initPromise = null;
async function ensureInitialized() {
  if (!initPromise) {
    initPromise = (async () => {
      await connectDatabase();
      await ensureMainOwnerSeeded();
      await ensureInitialRatesSeeded();
      await ensureInitialNotificationsSeeded();
    })().catch((err) => {
      initPromise = null;
      throw err;
    });
  }
  return initPromise;
}

app.use(cors());
app.use(express.json());

// Ensure database connection is ready in serverless environments (e.g. Vercel)
app.use(async (_req, res, next) => {
  try {
    await ensureInitialized();
    return next();
  } catch (err) {
    console.error('Database initialization failed:', err);
    return res.status(500).json({ success: false, message: 'Database connection failed.' });
  }
});

app.get('/', (_req, res) => {
  res.json({
    success: true,
    service: 'Raj Gold Connect API',
    health: '/api/health'
  });
});

app.get('/api/health', (_req, res) => {
  const dbReady = mongoose.connection.readyState === 1;
  res.json({
    success: true,
    service: 'Raj Gold Connect API',
    database: mongoose.connection.name || 'raj_gold',
    dbConnected: dbReady
  });
});

app.use('/api/auth', authRoutes);
app.use('/api/rates', rateRoutes);
app.use('/api/customers', customerRoutes);
app.use('/api/notifications', notificationRoutes);

if (require.main === module) {
  ensureInitialized()
    .then(() => {
      app.listen(PORT, '0.0.0.0', () => {
        console.log(`Raj Gold Connect Node.js API listening on http://0.0.0.0:${PORT}`);
      });
    })
    .catch((err) => {
      console.error('Failed to start Raj Gold Connect backend:', err);
      process.exit(1);
    });
}

module.exports = app;
