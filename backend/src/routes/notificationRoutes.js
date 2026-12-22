const express = require('express');
const Notification = require('../models/Notification');
const User = require('../models/User');
const { verifyAuthToken, requireOwnerAuth } = require('../middleware/authMiddleware');

const router = express.Router();

function formatNotificationTime(dateObj) {
  if (!dateObj) return 'Today at 09:00 AM';
  const istNowDate = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata' }).format(new Date());
  const istTargetDate = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata' }).format(dateObj);
  const istTime = new Intl.DateTimeFormat('en-US', {
    timeZone: 'Asia/Kolkata',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true
  }).format(dateObj);

  return istNowDate === istTargetDate ? `Today at ${istTime}` : `${istTargetDate} • ${istTime}`;
}

async function ensureInitialNotificationsSeeded() {
  const count = await Notification.countDocuments();
  if (count > 0) return;

  await Notification.insertMany([
    {
      title: 'Gold Rate Updated',
      message: 'आजचा 24K सोन्याचा भाव ₹ 67,500 /gm आहे.',
      sendToAll: true
    },
    {
      title: 'Silver Rate Updated',
      message: 'आजचा चांदीचा भाव ₹ 92,000 /kg आहे.',
      sendToAll: true
    },
    {
      title: 'Welcome to Raj Gold Connect',
      message: 'दररोज सकाळी सोन्या-चांदीचे ताजे दर पाहण्यासाठी Raj Gold Connect वर आपले स्वागत आहे.',
      sendToAll: true
    }
  ]);
  console.log("Seeded initial entries in 'notifications' collection.");
}

/**
 * GET /api/notifications
 * Returns notifications for authenticated customers/owners, newest first.
 */
router.get('/', verifyAuthToken, async (_req, res) => {
  try {
    const items = await Notification.find().sort({ createdAt: -1 }).limit(50);
    return res.json({
      success: true,
      notifications: items.map((doc) => ({
        id: doc._id.toString(),
        title: doc.title,
        message: doc.message,
        timeLabel: formatNotificationTime(doc.createdAt),
        createdAt: doc.createdAt
      }))
    });
  } catch (error) {
    console.error('Fetch notifications error:', error);
    return res.status(500).json({ success: false, message: 'Failed to load notifications.' });
  }
});

/**
 * POST /api/notifications
 * Owner sends a notification saved in MongoDB `notifications` collection.
 */
router.post('/', requireOwnerAuth, async (req, res) => {
  try {
    const title = typeof req.body.title === 'string' ? req.body.title.trim() : '';
    const message = typeof req.body.message === 'string' ? req.body.message.trim() : '';
    const sendToAll = req.body.sendToAll !== false;

    if (!title || !message) {
      return res.status(400).json({
        success: false,
        message: 'Message Title and Message Content are required.'
      });
    }

    const created = await Notification.create({
      title,
      message,
      sendToAll,
      sentBy: req.ownerAuth.userId
    });

    const activeCustomerCount = await User.countDocuments({
      role: 'customer',
      status: 'active'
    });

    return res.status(201).json({
      success: true,
      message: 'Notification sent successfully.',
      activeCustomerCount,
      notification: {
        id: created._id.toString(),
        title: created.title,
        message: created.message,
        timeLabel: formatNotificationTime(created.createdAt),
        createdAt: created.createdAt
      }
    });
  } catch (error) {
    console.error('Create notification error:', error);
    return res.status(500).json({ success: false, message: 'Failed to send notification.' });
  }
});

module.exports = { router, ensureInitialNotificationsSeeded };
