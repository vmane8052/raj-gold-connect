const GoldRate = require('../models/GoldRate');
const SilverRate = require('../models/SilverRate');

function parseDateToSortKey(dateStr) {
  const parts = String(dateStr || '').trim().split('/');
  if (parts.length !== 3) return null;
  const day = Number(parts[0]);
  const month = Number(parts[1]);
  const year = Number(parts[2]);
  if (
    !Number.isInteger(day) ||
    !Number.isInteger(month) ||
    !Number.isInteger(year) ||
    day < 1 ||
    day > 31 ||
    month < 1 ||
    month > 12 ||
    year < 2000 ||
    year > 2100
  ) {
    return null;
  }
  return year * 10000 + month * 100 + day;
}

async function ensureInitialRatesSeeded() {
  const goldCount = await GoldRate.countDocuments();
  if (goldCount === 0) {
    await GoldRate.insertMany([
      { date: '19/12/2026', sortKey: 20261219, rate24k: 67500 },
      { date: '18/12/2026', sortKey: 20261218, rate24k: 66800 },
      { date: '17/12/2026', sortKey: 20261217, rate24k: 66200 },
      { date: '16/12/2026', sortKey: 20261216, rate24k: 65900 }
    ]);
    console.log("Seeded initial entries in 'gold_rates' collection.");
  }

  const silverCount = await SilverRate.countDocuments();
  if (silverCount === 0) {
    await SilverRate.insertMany([
      { date: '19/12/2026', sortKey: 20261219, ratePerKg: 92000 },
      { date: '18/12/2026', sortKey: 20261218, ratePerKg: 91200 },
      { date: '17/12/2026', sortKey: 20261217, ratePerKg: 90700 },
      { date: '16/12/2026', sortKey: 20261216, ratePerKg: 91000 }
    ]);
    console.log("Seeded initial entries in 'silver_rates' collection.");
  }
}

module.exports = { parseDateToSortKey, ensureInitialRatesSeeded };
