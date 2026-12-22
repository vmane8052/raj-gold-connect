const mongoose = require('mongoose');

const silverRateSchema = new mongoose.Schema(
  {
    date: {
      type: String,
      required: true,
      unique: true,
      trim: true
    },
    sortKey: {
      type: Number,
      required: true,
      index: true
    },
    ratePerKg: {
      type: Number,
      required: true,
      min: 1
    },
    updatedBy: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'User',
      default: null
    }
  },
  {
    timestamps: true,
    collection: 'silver_rates'
  }
);

silverRateSchema.set('toJSON', {
  transform: (_doc, ret) => {
    delete ret.__v;
    return ret;
  }
});

module.exports = mongoose.model('SilverRate', silverRateSchema);
