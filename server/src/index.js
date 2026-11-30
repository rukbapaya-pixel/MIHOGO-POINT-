require('dotenv').config();
const http = require('http');
const crypto = require('crypto');
const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const rateLimit = require('express-rate-limit');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { Pool } = require('pg');
const { Server } = require('socket.io');

const app = express();
const server = http.createServer(app);
const io = new Server(server, {
  cors: { origin: process.env.CORS_ORIGIN || false }
});

const pool = new Pool({ connectionString: process.env.DATABASE_URL });
const JWT_SECRET = process.env.JWT_SECRET || crypto.randomBytes(32).toString('hex');

app.use(helmet());
app.use(cors({ origin: process.env.CORS_ORIGIN || false }));
app.use(express.json());
app.use('/api/auth', rateLimit({ windowMs: 15 * 60 * 1000, max: 60 }));

function normalizeTzPhone(raw) {
  const cleaned = String(raw || '').trim().replace(/[\s\-()]/g, '');
  const digits = cleaned.startsWith('+') ? cleaned.slice(1) : cleaned;
  if (!/^\d+$/.test(digits)) throw new Error('Invalid phone digits');
  let national = '';
  if (cleaned.startsWith('+255')) national = digits.slice(3);
  else if (digits.startsWith('255') && digits.length === 12) national = digits.slice(3);
  else if (digits.startsWith('0') && digits.length === 10) national = digits.slice(1);
  else if (digits.length === 9) national = digits;
  else throw new Error('Invalid Tanzanian phone format');
  if (national.length !== 9 || (national[0] !== '6' && national[0] !== '7')) {
    throw new Error('Tanzanian mobile numbers must start with 6 or 7 after +255');
  }
  return `+255${national}`;
}

function requireAuth(req, res, next) {
  const header = req.headers.authorization || '';
  const token = header.startsWith('Bearer ') ? header.slice(7) : null;
  if (!token) return res.status(401).json({ error: 'Authentication required' });
  try {
    req.user = jwt.verify(token, JWT_SECRET);
    if (req.user.accountStatus !== 'ACTIVE') {
      return res.status(403).json({ error: 'Account is not active' });
    }
    return next();
  } catch {
    return res.status(401).json({ error: 'Invalid or expired token' });
  }
}

function requireRole(...roles) {
  return (req, res, next) => {
    if (!req.user || !roles.includes(req.user.role)) {
      return res.status(403).json({ error: 'Forbidden for your role' });
    }
    return next();
  };
}

app.post('/api/auth/login', async (req, res) => {
  try {
    const phone = normalizeTzPhone(req.body.phone);
    const { rows } = await pool.query('SELECT * FROM users WHERE phone_normalized = $1 LIMIT 1', [phone]);
    const user = rows[0];
    if (!user || !(await bcrypt.compare(String(req.body.password || ''), user.password_hash))) {
      return res.status(401).json({ error: 'Invalid phone number or password' });
    }
    const token = jwt.sign(
      { id: user.id, role: user.role, accountStatus: user.account_status, phone: user.phone_normalized },
      JWT_SECRET,
      { expiresIn: '7d' }
    );
    return res.json({ token, user: { id: user.id, fullName: user.full_name, phone: user.phone_normalized, role: user.role, status: user.account_status } });
  } catch (err) {
    return res.status(400).json({ error: err.message });
  }
});

app.get('/api/packages', async (_req, res) => {
  const { rows } = await pool.query('SELECT * FROM packages WHERE is_active = TRUE ORDER BY price_tzs ASC');
  return res.json(rows);
});

app.put('/api/admin/packages/:id', requireAuth, requireRole('ADMIN'), async (req, res) => {
  const { name, description, ingredients, portionSize, priceTzs, isActive } = req.body;
  const { rows } = await pool.query(
    `UPDATE packages SET name = $1, description = $2, ingredients = $3, portion_size = $4,
     price_tzs = $5, is_active = $6, price_version = price_version + 1, updated_at = NOW()
     WHERE id = $7 RETURNING *`,
    [name, description, ingredients, portionSize, Number(priceTzs), Boolean(isActive), Number(req.params.id)]
  );
  if (!rows[0]) return res.status(404).json({ error: 'Package not found' });
  io.emit('packages:updated', rows[0]);
  return res.json(rows[0]);
});

app.patch('/api/admin/staff/:id/status', requireAuth, requireRole('ADMIN'), async (req, res) => {
  const allowed = ['ACTIVE', 'PENDING', 'SUSPENDED', 'REJECTED'];
  const status = String(req.body.status || '');
  if (!allowed.includes(status)) return res.status(400).json({ error: 'Invalid status' });
  const { rows } = await pool.query(
    'UPDATE users SET account_status = $1, updated_at = NOW() WHERE id = $2 AND role = $3 RETURNING id, full_name, phone_normalized, account_status',
    [status, Number(req.params.id), 'STAFF']
  );
  if (!rows[0]) return res.status(404).json({ error: 'Staff user not found' });
  return res.json(rows[0]);
});

const port = Number(process.env.PORT || 3000);
if (require.main === module) {
  server.listen(port, () => console.log(`Mihogo Point server listening on ${port}`));
}

module.exports = { app, normalizeTzPhone };
