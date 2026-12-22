const mongoose = require('mongoose');

const userSchema = new mongoose.Schema(
  {
    loginId: {
      type: String,
      required: true,
      unique: true,
      trim: true
    },
    passwordHash: {
      type: String,
      required: true
    },
    name: {
      type: String,
      required: true,
      trim: true
    },
    phone: {
      type: String,
      trim: true,
      default: ''
    },
    shopName: {
      type: String,
      trim: true,
      default: 'Raj Gold Connect'
    },
    role: {
      type: String,
      enum: ['owner', 'customer'],
      default: 'customer',
      index: true
    },
    status: {
      type: String,
      enum: ['active', 'pending', 'rejected', 'inactive'],
      default: 'active'
    }
  },
  {
    timestamps: true,
    collection: 'user'
  }
);

userSchema.set('toJSON', {
  transform: (_doc, ret) => {
    delete ret.passwordHash;
    delete ret.__v;
    return ret;
  }
});

module.exports = mongoose.model('User', userSchema);
