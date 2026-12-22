const express = require('express');
const GoldRate = require('../models/GoldRate');
const SilverRate = require('../models/SilverRate');
const { requireOwnerAuth } = require('../middleware/authMiddleware');
const { parseDateToSortKey } = require('../seed/seedRates');

const router = express.Router();

function formatIstTimestamp(dateObj) {
  if (!dateObj) return 'Today : 09:00 AM';
  const istNowDate = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata' }).format(new Date());
  const istTargetDate = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata' }).format(dateObj);
  const istTime = new Intl.DateTimeFormat('en-US', {
    timeZone: 'Asia/Kolkata',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true
  }).format(dateObj);

  return istNowDate === istTargetDate ? `Today : ${istTime}` : `${istTargetDate} : ${istTime}`;
}

/**
 * GET /api/rates/latest
 * Returns the latest Gold and Silver rates along with the most recent update timestamp.
 */
router.get('/latest', async (_req, res) => {
  try {
    const [latestGold, latestSilver] = await Promise.all([
      GoldRate.findOne().sort({ sortKey: -1, updatedAt: -1 }),
      SilverRate.findOne().sort({ sortKey: -1, updatedAt: -1 })
    ]);

    const timestamps = [latestGold?.updatedAt, latestSilver?.updatedAt].filter(Boolean);
    const newestTimestamp = timestamps.length
      ? new Date(Math.max(...timestamps.map((d) => d.getTime())))
      : null;

    return res.json({
      success: true,
      gold: latestGold ? latestGold.toJSON() : null,
      silver: latestSilver ? latestSilver.toJSON() : null,
      lastUpdated: formatIstTimestamp(newestTimestamp)
    });
  } catch (error) {
    console.error('Fetch latest rates error:', error);
    return res.status(500).json({ success: false, message: 'Failed to load latest rates.' });
  }
});

/**
 * GET /api/rates/history
 * Returns recent Gold and Silver rate history sorted newest first.
 */
router.get('/history', async (_req, res) => {
  try {
    const [goldHistory, silverHistory] = await Promise.all([
      GoldRate.find().sort({ sortKey: -1, updatedAt: -1 }).limit(30),
      SilverRate.find().sort({ sortKey: -1, updatedAt: -1 }).limit(30)
    ]);

    return res.json({
      success: true,
      goldHistory: goldHistory.map((item) => item.toJSON()),
      silverHistory: silverHistory.map((item) => item.toJSON())
    });
  } catch (error) {
    console.error('Fetch rate history error:', error);
    return res.status(500).json({ success: false, message: 'Failed to load rate history.' });
  }
});

/**
 * POST /api/rates/gold
 * Saves or updates daily 24K, 22K, and 18K Gold rates in MongoDB `gold_rates` collection.
 */
router.post('/gold', requireOwnerAuth, async (req, res) => {
  try {
    const rate24k = Number(req.body.rate24k);
    const rate22k = Number(req.body.rate22k);
    const rate18k = Number(req.body.rate18k);
    const date = typeof req.body.date === 'string' ? req.body.date.trim() : '';

    if (
      !Number.isFinite(rate24k) || rate24k <= 0 ||
      !Number.isFinite(rate22k) || rate22k <= 0 ||
      !Number.isFinite(rate18k) || rate18k <= 0
    ) {
      return res.status(400).json({
        success: false,
        message: 'Valid positive rates for 24K, 22K, and 18K gold are required.'
      });
    }

    const sortKey = parseDateToSortKey(date);
    if (!sortKey) {
      return res.status(400).json({
        success: false,
        message: 'Valid Rate Date in DD/MM/YYYY format is required.'
      });
    }

    const saved = await GoldRate.findOneAndUpdate(
      { date },
      {
        $set: {
          date,
          sortKey,
          rate24k: Math.round(rate24k),
          rate22k: Math.round(rate22k),
          rate18k: Math.round(rate18k),
          updatedBy: req.ownerAuth.userId
        }
      },
      { upsert: true, new: true, runValidators: true }
    );

    return res.json({
      success: true,
      message: 'Gold rates saved successfully.',
      rate: saved.toJSON(),
      lastUpdated: formatIstTimestamp(saved.updatedAt)
    });
  } catch (error) {
    console.error('Save gold rate error:', error);
    return res.status(500).json({ success: false, message: 'Failed to save gold rates.' });
  }
});

/**
 * POST /api/rates/silver
 * Saves or updates daily Silver rate (/kg) in MongoDB `silver_rates` collection.
 */
router.post('/silver', requireOwnerAuth, async (req, res) => {
  try {
    const ratePerKg = Number(req.body.ratePerKg);
    const date = typeof req.body.date === 'string' ? req.body.date.trim() : '';

    if (!Number.isFinite(ratePerKg) || ratePerKg <= 0) {
      return res.status(400).json({
        success: false,
        message: 'Valid positive Silver rate is required.'
      });
    }

    const sortKey = parseDateToSortKey(date);
    if (!sortKey) {
      return res.status(400).json({
        success: false,
        message: 'Valid Rate Date in DD/MM/YYYY format is required.'
      });
    }

    const saved = await SilverRate.findOneAndUpdate(
      { date },
      {
        $set: {
          date,
          sortKey,
          ratePerKg: Math.round(ratePerKg),
          updatedBy: req.ownerAuth.userId
        }
      },
      { upsert: true, new: true, runValidators: true }
    );

    return res.json({
      success: true,
      message: 'Silver rate saved successfully.',
      rate: saved.toJSON(),
      lastUpdated: formatIstTimestamp(saved.updatedAt)
    });
  } catch (error) {
    console.error('Save silver rate error:', error);
    return res.status(500).json({ success: false, message: 'Failed to save silver rate.' });
  }
});

module.exports = router;
