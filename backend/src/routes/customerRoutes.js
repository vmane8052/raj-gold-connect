const express = require('express');
const User = require('../models/User');
const { requireOwnerAuth } = require('../middleware/authMiddleware');

const router = express.Router();

function formatIndianDate(dateObj) {
  if (!dateObj) return '';
  return new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata' }).format(dateObj);
}

function serializeCustomer(doc) {
  return {
    id: doc._id.toString(),
    name: doc.name,
    phone: doc.phone || doc.loginId,
    status: doc.status,
    isActive: doc.status === 'active',
    requestDate: formatIndianDate(doc.createdAt)
  };
}

/**
 * GET /api/customers/summary
 * Returns pending and total approved customer counts for Owner Dashboard.
 */
router.get('/summary', requireOwnerAuth, async (_req, res) => {
  try {
    const [pendingCount, totalCount] = await Promise.all([
      User.countDocuments({ role: 'customer', status: 'pending' }),
      User.countDocuments({ role: 'customer', status: { $in: ['active', 'inactive'] } })
    ]);

    return res.json({ success: true, pendingCount, totalCount });
  } catch (error) {
    console.error('Customer summary error:', error);
    return res.status(500).json({ success: false, message: 'Failed to load customer summary.' });
  }
});

/**
 * GET /api/customers/requests
 * Lists pending customer registration requests awaiting Owner approval.
 */
router.get('/requests', requireOwnerAuth, async (_req, res) => {
  try {
    const pending = await User.find({ role: 'customer', status: 'pending' })
      .sort({ createdAt: -1 });

    return res.json({
      success: true,
      requests: pending.map(serializeCustomer)
    });
  } catch (error) {
    console.error('Customer requests fetch error:', error);
    return res.status(500).json({ success: false, message: 'Failed to load customer requests.' });
  }
});

/**
 * POST /api/customers/:id/approve
 * Approves a pending customer -> sets status='active'.
 */
router.post('/:id/approve', requireOwnerAuth, async (req, res) => {
  try {
    const updated = await User.findOneAndUpdate(
      { _id: req.params.id, role: 'customer' },
      { $set: { status: 'active' } },
      { new: true }
    );
    if (!updated) {
      return res.status(404).json({ success: false, message: 'Customer not found.' });
    }
    return res.json({
      success: true,
      message: `${updated.name} approved.`,
      customer: serializeCustomer(updated)
    });
  } catch (error) {
    console.error('Approve customer error:', error);
    return res.status(500).json({ success: false, message: 'Failed to approve customer.' });
  }
});

/**
 * POST /api/customers/:id/reject
 * Rejects a pending customer -> sets status='rejected'.
 */
router.post('/:id/reject', requireOwnerAuth, async (req, res) => {
  try {
    const updated = await User.findOneAndUpdate(
      { _id: req.params.id, role: 'customer' },
      { $set: { status: 'rejected' } },
      { new: true }
    );
    if (!updated) {
      return res.status(404).json({ success: false, message: 'Customer not found.' });
    }
    return res.json({
      success: true,
      message: `${updated.name} rejected.`,
      customer: serializeCustomer(updated)
    });
  } catch (error) {
    console.error('Reject customer error:', error);
    return res.status(500).json({ success: false, message: 'Failed to reject customer.' });
  }
});

/**
 * GET /api/customers
 * Lists all approved customers (active + inactive) for Owner Customer List.
 */
router.get('/', requireOwnerAuth, async (_req, res) => {
  try {
    const customers = await User.find({
      role: 'customer',
      status: { $in: ['active', 'inactive'] }
    }).sort({ updatedAt: -1 });

    return res.json({
      success: true,
      customers: customers.map(serializeCustomer)
    });
  } catch (error) {
    console.error('List customers error:', error);
    return res.status(500).json({ success: false, message: 'Failed to load customers.' });
  }
});

/**
 * PATCH /api/customers/:id/toggle-status
 * Toggles an approved customer between 'active' and 'inactive'.
 */
router.patch('/:id/toggle-status', requireOwnerAuth, async (req, res) => {
  try {
    const customer = await User.findOne({ _id: req.params.id, role: 'customer' });
    if (!customer) {
      return res.status(404).json({ success: false, message: 'Customer not found.' });
    }

    customer.status = customer.status === 'active' ? 'inactive' : 'active';
    await customer.save();

    return res.json({
      success: true,
      message: `${customer.name} is now ${customer.status === 'active' ? 'Active' : 'Inactive'}.`,
      customer: serializeCustomer(customer)
    });
  } catch (error) {
    console.error('Toggle customer status error:', error);
    return res.status(500).json({ success: false, message: 'Failed to update customer status.' });
  }
});

module.exports = router;
