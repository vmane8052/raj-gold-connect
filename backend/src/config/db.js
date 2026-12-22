const dns = require('dns');
const mongoose = require('mongoose');

let connectPromise = null;

async function connectDatabase() {
  if (mongoose.connection.readyState === 1) {
    return mongoose.connection;
  }
  if (connectPromise) {
    return connectPromise;
  }

  const uri = process.env.MONGODB_URI;
  if (!uri) {
    throw new Error('MONGODB_URI is missing in environment configuration.');
  }

  mongoose.set('strictQuery', true);

  connectPromise = mongoose.connect(uri).catch(async (err) => {
    // Some local/Windows DNS resolvers refuse SRV lookups required by mongodb+srv:// URIs.
    if (uri.startsWith('mongodb+srv://') && (err?.code === 'ECONNREFUSED' || String(err).includes('querySrv'))) {
      dns.setServers(['8.8.8.8', '1.1.1.1']);
      return mongoose.connect(uri);
    }
    connectPromise = null;
    throw err;
  });

  const conn = await connectPromise;
  console.log(`Connected to MongoDB Atlas database: ${mongoose.connection.name}`);
  return conn;
}

module.exports = { connectDatabase };
