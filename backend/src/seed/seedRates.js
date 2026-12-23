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

function getTodayIstDateString() {
  return new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata' }).format(new Date());
}

async function ensureInitialRatesSeeded() {
  const todayDate = getTodayIstDateString();
  const sortKey = parseDateToSortKey(todayDate);

  const goldCount = await GoldRate.countDocuments();
  if (goldCount === 0) {
    await GoldRate.create({ date: todayDate, sortKey, rate24k: 67500 });
    console.log(`Seeded initial entry in 'gold_rates' collection for ${todayDate}.`);
  }

  const silverCount = await SilverRate.countDocuments();
  if (silverCount === 0) {
    await SilverRate.create({ date: todayDate, sortKey, ratePerKg: 92000 });
    console.log(`Seeded initial entry in 'silver_rates' collection for ${todayDate}.`);
  }
}

module.exports = { parseDateToSortKey, ensureInitialRatesSeeded };
