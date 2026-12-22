const mongoose = require('mongoose');

const goldRateSchema = new mongoose.Schema(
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
    rate24k: {
      type: Number,
      required: true,
      min: 1
    },
    rate22k: {
      type: Number,
      required: true,
      min: 1
    },
    rate18k: {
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
    collection: 'gold_rates'
  }
);

goldRateSchema.set('toJSON', {
  transform: (_doc, ret) => {
    delete ret.__v;
    return ret;
  }
});

module.exports = mongoose.model('GoldRate', goldRateSchema);
